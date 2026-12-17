#import "sts1_host.h"

#import <AVFoundation/AVFoundation.h>
#import <Foundation/Foundation.h>
#import <GameController/GameController.h>
#import <OpenGLES/EAGL.h>
#import <OpenGLES/ES3/gl.h>
#import <OpenGLES/ES3/glext.h>
#import <QuartzCore/QuartzCore.h>
#import <UIKit/UIKit.h>
#import <objc/runtime.h>

#include <math.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

// ---- Event Ring Buffer ------------------------------------------------------

#define STS1_EVENT_CAP 512
static pthread_mutex_t g_event_lock = PTHREAD_MUTEX_INITIALIZER;
static StS1InputEvent g_event_ring[STS1_EVENT_CAP];
static int g_event_head = 0;
static int g_event_tail = 0;

void sts1_host_push_event(const StS1InputEvent *evt) {
    if (!evt) return;
    pthread_mutex_lock(&g_event_lock);
    int next = (g_event_tail + 1) % STS1_EVENT_CAP;
    if (next == g_event_head) {
        g_event_head = (g_event_head + 1) % STS1_EVENT_CAP;
    }
    g_event_ring[g_event_tail] = *evt;
    g_event_tail = next;
    pthread_mutex_unlock(&g_event_lock);
}

int sts1_host_poll_event(StS1InputEvent *out_event) {
    if (!out_event) return 0;
    pthread_mutex_lock(&g_event_lock);
    if (g_event_head == g_event_tail) {
        pthread_mutex_unlock(&g_event_lock);
        return 0;
    }
    *out_event = g_event_ring[g_event_head];
    g_event_head = (g_event_head + 1) % STS1_EVENT_CAP;
    pthread_mutex_unlock(&g_event_lock);
    return 1;
}

// ---- Display, Pacing & Thermal State ----------------------------------------

static _Atomic int g_fps_cap_mode = 0;     // 0=60, 1=30, 2=120
static _Atomic int g_thermal_guard = 1;
static _Atomic int g_thermal_level = 0;    // 0..3
static _Atomic int g_low_power = 0;
static _Atomic int g_workshop_paused = 0;
static _Atomic int g_resigning_active = 0;
static _Atomic int g_has_controller = 0;
static _Atomic int g_res_mode = 0;         // 0=native, 1=balanced, 2=performance

static _Atomic int g_live_fps = 0;
static _Atomic int g_live_frame_ms = 0;
static int g_max_display_fps = 60;
static uint64_t g_last_frame_ns = 0;
static uint64_t g_fps_window_ns = 0;
static int g_fps_frames = 0;

static pthread_mutex_t g_gl_lock = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t  g_window_ready_cond = PTHREAD_COND_INITIALIZER;
static _Atomic int g_window_ready = 0;
static _Atomic int g_bounds_dirty = 0;

static UIWindow *g_main_window = nil;
static UIView *g_gl_view = nil;
static EAGLContext *g_eagl_ctx = nil;
static GLuint g_default_fbo = 0;
static GLuint g_color_rbo = 0;
static GLuint g_depth_rbo = 0;
static int g_backing_valid = 0;
static int g_drawable_w = 1280;
static int g_drawable_h = 720;

static void sts1_host_logf(const char *fmt, ...) __attribute__((format(printf, 1, 2)));
static void sts1_host_logf(const char *fmt, ...) {
    char buf[512];
    va_list ap;
    va_start(ap, fmt);
    vsnprintf(buf, sizeof(buf), fmt, ap);
    va_end(ap);
    sts1_bridge_log(buf);
}
static CGFloat g_display_scale = 2.0;
static CGSize g_view_points = { 640.0, 360.0 };
static UIEdgeInsets g_safe_insets_pts = { 0, 0, 0, 0 };

// DisplayLink Pacer
static CFRunLoopRef g_pacer_runloop = NULL;
static pthread_mutex_t g_pace_mutex = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t  g_pace_cond  = PTHREAD_COND_INITIALIZER;
static uint64_t g_vsync_seq = 0;
static uint64_t g_served_seq = 0;
static _Atomic int g_pacer_started = 0;
static _Atomic int g_pacer_ready = 0;
static int g_pacer_applied_fps = 0;

static uint64_t sts1_monotonic_ns(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (uint64_t)ts.tv_sec * 1000000000ULL + (uint64_t)ts.tv_nsec;
}

static void sts1_refresh_thermal_state(void) {
    NSProcessInfo *pi = [NSProcessInfo processInfo];
    int lvl = (int)pi.thermalState;
    if (lvl < 0) lvl = 0;
    if (lvl > 3) lvl = 3;
    atomic_store_explicit(&g_thermal_level, lvl, memory_order_release);
    atomic_store_explicit(&g_low_power, pi.isLowPowerModeEnabled ? 1 : 0, memory_order_release);
}

void sts1_set_fps_cap_mode(int mode) {
    if (mode < 0 || mode > 2) mode = 0;
    atomic_store_explicit(&g_fps_cap_mode, mode, memory_order_release);
    if (g_pacer_runloop) CFRunLoopWakeUp(g_pacer_runloop);
}

int sts1_get_fps_cap_mode(void) {
    return atomic_load_explicit(&g_fps_cap_mode, memory_order_acquire);
}

void sts1_set_thermal_guard(int enabled) {
    atomic_store_explicit(&g_thermal_guard, enabled ? 1 : 0, memory_order_release);
}

int sts1_get_thermal_guard(void) {
    return atomic_load_explicit(&g_thermal_guard, memory_order_acquire);
}

void sts1_set_workshop_paused(int paused) {
    atomic_store_explicit(&g_workshop_paused, paused ? 1 : 0, memory_order_release);
    pthread_mutex_lock(&g_pace_mutex);
    pthread_cond_broadcast(&g_pace_cond);
    pthread_mutex_unlock(&g_pace_mutex);
    if (g_pacer_runloop) CFRunLoopWakeUp(g_pacer_runloop);
}

void sts1_set_resolution_mode(const char *mode) {
    int m = 0;
    if (mode) {
        if (strcmp(mode, "balanced") == 0) m = 1;
        else if (strcmp(mode, "performance") == 0) m = 2;
    }
    atomic_store_explicit(&g_res_mode, m, memory_order_release);
    atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
}

int sts1_get_effective_fps_limit(void) {
    if (atomic_load_explicit(&g_workshop_paused, memory_order_acquire)) {
        return 15;
    }
    int mode = atomic_load_explicit(&g_fps_cap_mode, memory_order_acquire);
    int cap = (mode == 1) ? 30 : ((mode == 2) ? 120 : 60);
    if (g_max_display_fps > 0 && cap > g_max_display_fps) {
        cap = g_max_display_fps;
    }
    if (atomic_load_explicit(&g_thermal_guard, memory_order_acquire)) {
        int lvl = atomic_load_explicit(&g_thermal_level, memory_order_acquire);
        int lpm = atomic_load_explicit(&g_low_power, memory_order_acquire);
        if (lvl >= 3 && cap > 30) cap = 30;
        else if ((lvl == 2 || lpm) && cap > 45) cap = 45;
    }
    return cap;
}

void sts1_get_fps_snapshot(int *out_fps, int *out_frame_ms, int *out_thermal, int *out_controller) {
    if (out_fps) *out_fps = atomic_load_explicit(&g_live_fps, memory_order_acquire);
    if (out_frame_ms) *out_frame_ms = atomic_load_explicit(&g_live_frame_ms, memory_order_acquire);
    if (out_thermal) *out_thermal = atomic_load_explicit(&g_thermal_level, memory_order_acquire);
    if (out_controller) *out_controller = atomic_load_explicit(&g_has_controller, memory_order_acquire);
}

// ---- DisplayLink Thread -----------------------------------------------------

@interface StS1DisplayPacer : NSObject
- (void)threadMain:(id)unused;
- (void)onDisplayLink:(CADisplayLink *)link;
@end

@implementation StS1DisplayPacer

static void sts1_apply_link_fps(CADisplayLink *link, int fps) {
    if (@available(iOS 15.0, *)) {
        if (fps >= 120) {
            link.preferredFrameRateRange = CAFrameRateRangeMake(80.0f, 120.0f, 120.0f);
        } else {
            link.preferredFrameRateRange = CAFrameRateRangeMake((float)fps, (float)fps, (float)fps);
        }
    } else {
        link.preferredFramesPerSecond = fps;
    }
}

- (void)threadMain:(id)unused {
    (void)unused;
    @autoreleasepool {
        NSRunLoop *rl = [NSRunLoop currentRunLoop];
        g_pacer_runloop = [rl getCFRunLoop];
        CADisplayLink *link = [CADisplayLink displayLinkWithTarget:self selector:@selector(onDisplayLink:)];
        int initFps = sts1_get_effective_fps_limit();
        g_pacer_applied_fps = initFps;
        sts1_apply_link_fps(link, initFps);
        [link addToRunLoop:rl forMode:NSRunLoopCommonModes];
        atomic_store_explicit(&g_pacer_ready, 1, memory_order_release);

        while (1) {
            @autoreleasepool {
                BOOL paused = atomic_load_explicit(&g_resigning_active, memory_order_acquire) != 0;
                if (link.paused != paused) {
                    link.paused = paused;
                }
                if (!paused) {
                    int wanted = sts1_get_effective_fps_limit();
                    if (wanted != g_pacer_applied_fps) {
                        g_pacer_applied_fps = wanted;
                        sts1_apply_link_fps(link, wanted);
                    }
                }
                [rl runMode:NSDefaultRunLoopMode beforeDate:[NSDate dateWithTimeIntervalSinceNow:(paused ? 0.35 : 0.15)]];
            }
        }
    }
}

- (void)onDisplayLink:(CADisplayLink *)link {
    int wanted = sts1_get_effective_fps_limit();
    if (wanted != g_pacer_applied_fps) {
        g_pacer_applied_fps = wanted;
        sts1_apply_link_fps(link, wanted);
    }
    pthread_mutex_lock(&g_pace_mutex);
    g_vsync_seq++;
    pthread_cond_broadcast(&g_pace_cond);
    pthread_mutex_unlock(&g_pace_mutex);
}

@end

static void sts1_ensure_display_pacer(void) {
    if (atomic_exchange_explicit(&g_pacer_started, 1, memory_order_acq_rel) == 0) {
        sts1_refresh_thermal_state();
        StS1DisplayPacer *pacer = [[StS1DisplayPacer alloc] init];
        NSThread *t = [[NSThread alloc] initWithTarget:pacer selector:@selector(threadMain:) object:nil];
        t.name = @"StS1DisplayLinkPacer";
        t.threadPriority = 0.85;
        [t start];
    }
}

// ---- Multi-touch & Keyboard Mapping -----------------------------------------

#define MAX_TOUCH_SLOTS 10
static const void *g_touch_ptrs[MAX_TOUCH_SLOTS];

static int find_touch_slot(const void *ptr) {
    for (int i = 0; i < MAX_TOUCH_SLOTS; i++) {
        if (g_touch_ptrs[i] == ptr) return i;
    }
    return -1;
}

static int alloc_touch_slot(const void *ptr) {
    for (int i = 0; i < MAX_TOUCH_SLOTS; i++) {
        if (g_touch_ptrs[i] == NULL) {
            g_touch_ptrs[i] = ptr;
            return i;
        }
    }
    return -1;
}

static void free_touch_slot(int slot) {
    if (slot >= 0 && slot < MAX_TOUCH_SLOTS) g_touch_ptrs[slot] = NULL;
}

static void clear_all_touch_slots(void) {
    for (int i = 0; i < MAX_TOUCH_SLOTS; i++) {
        if (g_touch_ptrs[i] != NULL) {
            StS1InputEvent evt = {0};
            evt.type = 1; // UP
            evt.pointer_id = i;
            evt.button = 0;
            evt.x = 0.5f;
            evt.y = 0.5f;
            sts1_host_push_event(&evt);
            g_touch_ptrs[i] = NULL;
        }
    }
}

static int gdx_keycode_for_ui_key(UIKey *key) {
    if (!key) return 0;
    if (@available(iOS 13.4, *)) {
        switch (key.keyCode) {
            case UIKeyboardHIDUsageKeyboardEscape: return 131;
            case UIKeyboardHIDUsageKeyboardTab: return 61;
            case UIKeyboardHIDUsageKeyboardReturnOrEnter:
            case UIKeyboardHIDUsageKeypadEnter: return 66;
            case UIKeyboardHIDUsageKeyboardSpacebar: return 62;
            case UIKeyboardHIDUsageKeyboardDeleteOrBackspace: return 67;
            case UIKeyboardHIDUsageKeyboardDeleteForward: return 112;
            case UIKeyboardHIDUsageKeyboardUpArrow: return 19;
            case UIKeyboardHIDUsageKeyboardDownArrow: return 20;
            case UIKeyboardHIDUsageKeyboardLeftArrow: return 21;
            case UIKeyboardHIDUsageKeyboardRightArrow: return 22;
            case UIKeyboardHIDUsageKeyboardLeftShift: return 59;
            case UIKeyboardHIDUsageKeyboardRightShift: return 60;
            case UIKeyboardHIDUsageKeyboardLeftControl: return 129;
            case UIKeyboardHIDUsageKeyboardRightControl: return 130;
            case UIKeyboardHIDUsageKeyboardLeftAlt: return 57;
            case UIKeyboardHIDUsageKeyboardRightAlt: return 58;
            case UIKeyboardHIDUsageKeyboardF1: return 244;
            case UIKeyboardHIDUsageKeyboardF2: return 245;
            case UIKeyboardHIDUsageKeyboardF3: return 246;
            case UIKeyboardHIDUsageKeyboardF4: return 247;
            case UIKeyboardHIDUsageKeyboardF5: return 248;
            case UIKeyboardHIDUsageKeyboardF6: return 249;
            case UIKeyboardHIDUsageKeyboardF7: return 250;
            case UIKeyboardHIDUsageKeyboardF8: return 251;
            case UIKeyboardHIDUsageKeyboardF9: return 252;
            case UIKeyboardHIDUsageKeyboardF10: return 253;
            case UIKeyboardHIDUsageKeyboardF11: return 254;
            case UIKeyboardHIDUsageKeyboardF12: return 255;
            case UIKeyboardHIDUsageKeyboardPageUp: return 92;
            case UIKeyboardHIDUsageKeyboardPageDown: return 93;
            case UIKeyboardHIDUsageKeyboardHome: return 3;
            case UIKeyboardHIDUsageKeyboardEnd: return 132;
            case UIKeyboardHIDUsageKeyboardOpenBracket: return 71;
            case UIKeyboardHIDUsageKeyboardCloseBracket: return 72;
            default: break;
        }
        UIKeyboardHIDUsage kc = key.keyCode;
        if (kc >= UIKeyboardHIDUsageKeyboardA && kc <= UIKeyboardHIDUsageKeyboardZ) {
            return 29 + (int)(kc - UIKeyboardHIDUsageKeyboardA);
        }
        if (kc >= UIKeyboardHIDUsageKeyboard1 && kc <= UIKeyboardHIDUsageKeyboard9) {
            return 8 + (int)(kc - UIKeyboardHIDUsageKeyboard1);
        }
        if (kc == UIKeyboardHIDUsageKeyboard0) {
            return 7;
        }
    }
    return 0;
}

void sts1_inject_key_event(int gdx_keycode, int down, int unicode_char) {
    StS1InputEvent evt = {0};
    evt.type = down ? 3 : 4;
    evt.key_code = gdx_keycode;
    evt.unicode = unicode_char;
    sts1_host_push_event(&evt);
    if (down && unicode_char > 0) {
        StS1InputEvent typed = {0};
        typed.type = 5;
        typed.key_code = gdx_keycode;
        typed.unicode = unicode_char;
        sts1_host_push_event(&typed);
    }
}

void sts1_inject_mouse_button(int gdx_button, int down, float norm_x, float norm_y) {
    StS1InputEvent evt = {0};
    evt.type = down ? 0 : 1;
    evt.pointer_id = 0;
    evt.button = gdx_button;
    evt.x = norm_x;
    evt.y = norm_y;
    sts1_host_push_event(&evt);
}

// ---- Adaptive Orientation (Compact iPhone landscape / Duo+iPad unlocked) -----

@protocol StS1HingeRuntime <NSObject>
@optional
- (instancetype)initWithUpdateHandler:(void (^)(id interaction, id update))handler;
@property (nonatomic, readonly) id hinge;
@property (nonatomic, readonly) NSInteger status;
@end

static BOOL sts1_should_lock_landscape_for_window(UIWindow * _Nullable window) {
    if ([UIDevice currentDevice].userInterfaceIdiom != UIUserInterfaceIdiomPhone) {
        return NO;
    }
    if (!window || !window.windowScene || !window.windowScene.screen) {
        return NO;
    }
    CGSize sz = window.windowScene.screen.bounds.size;
    CGFloat minSide = fmin(sz.width, sz.height);
    CGFloat maxSide = fmax(sz.width, sz.height);
    if (minSide <= 1.0) return NO;
    // Unfolded iPhone Duo (~1.42:1) & split stages remain flexible; tall compact iPhones stay landscape.
    return (maxSide / minSide) >= 1.625;
}

// ---- CAEAGLLayer Canvas View & ViewController -------------------------------

@interface StS1GLView : UIView
@end

@implementation StS1GLView

+ (Class)layerClass {
    return [CAEAGLLayer class];
}

- (instancetype)initWithFrame:(CGRect)frame {
    self = [super initWithFrame:frame];
    if (self) {
        self.multipleTouchEnabled = YES;
        self.exclusiveTouch = NO;
        self.contentScaleFactor = UIScreen.mainScreen.nativeScale;
        CAEAGLLayer *glLayer = (CAEAGLLayer *)self.layer;
        glLayer.opaque = YES;
        glLayer.drawableProperties = @{
            kEAGLDrawablePropertyRetainedBacking: @NO,
            kEAGLDrawablePropertyColorFormat: kEAGLColorFormatRGBA8,
        };
        if (@available(iOS 13.0, *)) {
            UIHoverGestureRecognizer *hover = [[UIHoverGestureRecognizer alloc] initWithTarget:self action:@selector(onHover:)];
            [self addGestureRecognizer:hover];
        }
        if (@available(iOS 13.4, *)) {
            UIPanGestureRecognizer *scroll = [[UIPanGestureRecognizer alloc] initWithTarget:self action:@selector(onTrackpadScroll:)];
            scroll.allowedScrollTypesMask = UIScrollTypeMaskAll;
            scroll.minimumNumberOfTouches = 0;
            scroll.maximumNumberOfTouches = 0;
            [self addGestureRecognizer:scroll];
        }
    }
    return self;
}

- (void)layoutSubviews {
    [super layoutSubviews];
    CGFloat rawScale = self.window.screen ? self.window.screen.nativeScale : UIScreen.mainScreen.nativeScale;
    int rm = atomic_load_explicit(&g_res_mode, memory_order_acquire);
    CGFloat targetScale = rawScale;
    if (rm == 1 && targetScale > 2.0) targetScale = 2.0;
    else if (rm == 2 && targetScale > 1.5) targetScale = 1.5;

    if (fabs(self.contentScaleFactor - targetScale) > 0.01) {
        self.contentScaleFactor = targetScale;
    }
    g_display_scale = targetScale;
    g_view_points = self.bounds.size;
    g_safe_insets_pts = self.safeAreaInsets;
    atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
}

- (BOOL)canBecomeFirstResponder {
    return YES;
}

- (CGPoint)normalizedPointForTouchLocation:(CGPoint)pt {
    CGSize b = self.bounds.size;
    float nx = b.width > 1.0 ? (float)(pt.x / b.width) : 0.5f;
    float ny = b.height > 1.0 ? (float)(pt.y / b.height) : 0.5f;
    if (nx < 0.0f) nx = 0.0f;
    if (nx > 1.0f) nx = 1.0f;
    if (ny < 0.0f) ny = 0.0f;
    if (ny > 1.0f) ny = 1.0f;
    return CGPointMake(nx, ny);
}

- (void)dispatchTouches:(NSSet<UITouch *> *)touches event:(UIEvent *)event type:(int32_t)type {
    if (type == 0 && sts1_swift_notify_screen_tap) {
        sts1_swift_notify_screen_tap();
    }
    int isSecondary = 0;
    if (@available(iOS 13.4, *)) {
        if (event && (event.buttonMask & UIEventButtonMaskSecondary) != 0) {
            isSecondary = 1;
        }
    }
    for (UITouch *touch in touches) {
        const void *ptr = (__bridge const void *)touch;
        int slot = find_touch_slot(ptr);
        if (type == 0) {
            if (slot < 0) slot = alloc_touch_slot(ptr);
        }
        if (slot < 0) continue;
        CGPoint p = [self normalizedPointForTouchLocation:[touch locationInView:self]];
        StS1InputEvent evt = {0};
        evt.type = type;
        evt.pointer_id = slot;
        evt.button = isSecondary ? 1 : 0;
        evt.x = (float)p.x;
        evt.y = (float)p.y;
        sts1_host_push_event(&evt);
        if (type == 1) {
            free_touch_slot(slot);
        }
    }
}

- (void)touchesBegan:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    [self dispatchTouches:touches event:event type:0];
}

- (void)touchesMoved:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    [self dispatchTouches:touches event:event type:2];
}

- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    [self dispatchTouches:touches event:event type:1];
}

- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    [self dispatchTouches:touches event:event type:1];
}

- (void)onHover:(UIHoverGestureRecognizer *)rec API_AVAILABLE(ios(13.0)) {
    CGPoint p = [self normalizedPointForTouchLocation:[rec locationInView:self]];
    StS1InputEvent evt = {0};
    evt.type = 2; // mouse moved
    evt.pointer_id = 0;
    evt.button = 0;
    evt.x = (float)p.x;
    evt.y = (float)p.y;
    sts1_host_push_event(&evt);
}

- (void)onTrackpadScroll:(UIPanGestureRecognizer *)rec API_AVAILABLE(ios(13.4)) {
    CGPoint t = [rec translationInView:self];
    if (fabs(t.y) >= 4.0) {
        StS1InputEvent evt = {0};
        evt.type = 6; // scroll
        evt.scroll_y = t.y > 0 ? -1.0f : 1.0f;
        sts1_host_push_event(&evt);
        [rec setTranslation:CGPointZero inView:self];
    }
}

- (void)pressesBegan:(NSSet<UIPress *> *)presses withEvent:(UIPressesEvent *)event {
    BOOL handled = NO;
    for (UIPress *press in presses) {
        if (@available(iOS 13.4, *)) {
            int kc = gdx_keycode_for_ui_key(press.key);
            if (kc > 0) {
                int uni = 0;
                NSString *chars = press.key.characters;
                if (chars.length == 1) uni = (int)[chars characterAtIndex:0];
                sts1_inject_key_event(kc, 1, uni);
                handled = YES;
            }
        }
    }
    if (!handled) [super pressesBegan:presses withEvent:event];
}

- (void)pressesEnded:(NSSet<UIPress *> *)presses withEvent:(UIPressesEvent *)event {
    BOOL handled = NO;
    for (UIPress *press in presses) {
        if (@available(iOS 13.4, *)) {
            int kc = gdx_keycode_for_ui_key(press.key);
            if (kc > 0) {
                sts1_inject_key_event(kc, 0, 0);
                handled = YES;
            }
        }
    }
    if (!handled) [super pressesEnded:presses withEvent:event];
}

@end

// Hidden native text input helper for typing seeds / profiles / search boxes
@interface StS1TextFieldHelper : NSObject <UITextFieldDelegate>
@property (nonatomic, strong) UITextField *field;
@property (nonatomic, copy) NSString *lastText;
@end

@implementation StS1TextFieldHelper
+ (instancetype)shared {
    static StS1TextFieldHelper *s;
    static dispatch_once_t once;
    dispatch_once(&once, ^{ s = [StS1TextFieldHelper new]; });
    return s;
}
- (void)showWithText:(NSString *)text {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!self.field && g_gl_view) {
            self.field = [[UITextField alloc] initWithFrame:CGRectMake(-100, -100, 10, 10)];
            self.field.alpha = 0.01;
            self.field.autocorrectionType = UITextAutocorrectionTypeNo;
            self.field.autocapitalizationType = UITextAutocapitalizationTypeNone;
            self.field.returnKeyType = UIReturnKeyDone;
            self.field.delegate = self;
            [self.field addTarget:self action:@selector(textDidChange:) forControlEvents:UIControlEventEditingChanged];
            [g_gl_view addSubview:self.field];
        }
        self.lastText = text ?: @"";
        self.field.text = self.lastText;
        [self.field becomeFirstResponder];
    });
}
- (void)hide {
    dispatch_async(dispatch_get_main_queue(), ^{
        [self.field resignFirstResponder];
        [g_gl_view becomeFirstResponder];
    });
}
- (void)textDidChange:(UITextField *)tf {
    NSString *cur = tf.text ?: @"";
    NSString *prev = self.lastText ?: @"";
    NSUInteger common = 0;
    while (common < cur.length && common < prev.length &&
           [cur characterAtIndex:common] == [prev characterAtIndex:common]) {
        common++;
    }
    NSUInteger dels = prev.length - common;
    for (NSUInteger i = 0; i < dels; i++) {
        sts1_inject_key_event(67, 1, '\b');
        sts1_inject_key_event(67, 0, 0);
    }
    for (NSUInteger i = common; i < cur.length; i++) {
        unichar c = [cur characterAtIndex:i];
        sts1_inject_key_event(0, 1, (int)c);
        sts1_inject_key_event(0, 0, 0);
    }
    self.lastText = cur;
}
- (BOOL)textFieldShouldReturn:(UITextField *)textField {
    (void)textField;
    sts1_inject_key_event(66, 1, '\n');
    sts1_inject_key_event(66, 0, 0);
    [self hide];
    return YES;
}
@end

void sts1_show_native_keyboard(const char *initial_text) {
    NSString *s = initial_text ? [NSString stringWithUTF8String:initial_text] : @"";
    [[StS1TextFieldHelper shared] showWithText:s];
}

void sts1_hide_native_keyboard(void) {
    [[StS1TextFieldHelper shared] hide];
}

const char *sts1_get_clipboard_text(void) {
    static char buf[8192];
    buf[0] = '\0';
    dispatch_block_t block = ^{
        NSString *s = [UIPasteboard generalPasteboard].string;
        if (s.UTF8String) strlcpy(buf, s.UTF8String, sizeof(buf));
    };
    if ([NSThread isMainThread]) block();
    else dispatch_sync(dispatch_get_main_queue(), block);
    return buf;
}

void sts1_set_clipboard_text(const char *text) {
    if (!text) return;
    NSString *s = [NSString stringWithUTF8String:text];
    dispatch_async(dispatch_get_main_queue(), ^{
        [UIPasteboard generalPasteboard].string = s ?: @"";
    });
}

@interface StS1GLViewController : UIViewController
@end

@implementation StS1GLViewController

- (void)loadView {
    StS1GLView *v = [[StS1GLView alloc] initWithFrame:UIScreen.mainScreen.bounds];
    v.autoresizingMask = UIViewAutoresizingFlexibleWidth | UIViewAutoresizingFlexibleHeight;
    self.view = v;
    g_gl_view = v;
}

- (void)viewDidAppear:(BOOL)animated {
    [super viewDidAppear:animated];
    [self.view becomeFirstResponder];
    static const void *kHingeKey = &kHingeKey;
    if (!objc_getAssociatedObject(self.view, kHingeKey)) {
        objc_setAssociatedObject(self.view, kHingeKey, @YES, OBJC_ASSOCIATION_RETAIN_NONATOMIC);
        Class hingeCls = NSClassFromString(@"UIHingeInteraction");
        if (hingeCls &&
            [hingeCls instancesRespondToSelector:@selector(initWithUpdateHandler:)] &&
            [self.view respondsToSelector:@selector(addInteraction:)]) {
            id interaction = [(id<StS1HingeRuntime>)[hingeCls alloc] initWithUpdateHandler:^(id obj, id update) {
                (void)obj; (void)update;
                atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
            }];
            if (interaction) {
                [self.view performSelector:@selector(addInteraction:) withObject:interaction];
            }
        }
    }
}

- (BOOL)prefersStatusBarHidden { return YES; }
- (BOOL)prefersHomeIndicatorAutoHidden { return YES; }
- (UIRectEdge)preferredScreenEdgesDeferringSystemGestures { return UIRectEdgeAll; }

- (UIInterfaceOrientationMask)supportedInterfaceOrientations {
    if (sts1_should_lock_landscape_for_window(self.view.window)) {
        return UIInterfaceOrientationMaskLandscape;
    }
    return UIInterfaceOrientationMaskAll;
}

- (void)viewWillTransitionToSize:(CGSize)size withTransitionCoordinator:(id<UIViewControllerTransitionCoordinator>)coordinator {
    [super viewWillTransitionToSize:size withTransitionCoordinator:coordinator];
    [coordinator animateAlongsideTransition:nil completion:^(id<UIViewControllerTransitionCoordinatorContext> ctx) {
        (void)ctx;
        atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
    }];
}

@end

// ---- GL Backing Storage Allocation (must run on GL thread) ------------------

static int sts1_allocate_gl_backing_locked(void) {
    if (!g_eagl_ctx || !g_gl_view) {
        g_backing_valid = 0;
        return 0;
    }

    BOOL onMain = [NSThread isMainThread];
    if (!onMain && [EAGLContext currentContext] == g_eagl_ctx) {
        glFlush();
    }

    __block CAEAGLLayer *layer = nil;
    __block CGFloat scale = 2.0;
    __block CGRect bounds = CGRectZero;
    __block BOOL storageOk = NO;
    __block GLint rbW = 0, rbH = 0;

    void (^attachOnMain)(void) = ^{
        if (!g_gl_view) return;
        CAEAGLLayer *cand = (CAEAGLLayer *)g_gl_view.layer;
        if (![cand isKindOfClass:[CAEAGLLayer class]]) {
            return;
        }
        layer = cand;

        CGFloat targetScale = g_display_scale > 0.1
            ? g_display_scale
            : (g_gl_view.window.screen.nativeScale > 0.1 ? g_gl_view.window.screen.nativeScale : g_gl_view.contentScaleFactor);
        if (targetScale < 1.0) targetScale = 2.0;
        if (fabs(g_gl_view.contentScaleFactor - targetScale) > 0.01) {
            g_gl_view.contentScaleFactor = targetScale;
        }
        if (fabs(layer.contentsScale - targetScale) > 0.01) {
            layer.contentsScale = targetScale;
        }
        scale = layer.contentsScale > 0.1 ? layer.contentsScale : targetScale;

        bounds = g_gl_view.bounds;
        if (bounds.size.width < 1.0 || bounds.size.height < 1.0) {
            [g_gl_view setNeedsLayout];
            [g_gl_view layoutIfNeeded];
            bounds = g_gl_view.bounds;
        }
        if (bounds.size.width < 1.0 || bounds.size.height < 1.0) {
            return;
        }
        [CATransaction flush];

        EAGLContext *prevCtx = [EAGLContext currentContext];
        [EAGLContext setCurrentContext:g_eagl_ctx];
        if (g_default_fbo == 0) glGenFramebuffers(1, &g_default_fbo);
        glBindFramebuffer(GL_FRAMEBUFFER, g_default_fbo);

        if (g_color_rbo == 0) glGenRenderbuffers(1, &g_color_rbo);
        glBindRenderbuffer(GL_RENDERBUFFER, g_color_rbo);
        storageOk = [g_eagl_ctx renderbufferStorage:GL_RENDERBUFFER fromDrawable:layer];
        if (storageOk) {
            glGetRenderbufferParameteriv(GL_RENDERBUFFER, GL_RENDERBUFFER_WIDTH, &rbW);
            glGetRenderbufferParameteriv(GL_RENDERBUFFER, GL_RENDERBUFFER_HEIGHT, &rbH);
        }
        if (!onMain && prevCtx != g_eagl_ctx) {
            [EAGLContext setCurrentContext:prevCtx];
        }
    };

    if (onMain) {
        attachOnMain();
    } else {
        dispatch_sync(dispatch_get_main_queue(), attachOnMain);
    }

    if (![EAGLContext setCurrentContext:g_eagl_ctx]) {
        g_backing_valid = 0;
        return 0;
    }

    if (!layer || bounds.size.width < 1.0 || bounds.size.height < 1.0 || !storageOk || rbW <= 0 || rbH <= 0) {
        g_backing_valid = 0;
        atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
        sts1_host_logf("gl_backing failed layer=%p bounds=%.1fx%.1f scale=%.2f storageOk=%d rb=%dx%d",
                       (__bridge void *)layer, bounds.size.width, bounds.size.height,
                       (double)scale, storageOk ? 1 : 0, (int)rbW, (int)rbH);
        return 0;
    }

    glBindFramebuffer(GL_FRAMEBUFFER, g_default_fbo);
    glBindRenderbuffer(GL_RENDERBUFFER, g_color_rbo);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, g_color_rbo);

    if (g_depth_rbo == 0) glGenRenderbuffers(1, &g_depth_rbo);
    glBindRenderbuffer(GL_RENDERBUFFER, g_depth_rbo);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, rbW, rbH);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, g_depth_rbo);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_STENCIL_ATTACHMENT, GL_RENDERBUFFER, g_depth_rbo);

    GLenum fboStatus = glCheckFramebufferStatus(GL_FRAMEBUFFER);
    glBindRenderbuffer(GL_RENDERBUFFER, g_color_rbo);
    if (fboStatus != GL_FRAMEBUFFER_COMPLETE) {
        g_backing_valid = 0;
        atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
        sts1_host_logf("gl_backing incomplete fbo=%u status=0x%x rb=%dx%d",
                       g_default_fbo, (unsigned)fboStatus, (int)rbW, (int)rbH);
        return 0;
    }

    g_backing_valid = 1;
    int prevW = g_drawable_w;
    int prevH = g_drawable_h;
    g_drawable_w = (int)rbW;
    g_drawable_h = (int)rbH;

    sts1_host_logf("gl_backing ready fbo=%u colorRbo=%u depthRbo=%u rb=%dx%d bounds=%.1fx%.1f scale=%.2f status=0x%x",
                   g_default_fbo, g_color_rbo, g_depth_rbo, g_drawable_w, g_drawable_h,
                   bounds.size.width, bounds.size.height, (double)scale, (unsigned)fboStatus);

    if (prevW != g_drawable_w || prevH != g_drawable_h) {
        StS1InputEvent resizeEvt = {0};
        resizeEvt.type = 7; // LIFECYCLE
        resizeEvt.pointer_id = 2; // RESIZE
        resizeEvt.x = (float)g_drawable_w;
        resizeEvt.y = (float)g_drawable_h;
        sts1_host_push_event(&resizeEvt);
    }
    return 1;
}

int sts1_host_wait_window_ready(int timeout_ms) {
    pthread_mutex_lock(&g_gl_lock);
    struct timespec dl;
    clock_gettime(CLOCK_REALTIME, &dl);
    dl.tv_sec += timeout_ms / 1000;
    dl.tv_nsec += (long)(timeout_ms % 1000) * 1000000L;
    if (dl.tv_nsec >= 1000000000L) { dl.tv_sec++; dl.tv_nsec -= 1000000000L; }
    while (!atomic_load_explicit(&g_window_ready, memory_order_acquire)) {
        if (pthread_cond_timedwait(&g_window_ready_cond, &g_gl_lock, &dl) != 0) break;
    }
    int ready = atomic_load_explicit(&g_window_ready, memory_order_acquire);
    pthread_mutex_unlock(&g_gl_lock);
    return ready ? 0 : -1;
}

int sts1_host_init_gl_context(void) {
    sts1_host_wait_window_ready(10000);
    int backingReady = 0;
    for (int attempt = 0; attempt < 20; attempt++) {
        pthread_mutex_lock(&g_gl_lock);
        if (!g_eagl_ctx) {
            g_eagl_ctx = [[EAGLContext alloc] initWithAPI:kEAGLRenderingAPIOpenGLES3];
            if (!g_eagl_ctx) {
                g_eagl_ctx = [[EAGLContext alloc] initWithAPI:kEAGLRenderingAPIOpenGLES2];
            }
            if (g_eagl_ctx) {
                sts1_host_logf("eagl_ctx created api=%lu", (unsigned long)g_eagl_ctx.API);
            }
        }
        if (!g_eagl_ctx) {
            pthread_mutex_unlock(&g_gl_lock);
            sts1_bridge_log("eagl_ctx creation failed");
            return -1;
        }
        atomic_store_explicit(&g_bounds_dirty, 0, memory_order_release);
        backingReady = sts1_allocate_gl_backing_locked();
        pthread_mutex_unlock(&g_gl_lock);
        if (backingReady) break;
        usleep(50000);
    }
    sts1_ensure_display_pacer();
    return 0;
}

int sts1_host_make_gl_current(void) {
    if (!g_eagl_ctx) return -1;
    int dirty = atomic_exchange_explicit(&g_bounds_dirty, 0, memory_order_acq_rel);
    if (dirty || !g_backing_valid) {
        pthread_mutex_lock(&g_gl_lock);
        sts1_allocate_gl_backing_locked();
        pthread_mutex_unlock(&g_gl_lock);
    }
    if (![EAGLContext setCurrentContext:g_eagl_ctx]) return -1;
    if (g_backing_valid && g_default_fbo != 0) {
        GLint boundFbo = 0;
        glGetIntegerv(GL_FRAMEBUFFER_BINDING, &boundFbo);
        if (boundFbo == 0) {
            glBindFramebuffer(GL_FRAMEBUFFER, g_default_fbo);
        }
    }
    return 0;
}

uint32_t sts1_host_get_default_fbo(void) {
    return (uint32_t)g_default_fbo;
}

void sts1_host_get_drawable_size(int *out_w, int *out_h) {
    if (out_w) *out_w = g_drawable_w;
    if (out_h) *out_h = g_drawable_h;
}

float sts1_host_get_display_scale(void) {
    return (float)g_display_scale;
}

void sts1_host_get_safe_insets(int *out_top, int *out_left, int *out_bottom, int *out_right) {
    CGFloat s = g_display_scale > 0.1 ? g_display_scale : 2.0;
    if (out_top) *out_top = (int)llround(g_safe_insets_pts.top * s);
    if (out_left) *out_left = (int)llround(g_safe_insets_pts.left * s);
    if (out_bottom) *out_bottom = (int)llround(g_safe_insets_pts.bottom * s);
    if (out_right) *out_right = (int)llround(g_safe_insets_pts.right * s);
}

void sts1_host_swap_buffers(void) {
    while (atomic_load_explicit(&g_resigning_active, memory_order_acquire) != 0) {
        usleep(50000);
    }
    if (!g_eagl_ctx) return;
    [EAGLContext setCurrentContext:g_eagl_ctx];

    if (!g_backing_valid) {
        pthread_mutex_lock(&g_gl_lock);
        sts1_allocate_gl_backing_locked();
        pthread_mutex_unlock(&g_gl_lock);
    }

    static uint64_t s_swap_frame = 0;
    s_swap_frame++;
    BOOL diag = (s_swap_frame == 1 || s_swap_frame == 5 || s_swap_frame == 60);

    GLint vp[4] = {0, 0, 0, 0};
    GLint boundFbo = 0;
    GLenum glErr = GL_NO_ERROR;
    GLenum fboStatus = 0;
    uint8_t centerPx[4] = {0, 0, 0, 0};
    uint8_t q1Px[4] = {0, 0, 0, 0};
    if (diag) {
        glErr = glGetError();
        glGetIntegerv(GL_VIEWPORT, vp);
        glGetIntegerv(GL_FRAMEBUFFER_BINDING, &boundFbo);
        if (g_default_fbo != 0) {
            if ((GLuint)boundFbo != g_default_fbo) {
                glBindFramebuffer(GL_FRAMEBUFFER, g_default_fbo);
            }
            fboStatus = glCheckFramebufferStatus(GL_FRAMEBUFFER);
            if (fboStatus == GL_FRAMEBUFFER_COMPLETE && g_drawable_w > 0 && g_drawable_h > 0) {
                glReadPixels(g_drawable_w / 2, g_drawable_h / 2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, centerPx);
                glReadPixels(g_drawable_w / 4, g_drawable_h / 4, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, q1Px);
            }
            if ((GLuint)boundFbo != g_default_fbo) {
                glBindFramebuffer(GL_FRAMEBUFFER, (GLuint)boundFbo);
            }
        }
    }

    glBindRenderbuffer(GL_RENDERBUFFER, g_color_rbo);
    BOOL presentOk = [g_eagl_ctx presentRenderbuffer:GL_RENDERBUFFER];

    if (diag || !presentOk) {
        sts1_host_logf(
            "gl_swap frame=%llu presentOk=%d backing=%d fbo=%u(bound=%d,status=0x%x) vp=(%d,%d,%d,%d) drawable=%dx%d err=0x%x pxCenter=%02x%02x%02x%02x pxQ1=%02x%02x%02x%02x",
            (unsigned long long)s_swap_frame, presentOk ? 1 : 0, g_backing_valid,
            g_default_fbo, boundFbo, (unsigned)fboStatus,
            vp[0], vp[1], vp[2], vp[3],
            g_drawable_w, g_drawable_h, (unsigned)glErr,
            centerPx[0], centerPx[1], centerPx[2], centerPx[3],
            q1Px[0], q1Px[1], q1Px[2], q1Px[3]);
    }
    if (s_swap_frame == 1 || s_swap_frame == 60) {
        uint64_t frameSnap = s_swap_frame;
        dispatch_async(dispatch_get_main_queue(), ^{
            CGRect wf = g_main_window ? g_main_window.bounds : CGRectZero;
            CGRect gf = g_gl_view ? g_gl_view.frame : CGRectZero;
            CGRect lf = g_gl_view ? g_gl_view.layer.bounds : CGRectZero;
            NSMutableString *subs = [NSMutableString string];
            if (g_main_window) {
                for (UIView *sv in g_main_window.subviews) {
                    [subs appendFormat:@"[%@ h=%d a=%.2f f=%.0fx%.0f] ",
                     NSStringFromClass([sv class]), sv.hidden ? 1 : 0,
                     (double)sv.alpha, sv.frame.size.width, sv.frame.size.height];
                }
            }
            sts1_host_logf(
                "ui_tree frame=%llu winHidden=%d winBounds=%.1fx%.1f glInWin=%d glHidden=%d glAlpha=%.2f glFrame=%.1fx%.1f layerBounds=%.1fx%.1f subs=%s",
                (unsigned long long)frameSnap,
                g_main_window ? (g_main_window.hidden ? 1 : 0) : -1, wf.size.width, wf.size.height,
                (g_gl_view && g_gl_view.window != nil) ? 1 : 0,
                g_gl_view ? (g_gl_view.hidden ? 1 : 0) : -1,
                g_gl_view ? (double)g_gl_view.alpha : -1.0,
                gf.size.width, gf.size.height, lf.size.width, lf.size.height,
                subs.UTF8String);
        });
    }

    if (atomic_exchange_explicit(&g_bounds_dirty, 0, memory_order_acq_rel)) {
        pthread_mutex_lock(&g_gl_lock);
        sts1_allocate_gl_backing_locked();
        pthread_mutex_unlock(&g_gl_lock);
    }
}

void sts1_host_wait_vsync(void) {
    sts1_ensure_display_pacer();
    uint64_t now = sts1_monotonic_ns();
    if (g_last_frame_ns != 0) {
        int ms = (int)((now - g_last_frame_ns) / 1000000ULL);
        atomic_store_explicit(&g_live_frame_ms, ms, memory_order_release);
    }
    g_last_frame_ns = now;
    if (g_fps_window_ns == 0) { g_fps_window_ns = now; g_fps_frames = 0; }
    g_fps_frames++;
    uint64_t elapsed = now - g_fps_window_ns;
    if (elapsed >= 1000000000ULL) {
        int fps = (int)((uint64_t)g_fps_frames * 1000000000ULL / elapsed);
        atomic_store_explicit(&g_live_fps, fps, memory_order_release);
        g_fps_window_ns = now;
        g_fps_frames = 0;
        sts1_refresh_thermal_state();
    }

    while (atomic_load_explicit(&g_resigning_active, memory_order_acquire) != 0) {
        usleep(50000);
    }
    if (atomic_load_explicit(&g_workshop_paused, memory_order_acquire) != 0) {
        usleep(66000); // ~15Hz lightweight idle while Workshop UI is open
        return;
    }
    if (atomic_load_explicit(&g_pacer_ready, memory_order_acquire)) {
        pthread_mutex_lock(&g_pace_mutex);
        uint64_t target = g_served_seq + 1;
        if (g_vsync_seq < target) {
            struct timespec dl;
            clock_gettime(CLOCK_REALTIME, &dl);
            dl.tv_nsec += 50000000L;
            if (dl.tv_nsec >= 1000000000L) { dl.tv_sec++; dl.tv_nsec -= 1000000000L; }
            while (g_vsync_seq < target &&
                   !atomic_load_explicit(&g_resigning_active, memory_order_acquire) &&
                   !atomic_load_explicit(&g_workshop_paused, memory_order_acquire)) {
                if (pthread_cond_timedwait(&g_pace_cond, &g_pace_mutex, &dl) != 0) break;
            }
        }
        g_served_seq = g_vsync_seq;
        pthread_mutex_unlock(&g_pace_mutex);
    }
}

// ---- Audio Session & GameController Setup -----------------------------------

void sts1_configure_ios_audio_session(void) {
    @autoreleasepool {
        AVAudioSession *session = [AVAudioSession sharedInstance];
        NSError *err = nil;
        [session setCategory:AVAudioSessionCategoryAmbient
                 withOptions:AVAudioSessionCategoryOptionMixWithOthers
                       error:&err];
        [session setActive:YES error:&err];
    }
}

static void sts1_bind_controller(GCController *ctrl) {
    if (!ctrl || !ctrl.extendedGamepad) return;
    GCExtendedGamepad *pad = ctrl.extendedGamepad;
    pad.buttonA.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(66, pressed ? 1 : 0, 0); // Enter (Confirm)
    };
    pad.buttonB.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(131, pressed ? 1 : 0, 0); // Escape (Cancel)
    };
    pad.buttonX.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(33, pressed ? 1 : 0, 0); // E (End Turn)
    };
    pad.buttonY.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(41, pressed ? 1 : 0, 0); // M (Map)
    };
    pad.leftShoulder.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(29, pressed ? 1 : 0, 0); // A (Draw pile)
    };
    pad.rightShoulder.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(47, pressed ? 1 : 0, 0); // S (Discard pile)
    };
    pad.dpad.up.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(19, pressed ? 1 : 0, 0);
    };
    pad.dpad.down.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(20, pressed ? 1 : 0, 0);
    };
    pad.dpad.left.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(21, pressed ? 1 : 0, 0);
    };
    pad.dpad.right.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
        (void)b; (void)v; sts1_inject_key_event(22, pressed ? 1 : 0, 0);
    };
    if (pad.buttonMenu) {
        pad.buttonMenu.pressedChangedHandler = ^(GCControllerButtonInput *b, float v, BOOL pressed) {
            (void)b; (void)v; sts1_inject_key_event(131, pressed ? 1 : 0, 0);
        };
    }
}

static void sts1_install_controller_observers(void) {
    NSNotificationCenter *nc = [NSNotificationCenter defaultCenter];
    [nc addObserverForName:GCControllerDidConnectNotification object:nil queue:NSOperationQueue.mainQueue usingBlock:^(NSNotification *n) {
        GCController *c = n.object;
        sts1_bind_controller(c);
        atomic_store_explicit(&g_has_controller, 1, memory_order_release);
        if (sts1_swift_notify_controller_state) sts1_swift_notify_controller_state(1);
    }];
    [nc addObserverForName:GCControllerDidDisconnectNotification object:nil queue:NSOperationQueue.mainQueue usingBlock:^(NSNotification *n) {
        (void)n;
        int connected = GCController.controllers.count > 0 ? 1 : 0;
        atomic_store_explicit(&g_has_controller, connected, memory_order_release);
        if (sts1_swift_notify_controller_state) sts1_swift_notify_controller_state(connected);
    }];
    for (GCController *c in GCController.controllers) {
        sts1_bind_controller(c);
        atomic_store_explicit(&g_has_controller, 1, memory_order_release);
    }
}

// ---- UIWindowScene & UIApplicationDelegate ----------------------------------

@interface StS1SceneDelegate : UIResponder <UIWindowSceneDelegate>
@property (nonatomic, strong) UIWindow *window;
@end

@implementation StS1SceneDelegate

- (void)scene:(UIScene *)scene willConnectToSession:(UISceneSession *)session options:(UISceneConnectionOptions *)connectionOptions {
    (void)session; (void)connectionOptions;
    if (![scene isKindOfClass:[UIWindowScene class]]) return;
    UIWindowScene *ws = (UIWindowScene *)scene;

    NSInteger maxFps = ws.screen.maximumFramesPerSecond;
    g_max_display_fps = (maxFps >= 90) ? (int)maxFps : 60;
    g_display_scale = ws.screen.nativeScale;
    g_view_points = ws.screen.bounds.size;
    g_drawable_w = (int)llround(g_view_points.width * g_display_scale);
    g_drawable_h = (int)llround(g_view_points.height * g_display_scale);

    UIWindow *win = [[UIWindow alloc] initWithWindowScene:ws];
    CGRect sceneBounds = ws.coordinateSpace.bounds;
    if (CGRectIsEmpty(sceneBounds)) {
        sceneBounds = ws.screen.bounds;
    }
    if (!CGRectIsEmpty(sceneBounds)) {
        win.frame = sceneBounds;
    }
    win.backgroundColor = [UIColor colorWithRed:0.06 green:0.05 blue:0.08 alpha:1.0];
    win.rootViewController = [[StS1GLViewController alloc] init];
    self.window = win;
    g_main_window = win;
    [win makeKeyAndVisible];

    sts1_host_logf("scene_connect screen=%dx%d scene=%.1fx%.1f win=%.1fx%.1f view=%.1fx%.1f scale=%.2f maxFps=%ld",
                   g_drawable_w, g_drawable_h,
                   sceneBounds.size.width, sceneBounds.size.height,
                   win.bounds.size.width, win.bounds.size.height,
                   g_gl_view ? g_gl_view.bounds.size.width : -1.0,
                   g_gl_view ? g_gl_view.bounds.size.height : -1.0,
                   (double)g_display_scale, (long)maxFps);

    pthread_mutex_lock(&g_gl_lock);
    atomic_store_explicit(&g_window_ready, 1, memory_order_release);
    pthread_cond_broadcast(&g_window_ready_cond);
    pthread_mutex_unlock(&g_gl_lock);

    if (sts1_swift_attach_scene) {
        sts1_swift_attach_scene((__bridge void *)ws);
    }
    sts1_start_jvm_thread_if_needed();
}

- (void)sceneDidBecomeActive:(UIScene *)scene {
    (void)scene;
    atomic_store_explicit(&g_resigning_active, 0, memory_order_release);
    atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
    StS1InputEvent evt = {0};
    evt.type = 7; evt.pointer_id = 1; // RESUME
    sts1_host_push_event(&evt);
    pthread_mutex_lock(&g_pace_mutex);
    pthread_cond_broadcast(&g_pace_cond);
    pthread_mutex_unlock(&g_pace_mutex);
}

- (void)sceneWillResignActive:(UIScene *)scene {
    (void)scene;
    clear_all_touch_slots();
    atomic_store_explicit(&g_resigning_active, 1, memory_order_release);
    StS1InputEvent evt = {0};
    evt.type = 7; evt.pointer_id = 0; // PAUSE
    sts1_host_push_event(&evt);
}

- (void)windowScene:(UIWindowScene *)windowScene didUpdateCoordinateSpace:(id<UICoordinateSpace>)previousCoordinateSpace interfaceOrientation:(UIInterfaceOrientation)previousInterfaceOrientation traitCollection:(UITraitCollection *)previousTraitCollection {
    (void)windowScene; (void)previousCoordinateSpace; (void)previousInterfaceOrientation; (void)previousTraitCollection;
    atomic_store_explicit(&g_bounds_dirty, 1, memory_order_release);
}

- (void)scene:(UIScene *)scene openURLContexts:(NSSet<UIOpenURLContext *> *)URLContexts {
    (void)scene;
    NSString *inboxDir = [NSString stringWithFormat:@"%s/Inbox", sts1_documents_path()];
    [NSFileManager.defaultManager createDirectoryAtPath:inboxDir withIntermediateDirectories:YES attributes:nil error:nil];
    for (UIOpenURLContext *ctx in URLContexts) {
        NSURL *src = ctx.URL;
        if (!src.isFileURL) continue;
        BOOL scoped = [src startAccessingSecurityScopedResource];
        NSString *dst = [inboxDir stringByAppendingPathComponent:src.lastPathComponent];
        [NSFileManager.defaultManager removeItemAtPath:dst error:nil];
        [NSFileManager.defaultManager copyItemAtPath:src.path toPath:dst error:nil];
        if (scoped) [src stopAccessingSecurityScopedResource];
        sts1_bridge_log([[NSString stringWithFormat:@"Imported file into Inbox: %@", dst.lastPathComponent] UTF8String]);
    }
}

@end

@interface StS1AppDelegate : UIResponder <UIApplicationDelegate>
@end

@implementation StS1AppDelegate

- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)launchOptions {
    (void)launchOptions;
    application.idleTimerDisabled = YES;
    sts1_configure_ios_audio_session();
    sts1_install_controller_observers();
    return YES;
}

- (UISceneConfiguration *)application:(UIApplication *)application configurationForConnectingSceneSession:(UISceneSession *)connectingSceneSession options:(UISceneConnectionOptions *)options {
    (void)application; (void)options;
    UISceneConfiguration *cfg = [[UISceneConfiguration alloc] initWithName:@"Default Configuration" sessionRole:connectingSceneSession.role];
    cfg.delegateClass = [StS1SceneDelegate class];
    return cfg;
}

@end
