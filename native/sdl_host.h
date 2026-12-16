#ifndef STS1_SDL_HOST_H
#define STS1_SDL_HOST_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    int32_t type;        // 0=DOWN, 1=UP, 2=MOVE, 3=KEY_DOWN, 4=KEY_UP, 5=KEY_TYPED, 6=SCROLL, 7=LIFECYCLE
    int32_t pointer_id;  // 0..9 for touch/mouse, or lifecycle code (0=pause,1=resume,2=resize)
    int32_t button;      // 0=LEFT, 1=RIGHT
    int32_t key_code;    // LibGDX Input.Keys code
    int32_t unicode;     // UTF-16 code unit for KEY_TYPED
    float x;             // Normalized [0..1] for pointer, or pixel width for resize
    float y;             // Normalized [0..1] from top for pointer, or pixel height for resize
    float scroll_y;      // Scroll delta or axis value
} StS1InputEvent;

// Window / GL / Display
int sts1_sdl_init_display(int req_w, int req_h);
int sts1_sdl_make_gl_current(void);
void sts1_sdl_swap_buffers(void);
void sts1_sdl_wait_vsync(void);
void sts1_sdl_get_drawable_size(int *out_w, int *out_h);
void sts1_sdl_get_safe_insets(int *out_top, int *out_left, int *out_bottom, int *out_right);
float sts1_sdl_get_display_scale(void);
int sts1_sdl_poll_event(StS1InputEvent *out_event);
void sts1_sdl_push_event(const StS1InputEvent *evt);

// Keyboard & Clipboard
void sts1_show_native_keyboard(const char *initial_text);
void sts1_hide_native_keyboard(void);
const char *sts1_get_clipboard_text(void);
void sts1_set_clipboard_text(const char *text);

// Bridge logging & runtime stats
void sts1_bridge_log(const char *msg);
void sts1_set_fps_cap_mode(int mode);
int sts1_get_fps_cap_mode(void);
int sts1_get_effective_fps_limit(void);
void sts1_set_thermal_guard(int enabled);
int sts1_get_thermal_guard(void);
void sts1_set_workshop_paused(int paused);
void sts1_set_resolution_mode(const char *mode);
void sts1_inject_key_event(int gdx_keycode, int down, int unicode_char);
void sts1_inject_mouse_button(int gdx_button, int down, float norm_x, float norm_y);

// Hook into Swift overlay host (implemented in StS1OverlayHost.swift via @_cdecl)
extern void sts1_swift_attach_scene(void *window_scene_ptr) __attribute__((weak));
extern void sts1_swift_notify_screen_tap(void) __attribute__((weak));
extern void sts1_swift_notify_controller_state(int connected) __attribute__((weak));
extern void sts1_swift_show_alert(const char *title, const char *message) __attribute__((weak));

// Implemented in main_bridge.m
void sts1_start_jvm_thread_if_needed(void);
void sts1_apply_window_safe_orientation(id scene_or_window);

#ifdef __cplusplus
}
#endif

#endif // STS1_SDL_HOST_H
