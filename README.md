# SlayTheSpire-iOS

Native iOS `arm64` port of **Slay the Spire (1)** with **ModTheSpire**, **AutoCompat** runtime compatibility fixer, **Steam Workshop (AppID `646570`)**, **Steam Cloud Save sync**, and **Android-style Tap-to-Lift touch controls** — running natively **without jailbreak and without JIT** via static OpenJDK Mobile Zero + Apple `CAEAGLLayer` (`OpenGLES 3.0`) + `OpenAL-Soft`.

> **Repository Policy**: This repository contains ONLY open-source host, runtime, compatibility, Steam protocol, and UI code. Do NOT commit copyrighted Slay the Spire game assets (`desktop-1.0.jar`, images, audio, localization). Use [`scripts/package_local_ipa.ps1`](scripts/package_local_ipa.ps1) locally with your own PC copy of the game.

## Architecture Overview
- **JVM Runtime (`jvm/build_openjdk_ios.sh`)**: OpenJDK Mobile (`c13417aa36f8f44755d0984b58aa735d0b41f233`) built with `--openjdk-target=aarch64-macos-ios --with-jvm-variants=zero` (`-Xint` pure C++ interpreter, zero `PROT_EXEC` / JIT pages required), statically linked via `libOpenJDK.a` alongside `PollingWatchService` in `RuntimePatch.jar`.
- **Native Media & Display (`scripts/build_deps_ios.sh`, `native/`)**:
  - Apple `CAEAGLLayer` / `EAGLContext` (`OpenGLES 3.0`) + `GCController` gamepad + multi-touch & hover input (`native/sts1_host.m`)
  - `OpenAL-Soft 1.24.2` (CoreAudio backend) + C `stb_vorbis` & `dr_mp3` decoders (no pure-Java audio decoding overhead)
  - `FreeType 2.13.3` + upstream LibGDX 1.9.5 JNI natives (`Gdx2DPixmap`, `ETC1`, `Matrix4`, `BufferUtils`, `FreeType`)
  - `libarchive 3.7.7` + `liblzma 5.6.4` for `.jar`/`.zip`/`.rar`/`.7z`/`.tar` mod archive extraction
  - Desktop GLSL -> OpenGL ES 100/300 shader sanitizer (`native/gdx_jni_bridge.c` + `FragmentShaderCompat`)
  - `UIApplicationSceneManifest` (`StS1SceneDelegate`): adaptive fullscreen on iPad & unfolded iPhone Duo without compat letterbox, landscape lock on compact iPhones, `CADisplayLink` 30/60/120 Hz + thermal throttling
- **SwiftUI Hub (`native/ui/`, `native/workshop/`)**:
  - Draggable floating `⚙` gear orb (3s auto-hide with optional always-visible toggle, interactive layout editor, reset defaults)
  - Live touch quick settings: Tap-to-Lift card play, Re-tap action (`放下`/`出牌`/`无动作`), Lift height (`0..100%`), Two-finger Right-click inspect, Hide enemy intent tooltip while targeting, FPS tier (`30/60/120`), Thermal guard, Optional `F1/Tab/Esc/RMB/Keyboard` mod shortcut bar
  - **模组管理**: Mod list (`ModTheSpire.json`), cover art, Workshop ID filtering, AutoCompat diagnostic reports, Crash Sentinel quarantine inspection & release, archive import (`Inbox` + Files picker)
  - **Steam 创意工坊 (AppID `646570`)**: Ownership verification, Popular/Subscribed/Recent/Search, direct URL/ID install, recursive dependency resolution (`ModTheSpire`, `BaseMod`, `StSLib`, etc.), live paginated comments with author badges, high-downvote/banned safety banners, atomic deploy
  - **Steam 云存档 (AppID `646570`)**: Smart bidirectional merge / pull / push for `preferences/`, `saves/`, and `runs/` with SHA-1 diffing and local backup snapshots
- **Java Compatibility & Modding Stack (`java/`)**:
  - `gdx-ios-sdl2`: iOS LibGDX 1.9.5 + LWJGL2 + Steamworks4j + DiscordRPC + `javafx.util.Pair` shims
  - `modthespire`: Extended ModTheSpire 3.30.3 (`--skip-launcher`, tolerant `@SpirePatch` fallback, fast annotation & patched-JAR cache)
  - `sts1-boot-autocompact`: `StS1SystemClassLoader`, ASM `ModCompatRewriter` (pre-load bytecode normalization + cache), `ModCrashSentinel`, `StS1BootMain`
  - `sts1-runtime-compat`: Bundled runtime compat mod (Android-style Tap-to-Lift cards, 2-finger right-click, responsive aspect fullscreen fix, `FileHandle` path normalization, `SaveRescueAndMemoryPatches`, `JavaSoundClipShim`, `FreeTypeGlyphFallback`)

## Local IPA Packaging (Windows)
1. Download `StS1-iOS-Shell-unsigned.ipa` from GitHub Actions artifacts (`dist/`).
2. Run PowerShell in this repository:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\package_local_ipa.ps1 -GameDir "E:\移植5\Slay.the.Spire.v02.12.2022\Game"
   ```
3. Install `dist\SlayTheSpire-iOS-v1-unsigned.ipa` with SideStore, AltStore, 爱思助手, ESign, TrollStore, or Sideloadly.
