import SwiftUI
import UIKit

// MARK: - Shared Touch & Performance Configuration (Documents/sts1_touch_config.json)

enum StS1RetapAction: String, Codable, CaseIterable, Identifiable {
    case putDown = "putDown"
    case play = "play"
    case none = "none"

    var id: String { rawValue }
    var title: String {
        switch self {
        case .putDown: return "放下卡牌"
        case .play: return "自动打出"
        case .none: return "无动作"
        }
    }
}

enum StS1ResolutionMode: String, Codable, CaseIterable, Identifiable {
    case native = "native"
    case balanced = "balanced"
    case performance = "performance"

    var id: String { rawValue }
    var title: String {
        switch self {
        case .native: return "原生清晰"
        case .balanced: return "智能均衡 (2x)"
        case .performance: return "省电流畅 (1.5x)"
        }
    }
}

struct StS1TouchConfigJSON: Codable, Equatable {
    var touchLiftEnabled: Bool = true
    var retapAction: String = StS1RetapAction.putDown.rawValue
    var liftHeightPercent: Int = 50
    var twoFingerInspect: Bool = true
    var hideEnemyPanelWhileTargeting: Bool = true

    var targetFpsMode: Int = 0 // 0=60, 1=30, 2=120
    var autoThermalGuard: Bool = true
    var renderResolutionMode: String = StS1ResolutionMode.native.rawValue

    var autoHideGear: Bool = true
    var showHotkeyBar: Bool = true
    var gearNormX: Double = 0.945
    var gearNormY: Double = 0.13
    var hotkeyNormX: Double = 0.16
    var hotkeyNormY: Double = 0.90
    var hudScale: Double = 1.0
    var hudOpacity: Double = 0.88
}

// MARK: - C Exports from native/sts1_host.m

@_cdecl("sts1_swift_attach_scene")
public func sts1_swift_attach_scene(_ windowScenePtr: UnsafeMutableRawPointer?) {
    guard let windowScenePtr else { return }
    let scene = Unmanaged<UIWindowScene>.fromOpaque(windowScenePtr).takeUnretainedValue()
    DispatchQueue.main.async {
        StS1OverlayHost.shared.attach(to: scene)
    }
}

@_cdecl("sts1_swift_notify_screen_tap")
public func sts1_swift_notify_screen_tap() {
    DispatchQueue.main.async {
        StS1OverlayHost.shared.revealGearTemporarily()
    }
}

@_cdecl("sts1_swift_notify_controller_state")
public func sts1_swift_notify_controller_state(_ connected: Int32) {
    DispatchQueue.main.async {
        StS1OverlayHost.shared.controllerConnected = (connected != 0)
    }
}

@_cdecl("sts1_swift_set_loading_progress")
public func sts1_swift_set_loading_progress(_ percent: Int32, _ messagePtr: UnsafePointer<CChar>?) {
    let msg = messagePtr.map { String(cString: $0) } ?? ""
    DispatchQueue.main.async {
        StS1OverlayHost.shared.updateLoading(percent: Int(percent), message: msg)
    }
}

@_cdecl("sts1_swift_show_fatal_error")
public func sts1_swift_show_fatal_error(_ titlePtr: UnsafePointer<CChar>?, _ msgPtr: UnsafePointer<CChar>?) {
    let title = titlePtr.map { String(cString: $0) } ?? "运行出错"
    let msg = msgPtr.map { String(cString: $0) } ?? ""
    DispatchQueue.main.async {
        StS1OverlayHost.shared.showFatalError(title: title, message: msg)
    }
}

// MARK: - Passthrough Overlay Window

private final class StS1PassthroughWindow: UIWindow {
    var shouldBlockAllTouches: () -> Bool = { false }

    override func hitTest(_ point: CGPoint, with event: UIEvent?) -> UIView? {
        guard let root = rootViewController?.view else { return nil }
        if shouldBlockAllTouches() {
            return super.hitTest(point, with: event)
        }
        // Only capture hits directly inside tagged interactive HUD subviews (SwiftUI hosting layer uses accessibility/hit test)
        let hit = super.hitTest(point, with: event)
        if hit === self || hit === root {
            return nil
        }
        // Check if UIHostingView itself received the hit when SwiftUI didn't find a control:
        // SwiftUI wraps content in internal subviews whose hitTest returns the root hosting view ONLY on non-opaque regions
        // when ClearBackground allows passthrough, UNLESS we inspect layer opacity / subviews.
        if let hit, hit.subviews.isEmpty == false && hit.superview === root && hit.backgroundColor == nil {
            // Check interactive rects registered by HUD items
            let p = convert(point, to: root)
            if StS1OverlayHost.shared.containsInteractiveHUDPoint(p) {
                return hit
            }
            return nil
        }
        let p = convert(point, to: root)
        return StS1OverlayHost.shared.containsInteractiveHUDPoint(p) ? hit : nil
    }
}

@MainActor
final class StS1OverlayHost: ObservableObject {
    static let shared = StS1OverlayHost()

    @Published var config: StS1TouchConfigJSON = StS1OverlayHost.loadConfig()
    @Published var gearVisible: Bool = true
    @Published var showQuickMenu: Bool = false
    @Published var showDiagnostics: Bool = false
    @Published var workshopModalActive: Bool = false
    @Published var isEditingLayout: Bool = false
    @Published var controllerConnected: Bool = false

    @Published var loadingActive: Bool = true
    @Published var loadingPercent: Int = 5
    @Published var loadingMessage: String = "正在准备游戏环境..."

    @Published var fatalTitle: String?
    @Published var fatalMessage: String?

    @Published var liveFps: Int = 0
    @Published var liveFrameMs: Int = 0
    @Published var liveFootprintMb: Int = 0
    @Published var livePhysicalMb: Int = 0
    @Published var liveThermal: Int = 0

    private var overlayWindow: StS1PassthroughWindow?
    private var autoHideWorkItem: DispatchWorkItem?
    private var statsTimer: Timer?
    private var hudRects: [String: CGRect] = [:]

    var rootPresenterController: UIViewController? {
        var top = overlayWindow?.rootViewController
        while let p = top?.presentedViewController {
            top = p
        }
        return top
    }

    private static var configURL: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("sts1_touch_config.json")
    }

    private init() {
        applyConfigToNative()
    }

    func registerHUDRect(_ id: String, rect: CGRect) {
        if rect.width <= 0 || rect.height <= 0 {
            hudRects.removeValue(forKey: id)
        } else {
            hudRects[id] = rect
        }
    }

    func containsInteractiveHUDPoint(_ pt: CGPoint) -> Bool {
        if showQuickMenu || showDiagnostics || workshopModalActive || isEditingLayout || loadingActive || fatalTitle != nil {
            return true
        }
        for (key, r) in hudRects {
            if key == "gear" && !gearVisible && config.autoHideGear { continue }
            if key == "hotkeys" && !config.showHotkeyBar { continue }
            if r.insetBy(dx: -8, dy: -8).contains(pt) { return true }
        }
        return false
    }

    func attach(to scene: UIWindowScene) {
        if overlayWindow != nil { return }
        let win = StS1PassthroughWindow(windowScene: scene)
        win.backgroundColor = .clear
        win.isOpaque = false
        win.windowLevel = .normal + 15
        win.shouldBlockAllTouches = { [weak self] in
            guard let self else { return false }
            return self.loadingActive || self.fatalTitle != nil || self.showQuickMenu || self.showDiagnostics || self.workshopModalActive || self.isEditingLayout
        }
        let vc = UIHostingController(rootView: StS1OverlayRootView())
        vc.view.backgroundColor = .clear
        vc.view.isOpaque = false
        win.rootViewController = vc
        win.isHidden = false
        overlayWindow = win
        scheduleAutoHideIfNeeded()
        startTelemetryTimer()
    }

    func updateLoading(percent: Int, message: String) {
        loadingPercent = max(loadingPercent, min(percent, 100))
        if !message.isEmpty { loadingMessage = message }
        if percent >= 100 {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) {
                withAnimation(.easeOut(duration: 0.25)) {
                    self.loadingActive = false
                }
                self.scheduleAutoHideIfNeeded()
            }
        }
    }

    func showFatalError(title: String, message: String) {
        loadingActive = false
        if fatalTitle != nil && title == "游戏运行异常退出" {
            return
        }
        fatalTitle = title
        fatalMessage = message
    }

    func revealGearTemporarily() {
        if !gearVisible {
            withAnimation(.easeOut(duration: 0.18)) { gearVisible = true }
        }
        scheduleAutoHideIfNeeded()
    }

    func scheduleAutoHideIfNeeded() {
        autoHideWorkItem?.cancel()
        autoHideWorkItem = nil
        guard config.autoHideGear, !isEditingLayout, !showQuickMenu, !showDiagnostics, !loadingActive else {
            if !gearVisible { gearVisible = true }
            return
        }
        let item = DispatchWorkItem { [weak self] in
            guard let self else { return }
            if self.config.autoHideGear && !self.isEditingLayout && !self.showQuickMenu && !self.loadingActive {
                withAnimation(.easeIn(duration: 0.25)) {
                    self.gearVisible = false
                }
            }
        }
        autoHideWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 3.0, execute: item)
    }

    func saveConfig() {
        let enc = JSONEncoder()
        enc.outputFormatting = [.prettyPrinted, .sortedKeys]
        if let data = try? enc.encode(config) {
            try? data.write(to: Self.configURL, options: .atomic)
        }
        applyConfigToNative()
        sts1_notify_touch_config_changed()
    }

    func resetDefaults() {
        config = StS1TouchConfigJSON()
        saveConfig()
        revealGearTemporarily()
    }

    private func applyConfigToNative() {
        sts1_set_fps_cap_mode(Int32(config.targetFpsMode))
        sts1_set_thermal_guard(config.autoThermalGuard ? 1 : 0)
        config.renderResolutionMode.withCString { sts1_set_resolution_mode($0) }
    }

    private static func loadConfig() -> StS1TouchConfigJSON {
        if let data = try? Data(contentsOf: configURL),
           let cfg = try? JSONDecoder().decode(StS1TouchConfigJSON.self, from: data) {
            return cfg
        }
        let def = StS1TouchConfigJSON()
        if let data = try? JSONEncoder().encode(def) {
            try? data.write(to: configURL, options: .atomic)
        }
        return def
    }

    private func startTelemetryTimer() {
        statsTimer?.invalidate()
        statsTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] _ in
            Task { @MainActor in
                self?.pollNativeStats()
            }
        }
    }

    private func pollNativeStats() {
        var buf = [CChar](repeating: 0, count: 512)
        sts1_get_runtime_snapshot(&buf, Int32(buf.count))
        let str = String(cString: buf)
        guard let data = str.data(using: .utf8),
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return }
        liveFps = (obj["fps"] as? Int) ?? 0
        liveFrameMs = (obj["frameMs"] as? Int) ?? 0
        liveFootprintMb = (obj["footprintMb"] as? Int) ?? 0
        livePhysicalMb = (obj["physicalMb"] as? Int) ?? 0
        liveThermal = (obj["thermal"] as? Int) ?? 0
        controllerConnected = ((obj["controller"] as? Int) ?? 0) != 0
    }
}

// MARK: - SwiftUI Overlay Root

private struct HUDFrameKey: PreferenceKey {
    static var defaultValue: [String: CGRect] = [:]
    static func reduce(value: inout [String: CGRect], nextValue: () -> [String: CGRect]) {
        value.merge(nextValue(), uniquingKeysWith: { $1 })
    }
}

private struct StS1OverlayRootView: View {
    @ObservedObject private var hud = StS1OverlayHost.shared
    @State private var gearDragOffset: CGSize = .zero
    @State private var hotkeyDragOffset: CGSize = .zero
    @State private var rightClickArmed: Bool = false

    var body: some View {
        GeometryReader { geo in
            ZStack {
                Color.clear
                    .allowsHitTesting(false)

                if !hud.loadingActive && hud.fatalTitle == nil {
                    floatingGearButton(in: geo.size)
                    if hud.config.showHotkeyBar {
                        hotkeyBar(in: geo.size)
                    }
                    if hud.isEditingLayout {
                        layoutEditorBanner
                    }
                }

                if hud.showQuickMenu {
                    Color.black.opacity(0.45)
                        .ignoresSafeArea()
                        .onTapGesture {
                            hud.showQuickMenu = false
                            hud.scheduleAutoHideIfNeeded()
                        }
                    StS1QuickSettingsView()
                        .frame(maxWidth: 460, maxHeight: min(geo.size.height - 32, 620))
                        .transition(.scale(scale: 0.94).combined(with: .opacity))
                }

                if hud.loadingActive {
                    loadingSplashView
                }

                if let fatalTitle = hud.fatalTitle {
                    fatalAlertOverlay(title: fatalTitle, message: hud.fatalMessage ?? "")
                }
            }
            .coordinateSpace(name: "hudRoot")
            .onPreferenceChange(HUDFrameKey.self) { rects in
                for (k, r) in rects {
                    hud.registerHUDRect(k, rect: r)
                }
            }
            .sheet(isPresented: $hud.showDiagnostics, onDismiss: {
                sts1_set_workshop_paused(0)
                hud.scheduleAutoHideIfNeeded()
            }) {
                StS1DiagnosticsView()
            }
        }
        .ignoresSafeArea()
    }

    private func floatingGearButton(in size: CGSize) -> some View {
        let baseX = min(max(hud.config.gearNormX * size.width, 32), max(32, size.width - 32))
        let baseY = min(max(hud.config.gearNormY * size.height, 32), max(32, size.height - 32))
        let isShown = hud.gearVisible || !hud.config.autoHideGear || hud.isEditingLayout || hud.showQuickMenu

        return Button {
            if !hud.isEditingLayout {
                hud.showQuickMenu.toggle()
                hud.revealGearTemporarily()
            }
        } label: {
            ZStack {
                Circle()
                    .fill(.ultraThinMaterial)
                    .frame(width: 44, height: 44)
                Circle()
                    .stroke(hud.isEditingLayout ? Color.yellow : Color.white.opacity(0.28), lineWidth: hud.isEditingLayout ? 2.5 : 1)
                    .frame(width: 44, height: 44)
                Image(systemName: hud.isEditingLayout ? "arrow.up.and.down.and.arrow.left.and.right" : "gearshape.fill")
                    .font(.system(size: 19, weight: .semibold))
                    .foregroundStyle(hud.isEditingLayout ? .yellow : .white)
            }
            .shadow(color: .black.opacity(0.45), radius: 6, y: 2)
        }
        .opacity(isShown ? hud.config.hudOpacity : 0.0)
        .allowsHitTesting(isShown)
        .background(
            GeometryReader { proxy in
                Color.clear.preference(key: HUDFrameKey.self, value: ["gear": proxy.frame(in: .named("hudRoot"))])
            }
        )
        .position(x: baseX + gearDragOffset.width, y: baseY + gearDragOffset.height)
        .gesture(
            DragGesture(minimumDistance: 6)
                .onChanged { val in
                    hud.revealGearTemporarily()
                    gearDragOffset = val.translation
                }
                .onEnded { val in
                    let nx = min(max((baseX + val.translation.width) / max(size.width, 1), 0.05), 0.95)
                    let ny = min(max((baseY + val.translation.height) / max(size.height, 1), 0.06), 0.94)
                    hud.config.gearNormX = nx
                    hud.config.gearNormY = ny
                    gearDragOffset = .zero
                    hud.saveConfig()
                    hud.scheduleAutoHideIfNeeded()
                }
        )
    }

    private func hotkeyBar(in size: CGSize) -> some View {
        let baseX = min(max(hud.config.hotkeyNormX * size.width, 110), max(110, size.width - 110))
        let baseY = min(max(hud.config.hotkeyNormY * size.height, 36), max(36, size.height - 28))

        return HStack(spacing: 6) {
            hotkeyChip("F1", key: 244)
            hotkeyChip("Tab", key: 61)
            hotkeyChip("Esc", key: 131)
            Button {
                sts1_inject_mouse_button(1, 1, 0.5, 0.5)
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.06) {
                    sts1_inject_mouse_button(1, 0, 0.5, 0.5)
                }
                rightClickArmed.toggle()
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.25) { rightClickArmed = false }
            } label: {
                Text("右键")
                    .font(.caption2.weight(.semibold))
                    .padding(.horizontal, 8)
                    .padding(.vertical, 5)
                    .background(rightClickArmed ? Color.orange.opacity(0.6) : Color.white.opacity(0.14), in: Capsule())
                    .foregroundStyle(.white)
            }
            Button {
                sts1_show_native_keyboard("")
            } label: {
                Image(systemName: "keyboard")
                    .font(.caption.weight(.semibold))
                    .padding(.horizontal, 8)
                    .padding(.vertical, 5)
                    .background(Color.white.opacity(0.14), in: Capsule())
                    .foregroundStyle(.white)
            }
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 5)
        .background(.ultraThinMaterial, in: Capsule())
        .overlay(
            Capsule()
                .stroke(hud.isEditingLayout ? Color.yellow : Color.white.opacity(0.20), lineWidth: hud.isEditingLayout ? 2 : 1)
        )
        .opacity(hud.config.hudOpacity)
        .background(
            GeometryReader { proxy in
                Color.clear.preference(key: HUDFrameKey.self, value: ["hotkeys": proxy.frame(in: .named("hudRoot"))])
            }
        )
        .position(x: baseX + hotkeyDragOffset.width, y: baseY + hotkeyDragOffset.height)
        .gesture(
            DragGesture(minimumDistance: 8)
                .onChanged { val in
                    hotkeyDragOffset = val.translation
                }
                .onEnded { val in
                    let nx = min(max((baseX + val.translation.width) / max(size.width, 1), 0.12), 0.88)
                    let ny = min(max((baseY + val.translation.height) / max(size.height, 1), 0.08), 0.94)
                    hud.config.hotkeyNormX = nx
                    hud.config.hotkeyNormY = ny
                    hotkeyDragOffset = .zero
                    hud.saveConfig()
                }
        )
    }

    private func hotkeyChip(_ title: String, key: Int32) -> some View {
        Button {
            guard !hud.isEditingLayout else { return }
            sts1_inject_key_event(key, 1, 0)
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.06) {
                sts1_inject_key_event(key, 0, 0)
            }
        } label: {
            Text(title)
                .font(.caption2.weight(.semibold))
                .padding(.horizontal, 8)
                .padding(.vertical, 5)
                .background(Color.white.opacity(0.14), in: Capsule())
                .foregroundStyle(.white)
        }
    }

    private var layoutEditorBanner: some View {
        VStack {
            HStack(spacing: 12) {
                Text("拖动屏幕上的 ⚙ 按钮和快捷键栏即可调整位置")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(.white)
                Button("恢复默认") {
                    hud.resetDefaults()
                }
                .buttonStyle(.bordered)
                .controlSize(.small)
                Button("完成") {
                    hud.isEditingLayout = false
                    hud.scheduleAutoHideIfNeeded()
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.small)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 8)
            .background(.ultraThickMaterial, in: Capsule())
            .padding(.top, 14)
            Spacer()
        }
    }

    private var loadingSplashView: some View {
        ZStack {
            Color(red: 0.06, green: 0.05, blue: 0.08).ignoresSafeArea()
            VStack(spacing: 18) {
                Spacer()
                Image(systemName: "flame.fill")
                    .font(.system(size: 46))
                    .foregroundStyle(.orange)
                Text("杀戮尖塔 · iOS 工坊兼容版")
                    .font(.title2.bold())
                    .foregroundStyle(.white)
                ProgressView(value: Double(hud.loadingPercent), total: 100.0)
                    .progressViewStyle(.linear)
                    .tint(.orange)
                    .frame(maxWidth: 320)
                Text("\(hud.loadingMessage) (\(hud.loadingPercent)%)")
                    .font(.footnote)
                    .foregroundStyle(.white.opacity(0.78))
                    .multilineTextAlignment(.center)
                Spacer()
                HStack(spacing: 12) {
                    Button("模组管理 / 排错") {
                        StS1WorkshopPresenter.present(initialTab: 0)
                    }
                    .buttonStyle(.bordered)
                    Button("Steam 创意工坊") {
                        StS1WorkshopPresenter.present(initialTab: 1)
                    }
                    .buttonStyle(.bordered)
                }
                .padding(.bottom, 22)
            }
            .padding()
        }
    }

    private func fatalAlertOverlay(title: String, message: String) -> some View {
        ZStack {
            Color.black.opacity(0.75).ignoresSafeArea()
            VStack(alignment: .leading, spacing: 14) {
                Label(title, systemImage: "exclamationmark.triangle.fill")
                    .font(.headline)
                    .foregroundStyle(.red)
                Text(message)
                    .font(.subheadline)
                    .foregroundStyle(.primary)
                HStack {
                    Button("打开模组管理") {
                        hud.fatalTitle = nil
                        StS1WorkshopPresenter.present(initialTab: 0)
                    }
                    .buttonStyle(.borderedProminent)
                    Button("查看运行日志") {
                        sts1_set_workshop_paused(1)
                        hud.showDiagnostics = true
                    }
                    .buttonStyle(.bordered)
                }
            }
            .padding(22)
            .frame(maxWidth: 440)
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18))
        }
    }
}

// MARK: - Quick Settings Panel

private struct StS1QuickSettingsView: View {
    @ObservedObject private var hud = StS1OverlayHost.shared

    private var thermalLabel: String {
        switch hud.liveThermal {
        case 0: return "正常"
        case 1: return "微温"
        case 2: return "温热(已自动降帧)"
        default: return "过热(已降频保护)"
        }
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    HStack(spacing: 10) {
                        Button {
                            hud.showQuickMenu = false
                            StS1WorkshopPresenter.present(initialTab: 0)
                        } label: {
                            Label("模组管理", systemImage: "shippingbox.fill")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)

                        Button {
                            hud.showQuickMenu = false
                            StS1WorkshopPresenter.present(initialTab: 1)
                        } label: {
                            Label("创意工坊", systemImage: "sparkles")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)

                        Button {
                            hud.showQuickMenu = false
                            StS1WorkshopPresenter.present(initialTab: 2)
                        } label: {
                            Label("云存档", systemImage: "icloud.fill")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                    }
                } header: {
                    Text("工坊与存档中心")
                }

                Section {
                    Toggle("点按抬牌出牌（安卓端同款手势）", isOn: Binding(
                        get: { hud.config.touchLiftEnabled },
                        set: { hud.config.touchLiftEnabled = $0; hud.saveConfig() }
                    ))
                    Picker("再点已抬起手牌", selection: Binding(
                        get: { hud.config.retapAction },
                        set: { hud.config.retapAction = $0; hud.saveConfig() }
                    )) {
                        ForEach(StS1RetapAction.allCases) { act in
                            Text(act.title).tag(act.rawValue)
                        }
                    }
                    Picker("手牌抬高幅度", selection: Binding(
                        get: { hud.config.liftHeightPercent },
                        set: { hud.config.liftHeightPercent = $0; hud.saveConfig() }
                    )) {
                        ForEach([0, 25, 50, 75, 100], id: \.self) { pct in
                            Text("\(pct)%").tag(pct)
                        }
                    }
                    .pickerStyle(.segmented)
                    Toggle("双指轻点右键查看详情", isOn: Binding(
                        get: { hud.config.twoFingerInspect },
                        set: { hud.config.twoFingerInspect = $0; hud.saveConfig() }
                    ))
                    Toggle("拖牌选目标时隐藏敌人面板", isOn: Binding(
                        get: { hud.config.hideEnemyPanelWhileTargeting },
                        set: { hud.config.hideEnemyPanelWhileTargeting = $0; hud.saveConfig() }
                    ))
                } header: {
                    Text("触控与出牌交互")
                } footer: {
                    Text("开启「点按抬牌」后，轻点手牌即可抬高预览，直接向上拖拽可打出，无需长按划出卡框。")
                }

                Section("性能与显示") {
                    Picker("帧率上限", selection: Binding(
                        get: { hud.config.targetFpsMode },
                        set: { hud.config.targetFpsMode = $0; hud.saveConfig() }
                    )) {
                        Text("30 Hz").tag(1)
                        Text("60 Hz").tag(0)
                        Text("120 Hz").tag(2)
                    }
                    .pickerStyle(.segmented)

                    Toggle("智能温控省电（高温/低电量自动限帧）", isOn: Binding(
                        get: { hud.config.autoThermalGuard },
                        set: { hud.config.autoThermalGuard = $0; hud.saveConfig() }
                    ))

                    Picker("渲染清晰度（即时生效）", selection: Binding(
                        get: { hud.config.renderResolutionMode },
                        set: { hud.config.renderResolutionMode = $0; hud.saveConfig() }
                    )) {
                        ForEach(StS1ResolutionMode.allCases) { m in
                            Text(m.title).tag(m.rawValue)
                        }
                    }

                    HStack {
                        Label("\(hud.liveFps) FPS (\(hud.liveFrameMs)ms)", systemImage: "speedometer")
                        Spacer()
                        Text("\(hud.liveFootprintMb)/\(hud.livePhysicalMb) MB · \(thermalLabel)")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if hud.controllerConnected {
                        Label("已连接硬件手柄（GCController）", systemImage: "gamecontroller.fill")
                            .font(.caption)
                            .foregroundStyle(.green)
                    }
                }

                Section("悬停按钮与调试") {
                    Toggle("自动隐藏设置齿轮（点击屏幕显示 3 秒）", isOn: Binding(
                        get: { hud.config.autoHideGear },
                        set: { hud.config.autoHideGear = $0; hud.saveConfig(); hud.scheduleAutoHideIfNeeded() }
                    ))
                    Toggle("显示模组快捷键栏（F1 / Tab / Esc / 键盘）", isOn: Binding(
                        get: { hud.config.showHotkeyBar },
                        set: { hud.config.showHotkeyBar = $0; hud.saveConfig() }
                    ))
                    HStack {
                        Button("拖动编辑按钮位置") {
                            hud.showQuickMenu = false
                            hud.isEditingLayout = true
                        }
                        Spacer()
                        Button("恢复默认", role: .destructive) {
                            hud.resetDefaults()
                        }
                    }
                    Button {
                        hud.showQuickMenu = false
                        sts1_set_workshop_paused(1)
                        hud.showDiagnostics = true
                    } label: {
                        Label("查看运行日志与兼容报告", systemImage: "doc.text.magnifyingglass")
                    }
                }
            }
            .navigationTitle("快捷设置")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("关闭") {
                        hud.showQuickMenu = false
                        hud.scheduleAutoHideIfNeeded()
                    }
                }
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .shadow(color: .black.opacity(0.45), radius: 18, y: 6)
    }
}

// MARK: - Diagnostics & Log Viewer

struct StS1DiagnosticsView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var selectedFile = 0
    @State private var logText = ""

    private var docs: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
    }

    private func loadSelected() {
        let name: String
        switch selectedFile {
        case 1: name = "mods_compat_report.json"
        case 2: name = "sts1-crash.log"
        default: name = "sts1-ios.log"
        }
        let url = docs.appendingPathComponent(name)
        if let txt = try? String(contentsOf: url, encoding: .utf8) {
            logText = String(txt.suffix(24000))
        } else {
            logText = "（暂无 \(name) 内容）"
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("文件", selection: $selectedFile) {
                    Text("运行日志").tag(0)
                    Text("AutoCompat 报告").tag(1)
                    Text("崩溃堆栈").tag(2)
                }
                .pickerStyle(.segmented)
                .padding()

                ScrollView {
                    Text(logText)
                        .font(.caption.monospaced())
                        .textSelection(.enabled)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                }
            }
            .navigationTitle("诊断与日志")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("关闭") { dismiss() }
                }
                ToolbarItem(placement: .primaryAction) {
                    Button("复制全部") {
                        UIPasteboard.general.string = logText
                    }
                }
            }
            .onAppear(perform: loadSelected)
            .onChange(of: selectedFile) { _ in loadSelected() }
        }
    }
}
