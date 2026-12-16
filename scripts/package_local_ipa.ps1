param(
    [Parameter(Mandatory = $false)]
    [string]$GameDir = "E:\移植5\Slay.the.Spire.v02.12.2022\Game",

    [Parameter(Mandatory = $false)]
    [string]$ShellIpa = "",

    [Parameter(Mandatory = $false)]
    [string]$OutputIpa = ""
)

$ErrorActionPreference = "Stop"

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if ([string]::IsNullOrWhiteSpace($ShellIpa)) {
    $ShellIpa = Join-Path $Root "dist\StS1-iOS-Shell-unsigned.ipa"
}
if ([string]::IsNullOrWhiteSpace($OutputIpa)) {
    $OutputIpa = Join-Path $Root "dist\SlayTheSpire-iOS-v1-unsigned.ipa"
}

$DesktopJarSrc = Join-Path $GameDir "desktop-1.0.jar"
if (-not (Test-Path $DesktopJarSrc)) {
    throw "未找到《杀戮尖塔》本体 JAR：$DesktopJarSrc`n请通过 -GameDir 指定游戏根目录（包含 desktop-1.0.jar）。"
}
if (-not (Test-Path $ShellIpa)) {
    throw "未找到开源壳包 IPA：$ShellIpa`n请先从 GitHub Actions 下载 StS1-iOS-Shell-unsigned.ipa 放到 dist\ 目录。"
}

# Locate Python 3 (needed for fast ZIP repacking with Unix file mode bits)
$PythonExe = $null
foreach ($cand in @(
    "C:\Users\Administrator\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\python.exe",
    (Get-Command python3 -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -ErrorAction SilentlyContinue),
    (Get-Command python -ErrorAction SilentlyContinue | Where-Object { $_.Source -notlike "*WindowsApps*" } | Select-Object -ExpandProperty Source -ErrorAction SilentlyContinue)
)) {
    if ($cand -and (Test-Path $cand)) {
        $PythonExe = $cand
        break
    }
}
if (-not $PythonExe) {
    throw "未找到 Python 3（请安装 Python 3 或确保其在 PATH 中）。"
}

$OutDir = Split-Path -Parent $OutputIpa
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

# Extract PNG icon candidates in PowerShell (.NET System.Drawing) before calling Python repack
$WorkTmp = Join-Path $OutDir "_pack_tmp_$([System.Guid]::NewGuid().ToString('N').Substring(0,8))"
New-Item -ItemType Directory -Force -Path $WorkTmp | Out-Null

try {
    Add-Type -AssemblyName System.Drawing
    Add-Type -AssemblyName System.IO.Compression.FileSystem

    $RawIconPath = Join-Path $WorkTmp "source_icon.png"
    $FoundIcon = $false

    # 1. Try images/ui/icon.png or icon.png from desktop-1.0.jar
    $zip = [System.IO.Compression.ZipFile]::OpenRead($DesktopJarSrc)
    try {
        $iconEntry = $zip.Entries | Where-Object {
            $_.FullName -ieq "images/ui/icon.png" -or $_.FullName -ieq "icon.png" -or $_.FullName -like "*icon128*.png"
        } | Select-Object -First 1
        if ($iconEntry) {
            $stream = $iconEntry.Open()
            try {
                $fs = [System.IO.File]::Create($RawIconPath)
                try { $stream.CopyTo($fs) } finally { $fs.Dispose() }
                $FoundIcon = $true
            } finally {
                $stream.Dispose()
            }
        }
    } finally {
        $zip.Dispose()
    }

    # 2. Fallback to SlayTheSpire.exe associated icon
    $ExePath = Join-Path $GameDir "SlayTheSpire.exe"
    if (-not $FoundIcon -and (Test-Path $ExePath)) {
        try {
            $ico = [System.Drawing.Icon]::ExtractAssociatedIcon($ExePath)
            if ($ico) {
                $bmp = $ico.ToBitmap()
                $bmp.Save($RawIconPath, [System.Drawing.Imaging.ImageFormat]::Png)
                $bmp.Dispose()
                $ico.Dispose()
                $FoundIcon = $true
            }
        } catch {
            Write-Warning "从 SlayTheSpire.exe 提取图标失败：$($_.Exception.Message)"
        }
    }

    if ($FoundIcon -and (Test-Path $RawIconPath)) {
        $srcImg = [System.Drawing.Image]::FromFile($RawIconPath)
        try {
            $targets = @{
                "AppIcon60x60@2x.png"       = 120
                "AppIcon60x60@3x.png"       = 180
                "AppIcon76x76@2x~ipad.png"  = 152
                "AppIcon83.5x83.5@2x~ipad.png" = 167
            }
            foreach ($kv in $targets.GetEnumerator()) {
                $sz = $kv.Value
                $destPng = Join-Path $WorkTmp $kv.Key
                $canvas = New-Object System.Drawing.Bitmap($sz, $sz, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
                $g = [System.Drawing.Graphics]::FromImage($canvas)
                $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
                $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
                $g.DrawImage($srcImg, 0, 0, $sz, $sz)
                $g.Dispose()
                $canvas.Save($destPng, [System.Drawing.Imaging.ImageFormat]::Png)
                $canvas.Dispose()
            }
        } finally {
            $srcImg.Dispose()
        }
        Write-Host "[pack] 已从本地游戏提取高清 AppIcon。"
    } else {
        Write-Warning "未提取到游戏图标，保留壳包默认图标。"
    }

    Write-Host "[pack] 正在清洗 desktop-1.0.jar 桌面原生库并合并生成 IPA..."

    $pyScript = @'
import os, pathlib, sys, zipfile

shell_ipa = pathlib.Path(sys.argv[1])
desktop_jar = pathlib.Path(sys.argv[2])
work_tmp = pathlib.Path(sys.argv[3])
out_ipa = pathlib.Path(sys.argv[4])

cleaned_jar = work_tmp / "desktop-1.0-cleaned.jar"

STRIP_PREFIXES = (
    "com/badlogic/gdx/backends/lwjgl/",
    "org/lwjgl/",
    "natives/",
    "linux/",
    "macosx/",
    "windows/",
)
STRIP_EXACT = {
    "com/badlogic/gdx/utils/GdxNativesLoader.class",
    "com/badlogic/gdx/utils/SharedLibraryLoader.class",
    "com/codedisaster/steamworks/SteamAPI.class",
    "com/codedisaster/steamworks/SteamException.class",
    "com/codedisaster/steamworks/SteamSharedLibraryLoader.class",
    "com/codedisaster/steamworks/SteamSharedLibraryLoader$1.class",
    "net/arikia/dev/drpc/DiscordRPC.class",
    "net/arikia/dev/drpc/DiscordRPC$DiscordReply.class",
    "net/arikia/dev/drpc/DiscordEventHandlers.class",
    "net/arikia/dev/drpc/DiscordEventHandlers$Builder.class",
    "net/arikia/dev/drpc/DiscordRichPresence.class",
    "net/arikia/dev/drpc/DiscordRichPresence$Builder.class",
}
STRIP_EXTS = (".dll", ".so", ".dylib", ".jnilib", ".exe", ".sf", ".dsa", ".rsa")

stripped_count = 0
kept_count = 0
with zipfile.ZipFile(desktop_jar, "r") as zin, zipfile.ZipFile(cleaned_jar, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
    for info in zin.infolist():
        name = info.filename
        low = name.lower()
        if info.is_dir():
            continue
        if name in STRIP_EXACT or any(name.startswith(p) for p in STRIP_PREFIXES):
            stripped_count += 1
            continue
        if low.startswith("meta-inf/") and (low.endswith(".sf") or low.endswith(".dsa") or low.endswith(".rsa")):
            stripped_count += 1
            continue
        if any(low.endswith(ext) for ext in STRIP_EXTS):
            stripped_count += 1
            continue
        # Store already-compressed audio/png uncompressed for faster OpenJDK ZipFile streaming on -Xint
        compress_type = zipfile.ZIP_STORED if low.endswith((".ogg", ".mp3", ".wav", ".png", ".jpg", ".jpeg")) else zipfile.ZIP_DEFLATED
        new_info = zipfile.ZipInfo(name)
        new_info.compress_type = compress_type
        zout.writestr(new_info, zin.read(name))
        kept_count += 1

print(f"[pack] cleaned desktop-1.0.jar: kept {kept_count}, stripped {stripped_count} desktop entries -> {cleaned_jar.stat().st_size:,} bytes")

icons = {p.name: p.read_bytes() for p in work_tmp.glob("AppIcon*.png")}
app_prefix = "Payload/SlayTheSpire.app/"

tmp_out = out_ipa.with_suffix(".ipa.tmp")
with zipfile.ZipFile(shell_ipa, "r") as zin, zipfile.ZipFile(tmp_out, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
    written = set()
    for info in zin.infolist():
        name = info.filename
        if "_CodeSignature/" in name or name.endswith(".DS_Store") or name.startswith("__MACOSX/"):
            continue
        if name == app_prefix + "desktop-1.0.jar":
            continue
        base_name = name[len(app_prefix):] if name.startswith(app_prefix) else None
        if base_name in icons:
            continue
        new_info = zipfile.ZipInfo(name, date_time=(2025, 1, 1, 0, 0, 0))
        if name == app_prefix + "SlayTheSpire":
            new_info.external_attr = (0o100755 & 0xFFFF) << 16
        elif info.is_dir():
            new_info.external_attr = (0o040755 & 0xFFFF) << 16
        else:
            new_info.external_attr = (0o100644 & 0xFFFF) << 16
        data = b"" if info.is_dir() else zin.read(name)
        zout.writestr(new_info, data)
        written.add(name)

    for icon_name, icon_bytes in icons.items():
        zi = zipfile.ZipInfo(app_prefix + icon_name, date_time=(2025, 1, 1, 0, 0, 0))
        zi.external_attr = (0o100644 & 0xFFFF) << 16
        zout.writestr(zi, icon_bytes)

    zi_jar = zipfile.ZipInfo(app_prefix + "desktop-1.0.jar", date_time=(2025, 1, 1, 0, 0, 0))
    zi_jar.compress_type = zipfile.ZIP_STORED  # Avoid double-compressing a pre-compressed JAR
    zi_jar.external_attr = (0o100644 & 0xFFFF) << 16
    zout.write(cleaned_jar, zi_jar.filename, compress_type=zipfile.ZIP_STORED)

# Re-set executable permission precisely because zout.write() overrides ZipInfo external_attr if filename string passed
with zipfile.ZipFile(tmp_out, "r") as zchk:
    for zi in zchk.infolist():
        if zi.filename == app_prefix + "SlayTheSpire":
            mode = (zi.external_attr >> 16) & 0o777
            assert mode == 0o755, f"Unexpected binary mode {oct(mode)}"

if out_ipa.exists():
    out_ipa.unlink()
tmp_out.rename(out_ipa)
print(f"[pack] IPA ready: {out_ipa} ({out_ipa.stat().st_size / (1024*1024):.1f} MB)")
'@

    $pyScript | & $PythonExe - $ShellIpa $DesktopJarSrc $WorkTmp $OutputIpa
    if ($LASTEXITCODE -ne 0) {
        throw "Python 打包失败（exit=$LASTEXITCODE）。"
    }

    $GuidePath = Join-Path $OutDir "安装说明.txt"
    $GuideText = @"
《杀戮尖塔 1 (Slay the Spire) iOS 移植版》安装与使用说明
==========================================================

1. 生成文件
   - IPA 安装包：$OutputIpa
   - 基于本地正版 desktop-1.0.jar（已移除桌面平台 native/LWJGL 冲突类）
   - 内置运行环境：OpenJDK Mobile Zero (-Xint，无需越狱、无需 JIT)、ModTheSpire 3.30.3、ASM AutoCompat 自动兼容层与崩溃自动隔离哨兵

2. 安装方式（免越狱）
   - 使用 SideStore / AltStore / 爱思助手 / Sideloadly / ESign 自签安装本 IPA，或巨魔（TrollStore）直接永久安装。
   - 建议开启「文件共享」权限（内置 Info.plist 已默认开启 UIFileSharingEnabled 与 LSSupportsOpeningDocumentsInPlace）。

3. 模组、创意工坊与云存档使用
   - 点击屏幕右上角悬浮齿轮按钮「⚙」（3 秒无操作自动淡化半透明，点击任意处即可唤醒；长按拖动可自由调整位置）。
   - 「模组管理」：可一键启用/停用、查看 AutoCompat 修复报告（GLSL 着色器转换、Swing/Desktop 调用中和、反斜杠修正等）及崩溃哨兵隔离状态。
   - 「Steam 创意工坊」：登录 Steam 账号后可浏览/订阅/一键下载工坊模组并自动递归补齐前置依赖（支持 .jar/.zip/.rar/.7z），也支持在 iOS「文件」App 直接打开或拖入『我的 iPhone/iPad -> 杀戮尖塔 -> Inbox』自动导入。
   - 「Steam 云存档」：支持双向比对并同步 preferences/、saves/、runs/ 目录，自动跳过桌面显示配置并保留本地损坏回滚备份。

4. 触屏手势说明
   - 点按抬牌：单击手牌抬起预览，拖出出牌区或二次点按出牌/放下（可在设置面板调整抬牌高度、二次点按行为以及瞄准时隐藏怪物意图框）。
   - 双指轻点：模拟鼠标右键查看卡牌详情 / 撤销选中。
   - 右下/可拖动快捷按键栏：按需开启 F1、Tab、Esc、右键、系统键盘，并支持自由拖动布局与「恢复默认布局」。
"@
    [System.IO.File]::WriteAllText($GuidePath, $GuideText, [System.Text.UTF8Encoding]::new($true))
    Write-Host "[pack] 已生成说明文件：$GuidePath"
} finally {
    if (Test-Path $WorkTmp) {
        Remove-Item -Recurse -Force -Path $WorkTmp -ErrorAction SilentlyContinue
    }
}
