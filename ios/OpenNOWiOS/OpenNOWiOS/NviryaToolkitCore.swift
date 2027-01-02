import Combine
import CoreGraphics
import CoreImage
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
        "Game Assist": "Hỗ trợ chơi game",
        "Stream": "Luồng",
        "Assist": "Hỗ trợ",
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
        "3-Finger Double-Tap UI": "Chạm đúp 3 ngón ẩn/hiện UI",
        "Session Countdown": "Đếm ngược phiên chơi",
        "Tier Limit": "Thời lượng gói",
        "Reset Timer": "Đặt lại giờ",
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
        "Crosshair Color": "Màu tâm ngắm",
        "Crosshair Opacity": "Độ rõ tâm ngắm",
        "Color Preset": "Bộ lọc màu Studio (24)",
        "Brightness": "Độ sáng",
        "Contrast": "Tương phản",
        "Saturation": "Bão hòa màu",
        "Tint Strength": "Cường độ ám màu",
        "Cinema Vignette": "Làm tối bốn góc",
        "Reset Picture": "Đặt lại màu",
        "Enable Macros": "Bật hệ thống Macro",
        "Human Cadence": "Nhịp bấm tự nhiên",
        "Micro-Break Every": "Nghỉ ngắn mỗi (vòng)",
        "Edge-Snap Buttons": "Hít nút vào mép",
        "Auto-Fade Idle": "Tự mờ khi nhàn rỗi",
        "Edit Layout": "Sửa vị trí",
        "Stop All": "Dừng tất cả",
        "Add Macro": "Thêm Macro",
        "Reset Defaults": "Khôi phục mặc định",
        "Steps": "Các bước",
        "Add Step": "Thêm bước",
        "Duplicate": "Nhân bản",
        "Delete": "Xóa",
        "Mode": "Chế độ",
        "Interval": "Chu kỳ",
        "Loops (0 = ∞)": "Lặp (0 = ∞)",
        "Music Bar": "Thanh nhạc",
        "Calibrate Grid": "Căn lưới 21 phím",
        "Paste Sheet": "Dán Sheet nhạc",
        "Play Style": "Phong cách gảy đàn",
        "Queue Mode": "Chế độ phát tiếp",
        "Speed": "Tốc độ phát",
        "Transpose": "Dịch tông (Bán cung)",
        "Auto-Fit Key": "Tự dò tông",
        "Advanced Humanizer": "Tinh chỉnh Humanizer",
        "Timing Jitter": "Độ lệch nhịp (ms)",
        "Rubato Sway": "Độ ngân Rubato",
        "Chord Spread": "Rải hợp âm (ms)",
        "Hand Drift": "Độ xê dịch tay (px)",
        "Two-Thumb Cap": "Giới hạn 2 ngón cái",
        "Breath Pause": "Nghỉ lấy hơi đổi hàng",
        "Slip Mode": "Kiểu gảy trượt",
        "Slip Rate": "Tỉ lệ trượt (%)",
        "Touch Mode": "Kiểu nhấn phím",
        "Sharp Notes": "Xử lý nốt thăng (#)",
        "Row Order": "Thứ tự hàng phím",
        "Sync Cloud": "Đồng bộ Cloud",
        "Search songs...": "Tìm bài hát...",
        "Done": "Xong",
        "Reset Grid": "Đặt lại lưới",
        "Backup JSON": "Sao lưu JSON",
        "Copy Config": "Chép JSON",
        "Import Config": "Nhập JSON",
        "UI Hidden (3-finger double-tap to show)": "Đã ẩn UI (chạm đúp 3 ngón để hiện)",
        "Menu Hidden (Macros kept · 3-finger double-tap)": "Đã ẩn Menu (giữ Macro · chạm đúp 3 ngón)",
        "UI Shown": "Đã hiện UI",
        "Keep Macros When UI Hidden": "Giữ nút Macro khi ẩn Menu",
        "Hide UI When Capturing": "Ẩn Menu & nút khi chụp/quay",
        "Clean Capture Mode": "Chế độ chụp/quay sạch",
        "Presets": "Mẫu sẵn",
        "From Preset": "Từ mẫu",
        "All": "Tất cả",
        "This Game": "Game này",
        "Scope": "Phạm vi",
        "Button Size": "Cỡ nút",
        "Opacity": "Độ mờ",
        "Shape": "Hình dạng",
        "Color": "Màu sắc",
        "Hotkey": "Phím tắt tay cầm",
        "Auto-Stop (min)": "Tự dừng (phút)",
        "Test Run": "Chạy thử",
        "Export JSON": "Xuất JSON",
        "Import Macro": "Nhập Macro",
        "Record": "Ghi",
        "Stop Rec": "Dừng ghi",
        "Undo": "Hoàn tác",
        "Redo": "Làm lại",
        "Point": "Điểm",
        "Box": "Vùng",
        "Safe Record": "Ghi an toàn",
        "Pass-through Record": "Vừa chơi vừa ghi",
        "Import": "Nhập",
        "Stop": "Dừng",
        "Grid": "Lưới",
        "Step": "Bước",
        "New Macro": "Thêm Macro",
        "Duplicate Macro": "Nhân bản Macro",
        "Delete Macro": "Xóa Macro",
        "Recording": "Đang ghi",
        "Size": "Cỡ",
        "Alpha": "Mờ",
        "Hold": "Nhấn",
        "Dur": "Giữ",
        "Wait": "Chờ",
        "Opts": "Ô",
        "Cnt": "Lần",
        "Rep": "Lặp",
        "Tap, Hold or Swipe anywhere": "Chạm, Giữ hoặc Vuốt trên màn hình",
        "HUD & Aim": "HUD & Ngắm",
        "Screen": "Màn hình",
        "Screenshot": "Chụp ảnh",
        "Macro": "Macro",
        "Recorder": "Ghi thao tác",
        "Tips": "Hướng dẫn",
        "HUD Telemetry": "HUD thông số 3 đồ thị",
        "HUD Mode": "Chế độ HUD",
        "HUD Corner": "Góc neo HUD",
        "HUD Opacity": "Độ rõ HUD",
        "UI Scale": "Tỉ lệ giao diện",
        "Button Scale": "Tỉ lệ nút Macro",
        "Battery Saver": "Tiết kiệm pin (Eco)",
        "Auto Eco Guard": "Tự giảm tải nhiệt/FPS",
        "Keep Screen Awake": "Giữ sáng màn hình",
        "Silent Mode": "Chế độ im lặng (nghe nhạc nền)",
        "Audio Boost": "Khuếch đại âm lượng",
        "Anti-Clip Limiter": "Chống rè âm thanh",
        "Audio EQ": "Cân bằng âm (EQ)",
        "Latency Mode": "Chế độ độ trễ",
        "Freeze Guard": "Tự hồi phục khi đơ (>3s)",
        "Recover Stream": "Hồi phục luồng",
        "Hold to Compare": "Giữ để so sánh gốc",
        "Color Tint": "Ám màu (14)",
        "Hue": "Sắc độ (Hue)",
        "Sepia": "Cổ điển (Sepia)",
        "Grayscale": "Đen trắng",
        "Live Sharpen": "Làm nét (CAS)",
        "Sharpen Eco": "Làm nét tiết kiệm",
        "Save Preset": "Lưu bộ lọc",
        "User Presets": "Bộ lọc đã lưu",
        "View Zoom": "Phóng to khung hình",
        "Pan X": "Dịch ngang X",
        "Pan Y": "Dịch dọc Y",
        "Reset View": "Đặt lại góc nhìn",
        "Floating Camera": "Nút chụp nổi",
        "Capture Now": "Chụp ngay",
        "Shot Scale": "Độ phân giải (2K)",
        "Shot Sharpness": "Độ nét ảnh chụp",
        "Bake Filters": "Gắn bộ lọc màu",
        "Format": "Định dạng",
        "Clean UI Shot": "Ẩn UI khi chụp",
        "Free Drag Buttons": "Kéo nút tự do",
        "Auto-Arrange": "Tự xếp chống đè",
        "Macro Ripples": "Hiệu ứng gợn sóng",
        "Pixel Guard": "Tự dừng khi màn đen (beta)",
        "Pause on Touch": "Tạm dừng khi chạm",
        "Pause Radius": "Bán kính tạm dừng",
        "Resume Delay": "Chờ chạy lại (ms)",
        "Global Max Min": "Giới hạn tối đa (phút)",
        "Chain Next": "Nối tiếp Macro",
        "Start Delay": "Độ trễ đầu (ms)",
        "Show Label": "Hiện nhãn nút",
        "Game Profile": "Hồ sơ game",
        "1:1 Recorder": "Ghi 1:1 (Giữ thực)",
        "Templates": "Thư viện mẫu",
        "Save Template": "Lưu thành mẫu",
        "Create Button": "Tạo nút Macro",
        "Import JSON File": "Nhập file .json",
        "Stealth Dot": "Thu gọn chấm nhỏ",
        "Crosshair X": "Lệch tâm X (%)",
        "Crosshair Y": "Lệch tâm Y (%)",
        "Quick Macros": "Macro nhanh",
        "Export Backup": "Sao lưu toàn bộ",
        "Import Backup": "Khôi phục JSON",
        "Share": "Chia sẻ",
        "No matching tips": "Không có hướng dẫn phù hợp",
        "Save": "Lưu",
        "Close": "Đóng",
        "Reset": "Đặt lại",
        "Countdown": "Đếm ngược"
    ]

    private static let zh: [String: String] = [
        "Game Assist": "游戏辅助",
        "Stream": "串流",
        "Assist": "辅助",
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
        "3-Finger Double-Tap UI": "三指双击显隐界面",
        "Session Countdown": "会话倒计时",
        "Tier Limit": "套餐时长",
        "Reset Timer": "重置计时",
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
        "Crosshair Color": "准星颜色",
        "Crosshair Opacity": "准星透明度",
        "Color Preset": "24 款色彩滤镜",
        "Brightness": "亮度",
        "Contrast": "对比度",
        "Saturation": "饱和度",
        "Tint Strength": "色调强度",
        "Cinema Vignette": "电影暗角",
        "Reset Picture": "重置画面",
        "Enable Macros": "启用连点宏",
        "Human Cadence": "拟人节奏波动",
        "Micro-Break Every": "短停顿间隔(轮)",
        "Edge-Snap Buttons": "按钮贴边吸附",
        "Auto-Fade Idle": "闲置自动变淡",
        "Edit Layout": "调整布局",
        "Stop All": "全部停止",
        "Add Macro": "新建宏",
        "Reset Defaults": "恢复默认",
        "Steps": "步骤",
        "Add Step": "添加步骤",
        "Duplicate": "复制",
        "Delete": "删除",
        "Mode": "模式",
        "Interval": "间隔",
        "Loops (0 = ∞)": "循环 (0 = ∞)",
        "Music Bar": "悬浮音乐条",
        "Calibrate Grid": "校准 21 键网格",
        "Paste Sheet": "粘贴乐谱",
        "Play Style": "拟人演奏风格",
        "Queue Mode": "列表循环模式",
        "Speed": "播放倍速",
        "Transpose": "移调（半音）",
        "Auto-Fit Key": "智能定调",
        "Advanced Humanizer": "高级拟人参数",
        "Timing Jitter": "节奏抖动 (ms)",
        "Rubato Sway": "弹性速度 Rubato",
        "Chord Spread": "和弦琶音 (ms)",
        "Hand Drift": "落点漂移 (px)",
        "Two-Thumb Cap": "双拇指限制",
        "Breath Pause": "跨行换气停顿",
        "Slip Mode": "失误模拟",
        "Slip Rate": "失误率 (%)",
        "Touch Mode": "按键方式",
        "Sharp Notes": "升半音处理",
        "Row Order": "键位行序",
        "Sync Cloud": "同步云端曲库",
        "Search songs...": "搜索曲目...",
        "Done": "完成",
        "Reset Grid": "重置网格",
        "Backup JSON": "配置备份",
        "Copy Config": "复制 JSON",
        "Import Config": "导入 JSON",
        "UI Hidden (3-finger double-tap to show)": "界面已隐藏（三指双击显示）",
        "Menu Hidden (Macros kept · 3-finger double-tap)": "菜单已隐藏（保留宏 · 三指双击显示）",
        "UI Shown": "界面已显示",
        "Keep Macros When UI Hidden": "隐藏菜单时保留宏按钮",
        "Hide UI When Capturing": "录屏/截图时隐藏界面与按钮",
        "Clean Capture Mode": "纯净录屏/截图模式",
        "Presets": "预设模板",
        "From Preset": "从模板新建",
        "All": "全部",
        "This Game": "当前游戏",
        "Scope": "作用域",
        "Button Size": "按钮大小",
        "Opacity": "透明度",
        "Shape": "形状",
        "Color": "颜色",
        "Hotkey": "手柄快捷键",
        "Auto-Stop (min)": "自动停止(分钟)",
        "Test Run": "试运行",
        "Export JSON": "导出 JSON",
        "Import Macro": "导入宏",
        "Record": "录制",
        "Stop Rec": "停止录制",
        "Undo": "撤销",
        "Redo": "重做",
        "Point": "点",
        "Box": "区域",
        "Safe Record": "安全录制",
        "Pass-through Record": "穿透录制",
        "Import": "导入",
        "Stop": "停止",
        "Grid": "网格",
        "Step": "步骤",
        "New Macro": "新建宏",
        "Duplicate Macro": "复制宏",
        "Delete Macro": "删除宏",
        "Recording": "录制中",
        "Size": "大小",
        "Alpha": "透明",
        "Hold": "按住",
        "Dur": "时长",
        "Wait": "等待",
        "Opts": "选项",
        "Cnt": "次数",
        "Rep": "重复",
        "Tap, Hold or Swipe anywhere": "点击、长按或滑动录制步骤",
        "HUD & Aim": "监控与瞄准",
        "Screen": "屏幕缩放",
        "Screenshot": "2K 截图",
        "Macro": "宏设置",
        "Recorder": "1:1 录制",
        "Tips": "使用说明",
        "HUD Telemetry": "三图实时监控 HUD",
        "HUD Mode": "HUD 模式",
        "HUD Corner": "HUD 停靠角落",
        "HUD Opacity": "HUD 透明度",
        "UI Scale": "界面缩放",
        "Button Scale": "宏按钮缩放",
        "Battery Saver": "省电模式 (Eco)",
        "Auto Eco Guard": "自动温控/低帧省电",
        "Keep Screen Awake": "保持屏幕常亮",
        "Silent Mode": "静音模式（保留后台音乐）",
        "Audio Boost": "音量增益",
        "Anti-Clip Limiter": "防爆音限幅",
        "Audio EQ": "均衡器 (EQ)",
        "Latency Mode": "串流延迟模式",
        "Freeze Guard": "卡顿自动恢复 (>3秒)",
        "Recover Stream": "立即恢复画面",
        "Hold to Compare": "按住对比原图",
        "Color Tint": "14 款色调",
        "Hue": "色相",
        "Sepia": "复古暖褐",
        "Grayscale": "灰度",
        "Live Sharpen": "实时锐化",
        "Sharpen Eco": "轻量锐化",
        "Save Preset": "保存预设",
        "User Presets": "自定义预设",
        "View Zoom": "画面缩放",
        "Pan X": "水平偏移 X",
        "Pan Y": "垂直偏移 Y",
        "Reset View": "重置画面",
        "Floating Camera": "悬浮截图键",
        "Capture Now": "立即截图",
        "Shot Scale": "输出倍率 (2K)",
        "Shot Sharpness": "截图锐化",
        "Bake Filters": "保留色彩滤镜",
        "Format": "图片格式",
        "Clean UI Shot": "纯净无界面截图",
        "Free Drag Buttons": "自由拖动按钮",
        "Auto-Arrange": "自动防重叠排列",
        "Macro Ripples": "点击波纹特效",
        "Pixel Guard": "黑屏自动停止 (beta)",
        "Pause on Touch": "触控时暂停",
        "Pause Radius": "暂停半径",
        "Resume Delay": "恢复延迟 (ms)",
        "Global Max Min": "全局最长运行 (分钟)",
        "Chain Next": "串联下一宏",
        "Start Delay": "启动延迟 (ms)",
        "Show Label": "显示标签",
        "Game Profile": "游戏配置",
        "1:1 Recorder": "1:1 实时按住录制",
        "Templates": "模板库",
        "Save Template": "保存模板",
        "Create Button": "生成宏按钮",
        "Import JSON File": "导入 .json 文件",
        "Stealth Dot": "隐藏为小圆点",
        "Crosshair X": "准星 X 偏移 (%)",
        "Crosshair Y": "准星 Y 偏移 (%)",
        "Quick Macros": "快捷宏",
        "Export Backup": "导出完整备份",
        "Import Backup": "恢复备份 JSON",
        "Share": "分享",
        "No matching tips": "暂无相关说明",
        "Save": "保存",
        "Close": "关闭",
        "Reset": "重置",
        "Countdown": "倒计时"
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

// MARK: - Studio Filter Presets (All 24 Presets from v4.7.js)

struct NviryaFilterPreset: Identifiable, Hashable {
    let id: String
    let name: String
    let contrast: Double
    let saturation: Double
    let brightness: Double // SwiftUI brightness offset (-0.5...0.5)
    let hueDeg: Double
    let grayscale: Double
    let tintHex: UInt32?
    let tintAlpha: Double
    let vignette: Double
}

enum NviryaFilters {
    static let all: [NviryaFilterPreset] = [
        .init(id: "off", name: "Off (Original)", contrast: 1.0, saturation: 1.0, brightness: 0.0, hueDeg: 0, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0),
        .init(id: "genshin_vivid", name: "Anime Vivid Pro (Genshin/HSR)", contrast: 1.14, saturation: 1.38, brightness: 0.04, hueDeg: -2, grayscale: 0, tintHex: 0xFF963C, tintAlpha: 0.05, vignette: 0.08),
        .init(id: "wuwa_crisp", name: "Wuthering Crisp HDR (WuWa)", contrast: 1.24, saturation: 1.26, brightness: 0.02, hueDeg: -4, grayscale: 0, tintHex: 0xA5E1FF, tintAlpha: 0.06, vignette: 0.14),
        .init(id: "rtx_hdr", name: "NVIDIA RTX Vibrance HDR", contrast: 1.20, saturation: 1.42, brightness: 0.03, hueDeg: 0, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0.10),
        .init(id: "oled_pop", name: "OLED Super Pop (Deep Black)", contrast: 1.28, saturation: 1.48, brightness: -0.01, hueDeg: 0, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0.15),
        .init(id: "golden_hour", name: "Golden Hour Sunset", contrast: 1.10, saturation: 1.28, brightness: 0.03, hueDeg: -5, grayscale: 0, tintHex: 0xFFC855, tintAlpha: 0.14, vignette: 0.15),
        .init(id: "sakura_bloom", name: "Inazuma Sakura Bloom", contrast: 1.06, saturation: 1.24, brightness: 0.05, hueDeg: 6, grayscale: 0, tintHex: 0xFF91C3, tintAlpha: 0.13, vignette: 0.12),
        .init(id: "fontaine_aqua", name: "Fontaine Crystal Aqua", contrast: 1.12, saturation: 1.30, brightness: 0.04, hueDeg: -6, grayscale: 0, tintHex: 0x46D7FF, tintAlpha: 0.10, vignette: 0.08),
        .init(id: "cyber_edgerunner", name: "Cyberpunk Neon (Teal/Pink)", contrast: 1.25, saturation: 1.52, brightness: 0.01, hueDeg: 8, grayscale: 0, tintHex: 0xBE5AFF, tintAlpha: 0.12, vignette: 0.22),
        .init(id: "wukong_myth", name: "Dark Myth Cinema (Wukong)", contrast: 1.26, saturation: 0.92, brightness: -0.02, hueDeg: 0, grayscale: 0, tintHex: 0x46CD87, tintAlpha: 0.08, vignette: 0.28),
        .init(id: "fps_compet", name: "FPS Spotter (Shadow Boost)", contrast: 1.16, saturation: 1.36, brightness: 0.14, hueDeg: 0, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0.0),
        .init(id: "night_vision", name: "Night Cave Explorer", contrast: 0.94, saturation: 1.12, brightness: 0.20, hueDeg: 0, grayscale: 0, tintHex: 0xA5E1FF, tintAlpha: 0.06, vignette: 0.0),
        .init(id: "kodak_gold", name: "Kodak Gold 200 Film", contrast: 1.08, saturation: 1.18, brightness: 0.02, hueDeg: 0, grayscale: 0, tintHex: 0xFFC855, tintAlpha: 0.10, vignette: 0.18),
        .init(id: "fuji_velvia", name: "Fujifilm Velvia 50 (Lush)", contrast: 1.18, saturation: 1.50, brightness: 0.01, hueDeg: -2, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0.12),
        .init(id: "cinema_imax", name: "IMAX Teal & Orange", contrast: 1.22, saturation: 1.08, brightness: 0.0, hueDeg: -4, grayscale: 0, tintHex: 0x37B9CD, tintAlpha: 0.10, vignette: 0.26),
        .init(id: "ghibli_warm", name: "Studio Ghibli Painterly", contrast: 1.04, saturation: 1.32, brightness: 0.05, hueDeg: 0, grayscale: 0, tintHex: 0xFFAF5F, tintAlpha: 0.09, vignette: 0.05),
        .init(id: "pastel_dream", name: "Soft Pastel Dream", contrast: 0.88, saturation: 0.94, brightness: 0.08, hueDeg: 0, grayscale: 0, tintHex: 0xFF91C3, tintAlpha: 0.10, vignette: 0.06),
        .init(id: "arctic_frost", name: "Dragonspine Frost", contrast: 1.16, saturation: 1.10, brightness: 0.05, hueDeg: 4, grayscale: 0, tintHex: 0xA5E1FF, tintAlpha: 0.12, vignette: 0.10),
        .init(id: "blood_moon", name: "Crimson Abyss", contrast: 1.24, saturation: 1.20, brightness: -0.02, hueDeg: -8, grayscale: 0, tintHex: 0xF54655, tintAlpha: 0.14, vignette: 0.30),
        .init(id: "eye_comfort", name: "Eye Comfort (Warm Night)", contrast: 0.96, saturation: 0.95, brightness: -0.02, hueDeg: 0, grayscale: 0, tintHex: 0xFFAF5F, tintAlpha: 0.15, vignette: 0.0),
        .init(id: "manga_ink", name: "High-Contrast Manga Ink", contrast: 1.38, saturation: 0.0, brightness: 0.03, hueDeg: 0, grayscale: 1.0, tintHex: nil, tintAlpha: 0, vignette: 0.25),
        .init(id: "noir_detective", name: "Classic Silver Noir", contrast: 1.22, saturation: 0.0, brightness: -0.02, hueDeg: 0, grayscale: 1.0, tintHex: nil, tintAlpha: 0, vignette: 0.35),
        .init(id: "retro_crt", name: "90s Retro Arcade", contrast: 1.12, saturation: 1.15, brightness: 0.02, hueDeg: 0, grayscale: 0, tintHex: 0x9B6BFF, tintAlpha: 0.09, vignette: 0.22),
        .init(id: "vivid", name: "Balanced Everyday Vivid", contrast: 1.12, saturation: 1.24, brightness: 0.02, hueDeg: 0, grayscale: 0, tintHex: nil, tintAlpha: 0, vignette: 0.0)
    ]

    static func color(hex: UInt32?) -> Color {
        guard let hex else { return .clear }
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        return Color(red: r, green: g, blue: b)
    }

    static let crosshairSwatches: [(String, UInt32)] = [
        ("Blue", 0x007AFF),
        ("Green", 0x30D158),
        ("Red", 0xFF453A),
        ("Amber", 0xFFD60A),
        ("Cyan", 0x64D2FF),
        ("White", 0xFFFFFF)
    ]

    static let namedTints: [(id: String, name: String, hex: UInt32?)] = [
        ("", "None", nil),
        ("warm_gold", "Warm Gold", 0xFFC855),
        ("amber_sunset", "Amber Sunset", 0xFF963C),
        ("sakura_pink", "Sakura Pink", 0xFF91C3),
        ("pastel_rose", "Pastel Rose", 0xFFAEC9),
        ("crimson_mist", "Crimson Mist", 0xF54655),
        ("aqua_crystal", "Aqua Crystal", 0x46D7FF),
        ("arctic_ice", "Arctic Ice", 0xA5E1FF),
        ("teal_cinema", "Teal Cinema", 0x37B9CD),
        ("emerald_jade", "Emerald Jade", 0x46CD87),
        ("eye_amber", "Eye Comfort", 0xFFAF5F),
        ("neon_violet", "Neon Violet", 0xBE5AFF),
        ("crt_purple", "Retro Purple", 0x9B6BFF),
        ("moon_silver", "Moon Silver", 0xC8D8F0)
    ]

    static func tintHex(for id: String) -> UInt32? {
        namedTints.first(where: { $0.id == id })?.hex
    }
}

struct NviryaUserFilterPreset: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var name: String
    var contrast: Double = 1.0
    var saturation: Double = 1.0
    var brightness: Double = 0.0
    var hueDeg: Double = 0.0
    var sepia: Double = 0.0
    var grayscale: Double = 0.0
    var tintId: String = ""
    var tintAlpha: Double = 0.0
    var vignette: Double = 0.0
    var sharpen: Double = 0.0
}

// MARK: - 1:1 Active-Hold Raw Event & Separate Template Library

struct NviryaRawEvent: Codable, Equatable {
    var t: Double      // ms since recording start
    var phase: UInt8   // 0 down, 1 move, 2 up, 3 cancel
    var x: Double      // 0..100 %
    var y: Double      // 0..100 %
    var slot: Int = 0
}

struct NviryaMacroTemplate: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var name: String = "Template"
    var gameProfile: String = "all"
    var createdAt: Double = Date().timeIntervalSince1970
    var durationMs: Double = 0
    var ev: [NviryaRawEvent] = []
}

struct NviryaMacroRipple: Identifiable, Equatable {
    let id: UUID = UUID()
    let xPct: Double
    let yPct: Double
    let colorHex: UInt32
    let createdAt: Double
}

struct NviryaTipItem: Identifiable {
    let id: String
    let group: String
    let titleEN: String
    let titleVI: String
    let titleZH: String
    let bodyEN: String
    let bodyVI: String
    let bodyZH: String

    func title(_ lang: NviryaLang) -> String {
        switch lang.resolved {
        case .vi: return titleVI
        case .zh: return titleZH
        default: return titleEN
        }
    }
    func body(_ lang: NviryaLang) -> String {
        switch lang.resolved {
        case .vi: return bodyVI
        case .zh: return bodyZH
        default: return bodyEN
        }
    }
}

enum NviryaTips {
    static let all: [NviryaTipItem] = [
        .init(id: "g_quick", group: "general", titleEN: "Quick Modes & Quick Ball", titleVI: "Chế độ nhanh & Nút cầu nổi", titleZH: "快捷模式与悬浮球",
              bodyEN: "Tap Quick Ball to open Assist, double-tap to unstick touch, or long-press for Quick Macros drawer.",
              bodyVI: "Chạm nút cầu để mở Hỗ trợ, chạm đúp để gỡ kẹt cảm ứng, nhấn giữ để mở ngăn Macro nhanh.",
              bodyZH: "单击悬浮球打开菜单，双击释放卡死触控，长按弹出快捷宏抽屉。"),
        .init(id: "g_eco", group: "general", titleEN: "Battery Saver & Auto Eco", titleVI: "Tiết kiệm pin & Tự giảm tải", titleZH: "省电与自动温控",
              bodyEN: "Auto Eco steps through 3 levels if FPS drops (<26/<22/<16) or battery ≤20%, pausing blur and ripple effects.",
              bodyVI: "Tự giảm tải có 3 mức khi FPS tụt (<26/<22/<16) hoặc pin ≤20%, tự tắt hiệu ứng mờ và gợn sóng.",
              bodyZH: "当帧率低于 26/22/16 或电量 ≤20% 时自动切换 3 级省电，减少特效开销。"),
        .init(id: "g_audio", group: "general", titleEN: "Silent Mode, Boost & EQ", titleVI: "Im lặng, Khuếch đại & EQ", titleZH: "静音、增益与均衡器",
              bodyEN: "Silent mode mixes game audio at 0% so YouTube/music keep playing. EQ/Limiter nodes stay detached when flat & 1.0x (0% DSP CPU).",
              bodyVI: "Chế độ im lặng tắt tiếng game để nghe nhạc nền. Khi để Flat và 1.0x, DSP được ngắt hoàn toàn (0% CPU).",
              bodyZH: "静音模式允许后台音乐继续播放；Flat 且 1.0x 时完全卸载 DSP 节点（零额外占用）。"),
        .init(id: "g_latency", group: "general", titleEN: "Latency Mode & Freeze Guard", titleVI: "Độ trễ & Chống đơ khung hình", titleZH: "延迟模式与卡顿恢复",
              bodyEN: "Freeze Guard watches decoded frames; if stalled >3s it requests a recovery keyframe automatically. You can also tap Recover Stream manually.",
              bodyVI: "Chống đơ theo dõi khung hình giải mã; nếu đứng >3s sẽ tự yêu cầu keyframe khôi phục hoặc bấm Hồi phục luồng.",
              bodyZH: "卡顿保护监控解码帧数，停滞超过 3 秒自动请求关键帧恢复，也可手动点击恢复。"),
        .init(id: "h_hud", group: "hud", titleEN: "3-Graph Telemetry HUD", titleVI: "HUD 3 đồ thị trực tiếp", titleZH: "三图监控 HUD",
              bodyEN: "Shows FPS, PING and LAG sparklines. Drag anywhere to snap to 4 corners, or tap the HUD to cycle graphs/full/mini. Amber border flags spikes.",
              bodyVI: "Hiển thị đồ thị FPS, PING, LAG. Kéo để neo 4 góc, chạm để đổi chế độ graphs/full/mini. Viền vàng báo giật/mất gói.",
              bodyZH: "实时显示 FPS/PING/LAG 曲线，拖动吸附四角，点击切换三种模式，黄框提示波动。"),
        .init(id: "h_aim", group: "hud", titleEN: "Crosshair Offset & Gyro Aim", titleVI: "Lệch tâm & Ngắm Gyro", titleZH: "准星偏移与陀螺仪",
              bodyEN: "Shift crosshair X/Y for third-person games. Gyro uses CoreMotion rotation with smoothing, deadzone, invert Y and soft edge re-center.",
              bodyVI: "Chỉnh X/Y cho game góc nhìn thứ 3. Gyro dùng cảm biến CoreMotion có vùng chết, làm mượt và tự đưa tay về giữa.",
              bodyZH: "可微调准星 X/Y 偏移；陀螺仪支持平滑、死区、Y 轴反转和边缘自动回中。"),
        .init(id: "p_fx", group: "picture", titleEN: "Filters, Compare & Presets", titleVI: "Bộ lọc, So sánh & Preset riêng", titleZH: "滤镜、对比与预设",
              bodyEN: "Use 24 studio presets plus 14 tints, hue/sepia/grayscale/vignette and sharpening. Hold 'Compare' to preview the raw feed. Everything bypasses GPU when Off.",
              bodyVI: "24 bộ lọc, 14 tông màu, hue/sepia/làm nét. Giữ nút 'So sánh' để xem hình gốc. Khi tắt sẽ bỏ qua hoàn toàn xử lý GPU.",
              bodyZH: "支持 24 款滤镜、14 种色调与锐化；按住对比原图；关闭时零 GPU 额外开销。"),
        .init(id: "sc_zoom", group: "screen", titleEN: "View Zoom & Pan", titleVI: "Phóng to & Dịch khung hình", titleZH: "画面缩放与平移",
              bodyEN: "Zoom up to 2.0x and pan X/Y locally without changing the WebRTC stream resolution. Great for reading small text or ultrawide cropping.",
              bodyVI: "Phóng to tới 2.0x và dịch X/Y tại chỗ không làm đổi độ phân giải luồng gốc.",
              bodyZH: "本地缩放最高 2.0x 与平移，不改变原始串流分辨率。"),
        .init(id: "sh_2k", group: "screenshot", titleEN: "2K Screenshot Studio", titleVI: "Chụp ảnh Studio 2K", titleZH: "2K 截图工作室",
              bodyEN: "Captures up to 2560px with optional filter baking and CoreImage unsharp clarifier. Clean UI temporarily hides overlays before saving or sharing.",
              bodyVI: "Chụp tối đa 2560px kèm gắn bộ lọc màu và làm nét. Chế độ chụp sạch tạm ẩn mọi nút trước khi lưu hoặc chia sẻ.",
              bodyZH: "最高输出 2560px，可选叠加滤镜与锐化，纯净模式会在截图前自动隐藏界面。"),
        .init(id: "m_chain", group: "macro", titleEN: "Chains, Pause & Auto-Arrange", titleVI: "Nối chuỗi, Tạm dừng & Tự xếp", titleZH: "串联、暂停与自动排列",
              bodyEN: "Macros can chain to another macro via chainId after delayMs. Pause-on-touch pauses near or on any finger tap. Pixel Guard stops on black fadeouts.",
              bodyVI: "Macro có thể tự chạy tiếp Macro khác bằng chainId. Tạm dừng khi chạm giúp bạn giành lại điều khiển tức thì. Tự xếp chống đè nút.",
              bodyZH: "支持宏串联、触控自动暂停、防重叠自动排列及黑屏自动停止保护。"),
        .init(id: "r_1to1", group: "recorder", titleEN: "1:1 Active-Hold Recorder", titleVI: "Ghi 1:1 Giữ thực tế", titleZH: "1:1 实时按住录制",
              bodyEN: "Records exact touch down/move/up timings with 30Hz hold keepalives into a separate template file so your main settings stay fast.",
              bodyVI: "Ghi chính xác từng khoảnh khắc nhấn/giữ/vuốt (keepalive 30Hz) và lưu file mẫu riêng để không làm chậm cài đặt chính.",
              bodyZH: "以 30Hz 保活精准录制按下/滑动/抬起轨迹，单独存储于模板文件避免拖慢配置。"),
        .init(id: "l_studio", group: "lyre", titleEN: "Auto Lyre Studio", titleVI: "Phòng thu Đàn Lyre", titleZH: "风物之诗琴工作室",
              bodyEN: "21-key live visualizer highlights played (emerald) and slipped (amber) keys. Supports UTF-8/UTF-16 JSON import, -10s/+10s seek, 3s countdown and 80% prefetch.",
              bodyVI: "Bàn phím 21 nút nháy xanh (nốt chuẩn) / vàng (nốt trượt). Hỗ trợ nhập JSON UTF-8/16, tua -10s/+10s, đếm ngược 3s và tải trước ở 80%.",
              bodyZH: "21 键实时亮灯（绿色正常/黄色滑音），支持 UTF-8/16 JSON 导入、快进退、3 秒倒计时与预加载。")
    ]
}

// MARK: - Macro Models

enum NviryaMacroMode: String, Codable, CaseIterable {
    case toggle, hold, once
}

enum NviryaStepType: String, Codable, CaseIterable {
    case tap, hold, burst, multi, circle, elastic, bar, zone, swipe, wait

    var label: String {
        switch self {
        case .tap: return "Tap"
        case .hold: return "Hold"
        case .burst: return "Burst Tap"
        case .multi: return "Multi-Point"
        case .circle: return "Circle Drag"
        case .elastic: return "Elastic Swipe"
        case .bar: return "Dialog Boxes"
        case .zone: return "Grid Zone"
        case .swipe: return "Swipe"
        case .wait: return "Wait"
        }
    }
}

enum NviryaBarPick: String, Codable, CaseIterable {
    case randNr = "rand_nr"
    case rand = "rand"
    case seq = "seq"
    case all = "all"

    var label: String {
        switch self {
        case .randNr: return "Random (No Repeat)"
        case .rand: return "Random"
        case .seq: return "Sequential"
        case .all: return "Tap All"
        }
    }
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
    var delayMs: Double = 0
    var chainId: String = ""
    var showLabel: Bool = true
    var gameProfile: String = "all"
    var templateId: String = ""
    var btnX: Double = 93
    var btnY: Double = 26
    var btnSize: Double = 44
    var btnOpacity: Double = 0.88
    var btnColorHex: UInt32 = 0x22D37D
    var btnShape: String = "rounded" // circle | rounded | pill
    var btnIcon: String = ""
    var hotkey: String = ""
    var gameScope: String = "global"
    var autoStopMin: Int = 0
    var lockedPos: Bool = true
    var schemaVersion: Int = 3
    var steps: [NviryaMacroStep] = []

    static let profileOptions: [(String, String)] = [
        ("all", "All"),
        ("genshin", "Genshin"),
        ("wuwa", "WuWa"),
        ("hsr", "HSR"),
        ("fps", "FPS"),
        ("custom", "Custom")
    ]

    static let colorSwatches: [(String, UInt32)] = [
        ("Emerald", 0x22D37D),
        ("Blue", 0x0A84FF),
        ("Amber", 0xFFB020),
        ("Red", 0xFF453A),
        ("Cyan", 0x32D7FF),
        ("Purple", 0xBF5AF2)
    ]

    static let shapeOptions: [(String, String)] = [
        ("circle", "Circle"),
        ("rounded", "Rounded"),
        ("pill", "Pill")
    ]

    static let hotkeyOptions: [(String, String)] = [
        ("", "None"),
        ("L3+R3", "L3 + R3"),
        ("LB+A", "LB + A"),
        ("RB+A", "RB + A"),
        ("LB+X", "LB + X"),
        ("RB+X", "RB + X"),
        ("LB+Y", "LB + Y"),
        ("RB+Y", "RB + Y"),
        ("HOLD:SELECT", "Hold Select"),
        ("BACK1", "Back Button 1"),
        ("BACK2", "Back Button 2")
    ]

    private enum CodingKeys: String, CodingKey {
        case id, name, on, mode, interval, loops, speed, delayMs, chainId
        case showLabel, gameProfile, templateId, btnX, btnY
        case btnSize, btnOpacity, btnColorHex, btnShape, btnIcon, hotkey
        case gameScope, autoStopMin, lockedPos, schemaVersion, steps
    }

    init(
        id: String = UUID().uuidString,
        name: String = "Macro",
        on: Bool = true,
        mode: NviryaMacroMode = .toggle,
        interval: Double = 40,
        loops: Int = 0,
        speed: Double = 1.0,
        delayMs: Double = 0,
        chainId: String = "",
        showLabel: Bool = true,
        gameProfile: String = "all",
        templateId: String = "",
        btnX: Double = 93,
        btnY: Double = 26,
        btnSize: Double = 44,
        btnOpacity: Double = 0.88,
        btnColorHex: UInt32 = 0x22D37D,
        btnShape: String = "rounded",
        btnIcon: String = "",
        hotkey: String = "",
        gameScope: String = "global",
        autoStopMin: Int = 0,
        lockedPos: Bool = true,
        schemaVersion: Int = 3,
        steps: [NviryaMacroStep] = []
    ) {
        self.id = id
        self.name = name
        self.on = on
        self.mode = mode
        self.interval = interval
        self.loops = loops
        self.speed = speed
        self.delayMs = delayMs
        self.chainId = chainId
        self.showLabel = showLabel
        self.gameProfile = gameProfile
        self.templateId = templateId
        self.btnX = btnX
        self.btnY = btnY
        self.btnSize = btnSize
        self.btnOpacity = btnOpacity
        self.btnColorHex = btnColorHex
        self.btnShape = btnShape
        self.btnIcon = btnIcon
        self.hotkey = hotkey
        self.gameScope = gameScope
        self.autoStopMin = autoStopMin
        self.lockedPos = lockedPos
        self.schemaVersion = schemaVersion
        self.steps = steps
    }

    init(from decoder: Decoder) throws {
        self.init()
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decodeIfPresent(String.self, forKey: .id) ?? id
        name = try c.decodeIfPresent(String.self, forKey: .name) ?? name
        on = try c.decodeIfPresent(Bool.self, forKey: .on) ?? on
        mode = try c.decodeIfPresent(NviryaMacroMode.self, forKey: .mode) ?? mode
        interval = try c.decodeIfPresent(Double.self, forKey: .interval) ?? interval
        loops = try c.decodeIfPresent(Int.self, forKey: .loops) ?? loops
        speed = try c.decodeIfPresent(Double.self, forKey: .speed) ?? speed
        delayMs = try c.decodeIfPresent(Double.self, forKey: .delayMs) ?? delayMs
        chainId = try c.decodeIfPresent(String.self, forKey: .chainId) ?? chainId
        showLabel = try c.decodeIfPresent(Bool.self, forKey: .showLabel) ?? showLabel
        gameProfile = try c.decodeIfPresent(String.self, forKey: .gameProfile) ?? gameProfile
        templateId = try c.decodeIfPresent(String.self, forKey: .templateId) ?? templateId
        btnX = try c.decodeIfPresent(Double.self, forKey: .btnX) ?? btnX
        btnY = try c.decodeIfPresent(Double.self, forKey: .btnY) ?? btnY
        btnSize = try c.decodeIfPresent(Double.self, forKey: .btnSize) ?? btnSize
        btnOpacity = try c.decodeIfPresent(Double.self, forKey: .btnOpacity) ?? btnOpacity
        if let rawColor = try? c.decodeIfPresent(UInt32.self, forKey: .btnColorHex) {
            btnColorHex = rawColor & 0xFFFFFF
        } else if let rawInt64 = try? c.decodeIfPresent(Int64.self, forKey: .btnColorHex) {
            btnColorHex = UInt32(rawInt64 & 0xFFFFFF)
        }
        btnShape = try c.decodeIfPresent(String.self, forKey: .btnShape) ?? btnShape
        btnIcon = try c.decodeIfPresent(String.self, forKey: .btnIcon) ?? btnIcon
        hotkey = try c.decodeIfPresent(String.self, forKey: .hotkey) ?? hotkey
        gameScope = try c.decodeIfPresent(String.self, forKey: .gameScope) ?? gameScope
        autoStopMin = try c.decodeIfPresent(Int.self, forKey: .autoStopMin) ?? autoStopMin
        lockedPos = try c.decodeIfPresent(Bool.self, forKey: .lockedPos) ?? lockedPos
        schemaVersion = try c.decodeIfPresent(Int.self, forKey: .schemaVersion) ?? schemaVersion
        steps = try c.decodeIfPresent([NviryaMacroStep].self, forKey: .steps) ?? steps
    }

    static func presets() -> [(id: String, title: String, build: () -> NviryaMacro)] {
        [
            ("skip_dialog", "Skip Dialogue", {
                NviryaMacro(
                    name: "Skip", on: true, mode: .toggle, interval: 65, btnX: 93, btnY: 26, btnColorHex: 0x22D37D,
                    steps: [
                        NviryaMacroStep(t: .tap, x: 50, y: 60, hold: 18, wait: 22),
                        NviryaMacroStep(t: .bar, x: 62, y: 42, w: 30, h: 24, opts: 3, gap: 1.4, pad: 15, pick: .randNr, gaussDist: true, hold: 18, wait: 20)
                    ]
                )
            }),
            ("turbo_loot", "Turbo Loot", {
                NviryaMacro(
                    name: "Loot", on: true, mode: .hold, interval: 22, btnX: 93, btnY: 40, btnColorHex: 0xFFB020,
                    steps: [
                        NviryaMacroStep(t: .burst, x: 66, y: 55, cnt: 4, spread: 1.8, hold: 15, wait: 8),
                        NviryaMacroStep(t: .zone, x: 62, y: 42, w: 18, h: 26, rows: 3, cols: 1, hold: 15, wait: 8)
                    ]
                )
            }),
            ("auto_walk", "Auto Walk", {
                NviryaMacro(
                    name: "Walk", on: true, mode: .toggle, interval: 35, btnX: 93, btnY: 54, btnColorHex: 0x0A84FF,
                    steps: [NviryaMacroStep(t: .swipe, x: 18, y: 72, x2: 18, y2: 42, dur: 1800, wait: 15)]
                )
            }),
            ("auto_jump_dash", "Auto Jump / Dash", {
                NviryaMacro(
                    name: "Dash", on: true, mode: .toggle, interval: 180, btnX: 93, btnY: 68, btnColorHex: 0x32D7FF,
                    steps: [
                        NviryaMacroStep(t: .tap, x: 86, y: 72, spread: 1.6, hold: 24, wait: 90),
                        NviryaMacroStep(t: .tap, x: 84, y: 84, spread: 1.6, hold: 38, wait: 120)
                    ]
                )
            }),
            ("anti_afk_orbit", "Anti-AFK Orbit", {
                NviryaMacro(
                    name: "Orbit", on: true, mode: .toggle, interval: 2500, btnX: 8, btnY: 30, btnColorHex: 0xBF5AF2,
                    steps: [NviryaMacroStep(t: .circle, x: 20, y: 72, rad: 8, cnt: 10, dur: 750, wait: 120)]
                )
            }),
            ("dialog_spam", "Dialog Choice Spam", {
                NviryaMacro(
                    name: "Opt+", on: true, mode: .toggle, interval: 90, btnX: 8, btnY: 44, btnColorHex: 0xFF453A,
                    steps: [NviryaMacroStep(t: .bar, x: 60, y: 40, w: 28, h: 28, opts: 4, gap: 1.2, pad: 12, pick: .all, gaussDist: true, hold: 18, wait: 20)]
                )
            })
        ]
    }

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
    var uiScale: Double = 100.0
    var btnGlobalScale: Double = 100.0
    var threeFingerToggleUI: Bool = true
    var keepMacrosWhenUiHidden: Bool = true
    var hideUiWhenCapturing: Bool = true
    var quickBall: Bool = false
    var quickBallX: Double = 5
    var quickBallY: Double = 52
    var sessionTimer: Bool = false
    var sessionLimitMin: Int = 60
    var afkGuard: Bool = false
    var batterySaver: Bool = false
    var autoEcoGuard: Bool = false
    var wakeLockOn: Bool = false
    var oledDim: Double = 0.0

    var silent: Bool = false
    var audioBoost: Double = 1.0
    var audioEq: String = "flat" // flat | voice | bass | crisp
    var audioCompressor: Bool = false

    var streamLatencyMode: String = "auto" // auto | low | smooth
    var freezeGuard: Bool = false

    var hudOn: Bool = false
    var hudDetail: String = "graphs" // graphs | full | mini
    var hudCorner: String = "tl" // tl | tr | bl | br
    var hudX: Double = 2.0
    var hudY: Double = 8.0
    var hudOpacity: Double = 0.90

    var viewZoom: Double = 1.0
    var viewX: Double = 0.0
    var viewY: Double = 0.0

    var fxPresetId: String = "off"
    var fxContrast: Double = 1.0
    var fxSaturation: Double = 1.0
    var fxBrightness: Double = 0.0
    var fxHueDeg: Double = 0.0
    var fxSepia: Double = 0.0
    var fxGrayscale: Double = 0.0
    var fxTintId: String = ""
    var fxTintAlpha: Double = 0.0
    var fxVignette: Double = 0.0
    var sharpen: Double = 0.0
    var sharpenEco: Bool = false
    var userPresets: [NviryaUserFilterPreset] = []

    var shotBtn: Bool = false
    var shotScale: Double = 1.5
    var shotSharpness: Double = 0.45
    var shotApplyFx: Bool = true
    var shotFormat: String = "png" // png | jpeg
    var shotCleanUi: Bool = true
    var shotX: Double = 93.0
    var shotY: Double = 16.0

    var crosshair: NviryaCrosshairStyle = .off
    var crosshairSize: Double = 14
    var crosshairHex: UInt32 = 0x007AFF
    var crosshairOpacity: Double = 0.9
    var crosshairX: Double = 0.0
    var crosshairY: Double = 0.0

    var gyroAim: Bool = false
    var gyroSens: Double = 1.2
    var gyroSmoothing: Double = 0.72
    var gyroDeadzone: Double = 0.15
    var gyroInvertY: Bool = false

    var macroEnabled: Bool = false
    var macroHumanCadence: Bool = false
    var macroMicroBreakEvery: Int = 12
    var macroPauseMode: String = "never" // never | near | any
    var macroPauseRadius: Double = 10.0
    var macroPauseMs: Double = 600.0
    var macroMaxMin: Int = 0
    var macroRipple: Bool = false
    var macroPixelGuard: Bool = false
    var freeDragBtns: Bool = false
    var btnEdgeSnap: Bool = false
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

    private enum CodingKeys: String, CodingKey {
        case lang, uiTheme, uiScale, btnGlobalScale, threeFingerToggleUI, keepMacrosWhenUiHidden, hideUiWhenCapturing
        case quickBall, quickBallX, quickBallY, sessionTimer, sessionLimitMin, afkGuard, batterySaver, autoEcoGuard, wakeLockOn, oledDim
        case silent, audioBoost, audioEq, audioCompressor, streamLatencyMode, freezeGuard
        case hudOn, hudDetail, hudCorner, hudX, hudY, hudOpacity
        case viewZoom, viewX, viewY
        case fxPresetId, fxContrast, fxSaturation, fxBrightness, fxHueDeg, fxSepia, fxGrayscale, fxTintId, fxTintAlpha, fxVignette, sharpen, sharpenEco, userPresets
        case shotBtn, shotScale, shotSharpness, shotApplyFx, shotFormat, shotCleanUi, shotX, shotY
        case crosshair, crosshairSize, crosshairHex, crosshairOpacity, crosshairX, crosshairY
        case gyroAim, gyroSens, gyroSmoothing, gyroDeadzone, gyroInvertY
        case macroEnabled, macroHumanCadence, macroMicroBreakEvery, macroPauseMode, macroPauseRadius, macroPauseMs, macroMaxMin, macroRipple, macroPixelGuard, freeDragBtns, btnEdgeSnap, btnAutoFade, macros
        case lyreGrid, lyreSpeed, lyreTranspose, lyreHumanStyle, lyreTimingJitter, lyreRubato, lyreChordSpread
        case lyreTwoThumbCap, lyreSlipMode, lyreSlipRate, lyreBreathPause, lyreHandDrift
        case lyreQueueMode, lyreTouchMode, lyreSharpMode, lyreRowOrder, lyreFavs
    }

    init() {}

    init(from decoder: Decoder) throws {
        self.init()
        let c = try decoder.container(keyedBy: CodingKeys.self)
        lang = try c.decodeIfPresent(NviryaLang.self, forKey: .lang) ?? lang
        uiTheme = try c.decodeIfPresent(NviryaUITheme.self, forKey: .uiTheme) ?? uiTheme
        uiScale = try c.decodeIfPresent(Double.self, forKey: .uiScale) ?? uiScale
        btnGlobalScale = try c.decodeIfPresent(Double.self, forKey: .btnGlobalScale) ?? btnGlobalScale
        threeFingerToggleUI = try c.decodeIfPresent(Bool.self, forKey: .threeFingerToggleUI) ?? threeFingerToggleUI
        keepMacrosWhenUiHidden = try c.decodeIfPresent(Bool.self, forKey: .keepMacrosWhenUiHidden) ?? keepMacrosWhenUiHidden
        hideUiWhenCapturing = try c.decodeIfPresent(Bool.self, forKey: .hideUiWhenCapturing) ?? hideUiWhenCapturing
        quickBall = try c.decodeIfPresent(Bool.self, forKey: .quickBall) ?? quickBall
        quickBallX = try c.decodeIfPresent(Double.self, forKey: .quickBallX) ?? quickBallX
        quickBallY = try c.decodeIfPresent(Double.self, forKey: .quickBallY) ?? quickBallY
        sessionTimer = try c.decodeIfPresent(Bool.self, forKey: .sessionTimer) ?? sessionTimer
        sessionLimitMin = try c.decodeIfPresent(Int.self, forKey: .sessionLimitMin) ?? sessionLimitMin
        afkGuard = try c.decodeIfPresent(Bool.self, forKey: .afkGuard) ?? afkGuard
        batterySaver = try c.decodeIfPresent(Bool.self, forKey: .batterySaver) ?? batterySaver
        autoEcoGuard = try c.decodeIfPresent(Bool.self, forKey: .autoEcoGuard) ?? autoEcoGuard
        wakeLockOn = try c.decodeIfPresent(Bool.self, forKey: .wakeLockOn) ?? wakeLockOn
        oledDim = try c.decodeIfPresent(Double.self, forKey: .oledDim) ?? oledDim
        silent = try c.decodeIfPresent(Bool.self, forKey: .silent) ?? silent
        audioBoost = try c.decodeIfPresent(Double.self, forKey: .audioBoost) ?? audioBoost
        audioEq = try c.decodeIfPresent(String.self, forKey: .audioEq) ?? audioEq
        audioCompressor = try c.decodeIfPresent(Bool.self, forKey: .audioCompressor) ?? audioCompressor
        streamLatencyMode = try c.decodeIfPresent(String.self, forKey: .streamLatencyMode) ?? streamLatencyMode
        freezeGuard = try c.decodeIfPresent(Bool.self, forKey: .freezeGuard) ?? freezeGuard
        hudOn = try c.decodeIfPresent(Bool.self, forKey: .hudOn) ?? hudOn
        hudDetail = try c.decodeIfPresent(String.self, forKey: .hudDetail) ?? hudDetail
        hudCorner = try c.decodeIfPresent(String.self, forKey: .hudCorner) ?? hudCorner
        hudX = try c.decodeIfPresent(Double.self, forKey: .hudX) ?? hudX
        hudY = try c.decodeIfPresent(Double.self, forKey: .hudY) ?? hudY
        hudOpacity = try c.decodeIfPresent(Double.self, forKey: .hudOpacity) ?? hudOpacity
        viewZoom = try c.decodeIfPresent(Double.self, forKey: .viewZoom) ?? viewZoom
        viewX = try c.decodeIfPresent(Double.self, forKey: .viewX) ?? viewX
        viewY = try c.decodeIfPresent(Double.self, forKey: .viewY) ?? viewY
        fxPresetId = try c.decodeIfPresent(String.self, forKey: .fxPresetId) ?? fxPresetId
        fxContrast = try c.decodeIfPresent(Double.self, forKey: .fxContrast) ?? fxContrast
        fxSaturation = try c.decodeIfPresent(Double.self, forKey: .fxSaturation) ?? fxSaturation
        fxBrightness = try c.decodeIfPresent(Double.self, forKey: .fxBrightness) ?? fxBrightness
        fxHueDeg = try c.decodeIfPresent(Double.self, forKey: .fxHueDeg) ?? fxHueDeg
        fxSepia = try c.decodeIfPresent(Double.self, forKey: .fxSepia) ?? fxSepia
        fxGrayscale = try c.decodeIfPresent(Double.self, forKey: .fxGrayscale) ?? fxGrayscale
        fxTintId = try c.decodeIfPresent(String.self, forKey: .fxTintId) ?? fxTintId
        fxTintAlpha = try c.decodeIfPresent(Double.self, forKey: .fxTintAlpha) ?? fxTintAlpha
        fxVignette = try c.decodeIfPresent(Double.self, forKey: .fxVignette) ?? fxVignette
        sharpen = try c.decodeIfPresent(Double.self, forKey: .sharpen) ?? sharpen
        sharpenEco = try c.decodeIfPresent(Bool.self, forKey: .sharpenEco) ?? sharpenEco
        userPresets = try c.decodeIfPresent([NviryaUserFilterPreset].self, forKey: .userPresets) ?? userPresets
        shotBtn = try c.decodeIfPresent(Bool.self, forKey: .shotBtn) ?? shotBtn
        shotScale = try c.decodeIfPresent(Double.self, forKey: .shotScale) ?? shotScale
        shotSharpness = try c.decodeIfPresent(Double.self, forKey: .shotSharpness) ?? shotSharpness
        shotApplyFx = try c.decodeIfPresent(Bool.self, forKey: .shotApplyFx) ?? shotApplyFx
        shotFormat = try c.decodeIfPresent(String.self, forKey: .shotFormat) ?? shotFormat
        shotCleanUi = try c.decodeIfPresent(Bool.self, forKey: .shotCleanUi) ?? shotCleanUi
        shotX = try c.decodeIfPresent(Double.self, forKey: .shotX) ?? shotX
        shotY = try c.decodeIfPresent(Double.self, forKey: .shotY) ?? shotY
        crosshair = try c.decodeIfPresent(NviryaCrosshairStyle.self, forKey: .crosshair) ?? crosshair
        crosshairSize = try c.decodeIfPresent(Double.self, forKey: .crosshairSize) ?? crosshairSize
        crosshairHex = try c.decodeIfPresent(UInt32.self, forKey: .crosshairHex) ?? crosshairHex
        crosshairOpacity = try c.decodeIfPresent(Double.self, forKey: .crosshairOpacity) ?? crosshairOpacity
        crosshairX = try c.decodeIfPresent(Double.self, forKey: .crosshairX) ?? crosshairX
        crosshairY = try c.decodeIfPresent(Double.self, forKey: .crosshairY) ?? crosshairY
        gyroAim = try c.decodeIfPresent(Bool.self, forKey: .gyroAim) ?? gyroAim
        gyroSens = try c.decodeIfPresent(Double.self, forKey: .gyroSens) ?? gyroSens
        gyroSmoothing = try c.decodeIfPresent(Double.self, forKey: .gyroSmoothing) ?? gyroSmoothing
        gyroDeadzone = try c.decodeIfPresent(Double.self, forKey: .gyroDeadzone) ?? gyroDeadzone
        gyroInvertY = try c.decodeIfPresent(Bool.self, forKey: .gyroInvertY) ?? gyroInvertY
        macroEnabled = try c.decodeIfPresent(Bool.self, forKey: .macroEnabled) ?? macroEnabled
        macroHumanCadence = try c.decodeIfPresent(Bool.self, forKey: .macroHumanCadence) ?? macroHumanCadence
        macroMicroBreakEvery = try c.decodeIfPresent(Int.self, forKey: .macroMicroBreakEvery) ?? macroMicroBreakEvery
        macroPauseMode = try c.decodeIfPresent(String.self, forKey: .macroPauseMode) ?? macroPauseMode
        macroPauseRadius = try c.decodeIfPresent(Double.self, forKey: .macroPauseRadius) ?? macroPauseRadius
        macroPauseMs = try c.decodeIfPresent(Double.self, forKey: .macroPauseMs) ?? macroPauseMs
        macroMaxMin = try c.decodeIfPresent(Int.self, forKey: .macroMaxMin) ?? macroMaxMin
        macroRipple = try c.decodeIfPresent(Bool.self, forKey: .macroRipple) ?? macroRipple
        macroPixelGuard = try c.decodeIfPresent(Bool.self, forKey: .macroPixelGuard) ?? macroPixelGuard
        freeDragBtns = try c.decodeIfPresent(Bool.self, forKey: .freeDragBtns) ?? freeDragBtns
        btnEdgeSnap = try c.decodeIfPresent(Bool.self, forKey: .btnEdgeSnap) ?? btnEdgeSnap
        btnAutoFade = try c.decodeIfPresent(Bool.self, forKey: .btnAutoFade) ?? btnAutoFade
        macros = try c.decodeIfPresent([NviryaMacro].self, forKey: .macros) ?? macros
        lyreGrid = try c.decodeIfPresent(NviryaLyreGridRect.self, forKey: .lyreGrid) ?? lyreGrid
        lyreSpeed = try c.decodeIfPresent(Double.self, forKey: .lyreSpeed) ?? lyreSpeed
        lyreTranspose = try c.decodeIfPresent(Int.self, forKey: .lyreTranspose) ?? lyreTranspose
        lyreHumanStyle = try c.decodeIfPresent(String.self, forKey: .lyreHumanStyle) ?? lyreHumanStyle
        lyreTimingJitter = try c.decodeIfPresent(Double.self, forKey: .lyreTimingJitter) ?? lyreTimingJitter
        lyreRubato = try c.decodeIfPresent(Double.self, forKey: .lyreRubato) ?? lyreRubato
        lyreChordSpread = try c.decodeIfPresent(Double.self, forKey: .lyreChordSpread) ?? lyreChordSpread
        lyreTwoThumbCap = try c.decodeIfPresent(Bool.self, forKey: .lyreTwoThumbCap) ?? lyreTwoThumbCap
        lyreSlipMode = try c.decodeIfPresent(String.self, forKey: .lyreSlipMode) ?? lyreSlipMode
        lyreSlipRate = try c.decodeIfPresent(Double.self, forKey: .lyreSlipRate) ?? lyreSlipRate
        lyreBreathPause = try c.decodeIfPresent(Bool.self, forKey: .lyreBreathPause) ?? lyreBreathPause
        lyreHandDrift = try c.decodeIfPresent(Double.self, forKey: .lyreHandDrift) ?? lyreHandDrift
        lyreQueueMode = try c.decodeIfPresent(String.self, forKey: .lyreQueueMode) ?? lyreQueueMode
        lyreTouchMode = try c.decodeIfPresent(String.self, forKey: .lyreTouchMode) ?? lyreTouchMode
        lyreSharpMode = try c.decodeIfPresent(String.self, forKey: .lyreSharpMode) ?? lyreSharpMode
        lyreRowOrder = try c.decodeIfPresent(String.self, forKey: .lyreRowOrder) ?? lyreRowOrder
        lyreFavs = try c.decodeIfPresent([String].self, forKey: .lyreFavs) ?? lyreFavs
    }

    var hasVideoAdjustments: Bool {
        abs(fxContrast - 1.0) > 0.005 ||
        abs(fxSaturation - 1.0) > 0.005 ||
        abs(fxBrightness) > 0.005 ||
        abs(fxHueDeg) > 0.2 ||
        fxSepia > 0.005 ||
        fxGrayscale > 0.005
    }

    var isVideoNeutral: Bool {
        fxPresetId == "off" &&
        !hasVideoAdjustments &&
        fxTintAlpha <= 0.005 &&
        fxVignette <= 0.005 &&
        sharpen <= 0.005 &&
        abs(viewZoom - 1.0) <= 0.005 &&
        abs(viewX) <= 0.1 &&
        abs(viewY) <= 0.1
    }

    var activeTintHex: UInt32? {
        if !fxTintId.isEmpty, let hex = NviryaFilters.tintHex(for: fxTintId) { return hex }
        return NviryaFilters.all.first(where: { $0.id == fxPresetId })?.tintHex
    }
}

// MARK: - Isolated 1Hz Telemetry HUD State (3-Graph Sparklines + Freeze Guard + 3-Level Auto Eco)

@MainActor
final class NviryaTelemetryState: ObservableObject {
    @Published var fps: Double = 0
    @Published var rttMs: Double = 0
    @Published var lossPct: Double = 0
    @Published var jitterMs: Double = 0
    @Published var bitrateMbps: Double = 0
    @Published var resolution: String = ""
    @Published var fpsHistory: [Double] = []
    @Published var pingHistory: [Double] = []
    @Published var lagHistory: [Double] = []
    @Published var isSpike: Bool = false
    @Published var isFrozen: Bool = false
    @Published var ecoLevel: Int = 0 // 0 normal, 1 warn (<26), 2 eco (<22 or battery<=20%), 3 ultra (<16)

    private var lastFramesDecoded: Int = -1
    private var lastFrameProgressAt: TimeInterval = ProcessInfo.processInfo.systemUptime
    private var lowFpsStreak = 0
    private var okFpsStreak = 0
    private var lastFreezeRecoveryAt: TimeInterval = 0

    func reset() {
        lastFramesDecoded = -1
        lastFrameProgressAt = ProcessInfo.processInfo.systemUptime
        lowFpsStreak = 0
        okFpsStreak = 0
        isFrozen = false
        isSpike = false
        ecoLevel = 0
    }

    func observe(
        fps newFps: Double,
        rtt newRtt: Double,
        loss newLoss: Double,
        jitter newJitter: Double,
        bitrate newBitrate: Double,
        resolution newRes: String,
        framesDecoded: Int?,
        autoEcoEnabled: Bool,
        freezeGuardEnabled: Bool,
        onAutoRecover: (() -> Void)?
    ) {
        let now = ProcessInfo.processInfo.systemUptime
        if let fd = framesDecoded {
            if fd > lastFramesDecoded || lastFramesDecoded < 0 {
                lastFramesDecoded = fd
                lastFrameProgressAt = now
                if isFrozen { isFrozen = false }
            }
        }
        fps = max(0, newFps)
        rttMs = max(0, newRtt)
        lossPct = max(0, newLoss)
        jitterMs = max(0, newJitter)
        bitrateMbps = max(0, newBitrate)
        if !newRes.isEmpty { resolution = newRes }

        append(&fpsHistory, fps)
        append(&pingHistory, rttMs)
        append(&lagHistory, jitterMs + lossPct * 8.0)

        isSpike = lossPct > 2.0 || jitterMs > 25.0 || rttMs > 110.0

        // Freeze Guard (>3s without decoded frame progress)
        if freezeGuardEnabled, lastFramesDecoded > 0, (now - lastFrameProgressAt) >= 3.0 {
            if !isFrozen { isFrozen = true }
            if (now - lastFreezeRecoveryAt) >= 5.0 {
                lastFreezeRecoveryAt = now
                onAutoRecover?()
            }
        }

        // 3-Level Auto Eco Guard with hysteresis (3 ticks down, 6 ticks up)
        if autoEcoEnabled {
            let batteryLevel = UIDevice.current.batteryLevel
            let batteryLow = batteryLevel >= 0 && batteryLevel <= 0.20
            let target: Int
            if fps > 0 && fps < 16 { target = 3 }
            else if (fps > 0 && fps < 22) || batteryLow { target = 2 }
            else if fps > 0 && fps < 26 { target = 1 }
            else { target = 0 }

            if target > ecoLevel {
                lowFpsStreak += 1
                okFpsStreak = 0
                if lowFpsStreak >= 3 {
                    ecoLevel = target
                    lowFpsStreak = 0
                }
            } else if target < ecoLevel {
                okFpsStreak += 1
                lowFpsStreak = 0
                if okFpsStreak >= 6 {
                    ecoLevel = target
                    okFpsStreak = 0
                }
            } else {
                lowFpsStreak = 0
                okFpsStreak = 0
            }
        } else if ecoLevel != 0 {
            ecoLevel = 0
            lowFpsStreak = 0
            okFpsStreak = 0
        }
    }

    private func append(_ arr: inout [Double], _ value: Double) {
        arr.append(value)
        if arr.count > 30 { arr.removeFirst(arr.count - 30) }
    }
}

// MARK: - 2K Screenshot Studio (CoreImage Unsharp + Filter Bake)

enum NviryaScreenshotStudio {
    private static let ciContext = CIContext(options: [.useSoftwareRenderer: false])

    static func renderProcessed(from source: UIImage, cfg: NviryaConfig) -> (image: UIImage, data: Data, ext: String)? {
        guard let cg = source.cgImage else { return nil }
        let maxSide = 2560.0
        let rawW = Double(cg.width)
        let rawH = Double(cg.height)
        let requestedScale = nvClamp(cfg.shotScale, 1.0, 2.0)
        let capScale = min(requestedScale, maxSide / max(1.0, max(rawW, rawH)))
        let finalScale = max(0.5, capScale)

        var ci = CIImage(cgImage: cg)
        if abs(finalScale - 1.0) > 0.02,
           let scaleFilter = CIFilter(name: "CILanczosScaleTransform") {
            scaleFilter.setValue(ci, forKey: kCIInputImageKey)
            scaleFilter.setValue(finalScale, forKey: kCIInputScaleKey)
            scaleFilter.setValue(1.0, forKey: kCIInputAspectRatioKey)
            if let out = scaleFilter.outputImage { ci = out }
        }

        if cfg.shotApplyFx {
            if let cc = CIFilter(name: "CIColorControls") {
                cc.setValue(ci, forKey: kCIInputImageKey)
                cc.setValue(nvClamp(cfg.fxContrast, 0.5, 2.0), forKey: kCIInputContrastKey)
                let sat = cfg.fxGrayscale >= 0.99 ? 0.0 : nvClamp(cfg.fxSaturation, 0.0, 2.2)
                cc.setValue(sat, forKey: kCIInputSaturationKey)
                cc.setValue(nvClamp(cfg.fxBrightness, -0.5, 0.5), forKey: kCIInputBrightnessKey)
                if let out = cc.outputImage { ci = out }
            }
            if abs(cfg.fxHueDeg) > 0.2, let hue = CIFilter(name: "CIHueAdjust") {
                hue.setValue(ci, forKey: kCIInputImageKey)
                hue.setValue(cfg.fxHueDeg * .pi / 180.0, forKey: kCIInputAngleKey)
                if let out = hue.outputImage { ci = out }
            }
            if cfg.fxSepia > 0.01, let sep = CIFilter(name: "CISepiaTone") {
                sep.setValue(ci, forKey: kCIInputImageKey)
                sep.setValue(nvClamp(cfg.fxSepia, 0, 1), forKey: kCIInputIntensityKey)
                if let out = sep.outputImage { ci = out }
            }
            if cfg.fxTintAlpha > 0.005, let hex = cfg.activeTintHex {
                let r = CGFloat((hex >> 16) & 0xFF) / 255.0
                let g = CGFloat((hex >> 8) & 0xFF) / 255.0
                let b = CGFloat(hex & 0xFF) / 255.0
                let tintOverlay = CIImage(color: CIColor(red: r, green: g, blue: b, alpha: CGFloat(nvClamp(cfg.fxTintAlpha, 0, 0.6)))).cropped(to: ci.extent)
                if let comp = CIFilter(name: "CISourceOverCompositing") {
                    comp.setValue(tintOverlay, forKey: kCIInputImageKey)
                    comp.setValue(ci, forKey: kCIInputBackgroundImageKey)
                    if let out = comp.outputImage { ci = out }
                }
            }
            if cfg.fxVignette > 0.01, let vig = CIFilter(name: "CIVignette") {
                vig.setValue(ci, forKey: kCIInputImageKey)
                vig.setValue(nvClamp(cfg.fxVignette * 2.2, 0, 2.0), forKey: kCIInputIntensityKey)
                vig.setValue(1.5, forKey: kCIInputRadiusKey)
                if let out = vig.outputImage { ci = out }
            }
        }

        if cfg.shotSharpness > 0.02, let sharp = CIFilter(name: "CIUnsharpMask") {
            sharp.setValue(ci, forKey: kCIInputImageKey)
            sharp.setValue(1.6, forKey: kCIInputRadiusKey)
            sharp.setValue(nvClamp(cfg.shotSharpness * 1.4, 0, 2.0), forKey: kCIInputIntensityKey)
            if let out = sharp.outputImage { ci = out }
        }

        guard let outCG = ciContext.createCGImage(ci, from: ci.extent) else { return nil }
        let outImg = UIImage(cgImage: outCG)
        let isJpeg = cfg.shotFormat.lowercased() == "jpeg"
        let data = isJpeg ? outImg.jpegData(compressionQuality: 0.98) : outImg.pngData()
        guard let finalData = data else { return nil }
        return (outImg, finalData, isJpeg ? "jpg" : "png")
    }
}

// MARK: - Isolated 1Hz Session Clock (Zero Re-Render Impact on Streamer/Overlay)

@MainActor
final class NviryaSessionClock: ObservableObject {
    @Published var remainingText = "60:00"
    @Published var warningLevel = 0 // 0 normal, 1 warn, 2 crit
}

// MARK: - Native Multi-Touch Injection Engine (Slots 5..7, Zero Collision with Real Fingers 0..4)

final class NviryaTouchEngine {
    weak var inputBridge: NativeStreamInputBridge?
    private let lock = NSLock()
    private var activeSlots: [Int: (Int, Int)] = [:]
    private var ownerSlots: [String: Set<Int>] = [:]
    private var slotOwner: [Int: String] = [:]
    private let syntheticPool = [7, 6, 5]
    private var slotCursor = 0

    func nextSlot() -> Int {
        lock.lock()
        defer { lock.unlock() }
        let s = syntheticPool[slotCursor % syntheticPool.count]
        slotCursor &+= 1
        return s
    }

    func acquireSlot(owner: String) -> Int {
        lock.lock()
        defer { lock.unlock() }
        let used = Set(ownerSlots.values.flatMap { $0 })
        let chosen: Int
        if let free = syntheticPool.first(where: { !used.contains($0) }) {
            chosen = free
        } else {
            chosen = syntheticPool[slotCursor % syntheticPool.count]
            slotCursor &+= 1
        }
        ownerSlots[owner, default: []].insert(chosen)
        slotOwner[chosen] = owner
        return chosen
    }

    @inline(__always)
    static func percentToNative(_ pct: Double, jitterPx: Double = 0, axisLength: Double = 1000) -> Int {
        let jitterPct = axisLength > 1 ? (jitterPx / axisLength * 100.0) : 0
        let clamped = nvClamp(pct + jitterPct, 0.2, 99.8)
        return Int((clamped / 100.0 * Double(nativeTouchCoordinateMax)).rounded())
    }

    func send(phase: UInt8, xPct: Double, yPct: Double, slot: Int, jitterPx: Double = 0, owner: String = "") {
        guard let bridge = inputBridge else { return }
        let nx = Self.percentToNative(xPct, jitterPx: jitterPx, axisLength: 1000)
        let ny = Self.percentToNative(yPct, jitterPx: jitterPx, axisLength: 560)
        lock.lock()
        if phase == NativeTouchPhase.up || phase == NativeTouchPhase.cancel {
            activeSlots.removeValue(forKey: slot)
            if !owner.isEmpty {
                ownerSlots[owner]?.remove(slot)
                if ownerSlots[owner]?.isEmpty == true { ownerSlots.removeValue(forKey: owner) }
                if slotOwner[slot] == owner { slotOwner.removeValue(forKey: slot) }
            }
        } else {
            activeSlots[slot] = (nx, ny)
            if !owner.isEmpty {
                ownerSlots[owner, default: []].insert(slot)
                slotOwner[slot] = owner
            }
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

    func releaseOwner(_ owner: String) {
        guard let bridge = inputBridge else { return }
        lock.lock()
        let slots = ownerSlots.removeValue(forKey: owner) ?? []
        var records: [NativeTouchRecord] = []
        for slot in slots {
            if slotOwner[slot] == owner { slotOwner.removeValue(forKey: slot) }
            if let pos = activeSlots.removeValue(forKey: slot) {
                records.append(NativeTouchRecord(slot: slot, phase: NativeTouchPhase.cancel, x: pos.0, y: pos.1))
            }
        }
        lock.unlock()
        if !records.isEmpty {
            bridge.sendNativeTouch(records)
        }
    }

    func releaseAll() {
        lock.lock()
        let copy = activeSlots
        activeSlots.removeAll()
        ownerSlots.removeAll()
        slotOwner.removeAll()
        lock.unlock()
        guard let bridge = inputBridge, !copy.isEmpty else { return }
        let records = copy.map { (slot, pos) in
            NativeTouchRecord(slot: slot, phase: NativeTouchPhase.up, x: pos.0, y: pos.1)
        }
        bridge.sendNativeTouch(records)
    }

    /// Input Guard: clears orphaned synthetic slots whose owner is no longer active.
    func purgeOrphans(activeOwners: Set<String>) {
        lock.lock()
        var orphanRecords: [NativeTouchRecord] = []
        let staleOwners = ownerSlots.keys.filter { !activeOwners.contains($0) }
        for owner in staleOwners {
            let slots = ownerSlots.removeValue(forKey: owner) ?? []
            for slot in slots {
                if slotOwner[slot] == owner { slotOwner.removeValue(forKey: slot) }
                if let pos = activeSlots.removeValue(forKey: slot) {
                    orphanRecords.append(NativeTouchRecord(slot: slot, phase: NativeTouchPhase.cancel, x: pos.0, y: pos.1))
                }
            }
        }
        lock.unlock()
        if let bridge = inputBridge, !orphanRecords.isEmpty {
            bridge.sendNativeTouch(orphanRecords)
        }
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

// MARK: - Game Assist Store & Macro Runner

@MainActor
final class NviryaToolkitStore: ObservableObject {
    static let storageKey = "nvirya_opennow_cfg_v2"
    static let legacyStorageKey = "nvirya_opennow_cfg_v1"
    static let shared = NviryaToolkitStore()

    @Published var cfg: NviryaConfig {
        didSet { scheduleSave() }
    }
    @Published var panelOpen = false
    @Published var editingLayout = false
    @Published var touchLocked = false
    @Published var afkBlackout = false
    @Published var uiHiddenByGesture = false
    @Published var isSystemCaptured = false
    @Published var captureHidden = false
    @Published var captureTempReveal = false
    @Published var runningMacroIDs: Set<String> = []
    @Published var runningStepIndex: [String: Int] = [:]
    @Published var activeGameKey: String = "global"
    @Published var macroUndoCount: Int = 0
    @Published var macroRedoCount: Int = 0

    var isCaptureHidingAllUI: Bool {
        captureHidden || (cfg.hideUiWhenCapturing && isSystemCaptured && !captureTempReveal)
    }
    @Published var toastMessage: String?
    @Published var idleFaded = false
    @Published var isComparingOriginal = false
    @Published var quickMacrosDrawerOpen = false
    @Published var assistSubTab: String = "general"
    @Published var tipsFilterGroup: String = "all"
    @Published var templates: [NviryaMacroTemplate] = []
    @Published var isRecording1to1 = false
    @Published var recordCountdown = 0
    @Published var macroRipples: [NviryaMacroRipple] = []
    @Published var lastScreenshot: UIImage?
    @Published var lastScreenshotData: Data?
    @Published var lastScreenshotExt: String = "png"
    @Published var showingScreenshotPreview = false
    @Published var isCapturingScreenshot = false
    @Published var macrosPausedUntil: Date?

    var allowsAssistToasts: () -> Bool = { false }
    var allowsSessionTimerAlerts: () -> Bool = { false }
    var onAudioDspChange: ((Bool, Float, String, Bool) -> Void)?
    var onRecoverStream: (() -> Void)?
    var onLatencyModeChange: ((String) -> Void)?

    private var macroUndoStack: [[NviryaMacro]] = []
    private var macroRedoStack: [[NviryaMacro]] = []
    private var rawRecordStart: Double = 0
    private var rawRecordEvents: [NviryaRawEvent] = []
    private var rawCountdownTask: Task<Void, Never>?
    private var rawKeepaliveTask: Task<Void, Never>?
    private var activeRawHoldPos: (Double, Double, Int)?
    private var templatesSaveWorkItem: DispatchWorkItem?
    private let storageQueue = DispatchQueue(label: "nvirya.toolkit.storage", qos: .utility)

    let sessionClock = NviryaSessionClock()
    let telemetry = NviryaTelemetryState()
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

    private static var templatesFileURL: URL {
        let fm = FileManager.default
        let base = fm.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? fm.urls(for: .documentDirectory, in: .userDomainMask)[0]
        try? fm.createDirectory(at: base, withIntermediateDirectories: true)
        return base.appendingPathComponent("nvirya_templates.json")
    }

    init() {
        if let data = UserDefaults.standard.data(forKey: Self.storageKey),
           let decoded = try? JSONDecoder().decode(NviryaConfig.self, from: data) {
            self.cfg = decoded
        } else if let legacy = UserDefaults.standard.data(forKey: Self.legacyStorageKey),
                  let decoded = try? JSONDecoder().decode(NviryaConfig.self, from: legacy) {
            self.cfg = decoded
        } else {
            self.cfg = NviryaConfig()
        }
        self.lyre.attach(store: self)
        loadTemplatesAsync()
        startSessionLoop()
    }

    func notifyDspAndPower() {
        onAudioDspChange?(cfg.silent, Float(cfg.audioBoost), cfg.audioEq, cfg.audioCompressor)
        onLatencyModeChange?(cfg.streamLatencyMode)
        if isStreamingActive {
            UIApplication.shared.isIdleTimerDisabled = cfg.wakeLockOn
            if cfg.autoEcoGuard && !UIDevice.current.isBatteryMonitoringEnabled {
                UIDevice.current.isBatteryMonitoringEnabled = true
            }
        }
    }

    func bind(inputBridge: NativeStreamInputBridge, isStreaming: Bool) {
        touchEngine.inputBridge = inputBridge
        let changed = isStreaming != isStreamingActive
        isStreamingActive = isStreaming
        if changed {
            if isStreaming {
                resetSessionTimer(notify: false)
                telemetry.reset()
                notifyDspAndPower()
            } else {
                stopAllMacros()
                cancel1to1Recording()
                lyre.stop(keepBarVisible: false)
                touchLocked = false
                afkBlackout = false
                editingLayout = false
                uiHiddenByGesture = false
                captureHidden = false
                captureTempReveal = false
                quickMacrosDrawerOpen = false
                isComparingOriginal = false
                if cfg.wakeLockOn { UIApplication.shared.isIdleTimerDisabled = false }
            }
        }
        gyroEngine.update(enabled: cfg.gyroAim, config: cfg, touchEngine: touchEngine, isStreaming: isStreaming && !panelOpen && !editingLayout)
    }

    func tr(_ key: String) -> String {
        NviryaTr.t(key, lang: cfg.lang)
    }

    func showToast(_ msg: String, seconds: Double = 2.0) {
        guard !isCaptureHidingAllUI, allowsAssistToasts() else {
            toastMessage = nil
            toastWorkItem?.cancel()
            return
        }
        toastMessage = msg
        toastWorkItem?.cancel()
        let item = DispatchWorkItem { [weak self] in
            self?.toastMessage = nil
        }
        toastWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + seconds, execute: item)
    }

    func openTips(for group: String) {
        tipsFilterGroup = group
        assistSubTab = "tips"
    }

    func emitRipple(xPct: Double, yPct: Double, colorHex: UInt32) {
        guard cfg.macroRipple, !cfg.batterySaver, telemetry.ecoLevel < 2 else { return }
        let ripple = NviryaMacroRipple(xPct: xPct, yPct: yPct, colorHex: colorHex, createdAt: ProcessInfo.processInfo.systemUptime)
        macroRipples.append(ripple)
        if macroRipples.count > 12 { macroRipples.removeFirst(macroRipples.count - 12) }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { [weak self] in
            self?.macroRipples.removeAll(where: { $0.id == ripple.id })
        }
    }

    func notifyUserTouch(xPct: Double, yPct: Double) {
        guard cfg.macroPauseMode != "never", !runningMacroIDs.isEmpty else { return }
        var shouldPause = (cfg.macroPauseMode == "any")
        if cfg.macroPauseMode == "near" {
            let rad = nvClamp(cfg.macroPauseRadius, 4, 25)
            for m in cfg.macros where runningMacroIDs.contains(m.id) {
                for s in m.steps where hypot(s.x - xPct, s.y - yPct) <= rad {
                    shouldPause = true
                    break
                }
                if shouldPause { break }
            }
        }
        if shouldPause {
            let pauseSec = nvClamp(cfg.macroPauseMs, 150, 3000) / 1000.0
            macrosPausedUntil = Date().addingTimeInterval(pauseSec)
        }
    }

    func findFreeBtnSlot() -> (Double, Double) {
        let candidatesX: [Double] = [93, 84, 7, 16]
        let candidatesY: [Double] = [24, 38, 52, 66, 80]
        for cx in candidatesX {
            for cy in candidatesY {
                let busy = cfg.macros.contains { hypot($0.btnX - cx, $0.btnY - cy) < 10.5 }
                if !busy { return (cx, cy) }
            }
        }
        return (93, nvClamp(24 + Double(cfg.macros.count % 5) * 13, 14, 82))
    }

    func autoArrangeAllButtons() {
        pushMacroUndo()
        let cols: [Double] = [93, 83, 7, 17]
        let rows: [Double] = [22, 36, 50, 64, 78]
        for idx in cfg.macros.indices {
            let col = (idx / rows.count) % cols.count
            let row = idx % rows.count
            cfg.macros[idx].btnX = cols[col]
            cfg.macros[idx].btnY = rows[row]
        }
        showToast(tr("Auto-Arrange"))
    }

    func saveUserPreset(name: String) {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let p = NviryaUserFilterPreset(
            name: clean.isEmpty ? "Preset \(cfg.userPresets.count + 1)" : String(clean.prefix(24)),
            contrast: cfg.fxContrast,
            saturation: cfg.fxSaturation,
            brightness: cfg.fxBrightness,
            hueDeg: cfg.fxHueDeg,
            sepia: cfg.fxSepia,
            grayscale: cfg.fxGrayscale,
            tintId: cfg.fxTintId,
            tintAlpha: cfg.fxTintAlpha,
            vignette: cfg.fxVignette,
            sharpen: cfg.sharpen
        )
        cfg.userPresets.insert(p, at: 0)
        if cfg.userPresets.count > 20 { cfg.userPresets.removeLast() }
        showToast("\(tr("Save Preset")): \(p.name)")
    }

    func applyUserPreset(_ p: NviryaUserFilterPreset) {
        cfg.fxPresetId = "custom"
        cfg.fxContrast = p.contrast
        cfg.fxSaturation = p.saturation
        cfg.fxBrightness = p.brightness
        cfg.fxHueDeg = p.hueDeg
        cfg.fxSepia = p.sepia
        cfg.fxGrayscale = p.grayscale
        cfg.fxTintId = p.tintId
        cfg.fxTintAlpha = p.tintAlpha
        cfg.fxVignette = p.vignette
        cfg.sharpen = p.sharpen
    }

    func deleteUserPreset(id: String) {
        cfg.userPresets.removeAll(where: { $0.id == id })
    }

    // MARK: 1:1 Active-Hold Recorder & Template Library (Separate File)

    private func loadTemplatesAsync() {
        let url = Self.templatesFileURL
        storageQueue.async { [weak self] in
            guard let data = try? Data(contentsOf: url),
                  let decoded = try? JSONDecoder().decode([NviryaMacroTemplate].self, from: data) else { return }
            DispatchQueue.main.async {
                self?.templates = decoded
            }
        }
    }

    private func scheduleSaveTemplates() {
        templatesSaveWorkItem?.cancel()
        let copy = Array(templates.prefix(40))
        let url = Self.templatesFileURL
        let item = DispatchWorkItem { [weak self] in
            self?.storageQueue.async {
                if let data = try? JSONEncoder().encode(copy) {
                    try? data.write(to: url, options: .atomic)
                }
            }
        }
        templatesSaveWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.30, execute: item)
    }

    func start1to1Recording() {
        guard !isRecording1to1, rawCountdownTask == nil else { return }
        rawRecordEvents.removeAll()
        rawKeepaliveTask?.cancel()
        rawCountdownTask = Task { [weak self] in
            guard let self else { return }
            defer { self.rawCountdownTask = nil }
            for s in stride(from: 3, through: 1, by: -1) {
                guard !Task.isCancelled else { self.recordCountdown = 0; return }
                self.recordCountdown = s
                try? await Task.sleep(nanoseconds: 1_000_000_000)
            }
            guard !Task.isCancelled else { self.recordCountdown = 0; return }
            self.recordCountdown = 0
            self.isRecording1to1 = true
            self.rawRecordStart = ProcessInfo.processInfo.systemUptime * 1000.0
            self.rawKeepaliveTask = Task { [weak self] in
                while !Task.isCancelled {
                    try? await Task.sleep(nanoseconds: 33_000_000) // 30Hz hold keepalive
                    guard let self, self.isRecording1to1 else { break }
                    if let pos = self.activeRawHoldPos, self.rawRecordEvents.count < 3490 {
                        let t = ProcessInfo.processInfo.systemUptime * 1000.0 - self.rawRecordStart
                        self.rawRecordEvents.append(NviryaRawEvent(t: t, phase: 1, x: pos.0, y: pos.1, slot: pos.2))
                    }
                }
            }
        }
    }

    func recordRawEvent(phase: UInt8, xPct: Double, yPct: Double, slot: Int = 0) {
        guard isRecording1to1, rawRecordEvents.count < 3500 else { return }
        let t = max(0, ProcessInfo.processInfo.systemUptime * 1000.0 - rawRecordStart)
        rawRecordEvents.append(NviryaRawEvent(t: t, phase: phase, x: nvClamp(xPct, 0.5, 99.5), y: nvClamp(yPct, 0.5, 99.5), slot: slot))
        if phase == 0 || phase == 1 {
            activeRawHoldPos = (xPct, yPct, slot)
        } else {
            activeRawHoldPos = nil
        }
    }

    func cancel1to1Recording() {
        rawCountdownTask?.cancel()
        rawCountdownTask = nil
        recordCountdown = 0
        isRecording1to1 = false
        rawKeepaliveTask?.cancel()
        rawKeepaliveTask = nil
        activeRawHoldPos = nil
        rawRecordEvents.removeAll()
    }

    @discardableResult
    func stop1to1Recording(saveName: String = "") -> NviryaMacroTemplate? {
        guard isRecording1to1 else { return nil }
        isRecording1to1 = false
        rawKeepaliveTask?.cancel()
        rawKeepaliveTask = nil
        activeRawHoldPos = nil
        guard !rawRecordEvents.isEmpty else { return nil }
        let dur = max(50, rawRecordEvents.last?.t ?? 0)
        let title = saveName.trimmingCharacters(in: .whitespacesAndNewlines)
        let tpl = NviryaMacroTemplate(
            name: title.isEmpty ? "Rec \(templates.count + 1)" : String(title.prefix(32)),
            gameProfile: "all",
            createdAt: Date().timeIntervalSince1970,
            durationMs: dur,
            ev: Array(rawRecordEvents.prefix(3500))
        )
        rawRecordEvents.removeAll()
        templates.insert(tpl, at: 0)
        if templates.count > 40 { templates.removeLast() }
        scheduleSaveTemplates()
        showToast("\(tr("Save Template")): \(tpl.name)")
        return tpl
    }

    func renameTemplate(id: String, name: String) {
        guard let idx = templates.firstIndex(where: { $0.id == id }) else { return }
        templates[idx].name = String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(32))
        scheduleSaveTemplates()
    }

    func duplicateTemplate(id: String) {
        guard let tpl = templates.first(where: { $0.id == id }) else { return }
        var copy = tpl
        copy.id = UUID().uuidString
        copy.name = "\(tpl.name) 2"
        templates.insert(copy, at: 0)
        if templates.count > 40 { templates.removeLast() }
        scheduleSaveTemplates()
    }

    func deleteTemplate(id: String) {
        templates.removeAll(where: { $0.id == id })
        scheduleSaveTemplates()
    }

    func createMacroButton(fromTemplate tpl: NviryaMacroTemplate) {
        pushMacroUndo()
        let pos = findFreeBtnSlot()
        let m = NviryaMacro(
            name: String(tpl.name.prefix(12)),
            on: true,
            mode: .toggle,
            interval: 120,
            loops: 1,
            speed: 1.0,
            templateId: tpl.id,
            btnX: pos.0,
            btnY: pos.1,
            steps: []
        )
        cfg.macros.append(m)
        cfg.macroEnabled = true
        showToast("\(tr("Create Button")): \(m.name)")
    }

    func exportTemplateJSON(_ tpl: NviryaMacroTemplate) -> String {
        let enc = JSONEncoder()
        enc.outputFormatting = [.prettyPrinted]
        guard let data = try? enc.encode(tpl), let s = String(data: data, encoding: .utf8) else { return "{}" }
        return s
    }

    @discardableResult
    func importTemplateJSON(_ raw: String) -> Bool {
        guard let data = raw.trimmingCharacters(in: .whitespacesAndNewlines).data(using: .utf8),
              var tpl = try? JSONDecoder().decode(NviryaMacroTemplate.self, from: data) else {
            showToast("Invalid Template JSON")
            return false
        }
        tpl.id = UUID().uuidString
        tpl.ev = Array(tpl.ev.prefix(3500))
        templates.insert(tpl, at: 0)
        if templates.count > 40 { templates.removeLast() }
        scheduleSaveTemplates()
        showToast("Imported: \(tpl.name)")
        return true
    }

    func testPlayTemplate(_ tpl: NviryaMacroTemplate) {
        guard isStreamingActive, !tpl.ev.isEmpty else { return }
        Task { [weak self] in
            guard let self else { return }
            let slot = self.touchEngine.acquireSlot(owner: "tpl_\(tpl.id)")
            defer { self.touchEngine.releaseOwner("tpl_\(tpl.id)") }
            await self.playRawEvents(tpl.ev, speed: 1.0, owner: "tpl_\(tpl.id)", slot: slot)
        }
    }

    private func playRawEvents(_ evs: [NviryaRawEvent], speed: Double, owner: String, slot: Int) async {
        let spd = nvClamp(speed, 0.5, 2.5)
        var prevT = 0.0
        for ev in evs {
            if Task.isCancelled || !isStreamingActive { break }
            let dt = max(0, (ev.t - prevT) / spd)
            prevT = ev.t
            if dt >= 1.0 {
                try? await Task.sleep(nanoseconds: UInt64(dt * 1_000_000))
            }
            while let until = macrosPausedUntil, until > Date(), !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 60_000_000)
            }
            touchEngine.send(phase: ev.phase, xPct: ev.x, yPct: ev.y, slot: slot, owner: owner)
            if ev.phase == NativeTouchPhase.down {
                emitRipple(xPct: ev.x, yPct: ev.y, colorHex: 0x22D37D)
            }
        }
    }

    // MARK: 2K Screenshot Capture

    func captureScreenshot() {
        guard !isCapturingScreenshot else { return }
        isCapturingScreenshot = true
        let clean = cfg.shotCleanUi
        let prevPanel = panelOpen
        let prevHidden = captureHidden
        if clean {
            panelOpen = false
            captureHidden = true
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + (clean ? 0.14 : 0.03)) { [weak self] in
            guard let self else { return }
            defer {
                if clean {
                    self.captureHidden = prevHidden
                    self.panelOpen = prevPanel
                }
                self.isCapturingScreenshot = false
            }
            guard let window = UIApplication.shared.connectedScenes
                .compactMap({ $0 as? UIWindowScene })
                .flatMap({ $0.windows })
                .first(where: { $0.isKeyWindow }) else {
                self.showToast("Capture failed")
                return
            }
            let renderer = UIGraphicsImageRenderer(bounds: window.bounds)
            let raw = renderer.image { _ in
                window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
            }
            let cfgSnapshot = self.cfg
            self.storageQueue.async { [weak self] in
                guard let result = NviryaScreenshotStudio.renderProcessed(from: raw, cfg: cfgSnapshot) else {
                    DispatchQueue.main.async { self?.showToast("Capture failed") }
                    return
                }
                DispatchQueue.main.async {
                    guard let self else { return }
                    self.lastScreenshot = result.image
                    self.lastScreenshotData = result.data
                    self.lastScreenshotExt = result.ext
                    self.showingScreenshotPreview = true
                }
            }
        }
    }

    func enterCleanCaptureMode() {
        captureHidden = true
        captureTempReveal = false
        editingLayout = false
        toastMessage = nil
        toastWorkItem?.cancel()
        Haptics.light()
    }

    func toggleUIByGesture() {
        if captureHidden {
            captureHidden = false
            uiHiddenByGesture = false
            Haptics.light()
            showToast(tr("UI Shown"), seconds: 1.8)
            return
        }
        if cfg.hideUiWhenCapturing && isSystemCaptured && !captureTempReveal {
            captureTempReveal = true
            uiHiddenByGesture = false
            Haptics.light()
            showToast(tr("UI Shown"), seconds: 1.8)
            return
        }
        guard cfg.threeFingerToggleUI else {
            if uiHiddenByGesture {
                uiHiddenByGesture = false
                Haptics.light()
                showToast(tr("UI Shown"), seconds: 1.8)
            }
            return
        }
        uiHiddenByGesture.toggle()
        Haptics.light()
        let hiddenMsg = cfg.keepMacrosWhenUiHidden
            ? tr("Menu Hidden (Macros kept · 3-finger double-tap)")
            : tr("UI Hidden (3-finger double-tap to show)")
        showToast(uiHiddenByGesture ? hiddenMsg : tr("UI Shown"), seconds: 1.8)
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
            applyFilterPreset("off")
            showToast("\(tr("Balanced"))")
        case "cinema":
            cfg.oledDim = 0
            applyFilterPreset("genshin_vivid")
            showToast("\(tr("Cinema"))")
        case "lyre":
            lyre.applyHumanStyle("pro", silent: true)
            panelOpen = false
            lyre.openBar(withDrawer: true)
            showToast("\(tr("Co-op Lyre"))")
        case "afk":
            cfg.oledDim = 0.45
            cfg.afkGuard = true
            showToast("\(tr("AFK Eco"))")
        default: break
        }
    }

    func applyFilterPreset(_ id: String) {
        cfg.fxPresetId = id
        if let p = NviryaFilters.all.first(where: { $0.id == id }) {
            cfg.fxContrast = p.contrast
            cfg.fxSaturation = p.saturation
            cfg.fxBrightness = p.brightness
            cfg.fxHueDeg = p.hueDeg
            cfg.fxGrayscale = p.grayscale
            cfg.fxTintAlpha = p.tintAlpha
            cfg.fxVignette = p.vignette
        }
    }

    func resetPictureSettings() {
        applyFilterPreset("off")
        cfg.fxSepia = 0
        cfg.fxTintId = ""
        cfg.sharpen = 0
        cfg.oledDim = 0
    }

    func resetViewTransform() {
        cfg.viewZoom = 1.0
        cfg.viewX = 0.0
        cfg.viewY = 0.0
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

    // MARK: Macro CRUD, History, Presets & Portable JSON

    func macroMatchesScope(_ m: NviryaMacro) -> Bool {
        if m.gameScope.isEmpty || m.gameScope == "global" { return true }
        if activeGameKey.isEmpty || activeGameKey == "global" { return true }
        return m.gameScope == activeGameKey
    }

    func pushMacroUndo() {
        if macroUndoStack.last == cfg.macros { return }
        if macroUndoStack.count >= 25 { macroUndoStack.removeFirst() }
        macroUndoStack.append(cfg.macros)
        macroRedoStack.removeAll()
        macroUndoCount = macroUndoStack.count
        macroRedoCount = 0
    }

    func undoMacros() {
        guard let prev = macroUndoStack.popLast() else { return }
        macroRedoStack.append(cfg.macros)
        cfg.macros = prev
        macroUndoCount = macroUndoStack.count
        macroRedoCount = macroRedoStack.count
    }

    func redoMacros() {
        guard let next = macroRedoStack.popLast() else { return }
        macroUndoStack.append(cfg.macros)
        cfg.macros = next
        macroUndoCount = macroUndoStack.count
        macroRedoCount = macroRedoStack.count
    }

    func addMacro() {
        pushMacroUndo()
        let idx = cfg.macros.count + 1
        let yPos = nvClamp(26.0 + Double(cfg.macros.count % 5) * 13.0, 14.0, 82.0)
        let m = NviryaMacro(
            name: "Macro \(idx)",
            on: true,
            mode: .toggle,
            interval: 60,
            loops: 0,
            speed: 1.0,
            btnX: 93,
            btnY: yPos,
            gameScope: "global",
            steps: [NviryaMacroStep(t: .tap, x: 50, y: 50, hold: 18, wait: 25)]
        )
        cfg.macros.append(m)
        cfg.macroEnabled = true
    }

    func addMacro(fromPreset presetId: String) {
        guard let def = NviryaMacro.presets().first(where: { $0.id == presetId }) else { return }
        pushMacroUndo()
        var m = def.build()
        m.id = UUID().uuidString
        cfg.macros.append(m)
        cfg.macroEnabled = true
        showToast(def.title, seconds: 1.5)
    }

    func duplicateMacro(id: String) {
        guard let orig = cfg.macros.first(where: { $0.id == id }) else { return }
        pushMacroUndo()
        var copy = orig
        copy.id = UUID().uuidString
        copy.name = "\(orig.name) 2"
        copy.btnY = nvClamp(orig.btnY + 11, 12, 86)
        copy.steps = orig.steps.map { s in
            var sc = s
            sc.id = UUID().uuidString
            return sc
        }
        cfg.macros.append(copy)
    }

    func deleteMacro(id: String) {
        pushMacroUndo()
        stopMacro(id: id)
        cfg.macros.removeAll(where: { $0.id == id })
    }

    func addStep(toMacroId macroId: String, type: NviryaStepType) {
        guard let idx = cfg.macros.firstIndex(where: { $0.id == macroId }) else { return }
        pushMacroUndo()
        var step = NviryaMacroStep(t: type)
        if type == .bar {
            step = NviryaMacroStep(t: .bar, x: 60, y: 42, w: 30, h: 24, opts: 3, gap: 1.4, pad: 15, pick: .randNr, gaussDist: true, hold: 18, wait: 20)
        } else if type == .swipe || type == .elastic {
            step = NviryaMacroStep(t: type, x: 25, y: 65, x2: 25, y2: 35, dur: 240, hold: 20, wait: 20)
        } else if type == .multi {
            step = NviryaMacroStep(t: .multi, x: 35, y: 55, x2: 65, y2: 55, hold: 28, wait: 20)
        } else if type == .circle {
            step = NviryaMacroStep(t: .circle, x: 50, y: 55, rad: 8, cnt: 10, dur: 650, wait: 60)
        } else if type == .zone {
            step = NviryaMacroStep(t: .zone, x: 60, y: 40, w: 20, h: 24, rows: 3, cols: 1, hold: 16, wait: 10)
        } else if type == .hold {
            step = NviryaMacroStep(t: .hold, x: 50, y: 50, dur: 350, wait: 40)
        } else if type == .wait {
            step = NviryaMacroStep(t: .wait, wait: 150)
        }
        cfg.macros[idx].steps.append(step)
    }

    func duplicateStep(macroId: String, stepId: String) {
        guard let mIdx = cfg.macros.firstIndex(where: { $0.id == macroId }),
              let sIdx = cfg.macros[mIdx].steps.firstIndex(where: { $0.id == stepId }) else { return }
        pushMacroUndo()
        var copy = cfg.macros[mIdx].steps[sIdx]
        copy.id = UUID().uuidString
        copy.x = nvClamp(copy.x + 3, 2, 96)
        copy.y = nvClamp(copy.y + 3, 4, 94)
        cfg.macros[mIdx].steps.insert(copy, at: sIdx + 1)
    }

    func moveStep(macroId: String, from: Int, to: Int) {
        guard let mIdx = cfg.macros.firstIndex(where: { $0.id == macroId }) else { return }
        let count = cfg.macros[mIdx].steps.count
        guard from >= 0, from < count, to >= 0, to < count, from != to else { return }
        pushMacroUndo()
        let item = cfg.macros[mIdx].steps.remove(at: from)
        cfg.macros[mIdx].steps.insert(item, at: to)
    }

    func deleteStep(macroId: String, stepId: String) {
        guard let idx = cfg.macros.firstIndex(where: { $0.id == macroId }) else { return }
        pushMacroUndo()
        cfg.macros[idx].steps.removeAll(where: { $0.id == stepId })
    }

    func exportSingleMacroJSON(_ m: NviryaMacro) -> String {
        let enc = JSONEncoder()
        enc.outputFormatting = [.prettyPrinted]
        guard let data = try? enc.encode(m), let s = String(data: data, encoding: .utf8) else { return "{}" }
        return s
    }

    func importSingleMacroJSON(_ raw: String) -> Bool {
        guard let data = raw.trimmingCharacters(in: .whitespacesAndNewlines).data(using: .utf8) else {
            showToast("Invalid JSON")
            return false
        }
        let normalizedData: Data
        if var dict = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] {
            if let mode = dict["mode"] as? String { dict["mode"] = mode.lowercased() }
            if let size = dict["btnSizeDp"] { dict["btnSize"] = size }
            if var rawSteps = dict["steps"] as? [[String: Any]] {
                for i in rawSteps.indices {
                    if let t = (rawSteps[i]["t"] as? String)?.lowercased() {
                        switch t {
                        case "choice": rawSteps[i]["t"] = "bar"
                        case "area": rawSteps[i]["t"] = "zone"
                        case "repeat": rawSteps[i]["t"] = "wait"
                        default: rawSteps[i]["t"] = t
                        }
                    }
                    if let p = (rawSteps[i]["pick"] as? String)?.lowercased() {
                        rawSteps[i]["pick"] = (p == "randnr") ? "rand_nr" : p
                    }
                }
                dict["steps"] = rawSteps
            }
            normalizedData = (try? JSONSerialization.data(withJSONObject: dict)) ?? data
        } else {
            normalizedData = data
        }
        guard var decoded = try? JSONDecoder().decode(NviryaMacro.self, from: normalizedData) else {
            showToast("Invalid Macro JSON")
            return false
        }
        pushMacroUndo()
        decoded.id = UUID().uuidString
        decoded.steps = decoded.steps.map { s in var sc = s; sc.id = UUID().uuidString; return sc }
        cfg.macros.append(decoded)
        cfg.macroEnabled = true
        showToast("Imported: \(decoded.name)", seconds: 1.6)
        return true
    }

    func resetDefaultMacros() {
        pushMacroUndo()
        stopAllMacros()
        cfg.macros = NviryaMacro.defaultMacros()
        showToast("Default macros restored")
    }

    // MARK: Macro Execution

    func testRunMacro(_ m: NviryaMacro) {
        startMacro(m, once: true)
    }

    private var activeHotkeyMacros: [String: String] = [:] // hotkey -> macroId

    func handleControllerHotkey(_ code: String, pressed: Bool) {
        guard isStreamingActive, cfg.macroEnabled, !code.isEmpty else { return }
        if !pressed {
            if let mid = activeHotkeyMacros.removeValue(forKey: code) {
                stopMacro(id: mid)
            }
            return
        }
        for m in cfg.macros where m.on && m.hotkey == code && macroMatchesScope(m) {
            switch m.mode {
            case .hold:
                activeHotkeyMacros[code] = m.id
                startMacro(m)
            case .once:
                startMacro(m, once: true)
            case .toggle:
                toggleMacro(m)
            }
        }
    }

    func releaseControllerHotkeys() {
        for (_, mid) in activeHotkeyMacros { stopMacro(id: mid) }
        activeHotkeyMacros.removeAll()
    }

    func toggleMacro(_ m: NviryaMacro) {
        if runningMacroIDs.contains(m.id) {
            stopMacro(id: m.id)
        } else {
            startMacro(m, once: m.mode == .once)
        }
    }

    func startMacro(_ m: NviryaMacro, once: Bool = false) {
        let linkedTpl = !m.templateId.isEmpty ? templates.first(where: { $0.id == m.templateId }) : nil
        guard isStreamingActive, (!m.steps.isEmpty || (linkedTpl?.ev.isEmpty == false)) else { return }
        if macroTasks[m.id] != nil { return }
        runningMacroIDs.insert(m.id)
        let effectiveMaxMin = (m.autoStopMin > 0) ? m.autoStopMin : cfg.macroMaxMin
        let deadline: Date? = (!once && effectiveMaxMin > 0)
            ? Date().addingTimeInterval(Double(nvClamp(effectiveMaxMin, 1, 240)) * 60.0) : nil
        let task = Task { [weak self] in
            guard let self else { return }
            var completedNaturally = false
            defer {
                self.touchEngine.releaseOwner(m.id)
                self.macroTasks.removeValue(forKey: m.id)
                self.runningMacroIDs.remove(m.id)
                self.runningStepIndex.removeValue(forKey: m.id)
                if completedNaturally && !once && !m.chainId.isEmpty,
                   let next = self.cfg.macros.first(where: { $0.id == m.chainId && $0.id != m.id }) {
                    self.startMacro(next)
                }
            }
            if m.delayMs > 0 {
                try? await Task.sleep(nanoseconds: UInt64(nvClamp(m.delayMs, 0, 5000) * 1_000_000))
            }
            var cycle = 0
            let maxLoops = once ? 1 : m.loops
            var nextBreak = (self.cfg.macroHumanCadence && self.cfg.macroMicroBreakEvery > 0)
                ? max(3, self.cfg.macroMicroBreakEvery + Int.random(in: -2...2)) : 0
            while !Task.isCancelled && self.isStreamingActive {
                if let deadline, Date() >= deadline {
                    completedNaturally = true
                    break
                }
                while let until = self.macrosPausedUntil, until > Date(), !Task.isCancelled {
                    try? await Task.sleep(nanoseconds: 60_000_000)
                }
                if let tpl = linkedTpl, !tpl.ev.isEmpty {
                    let slot = self.touchEngine.acquireSlot(owner: m.id)
                    await self.playRawEvents(tpl.ev, speed: nvClamp(m.speed, 0.5, 2.5), owner: m.id, slot: slot)
                } else {
                    for (sIdx, step) in m.steps.enumerated() {
                        if Task.isCancelled || !self.isStreamingActive { break }
                        while let until = self.macrosPausedUntil, until > Date(), !Task.isCancelled {
                            try? await Task.sleep(nanoseconds: 60_000_000)
                        }
                        self.runningStepIndex[m.id] = sIdx
                        let slot = self.touchEngine.acquireSlot(owner: m.id)
                        let reps = max(1, step.rep)
                        for _ in 0..<reps {
                            if Task.isCancelled { break }
                            await self.runStep(step, owner: m.id, slot: slot, speed: nvClamp(m.speed, 0.5, 2.5))
                        }
                    }
                }
                cycle += 1
                if maxLoops > 0 && cycle >= maxLoops {
                    completedNaturally = true
                    break
                }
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
        touchEngine.releaseOwner(id)
        runningMacroIDs.remove(id)
        runningStepIndex.removeValue(forKey: id)
    }

    func stopAllMacros() {
        for (_, t) in macroTasks { t.cancel() }
        macroTasks.removeAll()
        runningMacroIDs.removeAll()
        runningStepIndex.removeAll()
        touchEngine.releaseAll()
    }

    private func runStep(_ s: NviryaMacroStep, owner: String, slot: Int, speed: Double) async {
        switch s.t {
        case .wait:
            let ms = nvJitterTime(s.wait) / speed
            try? await Task.sleep(nanoseconds: UInt64(max(1, ms) * 1_000_000))
        case .tap:
            await tapAt(x: s.x, y: s.y, hold: s.hold, owner: owner, slot: slot, speed: speed)
        case .hold:
            await tapAt(x: s.x, y: s.y, hold: s.dur, owner: owner, slot: slot, speed: speed)
        case .burst:
            let count = nvClamp(s.cnt, 2, 30)
            for idx in 0..<count {
                if Task.isCancelled { break }
                let ox = nvClamp(s.x + nvRandRange(-s.spread, s.spread), 1, 99)
                let oy = nvClamp(s.y + nvRandRange(-s.spread, s.spread), 1, 99)
                await tapAt(x: ox, y: oy, hold: s.hold, owner: owner, slot: slot, speed: speed)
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
                    await tapAt(x: tx, y: ty, hold: s.hold, owner: owner, slot: slot, speed: speed)
                }
            }
        case .bar:
            await runDialogBoxes(s, owner: owner, slot: slot, speed: speed)
        case .multi:
            let slot2 = touchEngine.acquireSlot(owner: owner)
            let holdMs = max(10, nvJitterTime(s.hold) / speed)
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x, yPct: s.y, slot: slot, jitterPx: nvRandGauss() * 2, owner: owner)
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x2, yPct: s.y2, slot: slot2, jitterPx: nvRandGauss() * 2, owner: owner)
            try? await Task.sleep(nanoseconds: UInt64(holdMs * 1_000_000))
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x2, yPct: s.y2, slot: slot2, owner: owner)
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x, yPct: s.y, slot: slot, owner: owner)
        case .swipe, .elastic:
            let dur = max(16, nvJitterTime(s.dur) / speed)
            let steps = max(4, Int(dur / 16))
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x, yPct: s.y, slot: slot, owner: owner)
            for k in 1...steps {
                if Task.isCancelled { break }
                let t = Double(k) / Double(steps)
                let cx = s.x + (s.x2 - s.x) * t
                let cy = s.y + (s.y2 - s.y) * t
                touchEngine.send(phase: NativeTouchPhase.move, xPct: cx, yPct: cy, slot: slot, owner: owner)
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
            if s.t == .elastic {
                if s.hold > 0 { try? await Task.sleep(nanoseconds: UInt64((s.hold / speed) * 1_000_000)) }
                touchEngine.send(phase: NativeTouchPhase.move, xPct: s.x, yPct: s.y, slot: slot, owner: owner)
            }
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.t == .elastic ? s.x : s.x2, yPct: s.t == .elastic ? s.y : s.y2, slot: slot, owner: owner)
        case .circle:
            let dur = max(80, nvJitterTime(s.dur) / speed)
            let steps = max(8, Int(dur / 16))
            touchEngine.send(phase: NativeTouchPhase.down, xPct: s.x + s.rad, yPct: s.y, slot: slot, owner: owner)
            for k in 1...steps {
                if Task.isCancelled { break }
                let ang = Double(k) / Double(steps) * .pi * 2.0
                let cx = nvClamp(s.x + cos(ang) * s.rad, 1, 99)
                let cy = nvClamp(s.y + sin(ang) * s.rad, 1, 99)
                touchEngine.send(phase: NativeTouchPhase.move, xPct: cx, yPct: cy, slot: slot, owner: owner)
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
            touchEngine.send(phase: NativeTouchPhase.up, xPct: s.x + s.rad, yPct: s.y, slot: slot, owner: owner)
        }
        if s.t != .wait && s.wait > 0 && !Task.isCancelled {
            let ms = nvJitterTime(s.wait) / speed
            try? await Task.sleep(nanoseconds: UInt64(max(1, ms) * 1_000_000))
        }
    }

    private func tapAt(x: Double, y: Double, hold: Double, owner: String, slot: Int, speed: Double) async {
        let jx = nvRandGauss() * 2.0
        let jy = nvRandGauss() * 2.0
        let holdMs = max(10, nvJitterTime(hold) / speed)
        touchEngine.send(phase: NativeTouchPhase.down, xPct: x, yPct: y, slot: slot, jitterPx: jx, owner: owner)
        if cfg.macroRipple {
            let color = cfg.macros.first(where: { $0.id == owner })?.btnColorHex ?? 0x22D37D
            emitRipple(xPct: x, yPct: y, colorHex: color)
        }
        try? await Task.sleep(nanoseconds: UInt64(holdMs * 1_000_000))
        touchEngine.send(phase: NativeTouchPhase.up, xPct: x, yPct: y, slot: slot, jitterPx: jy, owner: owner)
    }

    private func runDialogBoxes(_ s: NviryaMacroStep, owner: String, slot: Int, speed: Double) async {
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
            await tapAt(x: tx, y: ty, hold: s.hold, owner: owner, slot: slot, speed: speed)
        }
    }

    // MARK: Persistence & Session Timer (Off-Main Utility Queue)

    private func scheduleSave() {
        notifyDspAndPower()
        saveWorkItem?.cancel()
        let copy = cfg
        let key = Self.storageKey
        let item = DispatchWorkItem { [weak self] in
            self?.storageQueue.async {
                if let data = try? JSONEncoder().encode(copy) {
                    UserDefaults.standard.set(data, forKey: key)
                }
            }
        }
        saveWorkItem = item
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25, execute: item)
    }

    private func startSessionLoop() {
        sessionTimerTask?.cancel()
        sessionTimerTask = Task { [weak self] in
            var tick = 0
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                guard let self else { break }
                tick &+= 1
                self.updateSessionText()
                // Input Guard: sweep orphaned synthetic slots every 4s
                if tick % 4 == 0 {
                    var owners = self.runningMacroIDs
                    if self.lyre.playing { owners.insert("lyre") }
                    if self.cfg.gyroAim { owners.insert("gyro") }
                    self.touchEngine.purgeOrphans(activeOwners: owners)
                }
                // Optional Pixel Guard (beta): stop macros if screen fades completely black
                if tick % 2 == 0 && self.isStreamingActive && self.cfg.macroPixelGuard && !self.runningMacroIDs.isEmpty {
                    self.checkPixelGuardBlackScreen()
                }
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

    private func checkPixelGuardBlackScreen() {
        guard !afkBlackout,
              let window = UIApplication.shared.connectedScenes
                .compactMap({ $0 as? UIWindowScene })
                .flatMap({ $0.windows })
                .first(where: { $0.isKeyWindow }) else { return }
        let sampleSize = CGSize(width: 8, height: 8)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1.0
        let img = UIGraphicsImageRenderer(size: sampleSize, format: format).image { _ in
            window.drawHierarchy(in: CGRect(origin: .zero, size: sampleSize), afterScreenUpdates: false)
        }
        guard let cg = img.cgImage,
              let data = cg.dataProvider?.data,
              let ptr = CFDataGetBytePtr(data) else { return }
        let len = CFDataGetLength(data)
        let bpp = max(4, cg.bitsPerPixel / 8)
        var sum = 0.0
        var count = 0
        var idx = 0
        while idx + 2 < len {
            sum += Double(ptr[idx]) + Double(ptr[idx + 1]) + Double(ptr[idx + 2])
            count += 3
            idx += bpp
        }
        if count > 0 && (sum / Double(count)) < 6.0 {
            stopAllMacros()
            showToast("Pixel Guard stopped macros (black screen)")
        }
    }

    private func updateSessionText() {
        let limitSec = Double(nvClamp(cfg.sessionLimitMin, 15, 600) * 60)
        let rem = max(0, limitSec - Date().timeIntervalSince(sessionStart))
        let total = Int(ceil(rem))
        let h = total / 3600
        let m = (total % 3600) / 60
        let s = total % 60
        let formatted = h > 0
            ? String(format: "%d:%02d:%02d", h, m, s)
            : String(format: "%02d:%02d", m, s)
        if sessionClock.remainingText != formatted {
            sessionClock.remainingText = formatted
        }
        let remMin = rem / 60.0
        let lvl = remMin <= 3 ? 2 : (remMin <= 10 ? 1 : 0)
        if sessionClock.warningLevel != lvl {
            sessionClock.warningLevel = lvl
        }
        if isStreamingActive && cfg.sessionTimer && allowsSessionTimerAlerts() {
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
