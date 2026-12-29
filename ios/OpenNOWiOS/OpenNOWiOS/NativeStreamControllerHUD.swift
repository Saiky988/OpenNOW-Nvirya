import Foundation
import CoreGraphics

enum NviryaControllerGlyphFamily: String, Equatable {
    case xbox, playstation, nintendo, generic

    var tabLabels: (prev: String, next: String) {
        switch self {
        case .playstation: return ("L1", "R1")
        case .nintendo: return ("L", "R")
        default: return ("LB", "RB")
        }
    }

    var confirmLabel: String {
        switch self {
        case .playstation: return "✕"
        case .nintendo: return "A"
        default: return "A"
        }
    }

    var backLabel: String {
        switch self {
        case .playstation: return "○"
        case .nintendo: return "B"
        default: return "B"
        }
    }

    #if canImport(GameController)
    static func detect(from controller: GCController?) -> NviryaControllerGlyphFamily {
        guard let controller else { return .generic }
        let name = "\(controller.productCategory) \(controller.vendorName ?? "")".lowercased()
        if name.contains("dualsense") || name.contains("dualshock") || name.contains("playstation") || name.contains("ps4") || name.contains("ps5") {
            return .playstation
        }
        if name.contains("switch") || name.contains("joy-con") || name.contains("nintendo") || name.contains("pro controller") {
            return .nintendo
        }
        if name.contains("xbox") || name.contains("backbone") || name.contains("gamesir") || name.contains("kishi") {
            return .xbox
        }
        return .generic
    }
    #endif
}

enum NativeStreamControllerShortcutAction: String, Codable, CaseIterable, Identifiable {
    case none, controls, stats, toggleUiKeepMacros, cleanCapture, mute, touchLock, afkBlackout, unstickTouch, lyrePlayPause, lyreNext, mouseMode
    var id: String { rawValue }
    var label: String {
        switch self {
        case .none: return "Unassigned"
        case .controls: return "Stream HUD"
        case .stats: return "Toggle stats"
        case .toggleUiKeepMacros: return "Toggle UI (Keep Macros)"
        case .cleanCapture: return "Clean Capture Mode"
        case .mute: return "Mute Audio"
        case .touchLock: return "Touch Lock"
        case .afkBlackout: return "AFK Blackout"
        case .unstickTouch: return "Unstick Touch"
        case .lyrePlayPause: return "Lyre Play / Pause"
        case .lyreNext: return "Lyre Next Song"
        case .mouseMode: return "Toggle Mouse Mode"
        }
    }
}

struct NativeStreamControllerShortcuts: Codable, Equatable {
    var firstButton = ""
    var secondButton = ""
    var firstAction: NativeStreamControllerShortcutAction = .controls
    var secondAction: NativeStreamControllerShortcutAction = .stats
    var holdMenuOpensControls: Bool = true
    var l3r3OpensControls: Bool = true

    private enum CodingKeys: String, CodingKey {
        case firstButton, secondButton, firstAction, secondAction, holdMenuOpensControls, l3r3OpensControls
    }

    init() {}

    init(from decoder: Decoder) throws {
        self.init()
        let c = try decoder.container(keyedBy: CodingKeys.self)
        firstButton = try c.decodeIfPresent(String.self, forKey: .firstButton) ?? firstButton
        secondButton = try c.decodeIfPresent(String.self, forKey: .secondButton) ?? secondButton
        firstAction = try c.decodeIfPresent(NativeStreamControllerShortcutAction.self, forKey: .firstAction) ?? firstAction
        secondAction = try c.decodeIfPresent(NativeStreamControllerShortcutAction.self, forKey: .secondAction) ?? secondAction
        holdMenuOpensControls = try c.decodeIfPresent(Bool.self, forKey: .holdMenuOpensControls) ?? holdMenuOpensControls
        l3r3OpensControls = try c.decodeIfPresent(Bool.self, forKey: .l3r3OpensControls) ?? l3r3OpensControls
    }

    func action(for button: String) -> NativeStreamControllerShortcutAction {
        guard !button.isEmpty else { return .none }
        if button == firstButton { return firstAction }
        if button == secondButton { return secondAction }
        return .none
    }
}

enum NativeStreamControllerHUDCommand: Equatable { case up, down, left, right, activate, back, prevTab, nextTab, prevSub, nextSub, auxX, auxY }

enum NativeStreamControllerHUDRouting {
    static func direction(x: Float, y: Float) -> NativeStreamControllerHUDCommand? {
        guard x.isFinite, y.isFinite, max(abs(x), abs(y)) >= 0.6 else { return nil }
        if abs(y) >= abs(x) { return y > 0 ? .up : .down }
        return x > 0 ? .right : .left
    }
    static func gameState(_ state: NativeStreamGamepadState, captured: Bool) -> NativeStreamGamepadState {
        guard captured, state.connected else { return state }
        return NativeStreamGamepadState(controllerId: state.controllerId, buttons: 0, leftTrigger: 0,
            rightTrigger: 0, leftStickX: 0, leftStickY: 0, rightStickX: 0, rightStickY: 0, connected: true)
    }
}

enum NativeStreamControllerShortcutCapture { static var learning = false }

#if canImport(GameController)
import GameController

enum NativeStreamControllerButtonNames {
    static func buttons(_ controller: GCController) -> [(String, GCControllerButtonInput)] {
        var seen: Set<ObjectIdentifier> = []
        // Prefer an exposed rear/paddle name when aliases refer to the same input.
        return controller.physicalInputProfile.buttons.sorted {
            func rear(_ name: String) -> Bool { name.lowercased().contains("back") || name.lowercased().contains("paddle") }
            if rear($0.key) != rear($1.key) { return rear($0.key) }
            return $0.key < $1.key
        }.compactMap { name, button in
            guard seen.insert(ObjectIdentifier(button)).inserted else { return nil }
            return (name, button)
        }
    }
}
#endif

#if os(iOS)
import Combine
import SwiftUI

final class NativeStreamControllerButtonLearner: ObservableObject {
    @Published var status = ""
    @Published var listening = false
    private var restorations: [() -> Void] = []
    private var timeout: Task<Void, Never>?

    func start(_ learned: @escaping (String) -> Void) {
        stop()
        let controllers = GCController.controllers()
        guard !controllers.isEmpty else { status = "Connect the controller first."; return }
        listening = true
        NativeStreamControllerShortcutCapture.learning = true
        status = "Press the back button you want to assign…"
        for controller in controllers {
            controller.handlerQueue = .main
            for (name, button) in NativeStreamControllerButtonNames.buttons(controller) {
                let old = button.pressedChangedHandler
                restorations.append { [weak button] in button?.pressedChangedHandler = old }
                button.pressedChangedHandler = { [weak self] _, _, pressed in
                    guard pressed, let self, self.listening else { return }
                    self.stop()
                    self.status = "Detected: \(name)"
                    learned(name)
                }
            }
        }
        timeout = Task { @MainActor [weak self] in
            do { try await Task.sleep(nanoseconds: 10_000_000_000) } catch { return }
            guard let self else { return }
            self.stop()
            self.status = "No button detected. Assign the back button to an unused controller input and try again."
        }
    }
    func stop() {
        timeout?.cancel(); timeout = nil
        restorations.forEach { $0() }; restorations.removeAll()
        listening = false
        NativeStreamControllerShortcutCapture.learning = false
        status = ""
    }
}

struct NativeStreamControllerShortcutsView: View {
    @Binding var settings: AppSettings
    @StateObject private var learner = NativeStreamControllerButtonLearner()
    @Environment(\.scenePhase) private var scenePhase
    var body: some View {
        Form {
            Section("Built-in Combos") {
                Toggle("Hold Menu (0.55s) opens Stream HUD", isOn: $settings.controllerShortcuts.holdMenuOpensControls)
                Toggle("L3 + R3 opens Stream HUD", isOn: $settings.controllerShortcuts.l3r3OpensControls)
            }
            Section("Diagnostics") {
                NavigationLink("Live Controller Tester") {
                    NviryaControllerTesterView()
                }
            }
            shortcut("Back button 1", first: true)
            shortcut("Back button 2", first: false)
            if !learner.status.isEmpty {
                Section {
                    Text(learner.status).foregroundStyle(.secondary)
                    if learner.listening { Button("Cancel Learning") { learner.stop() } }
                }
            }
            Section {
                DisclosureGroup("How shortcuts work") {
                    Text("Choose Learn Button, then press the button on your controller.")
                    Text("Mirrored buttons share a shortcut. Assign an unused controller input to keep it separate.")
                    Text("In the stream HUD, use the D-pad or left stick to move, A to select, B to go back, and left/right to adjust sliders.")
                }
                .foregroundStyle(.secondary)
            }
        }
        .navigationTitle("Controller Shortcuts")
        .navigationBarTitleDisplayMode(.inline)
        .buttonStyle(.borderless)
        .onDisappear { learner.stop() }
        .onChange(of: scenePhase) { phase in if phase != .active { learner.stop() } }
    }
    private func shortcut(_ title: String, first: Bool) -> some View {
        let name = first ? settings.controllerShortcuts.firstButton : settings.controllerShortcuts.secondButton
        return Section {
            LabeledContent("Assigned button", value: name.isEmpty ? "None" : name)
            Picker("Action", selection: Binding(get: {
                first ? settings.controllerShortcuts.firstAction : settings.controllerShortcuts.secondAction
            }, set: { action in
                if first { settings.controllerShortcuts.firstAction = action }
                else { settings.controllerShortcuts.secondAction = action }
            })) {
                ForEach(NativeStreamControllerShortcutAction.allCases) { Text($0.label).tag($0) }
            }
            HStack {
                Button("Learn Button") {
                    learner.start { detected in
                        if first { settings.controllerShortcuts.firstButton = detected }
                        else { settings.controllerShortcuts.secondButton = detected }
                        if first && settings.controllerShortcuts.secondButton == detected { settings.controllerShortcuts.secondButton = "" }
                        if !first && settings.controllerShortcuts.firstButton == detected { settings.controllerShortcuts.firstButton = "" }
                    }
                }.disabled(learner.listening)
                Spacer()
                Button("Clear", role: .destructive) {
                    if first { settings.controllerShortcuts.firstButton = "" }
                    else { settings.controllerShortcuts.secondButton = "" }
                }.disabled(name.isEmpty || learner.listening)
            }
        } header: {
            Text(title)
        }
    }
}

@MainActor
final class NativeStreamControllerHUDNavigator: ObservableObject {
    struct Control {
        var enabled: Bool
        let activate: () -> Void
        let adjust: ((Double) -> Void)?
    }
    @Published var selected: UUID?
    private var controls: [UUID: Control] = [:]
    private var positions: [UUID: CGRect] = [:]
    func register(_ id: UUID, enabled: Bool, activate: @escaping () -> Void, adjust: ((Double) -> Void)?) {
        controls[id] = Control(enabled: enabled, activate: activate, adjust: adjust)
    }
    func remove(_ id: UUID) {
        controls[id] = nil; positions[id] = nil
        if selected == id { selected = nil }
    }
    func updatePositions(_ next: [UUID: CGRect]) {
        for (id, rect) in next where rect.width > 1 && rect.height > 1 {
            positions[id] = rect
        }
    }
    func resetPositions() {
        positions.removeAll()
        selected = nil
    }
    func selectFirst() {
        let ordered = orderedIDs()
        selected = ordered.first
    }
    private func orderedIDs() -> [UUID] {
        controls.keys.filter { controls[$0]?.enabled == true && positions[$0] != nil }.sorted {
            let a = positions[$0]!, b = positions[$1]!
            if abs(a.midY - b.midY) < 12 { return a.midX < b.midX }
            return a.midY < b.midY
        }
    }
    func handle(_ command: NativeStreamControllerHUDCommand) {
        let ordered = orderedIDs()
        guard !ordered.isEmpty else { return }
        guard let current = selected, let index = ordered.firstIndex(of: current), let curRect = positions[current] else {
            selected = ordered.first
            return
        }
        switch command {
        case .activate:
            controls[current]?.activate()
        case .left, .right:
            if let adjust = controls[current]?.adjust {
                adjust(command == .left ? -1 : 1)
            } else {
                let dir: CGFloat = command == .left ? -1 : 1
                let neighbor = ordered.filter { id in
                    guard id != current, let r = positions[id] else { return false }
                    return dir * (r.midX - curRect.midX) > 8 && abs(r.midY - curRect.midY) < max(42, curRect.height * 1.4)
                }.min { a, b in
                    let ra = positions[a]!, rb = positions[b]!
                    return abs(ra.midX - curRect.midX) + abs(ra.midY - curRect.midY) * 2 < abs(rb.midX - curRect.midX) + abs(rb.midY - curRect.midY) * 2
                }
                selected = neighbor ?? ordered[min(max(index + (command == .left ? -1 : 1), 0), ordered.count - 1)]
            }
        case .up, .down:
            let dir: CGFloat = command == .up ? -1 : 1
            let neighbor = ordered.filter { id in
                guard id != current, let r = positions[id] else { return false }
                return dir * (r.midY - curRect.midY) > 6
            }.min { a, b in
                let ra = positions[a]!, rb = positions[b]!
                return abs(ra.midY - curRect.midY) + abs(ra.midX - curRect.midX) * 0.6 < abs(rb.midY - curRect.midY) + abs(rb.midX - curRect.midX) * 0.6
            }
            selected = neighbor ?? ordered[min(max(index + (command == .up ? -1 : 1), 0), ordered.count - 1)]
        case .back, .prevTab, .nextTab, .prevSub, .nextSub, .auxX, .auxY:
            break
        }
    }
}

struct NviryaControllerLegendBar: View {
    let family: NviryaControllerGlyphFamily
    var compact: Bool = true

    var body: some View {
        let tabs = family.tabLabels
        HStack(spacing: 10) {
            glyph("\(tabs.prev)/\(tabs.next)", "Tab")
            glyph(family.confirmLabel, "OK")
            glyph("←/→", "Tune")
            glyph(family.backLabel, "Back")
        }
        .padding(.horizontal, 10)
        .padding(.vertical, compact ? 6 : 8)
        .frame(maxWidth: .infinity)
        .background(Color(red: 0.04, green: 0.05, blue: 0.07).opacity(0.88))
    }

    private func glyph(_ key: String, _ label: String) -> some View {
        HStack(spacing: 4) {
            Text(key)
                .font(.system(size: 9.5, weight: .bold, design: .monospaced))
                .foregroundStyle(Color(red: 0.13, green: 0.83, blue: 0.49))
                .padding(.horizontal, 5).padding(.vertical, 2)
                .background(Color.white.opacity(0.10), in: RoundedRectangle(cornerRadius: 4))
            Text(label)
                .font(.system(size: 10, weight: .medium))
                .foregroundStyle(.white.opacity(0.72))
        }
    }
}

struct NativeStreamHUDPositions: PreferenceKey {
    static var defaultValue: [UUID: CGRect] = [:]
    static func reduce(value: inout [UUID: CGRect], nextValue: () -> [UUID: CGRect]) { value.merge(nextValue()) { _, next in next } }
}
private struct NativeStreamHUDNavigatorKey: EnvironmentKey {
    static let defaultValue: NativeStreamControllerHUDNavigator? = nil
}
extension EnvironmentValues {
    var controllerHUDNavigator: NativeStreamControllerHUDNavigator? {
        get { self[NativeStreamHUDNavigatorKey.self] }
        set { self[NativeStreamHUDNavigatorKey.self] = newValue }
    }
}

private struct NativeStreamHUDControl: ViewModifier {
    @Environment(\.controllerHUDNavigator) private var navigator
    let activate: () -> Void
    var adjust: ((Double) -> Void)?
    func body(content: Content) -> some View {
        if let navigator { content.modifier(NativeStreamActiveHUDControl(navigator: navigator, activate: activate, adjust: adjust)) }
        else { content }
    }
}
private struct NativeStreamActiveHUDControl: ViewModifier {
    @ObservedObject var navigator: NativeStreamControllerHUDNavigator
    @Environment(\.isEnabled) private var enabled
    @State private var id = UUID()
    let activate: () -> Void
    let adjust: ((Double) -> Void)?
    func body(content: Content) -> some View {
        content
            .id(id)
            .background(GeometryReader { proxy in Color.clear.preference(key: NativeStreamHUDPositions.self, value: [id: proxy.frame(in: .global)]) })
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(Color(red: 0.13, green: 0.83, blue: 0.49), lineWidth: navigator.selected == id ? 2 : 0).allowsHitTesting(false))
            .onAppear { navigator.register(id, enabled: enabled, activate: activate, adjust: adjust) }
            .onChange(of: enabled) { next in navigator.register(id, enabled: next, activate: activate, adjust: adjust) }
            .onDisappear { navigator.remove(id) }
    }
}
extension View {
    func controllerHUDControl(activate: @escaping () -> Void, adjust: ((Double) -> Void)? = nil) -> some View {
        modifier(NativeStreamHUDControl(activate: activate, adjust: adjust))
    }
}

struct NviryaControllerTesterView: View {
    @State private var name = "No controller connected"
    @State private var family = NviryaControllerGlyphFamily.generic
    @State private var batteryText = "—"
    @State private var lx: CGFloat = 0
    @State private var ly: CGFloat = 0
    @State private var rx: CGFloat = 0
    @State private var ry: CGFloat = 0
    @State private var lt: CGFloat = 0
    @State private var rt: CGFloat = 0
    @State private var activeButtons: Set<String> = []
    private let poll = Timer.publish(every: 1.0 / 30.0, on: .main, in: .common).autoconnect()

    var body: some View {
        List {
            Section("Connected Device") {
                LabeledContent("Name", value: name)
                LabeledContent("Family", value: family.rawValue.uppercased())
                LabeledContent("Battery", value: batteryText)
                Button("Test Vibration") { Haptics.medium() }
            }
            Section("Sticks") {
                HStack(spacing: 24) {
                    Spacer()
                    stickPad(x: lx, y: ly, label: "L-Stick")
                    stickPad(x: rx, y: ry, label: "R-Stick")
                    Spacer()
                }
                .padding(.vertical, 6)
            }
            Section("Triggers") {
                ProgressView(value: lt) { Text("LT / L2: \(Int(lt * 100))%") }
                ProgressView(value: rt) { Text("RT / R2: \(Int(rt * 100))%") }
            }
            Section("Buttons") {
                let names = ["A", "B", "X", "Y", "LB", "RB", "L3", "R3", "↑", "↓", "←", "→", "MENU", "OPT"]
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 52))], spacing: 8) {
                    ForEach(names, id: \.self) { b in
                        let on = activeButtons.contains(b)
                        Text(b)
                            .font(.system(size: 11, weight: .bold, design: .monospaced))
                            .frame(maxWidth: .infinity).padding(.vertical, 6)
                            .background(on ? Color(red: 0.13, green: 0.83, blue: 0.49) : Color.secondary.opacity(0.16), in: RoundedRectangle(cornerRadius: 6))
                            .foregroundStyle(on ? Color.black : Color.primary)
                    }
                }
                .padding(.vertical, 4)
            }
        }
        .navigationTitle("Controller Tester")
        .onReceive(poll) { _ in sample() }
        .onAppear { sample() }
    }

    private func stickPad(x: CGFloat, y: CGFloat, label: String) -> some View {
        VStack(spacing: 6) {
            ZStack {
                Circle().fill(Color.secondary.opacity(0.14)).frame(width: 82, height: 82)
                Circle().stroke(Color(red: 0.13, green: 0.83, blue: 0.49).opacity(0.4), lineWidth: 1).frame(width: 24, height: 24)
                Circle().fill(Color(red: 0.13, green: 0.83, blue: 0.49)).frame(width: 14, height: 14)
                    .offset(x: x * 32, y: -y * 32)
            }
            Text("\(label) (\(String(format: "%.2f", x)), \(String(format: "%.2f", y)))")
                .font(.system(size: 9.5, design: .monospaced))
                .foregroundStyle(.secondary)
        }
    }

    private func sample() {
        guard let c = GCController.controllers().first else {
            name = "No controller connected"
            family = .generic
            batteryText = "—"
            activeButtons = []
            lx = 0; ly = 0; rx = 0; ry = 0; lt = 0; rt = 0
            return
        }
        name = c.vendorName ?? c.productCategory
        family = NviryaControllerGlyphFamily.detect(from: c)
        if let bat = c.battery {
            batteryText = "\(Int(bat.batteryLevel * 100))%"
        } else {
            batteryText = "—"
        }
        guard let g = c.extendedGamepad else { return }
        lx = CGFloat(g.leftThumbstick.xAxis.value)
        ly = CGFloat(g.leftThumbstick.yAxis.value)
        rx = CGFloat(g.rightThumbstick.xAxis.value)
        ry = CGFloat(g.rightThumbstick.yAxis.value)
        lt = CGFloat(g.leftTrigger.value)
        rt = CGFloat(g.rightTrigger.value)
        var s: Set<String> = []
        if g.buttonA.isPressed { s.insert("A") }
        if g.buttonB.isPressed { s.insert("B") }
        if g.buttonX.isPressed { s.insert("X") }
        if g.buttonY.isPressed { s.insert("Y") }
        if g.leftShoulder.isPressed { s.insert("LB") }
        if g.rightShoulder.isPressed { s.insert("RB") }
        if g.leftThumbstickButton?.isPressed == true { s.insert("L3") }
        if g.rightThumbstickButton?.isPressed == true { s.insert("R3") }
        if g.dpad.up.isPressed { s.insert("↑") }
        if g.dpad.down.isPressed { s.insert("↓") }
        if g.dpad.left.isPressed { s.insert("←") }
        if g.dpad.right.isPressed { s.insert("→") }
        if g.buttonMenu.isPressed { s.insert("MENU") }
        if g.buttonOptions?.isPressed == true { s.insert("OPT") }
        activeButtons = s
    }
}
#endif
