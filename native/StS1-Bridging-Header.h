#ifndef STS1_BRIDGING_HEADER_H
#define STS1_BRIDGING_HEADER_H

#import <Foundation/Foundation.h>
#import <UIKit/UIKit.h>

#import "SVZipArchive.h"
#import "SVArchiveExtractor.h"
#import "SVDownloader.h"

#import "workshop/SwiftSteam/lzma_shim.h"
#import "workshop/SwiftSteam/zstd_edu.h"
#import "workshop/SwiftSteam/chunk_zip.h"

#ifdef __cplusplus
extern "C" {
#endif

void sts1_bridge_log(const char *msg);
const char *sts1_documents_path(void);
const char *sts1_mods_path(void);
const char *sts1_bundle_path(void);

// Keyboard & Input injection (from SwiftUI HUD to game input ring)
void sts1_show_native_keyboard(const char *initial_text);
void sts1_hide_native_keyboard(void);
void sts1_inject_key_event(int gdx_keycode, int down, int unicode_char);
void sts1_inject_mouse_button(int gdx_button, int down, float norm_x, float norm_y);

// FPS / Thermal / Workshop lifecycle control
void sts1_set_fps_cap_mode(int mode); // 0=60, 1=30, 2=120
int sts1_get_fps_cap_mode(void);
int sts1_get_effective_fps_limit(void);
void sts1_set_thermal_guard(int enabled);
int sts1_get_thermal_guard(void);
void sts1_set_workshop_paused(int paused);
void sts1_set_resolution_mode(const char *mode); // "native" | "balanced" | "performance"

// Shared touch / compat configuration synchronization
void sts1_notify_touch_config_changed(void);
void sts1_notify_mod_control_changed(void);
void sts1_get_runtime_snapshot(char *out_json, int out_cap);

#ifdef __cplusplus
}
#endif

#endif // STS1_BRIDGING_HEADER_H
