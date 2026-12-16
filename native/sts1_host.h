#ifndef STS1_HOST_H
#define STS1_HOST_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    int32_t type;       // 0=DOWN, 1=UP, 2=MOVE, 3=KEY_DOWN, 4=KEY_UP, 5=KEY_TYPED, 6=SCROLL, 7=LIFECYCLE
    int32_t pointer_id; // 0..9 for touch/mouse, or lifecycle: 0=PAUSE, 1=RESUME, 2=RESIZE, 3=DISPOSE
    int32_t button;     // 0=LEFT, 1=RIGHT, 2=MIDDLE
    int32_t key_code;   // LibGDX Input.Keys code
    int32_t unicode;    // UTF-16 code unit for KEY_TYPED
    float x;            // Normalized [0..1] for pointer, or pixel width for resize
    float y;            // Normalized [0..1] from top for pointer, or pixel height for resize
    float scroll_y;     // Scroll delta
} StS1InputEvent;

// Window / GL / Display lifecycle (called from JVM render thread unless noted)
int sts1_host_wait_window_ready(int timeout_ms);
int sts1_host_init_gl_context(void);
int sts1_host_make_gl_current(void);
void sts1_host_swap_buffers(void);
void sts1_host_wait_vsync(void);
uint32_t sts1_host_get_default_fbo(void);
void sts1_host_get_drawable_size(int *out_w, int *out_h);
float sts1_host_get_display_scale(void);
void sts1_host_get_safe_insets(int *out_top, int *out_left, int *out_bottom, int *out_right);
int sts1_host_poll_event(StS1InputEvent *out_event);
void sts1_host_push_event(const StS1InputEvent *evt);

// Keyboard & Clipboard
void sts1_show_native_keyboard(const char *initial_text);
void sts1_hide_native_keyboard(void);
const char *sts1_get_clipboard_text(void);
void sts1_set_clipboard_text(const char *text);

// Bridge logging, pacing & settings synchronization
void sts1_bridge_log(const char *msg);
const char *sts1_documents_path(void);
const char *sts1_mods_path(void);
const char *sts1_bundle_path(void);

void sts1_set_fps_cap_mode(int mode); // 0=60, 1=30, 2=120
int sts1_get_fps_cap_mode(void);
int sts1_get_effective_fps_limit(void);
void sts1_set_thermal_guard(int enabled);
int sts1_get_thermal_guard(void);
void sts1_set_workshop_paused(int paused);
void sts1_set_resolution_mode(const char *mode); // "native" | "balanced" | "performance"

void sts1_inject_key_event(int gdx_keycode, int down, int unicode_char);
void sts1_inject_mouse_button(int gdx_button, int down, float norm_x, float norm_y);

void sts1_notify_touch_config_changed(void);
void sts1_notify_mod_control_changed(void);
void sts1_get_runtime_snapshot(char *out_json, int out_cap);

// Audio (OpenAL-Soft CoreAudio session warmup)
void sts1_configure_ios_audio_session(void);

// Host start hook from main_bridge.m
void sts1_start_jvm_thread_if_needed(void);

// Live fps/frame metrics for diagnostics
void sts1_get_fps_snapshot(int *out_fps, int *out_frame_ms, int *out_thermal, int *out_controller);

// Weak hooks implemented by SwiftUI overlay (StS1OverlayHost.swift via @_cdecl)
extern void sts1_swift_attach_scene(void *window_scene_ptr) __attribute__((weak));
extern void sts1_swift_notify_screen_tap(void) __attribute__((weak));
extern void sts1_swift_notify_controller_state(int connected) __attribute__((weak));
extern void sts1_swift_set_loading_progress(int percent, const char *message) __attribute__((weak));
extern void sts1_swift_show_fatal_error(const char *title, const char *message) __attribute__((weak));

#ifdef __cplusplus
}
#endif

#endif // STS1_HOST_H
