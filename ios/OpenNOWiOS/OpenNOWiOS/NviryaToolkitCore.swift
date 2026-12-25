import Combine
import CoreGraphics
import CoreMotion
import Foundation
import SwiftUI
import UIKit

// MARK: - i18n (VI / EN / ZH)

enum NviryaLang: String, CaseIterable, Codable {
    case auto, vi, en, zh

    var resolved: NviryaLang {
        if self != .auto { return self }
        let code = Locale.preferredLanguages.first?.lowercased() ?? "en"
        if code.hasPrefix("vi") { return .vi }
        if code.hasPrefix("zh") { return .zh }
        return .en
    }

    var shortCode: String {
        switch resolved {
        case .vi: return "VI"
        case .zh: return "中"
        default: return "EN"
        }
    }
}

enum NviryaTr {
    static func t(_ key: String, lang: NviryaLang) -> String {
        switch lang.resolved {
        case .vi: return vi[key] ?? key
        case .zh: return zh[key] ?? key
        default: return key
        }
    }

    private static let vi: [String: String] = [
        "General": "Chung",
        "Aim": "Ngắm",
        "Picture": "Hình ảnh",
        "Lyre": "Đàn Lyre",
        "Macros": "Macro",
        "Quick Modes": "Chế độ nhanh",
        "Balanced": "Cân bằng",
        "Cinema": "Điện ảnh",
        "Co-op Lyre": "Đàn Co-op",
        "AFK Eco": "Treo máy Eco",
        "Language": "Ngôn ngữ",
        "UI Theme": "Chủ đề giao diện",
        "Session Countdown": "Đếm ngược phiên chơi",
        "Tier Limit": "Thời lượng gói",
        "Anti-AFK Guard": "Chống kick AFK",
        "OLED Night Dimmer": "Làm tối OLED ban đêm",
        "AFK Blackout": "Màn đen AFK",
        "Touch Lock": "Khóa chạm",
        "Floating Quick Ball": "Nút cầu nổi nhanh",
        "Unstick Touch": "Gỡ kẹt cảm ứng",
        "Hold to Unlock": "Giữ để mở khóa",
        "Double-tap to wake": "Chạm đúp để bật sáng",
        "Gyro Motion Aim": "Ngắm bằng Gyro",
        "Gyro Sensitivity": "Độ nhạy Gyro",
        "Gyro Smoothing": "Làm mượt Gyro",
        "Gyro Deadzone": "Vùng chết Gyro",
        "Invert Y-Axis": "Đảo trục dọc (Y)",
        "Crosshair": "Tâm ngắm",
        "Crosshair Size": "Cỡ tâm ngắm",
        "Color Preset": "Bộ lọc màu Studio",
        "Tint Strength": "Cường độ ám màu",
        "Cinema Vignette": "Làm tối bốn góc",
        "Enable Macros": "Bật hệ thống Macro",
        "Human Cadence": "Nhịp bấm tự nhiên",
        "Edge-Snap Buttons": "Hít nút vào mép",
        "Auto-Fade Idle": "Tự mờ khi nhàn rỗi",
        "Edit Layout": "Sửa vị trí",
        "Stop All": "Dừng tất cả",
        "Music Bar": "Thanh nhạc",
        "Calibrate Grid": "Căn lưới 21 phím",
        "Play Style": "Phong cách gảy đàn",
        "Queue Mode": "Chế độ phát tiếp",
        "Speed": "Tốc độ phát",
        "Transpose": "Dịch tông (Bán cung)",
        "Auto-Fit Key": "Tự dò tông",
        "Sync Cloud": "Đồng bộ Cloud",
        "Search songs...": "Tìm bài hát...",
        "Done": "Xong",
        "Reset Grid": "Đặt lại lưới",
        "Backup JSON": "Sao lưu JSON",
        "Copy Config": "Chép JSON",
        "Import Config": "Nhập JSON"
    ]

    private static let zh: [String: String] = [
        "General": "常规",
        "Aim": "瞄准",
        "Picture": "画面",
        "Lyre": "风物之诗琴",
        "Macros": "连点宏",
        "Quick Modes": "快捷模式",
        "Balanced": "均衡",
        "Cinema": "电影画质",
        "Co-op Lyre": "联机弹琴",
        "AFK Eco": "挂机省电",
        "Language": "界面语言",
        "UI Theme": "界面主题",
        "Session Countdown": "会话倒计时",
        "Tier Limit": "套餐时长",
        "Anti-AFK Guard": "防挂机掉线",
        "OLED Night Dimmer": "OLED 夜间压暗",
        "AFK Blackout": "挂机纯黑省电",
        "Touch Lock": "防误触锁",
        "Floating Quick Ball": "悬浮快捷球",
        "Unstick Touch": "释放卡死触控",
        "Hold to Unlock": "长按解锁",
        "Double-tap to wake": "双击唤醒画面",
        "Gyro Motion Aim": "陀螺仪瞄准",
        "Gyro Sensitivity": "陀螺仪灵敏度",
        "Gyro Smoothing": "陀螺仪平滑",
        "Gyro Deadzone": "陀螺仪死区",
        "Invert Y-Axis": "反转 Y 轴",
        "Crosshair": "自定义准星",
        "Crosshair Size": "准星大小",
        "Color Preset": "24 款色彩滤镜",
        "Tint Strength": "色调强度",
        "Cinema Vignette": "电影暗角",
        "Enable Macros": "启用连点宏",
        "Human Cadence": "拟人节奏波动",
        "Edge-Snap Buttons": "按钮贴边吸附",
        "Auto-Fade Idle": "闲置自动变淡",
        "Edit Layout": "调整布局",
        "Stop All": "全部停止",
        "Music Bar": "悬浮音乐条",
        "Calibrate Grid": "校准 21 键网格",
        "Play Style": "拟人演奏风格",
        "Queue Mode": "列表循环模式",
        "Speed": "播放倍速",
        "Transpose": "移调（半音）",
        "Auto-Fit Key": "智能定调",
        "Sync Cloud": "同步云端曲库",
        "Search songs...": "搜索曲目...",
        "Done": "完成",
        "Reset Grid": "重置网格",
        "Backup JSON": "配置备份",
        "Copy Config": "复制 JSON",
        "Import Config": "导入 JSON"
    ]
}

// MARK: - Math & Human Jitter Helpers

@inline(__always)
func nvClamp<T: Comparable>(_ v: T, _ lo: T, _ hi: T) -> T {
    min(hi, max(lo, v))
}

func nvRandRange(_ lo: Double, _ hi: Double) -> Double {
    guard hi > lo else { return lo }
    return Double.random(in: lo...hi)
}

/// Box-Muller normalized Gaussian in [-1, 1]
func nvRandGauss() -> Double {
    let u = max(1e-7, Double.random(in: 0..<1))
    let v = Double.random(in: 0..<1)
    let g = sqrt(-2.0 * log(u)) * cos(2.0 * .pi * v) / 3.0
    return nvClamp(g, -1.0, 1.0)
}

func nvJitterTime(_ ms: Double) -> Double {
    guard ms > 0 else { return 0 }
    if ms <= 30 {
        return nvClamp(ms + nvRandRange(-1.5, 1.5), 8, 34)
    }
    let mag = nvRandRange(0.06, 0.12)
    let sign = Bool.random() ? 1.0 : -1.0
    return max(10, ms * (1.0 + sign * mag))
}

// MARK: - Studio Filter Presets (Ported from v4.7.js)

struct NviryaFilterPreset: Identifiable, Hashable {
    let id: String
    let name: String
    let tintHex: UInt32?
    let tintAlpha: Double
    let vignette: Double
}

enum NviryaFilters {
    static let all: [NviryaFilterPreset] = [
        .init(id: "off", name: "Off (Original)", tintHex: nil, tintAlpha: 0, vignette: 0),
        .init(id: "genshin_vivid", name: "Anime Vivid Pro (Genshin/HSR)", tintHex: 0xFF963C, tintAlpha: 0.05, vignette: 0.08),
        .init(id: "wuwa_crisp", name: "Wuthering Crisp HDR (WuWa)", tintHex: 0xA5E1FF, tintAlpha: 0.06, vignette: 0.14),
        .init(id: "oled_pop", name: "OLED Super Pop", tintHex: nil, tintAlpha: 0, vignette: 0.16),
        .init(id: "golden_hour", name: "Golden Hour Sunset", tintHex: 0xFFC855, tintAlpha: 0.13, vignette: 0.15),
        .init(id: "sakura_bloom", name: "Inazuma Sakura Bloom", tintHex: 0xFF91C3, tintAlpha: 0.12, vignette: 0.12),
        .init(id: "fontaine_aqua", name: "Fontaine Crystal Aqua", tintHex: 0x46D7FF, tintAlpha: 0.10, vignette: 0.08),
        .init(id: "cyber_edgerunner", name: "Cyberpunk Neon", tintHex: 0xBE5AFF, tintAlpha: 0.12, vignette: 0.22),
        .init(id: "wukong_myth", name: "Dark Myth Cinema (Wukong)", tintHex: 0x46CD87, tintAlpha: 0.08, vignette: 0.28),
        .init(id: "kodak_gold", name: "Kodak Gold 200 Film", tintHex: 0xFFC855, tintAlpha: 0.10, vignette: 0.18),
        .init(id: "cinema_imax", name: "IMAX Teal & Orange", tintHex: 0x37B9CD, tintAlpha: 0.10, vignette: 0.26),
        .init(id: "ghibli_warm", name: "Studio Ghibli Warm", tintHex: 0xFFAF5F, tintAlpha: 0.09, vignette: 0.06),
        .init(id: "arctic_frost", name: "Dragonspine Frost", tintHex: 0xA5E1FF, tintAlpha: 0.12, vignette: 0.10),
        .init(id: "blood_moon", name: "Crimson Abyss", tintHex: 0xF54655, tintAlpha: 0.13, vignette: 0.28),
        .init(id: "eye_comfort", name: "Eye Comfort (Warm Night)", tintHex: 0xFFAF5F, tintAlpha: 0.16, vignette: 0.0)
    ]

    static func color(hex: UInt32?) -> Color {
        guard let hex else { return .clear }
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        return Color(red: r, green: g, blue: b)
    }
}

// MARK: - Macro Models

enum NviryaMacroMode: String, Codable, CaseIterable {
    case toggle, hold, once
}

enum NviryaStepType: String, Codable {
    case tap, burst, multi, circle, elastic, bar, zone, swipe, wait
}

enum NviryaBarPick: String, Codable, CaseIterable {
    case randNr = "rand_nr"
    case rand = "rand"
    case seq = "seq"
    case all = "all"
}

struct NviryaMacroStep: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var t: NviryaStepType = .tap
    var x: Double = 50
    var y: Double = 50
    var x2: Double = 70
    var y2: Double = 50
    var w: Double = 28
    var h: Double = 24
    var rows: Int = 3
    var cols: Int = 1
    var opts: Int = 3
    var gap: Double = 1.4
    var pad: Double = 15
    var pick: NviryaBarPick = .randNr
    var gaussDist: Bool = true
    var rad: Double = 8
    var cnt: Int = 5
    var spread: Double = 1.5
    var dur: Double = 180
    var hold: Double = 18
    var wait: Double = 20
    var rep: Int = 1
}

struct NviryaMacro: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var name: String = "Macro"
    var on: Bool = true
    var mode: NviryaMacroMode = .toggle
    var interval: Double = 40
    var loops: Int = 0
    var speed: Double = 1.0
    var btnX: Double = 93
    var btnY: Double = 26
    var steps: [NviryaMacroStep] = []

    static func defaultMacros() -> [NviryaMacro] {
        let skip = NviryaMacro(
            id: "nv_skip_dialog",
            name: "Skip",
            on: true,
            mode: .toggle,
            interval: 65,
            loops: 0,
            speed: 1.0,
            btnX: 93,
            btnY: 26,
            steps: [
                NviryaMacroStep(t: .tap, x: 50, y: 60, hold: 18, wait: 22),
                NviryaMacroStep(t: .bar, x: 62, y: 42, w: 30, h: 24, opts: 3, gap: 1.4, pad: 15, pick: .randNr, gaussDist: true, hold: 18, wait: 20)
            ]
        )
        let loot = NviryaMacro(
            id: "nv_turbo_loot",
            name: "Loot",
            on: true,
            mode: .hold,
            interval: 20,
            loops: 0,
            speed: 1.0,
            btnX: 93,
            btnY: 40,
            steps: [
                NviryaMacroStep(t: .burst, x: 66, y: 55, cnt: 4, spread: 1.5, hold: 14, wait: 6),
                NviryaMacroStep(t: .zone, x: 62, y: 42, w: 18, h: 26, rows: 3, cols: 1, hold: 14, wait: 6)
            ]
        )
        let walk = NviryaMacro(
            id: "nv_auto_walk",
            name: "Walk",
            on: false,
            mode: .toggle,
            interval: 30,
            loops: 0,
            speed: 1.0,
            btnX: 93,
            btnY: 54,
            steps: [
                NviryaMacroStep(t: .swipe, x: 18, y: 72, x2: 18, y2: 42, dur: 2200, wait: 15)
            ]
        )
        return [skip, loot, walk]
    }
}

// MARK: - Persistent Config

enum NviryaUITheme: String, Codable, CaseIterable {
    case auto, light, dark
}

enum NviryaCrosshairStyle: String, Codable, CaseIterable {
    case off, dot, cross, circle, tcross
}

struct NviryaLyreGridRect: Codable, Equatable {
    var x: Double = 16
    var y: Double = 50
    var w: Double = 68
    var h: Double = 36
}

struct NviryaConfig: Codable, Equatable {
    var lang: NviryaLang = .auto
    var uiTheme: NviryaUITheme = .auto
    var quickBall: Bool = true
    var quickBallX: Double = 5
    var quickBallY: Double = 52
    var sessionTimer: Bool = true
    var sessionLimitMin: Int = 60
    var afkGuard: Bool = false
    var oledDim: Double = 0.0

    var fxPresetId: String = "off"
    var fxTintAlpha: Double = 0.10
    var fxVignette: Double = 0.0

    var crosshair: NviryaCrosshairStyle = .off
    var crosshairSize: Double = 14
    var crosshairHex: UInt32 = 0x007AFF

    var gyroAim: Bool = false
    var gyroSens: Double = 1.2
    var gyroSmoothing: Double = 0.72
    var gyroDeadzone: Double = 0.15
    var gyroInvertY: Bool = false

    var macroEnabled: Bool = false
    var macroHumanCadence: Bool = true
    var macroMicroBreakEvery: Int = 12
    var btnEdgeSnap: Bool = true
    var btnAutoFade: Bool = false
    var macros: [NviryaMacro] = NviryaMacro.defaultMacros()

    var lyreGrid: NviryaLyreGridRect = NviryaLyreGridRect()
    var lyreSpeed: Double = 1.0
    var lyreTranspose: Int = 0
    var lyreHumanStyle: String = "pro"
    var lyreTimingJitter: Double = 3.5
    var lyreRubato: Double = 2.2
    var lyreChordSpread: Double = 6.0
    var lyreTwoThumbCap: Bool = false
    var lyreSlipMode: String = "off"
    var lyreSlipRate: Double = 1.5
    var lyreBreathPause: Bool = true
    var lyreHandDrift: Double = 3.2
    var lyreQueueMode: String = "loopAll"
    var lyreTouchMode: String = "pluck"
    var lyreSharpMode: String = "nearest"
    var lyreRowOrder: String = "highTop"
    var lyreFavs: [String] = []
}

// MARK: - Native Multi-Touch Injection Engine (Slots 5..7, Zero Collision with Real Fingers 0..4)

final class NviryaTouchEngine {
    weak var inputBridge: NativeStreamInputBridge?
    private let lock = NSLock()
    private var activeSlots: [Int: (Int, Int)] = [:]
    private let syntheticPool = [7, 6, 5]
    private var slotCursor = 0

    func nextSlot() -> Int {
        lock.lock()
        defer { lock.unlock() }
        let s = syntheticPool[slotCursor % syntheticPool.count]
        slotCursor &+= 1
        return s
    }

    @inline(__always)
    static func percentToNative(_ pct: Double, jitterPx: Double = 0, axisLength: Double = 1000) -> Int {
        let jitterPct = axisLength > 1 ? (jitterPx / axisLength * 100.0) : 0
        let clamped = nvClamp(pct + jitterPct, 0.2, 99.8)
        return Int((clamped / 100.0 * Double(nativeTouchCoordinateMax)).rounded())
    }

    func send(phase: UInt8, xPct: Double, yPct: Double, slot: Int, jitterPx: Double = 0) {
        guard let bridge = inputBridge else { return }
        let nx = Self.percentToNative(xPct, jitterPx: jitterPx, axisLength: 1000)
        let ny = Self.percentToNative(yPct, jitterPx: jitterPx, axisLength: 560)
        lock.lock()
        if phase == NativeTouchPhase.up || phase == NativeTouchPhase.cancel {
            activeSlots.removeValue(forKey: slot)
        } else {
            activeSlots[slot] = (nx, ny)
        }
        lock.unlock()

        let rec = NativeTouchRecord(
            slot: slot,
            phase: phase,
            x: nx,
            y: ny,
            radiusX: phase == NativeTouchPhase.up ? 0 : 4,
            radiusY: phase == NativeTouchPhase.up ? 0 : 4
        )
        bridge.sendNativeTouch([rec])
    }

    func releaseAll() {
        guard let bridge = inputBridge else { return }
        lock.lock()
        let copy = activeSlots
        activeSlots.removeAll()
        lock.unlock()
        guard !copy.isEmpty else { return }
        let records = copy.map { (slot, pos) in
            NativeTouchRecord(slot: slot, phase: NativeTouchPhase.up, x: pos.0, y: pos.1)
        }
        bridge.sendNativeTouch(records)
    }
}

// MARK: - Gyro Motion Aim Engine (CoreMotion -> Native Touch Camera Drag)

final class NviryaGyroEngine {
    private let motion = CMMotionManager()
    private weak var touchEngine: NviryaTouchEngine?
    private var active = false
    private var curX: Double = 72.0
    private var curY: Double = 50.0
    private var filtDx: Double = 0
    private var filtDy: Double = 0
    private var releaseWorkItem: DispatchWorkItem?
    private let gyroSlot = 7

    func update(enabled: Bool, config: NviryaConfig, touchEngine: NviryaTouchEngine, isStreaming: Bool) {
        self.touchEngine = touchEngine
        if !enabled || !isStreaming {
            stop()
            return
        }
        guard !motion.isGyroActive, motion.isGyroAvailable else { return }
        motion.gyroUpdateInterval = 1.0 / 60.0
        motion.startGyroUpdates(to: .main) { [weak self] data, _ in
            guard let self, let rate = data?.rotationRate else { return }
            self.handle(rate: rate, cfg: config)
        }
    }

    private func handle(rate: CMRotationRate, cfg: NviryaConfig) {
        let mag = hypot(rate.x, rate.y)
        if mag < cfg.gyroDeadzone { return }
        let sens = nvClamp(cfg.gyroSens, 0.3, 5.0) * 1.15
        let invert = cfg.gyroInvertY ? -1.0 : 1.0
        let rawDx = -rate.x * sens
        let rawDy = rate.y * sens * invert
        let alpha = nvClamp(1.0 - cfg.gyroSmoothing, 0.15, 0.95)
        filtDx = filtDx * (1.0 - alpha) + rawDx * alpha
        filtDy = filtDy * (1.0 - alpha) + rawDy * alpha

        guard let eng = touchEngine else { return }
        if !active {
            curX = 72.0
            curY = 50.0
            eng.send(phase: NativeTouchPhase.down, xPct: curX, yPct: curY, slot: gyroSlot)
            active = true
        }
        let nx = curX + filtDx
        let ny = curY + filtDy
        if nx < 42 || nx > 95 || ny < 14 || ny > 86 {
            eng.send(phase: NativeTouchPhase.up, xPct: curX, yPct: curY, slot: gyroSlot)
            curX = 72.0
            curY = 50.0
            eng.send(phase: NativeTouchPhase.down, xPct: curX, yPct: curY, slot: gyroSlot)
        } else {
            curX = nx
            curY = ny
            eng.send(phase: NativeTouchPhase.move, xPct: curX, yPct: curY, slot: gyroSlot)
        }

        releaseWorkItem?.cancel()
        let item = DispatchWorkItem { [weak self] in
            guard let self, self.active else { return }
            self.touchEngine?.send(phase: NativeTouchPhase.up, xPct: self.curX, yPct: self.curY, slot: self.gyroSlot)
            self.active = false
            self.filtDx = 0
            self.filtDy = 0
        }
        releaseWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.18, execute: item)
    }

    func stop() {
        releaseWorkItem?.cancel()
        releaseWorkItem = nil
        if motion.isGyroActive {
            motion.stopGyroUpdates()
        }
        if active {
            touchEngine?.send(phase: NativeTouchPhase.up, xPct: curX, yPct: curY, slot: gyroSlot)
            active = false
        }
        filtDx = 0
        filtDy = 0
    }
}

// MARK: - Toolkit Store & Macro Runner

@MainActor
final class NviryaToolkitStore: ObservableObject {
    static let storageKey = "nvirya_opennow_cfg_v1"
    static let shared = NviryaToolkitStore()

    @Published var cfg: NviryaConfig {
        didSet { scheduleSave() }
    }
    @Published var panelOpen = false
    @Published var editingLayout = false
    @Published var touchLocked = false
    @Published var afkBlackout = false
    @Published var runningMacroIDs: Set<String> = []
    @Published var toastMessage: String?
    @Published var sessionRemainingText = "60:00"
    @Published var sessionWarningLevel = 0 // 0 normal, 1 warn, 2 crit
    @Published var idleFaded = false

    let touchEngine = NviryaTouchEngine()
    let gyroEngine = NviryaGyroEngine()
    let lyre = NviryaLyreEngine()

    private var macroTasks: [String: Task<Void, Never>] = [:]
    private var barLastIdx: [String: Int] = [:]
    private var barSeqIdx: [String: Int] = [:]
    private var saveWorkItem: DispatchWorkItem?
    private var toastWorkItem: DispatchWorkItem?
    private var idleFadeWorkItem: DispatchWorkItem?
    private var sessionTimerTask: Task<Void, Never>?
    private var sessionStart = Date()
    private var warned10 = false
    private var warned5 = false
    private var warned1 = false
    private var lastAfkPulse = Date()
    private var isStreamingActive = false

    init() {
        if let data = UserDefaults.standard.data(forKey: Self.storageKey),
           let decoded = try? JSONDecoder().decode(NviryaConfig.self, from: data) {
            self.cfg = decoded
        } else {
            self.cfg = NviryaConfig()
        }
        self.lyre.attach(store: self)
        startSessionLoop()
    }

    func bind(inputBridge: NativeStreamInputBridge, isStreaming: Bool) {
        touchEngine.inputBridge = inputBridge
        let changed = isStreaming != isStreamingActive
        isStreamingActive = isStreaming
        if changed {
            if isStreaming {
                resetSessionTimer(notify: false)
                lyre.syncCloudIfNeeded()
            } else {
                stopAllMacros()
                lyre.stop(keepBarVisible: false)
                touchLocked = false
                afkBlackout = false
                editingLayout = false
            }
        }
        gyroEngine.update(enabled: cfg.gyroAim, config: cfg, touchEngine: touchEngine, isStreaming: isStreaming && !panelOpen && !editingLayout)
    }

    func tr(_ key: String) -> String {
        NviryaTr.t(key, lang: cfg.lang)
    }

    func showToast(_ msg: String, seconds: Double = 2.2) {
        toastMessage = msg
        toastWorkItem?.cancel()
        let item = DispatchWorkItem { [weak self] in
            self?.toastMessage = nil
        }
        toastWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + seconds, execute: item)
    }

    func bumpIdleFade() {
        idleFaded = false
        idleFadeWorkItem?.cancel()
        guard cfg.btnAutoFade, !editingLayout else { return }
        let item = DispatchWorkItem { [weak self] in
            guard let self, self.cfg.btnAutoFade, !self.editingLayout else { return }
            self.idleFaded = true
        }
        idleFadeWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 4.0, execute: item)
    }

    func applyQuickProfile(_ id: String) {
        switch id {
        case "balanced":
            cfg.oledDim = 0
            cfg.afkGuard = false
            cfg.fxPresetId = "off"
            cfg.fxVignette = 0
            showToast("Profile: Balanced")
        case "cinema":
            cfg.oledDim = 0
            applyFilterPreset("genshin_vivid")
            showToast("Profile: Cinema")
        case "lyre":
            lyre.applyHumanStyle("pro", silent: true)
            panelOpen = false
            lyre.openBar(withDrawer: true)
            showToast("Profile: Co-op Lyre")
        case "afk":
            cfg.oledDim = 0.45
            cfg.afkGuard = true
            showToast("Profile: AFK Eco")
        default: break
        }
    }

    func applyFilterPreset(_ id: String) {
        cfg.fxPresetId = id
        if let p = NviryaFilters.all.first(where: { $0.id == id }) {
            cfg.fxTintAlpha = p.tintAlpha
            cfg.fxVignette = p.vignette
        }
    }

    func resetSessionTimer(notify: Bool) {
        sessionStart = Date()
        warned10 = false
        warned5 = false
        warned1 = false
        updateSessionText()
        if notify { showToast("Timer reset: \(cfg.sessionLimitMin)m") }
    }

    func unstickInput() {
        stopAllMacros()
        lyre.stop(keepBarVisible: true)
        gyroEngine.stop()
        touchEngine.releaseAll()
        showToast("Touch slots cleared")
    }

    func exportConfigJSON() -> String {
        let enc = JSONEncoder()
        enc.outputFormatting = [.prettyPrinted]
        guard let data = try? enc.encode(cfg), let str = String(data: data, encoding: .utf8) else { return "{}" }
        return str
    }

    func importConfigJSON(_ raw: String) -> Bool {
        guard let data = raw.data(using: .utf8),
              let decoded = try? JSONDecoder().decode(NviryaConfig.self, from: data) else {
            showToast("Invalid JSON")
            return false
        }
        cfg = decoded
        showToast("Config restored")
        return true
    }

    // MARK: Macro Execution

    func toggleMacro(_ m: NviryaMacro) {
        if runningMacroIDs.contains(m.id) {
            stopMacro(id: m.id)
        } else {
            startMacro(m, once: m.mode == .once)
        }
    }

    func startMacro(_ m: NviryaMacro, once: Bool = false) {
        guard isStreamingActive, !m.steps.isEmpty else { return }
        if macroTasks[m.id] != nil { return }
        runningMacroIDs.insert(m.id)
        let slot = touchEngine.nextSlot()
        let task = Task { [weak self] in
            guard let self else { return }
            defer {
                self.touchEngine.send(phase: NativeTouchPhase.up, xPct: 50, yPct: 50, slot: slot)
                self.macroTasks.removeValue(forKey: m.id)
                self.runningMacroIDs.remove(m.id)
            }
            var cycle = 0
            let maxLoops = once ? 1 : m.loops
            var nextBreak = (self.cfg.macroHumanCadence && self.cfg.macroMicroBreakEvery > 0)
                ? max(3, self.cfg.macroMicroBreakEvery + Int.random(in: -2...2)) : 0
            while !Task.isCancelled && self.isStreamingActive {
                for step in m.steps {
                    if Task.isCancelled || !self.isStreamingActive { break }
                    let reps = max(1, step.rep)
                    for _ in 0..<reps {
                        if Task.isCancelled { break }
                        await self.runStep(step, slot: slot, speed: nvClamp(m.speed, 0.5, 2.5))
                    }
                }
                cycle += 1
                if maxLoops > 0 && cycle >= maxLoops { break }
                var gap = nvJitterTime(max(15, m.interval))
                if self.cfg.macroHumanCadence {
                    gap = max(12, gap * (1.0 + nvRandGauss() * 0.14))
                    if nextBreak > 0 && cycle >= nextBreak {
                        gap += nvRandRange(160, 400)
                        nextBreak = cycle + max(3, self.cfg.macroMicroBreakEvery + Int.random(in: -2...2))
                    }
                }
                try? await Task.sleep(nanoseconds: UInt64(gap * 1_000_000))
            }
        }
        macroTasks[m.id] = task
    }

    func stopMacro(id: String) {
        macroTasks[id]?.cancel()
        macroTasks.removeValue(forKey: id)
        runningMacroIDs.remove(id)
    }

    func stopAllMacros() {
        for (_, t) in macroTasks { t.cancel() }
        macroTasks.removeAll()
        runningMacroIDs.removeAll()
        touchEngine.releaseAll()
    }

    private func runStep(_ s: NviryaMacroStep, slot: Int, speed: Double) async {
        switch s.t {
        case .wait:
            let ms = nvJitterTime(s.wait) / speed
            try? await Task.sleep(nanoseconds: UInt64(max(1, ms) * 1_000_000))
        case .tap:
            await tapAt(x: s.x, y: s.y, hold: s.hold, slot: slot, speed: speed)
        case .burst:
            let count = nvClamp(s.cnt, 2, 30)
            for idx in 0..<count {
                if Task.isCancelled { break }
                let ox = nvClamp(s.x + nvRandRange(-s.spread, s.spread), 1, 99)
                let oy = nvClamp(s.y + nvRandRange(-s.spread, s.spread), 1, 99)
                await tapAt(x: ox, y: oy, hold: s.hold, slot: slot, speed: speed)
                if idx < count - 1 {
                    try? await Task.sleep(nanoseconds: UInt64(max(6, 10 / speed) * 1_000_000))
                }
            }
        case .zone:
            let r = nvClamp(s.rows, 1, 10)
            let c = nvClamp(s.cols, 1, 10)
            for i in 0..<r {
                for j in 0..<c {
                    if Task.isCancelled { break }
                    let tx = s.x + s.w * (Double(j) + 0.5) / Double(c)
                    let ty = s.y + s.h * (Double(i) + 0.5) / Double(r)
                    await tapAt(x: tx, y: ty, hold: s.hold, slot: slot, speed: speed)
                }
            }
        case .bar:
            await runDialogBoxes(s, slot: slot, speed: speed)
        case .multi:
            let slot2 = touchEngine.nextSlot()
            let holdMs = max(10, nvJitterTime(s.hold) / speed)
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x, yPct: s.y, slot: slot, jitterPx: nvRandGauss() * 2)
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x2, yPct: s.y2, slot: slot2, jitterPx: nvRandGauss() * 2)
            try? await Task.sleep(nanoseconds: UInt64(holdMs * 1_000_000))
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x2, yPct: s.y2, slot: slot2)
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x, yPct: s.y, slot: slot)
        case .swipe, .elastic:
            let dur = max(16, nvJitterTime(s.dur) / speed)
            let steps = max(4, Int(dur / 16))
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x, yPct: s.y, slot: slot)
            for k in 1...steps {
                if Task.isCancelled { break }
                let t = Double(k) / Double(steps)
                let cx = s.x + (s.x2 - s.x) * t
                let cy = s.y + (s.y2 - s.y) * t
                touchEngine.send(phase: NativeTouchPhase.move, xPct: cx, yPct: cy, slot: slot)
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
            if s.t == .elastic {
                if s.hold > 0 { try? await Task.sleep(nanoseconds: UInt64((s.hold / speed) * 1_000_000)) }
                touchEngine.send(phase: NativeTouchPhase.move, xPct: s.x, yPct: s.y, slot: slot)
            }
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.t == .elastic ? s.x : s.x2, yPct: s.t == .elastic ? s.y : s.y2, slot: slot)
        case .circle:
            let dur = max(80, nvJitterTime(s.dur) / speed)
            let steps = max(8, Int(dur / 16))
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x + s.rad, yPct: s.y, slot: slot)
            for k in 1...steps {
                if Task.isCancelled { break }
                let ang = Double(k) / Double(steps) * .pi * 2.0
                let cx = nvClamp(s.x + cos(ang) * s.rad, 1, 99)
                let cy = nvClamp(s.y + sin(ang) * s.rad, 1, 99)
                touchEngine.send(phase: NativeTouchPhase.move, xPct: cx, yPct: cy, slot: slot)
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x + s.rad, yPct: s.y, slot: slot)
        }
        if s.t != .wait && s.wait > 0 && !Task.isCancelled {
            let ms = nvJitterTime(s.wait) / speed
            try? await Task.sleep(nanoseconds: UInt64(max(1, ms) * 1_000_000))
        }
    }

    private func tapAt(x: Double, y: Double, hold: Double, slot: Int, speed: Double) async {
        let jx = nvRandGauss() * 2.0
        let jy = nvRandGauss() * 2.0
        let holdMs = max(10, nvJitterTime(hold) / speed)
        touchEngine.send(phase: NativeTouchPhase.down, xPct: x, yPct: y, slot: slot, jitterPx: jx)
        try? await Task.sleep(nanoseconds: UInt64(holdMs * 1_000_000))
        touchEngine.send(phase: NativeTouchPhase.up, xPct: x, yPct: y, slot: slot, jitterPx: jy)
    }

    private func runDialogBoxes(_ s: NviryaMacroStep, slot: Int, speed: Double) async {
        let opts = nvClamp(s.opts, 2, 8)
        let boxH = max(1.2, (s.h - s.gap * Double(opts - 1)) / Double(opts))
        let key = s.id
        var chosen: [Int] = []
        switch s.pick {
        case .all:
            chosen = Array(0..<opts)
        case .seq:
            let c = barSeqIdx[key] ?? 0
            chosen = [c % opts]
            barSeqIdx[key] = c + 1
        case .randNr:
            let prev = barLastIdx[key]
            var idx = Int.random(in: 0..<opts)
            if opts > 1 && idx == prev {
                idx = (idx + 1 + Int.random(in: 0..<(opts - 1))) % opts
            }
            barLastIdx[key] = idx
            chosen = [idx]
        case .rand:
            chosen = [Int.random(in: 0..<opts)]
        }
        let padPct = nvClamp(s.pad, 4, 35) / 100.0
        for idx in chosen {
            if Task.isCancelled { break }
            let topY = s.y + Double(idx) * (boxH + s.gap)
            let px = s.w * padPct
            let py = boxH * padPct
            let xMin = s.x + px, xMax = max(xMin, s.x + s.w - px)
            let yMin = topY + py, yMax = max(yMin, topY + boxH - py)
            let tx: Double
            let ty: Double
            if s.gaussDist {
                let cx = (xMin + xMax) * 0.5, rx = (xMax - xMin) * 0.5
                let cy = (yMin + yMax) * 0.5, ry = (yMax - yMin) * 0.5
                tx = nvClamp(cx + nvRandGauss() * rx, xMin, xMax)
                ty = nvClamp(cy + nvRandGauss() * ry, yMin, yMax)
            } else {
                tx = nvRandRange(xMin, xMax)
                ty = nvRandRange(yMin, yMax)
            }
            await tapAt(x: tx, y: ty, hold: s.hold, slot: slot, speed: speed)
        }
    }

    // MARK: Persistence & Session Timer

    private func scheduleSave() {
        saveWorkItem?.cancel()
        let copy = cfg
        let item = DispatchWorkItem {
            if let data = try? JSONEncoder().encode(copy) {
                UserDefaults.standard.set(data, forKey: Self.storageKey)
            }
        }
        saveWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25, execute: item)
    }

    private func startSessionLoop() {
        sessionTimerTask?.cancel()
        sessionTimerTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                guard let self else { break }
                self.updateSessionText()
                if self.isStreamingActive && self.cfg.afkGuard && self.runningMacroIDs.isEmpty && !self.lyre.playing {
                    if Date().timeIntervalSince(self.lastAfkPulse) >= 210 {
                        self.lastAfkPulse = Date()
                        let slot = self.touchEngine.nextSlot()
                        self.touchEngine.send(phase: NativeTouchPhase.down, xPct: 50, yPct: 50, slot: slot, jitterPx: nvRandRange(-6, 6))
                        try? await Task.sleep(nanoseconds: 18_000_000)
                        self.touchEngine.send(phase: NativeTouchPhase.up, xPct: 50, yPct: 50, slot: slot)
                    }
                }
            }
        }
    }

    private func updateSessionText() {
        let limitSec = Double(nvClamp(cfg.sessionLimitMin, 15, 600) * 60)
        let rem = max(0, limitSec - Date().timeIntervalSince(sessionStart))
        let total = Int(ceil(rem))
        let h = total / 3600
        let m = (total % 3600) / 60
        let s = total % 60
        sessionRemainingText = h > 0
            ? String(format: "%d:%02d:%02d", h, m, s)
            : String(format: "%02d:%02d", m, s)
        let remMin = rem / 60.0
        sessionWarningLevel = remMin <= 3 ? 2 : (remMin <= 10 ? 1 : 0)
        if isStreamingActive && cfg.sessionTimer {
            if remMin <= 10 && remMin > 9.5 && !warned10 {
                warned10 = true
                showToast("10 minutes remaining in session", seconds: 3.5)
            } else if remMin <= 5 && remMin > 4.5 && !warned5 {
                warned5 = true
                showToast("5 minutes remaining — save progress!", seconds: 4.0)
            } else if remMin <= 1 && remMin > 0.2 && !warned1 {
                warned1 = true
                showToast("Under 1 minute left in session!", seconds: 5.0)
            }
        }
    }
}
