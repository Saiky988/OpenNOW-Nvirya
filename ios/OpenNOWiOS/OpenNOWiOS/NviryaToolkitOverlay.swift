import SwiftUI
import UIKit

// MARK: - Shared Matte Palette Over Live Video (Zero Blur Lag)

private enum AssistMatte {
    static let panel = Color(red: 0.08, green: 0.10, blue: 0.12).opacity(0.95)
    static let card = Color(red: 0.13, green: 0.16, blue: 0.20)
    static let field = Color(red: 0.17, green: 0.20, blue: 0.25)
    static let border = Color.white.opacity(0.11)
    static let accent = Color(red: 0.20, green: 0.78, blue: 0.45)
}

// MARK: - GPU Video Color Adjustment Modifier (Applied to NativeStreamVideoView)

struct NviryaVideoAdjustmentModifier: ViewModifier {
    @ObservedObject private var store = NviryaToolkitStore.shared

    func body(content: Content) -> some View {
        let cfg = store.cfg
        if cfg.hasVideoAdjustments {
            content
                .brightness(cfg.fxBrightness)
                .contrast(cfg.fxContrast)
                .saturation(cfg.fxSaturation)
                .hueRotation(.degrees(cfg.fxHueDeg))
                .grayscale(cfg.fxGrayscale)
        } else {
            content
        }
    }
}

// MARK: - 3-Finger Double-Tap Window Gesture Bridge (Zero Touch Blocking)

struct ThreeFingerDoubleTapBridge: UIViewRepresentable {
    var enabled: Bool
    var onTrigger: () -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onTrigger: onTrigger)
    }

    func makeUIView(context: Context) -> BridgeHostView {
        let view = BridgeHostView()
        view.isUserInteractionEnabled = false
        view.backgroundColor = .clear
        view.coordinator = context.coordinator
        context.coordinator.enabled = enabled
        return view
    }

    func updateUIView(_ uiView: BridgeHostView, context: Context) {
        context.coordinator.onTrigger = onTrigger
        context.coordinator.enabled = enabled
        context.coordinator.updateRecognizerState()
    }

    final class BridgeHostView: UIView {
        weak var coordinator: Coordinator?

        override func didMoveToWindow() {
            super.didMoveToWindow()
            coordinator?.attach(to: window)
        }

        override func willMove(toWindow newWindow: UIWindow?) {
            if newWindow == nil {
                coordinator?.detach()
            }
            super.willMove(toWindow: newWindow)
        }
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var onTrigger: () -> Void
        var enabled: Bool = true
        private weak var attachedWindow: UIWindow?
        private var recognizer: UITapGestureRecognizer?

        init(onTrigger: @escaping () -> Void) {
            self.onTrigger = onTrigger
        }

        func attach(to window: UIWindow?) {
            if attachedWindow === window { return }
            detach()
            guard let window else { return }
            let tap = UITapGestureRecognizer(target: self, action: #selector(handleTap))
            tap.numberOfTouchesRequired = 3
            tap.numberOfTapsRequired = 2
            tap.cancelsTouchesInView = false
            tap.delaysTouchesBegan = false
            tap.delaysTouchesEnded = false
            tap.isEnabled = enabled
            tap.delegate = self
            window.addGestureRecognizer(tap)
            attachedWindow = window
            recognizer = tap
        }

        func updateRecognizerState() {
            recognizer?.isEnabled = enabled
        }

        func detach() {
            if let rec = recognizer, let win = attachedWindow {
                win.removeGestureRecognizer(rec)
            }
            recognizer = nil
            attachedWindow = nil
        }

        @objc private func handleTap() {
            guard enabled else { return }
            onTrigger()
        }

        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer) -> Bool {
            true
        }

        deinit {
            detach()
        }
    }
}

// MARK: - Root Stream Overlay (Zero High-Frequency Subscriptions)

struct NviryaToolkitOverlay: View {
    @ObservedObject var store: NviryaToolkitStore
    let inputBridge: NativeStreamInputBridge
    let isStreaming: Bool
    var onOpenControls: () -> Void = {}

    var body: some View {
        GeometryReader { geo in
            ZStack {
                videoFilterOverlay
                    .allowsHitTesting(false)

                if store.cfg.crosshair != .off && isStreaming {
                    crosshairView
                        .allowsHitTesting(false)
                }

                if isStreaming && store.cfg.sessionTimer && !store.uiHiddenByGesture {
                    SessionTimerBadgeView(clock: store.sessionClock)
                        .position(x: geo.size.width * 0.5, y: max(18, geo.safeAreaInsets.top + 14))
                        .allowsHitTesting(false)
                }

                if isStreaming && store.cfg.macroEnabled && (!store.uiHiddenByGesture || store.editingLayout) {
                    floatingMacroButtons(in: geo.size)
                }

                if isStreaming && store.cfg.quickBall && !store.uiHiddenByGesture && !store.editingLayout {
                    quickBallView(in: geo.size)
                }

                if isStreaming {
                    LyreFloatingBarHost(store: store, lyre: store.lyre, screenSize: geo.size)
                    LyreCalibrationHost(store: store, lyre: store.lyre, screenSize: geo.size)
                }

                if store.editingLayout && isStreaming {
                    layoutEditorOverlay(in: geo.size)
                }

                if store.touchLocked && isStreaming {
                    touchLockOverlay
                }

                if store.afkBlackout && isStreaming {
                    afkBlackoutOverlay
                }

                if let msg = store.toastMessage {
                    toastView(msg)
                        .position(x: geo.size.width * 0.5, y: geo.size.height - 56)
                        .allowsHitTesting(false)
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
            .onAppear {
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
            .onChange(of: isStreaming) { active in
                store.bind(inputBridge: inputBridge, isStreaming: active)
            }
            .onChange(of: store.cfg.gyroAim) { _ in
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
            .onChange(of: store.editingLayout) { _ in
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
        }
        .ignoresSafeArea()
    }

    // MARK: Visual Tint, Vignette & OLED Dimmer

    @ViewBuilder
    private var videoFilterOverlay: some View {
        let preset = NviryaFilters.all.first(where: { $0.id == store.cfg.fxPresetId })
        ZStack {
            if let hex = preset?.tintHex, store.cfg.fxTintAlpha > 0.005 {
                NviryaFilters.color(hex: hex)
                    .opacity(store.cfg.fxTintAlpha)
                    .blendMode(.softLight)
            }
            if store.cfg.fxVignette > 0.005 {
                RadialGradient(
                    gradient: Gradient(colors: [.clear, Color.black.opacity(store.cfg.fxVignette)]),
                    center: .center,
                    startRadius: 120,
                    endRadius: 520
                )
            }
            if store.cfg.oledDim > 0.005 {
                Color.black.opacity(nvClamp(store.cfg.oledDim, 0, 0.78))
            }
        }
    }

    // MARK: Crosshair

    private var crosshairView: some View {
        let sz = CGFloat(nvClamp(store.cfg.crosshairSize, 6, 42))
        let col = NviryaFilters.color(hex: store.cfg.crosshairHex)
            .opacity(nvClamp(store.cfg.crosshairOpacity, 0.2, 1.0))
        return ZStack {
            switch store.cfg.crosshair {
            case .off:
                EmptyView()
            case .dot:
                Circle().fill(col).frame(width: max(4, sz * 0.35), height: max(4, sz * 0.35))
            case .circle:
                Circle().stroke(col, lineWidth: 1.8).frame(width: sz, height: sz)
                Circle().fill(col).frame(width: 3, height: 3)
            case .cross:
                Rectangle().fill(col).frame(width: sz, height: 1.8)
                Rectangle().fill(col).frame(width: 1.8, height: sz)
            case .tcross:
                Rectangle().fill(col).frame(width: sz, height: 1.8)
                Rectangle().fill(col).frame(width: 1.8, height: sz * 0.55).offset(y: sz * 0.28)
            }
        }
        .shadow(color: .black.opacity(0.65), radius: 1.5)
    }

    // MARK: Floating Macro Buttons (Matte Dark, Zero Blur Lag)

    private func floatingMacroButtons(in size: CGSize) -> some View {
        ForEach(store.cfg.macros.filter { $0.on || store.editingLayout }) { macro in
            let isRunning = store.runningMacroIDs.contains(macro.id)
            let px = CGFloat(nvClamp(macro.btnX, 3, 97) / 100.0) * size.width
            let py = CGFloat(nvClamp(macro.btnY, 6, 94) / 100.0) * size.height

            MacroFloatingButton(
                macro: macro,
                isRunning: isRunning,
                editing: store.editingLayout,
                idleFaded: store.idleFaded,
                onTap: {
                    store.bumpIdleFade()
                    if !store.editingLayout && macro.mode != .hold {
                        store.toggleMacro(macro)
                    }
                },
                onHoldChanged: { pressing in
                    store.bumpIdleFade()
                    if !store.editingLayout && macro.mode == .hold {
                        if pressing { store.startMacro(macro) } else { store.stopMacro(id: macro.id) }
                    }
                },
                onDrag: { loc in
                    guard store.editingLayout, let idx = store.cfg.macros.firstIndex(where: { $0.id == macro.id }) else { return }
                    store.cfg.macros[idx].btnX = nvClamp(Double(loc.x / size.width) * 100.0, 3, 97)
                    store.cfg.macros[idx].btnY = nvClamp(Double(loc.y / size.height) * 100.0, 6, 94)
                },
                onDragEnd: {
                    guard store.editingLayout, store.cfg.btnEdgeSnap,
                          let idx = store.cfg.macros.firstIndex(where: { $0.id == macro.id }) else { return }
                    if store.cfg.macros[idx].btnX < 12 { store.cfg.macros[idx].btnX = 5 }
                    else if store.cfg.macros[idx].btnX > 88 { store.cfg.macros[idx].btnX = 94 }
                }
            )
            .position(x: px, y: py)
        }
    }

    // MARK: Optional Floating Quick Ball

    private func quickBallView(in size: CGSize) -> some View {
        let px = CGFloat(nvClamp(store.cfg.quickBallX, 4, 96) / 100.0) * size.width
        let py = CGFloat(nvClamp(store.cfg.quickBallY, 8, 92) / 100.0) * size.height
        return Button {
            onOpenControls()
        } label: {
            Image(systemName: "slider.horizontal.3")
                .font(.system(size: 16, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 40, height: 40)
                .background(AssistMatte.panel, in: Circle())
                .overlay(Circle().strokeBorder(AssistMatte.border, lineWidth: 1))
                .shadow(color: .black.opacity(0.35), radius: 6, y: 2)
        }
        .buttonStyle(.plain)
        .opacity(store.idleFaded ? 0.35 : 0.92)
        .position(x: px, y: py)
        .gesture(
            DragGesture(minimumDistance: 6)
                .onChanged { val in
                    store.cfg.quickBallX = nvClamp(Double(val.location.x / size.width) * 100.0, 4, 96)
                    store.cfg.quickBallY = nvClamp(Double(val.location.y / size.height) * 100.0, 8, 92)
                }
        )
    }

    // MARK: Macro Layout Editor Overlay

    private func layoutEditorOverlay(in size: CGSize) -> some View {
        MacroLayoutEditorLayer(store: store, screenSize: size)
    }

    // MARK: Touch Lock & AFK Blackout

    private var touchLockOverlay: some View {
        ZStack {
            Color.black.opacity(0.01)
                .contentShape(Rectangle())
            VStack {
                Spacer()
                HStack(spacing: 8) {
                    Image(systemName: "lock.fill")
                    Text(store.tr("Hold to Unlock"))
                }
                .font(.caption.weight(.semibold))
                .foregroundStyle(.white)
                .padding(.horizontal, 16).padding(.vertical, 10)
                .background(AssistMatte.panel, in: Capsule())
                .overlay(Capsule().strokeBorder(AssistMatte.border, lineWidth: 1))
                .onLongPressGesture(minimumDuration: 0.7) {
                    store.touchLocked = false
                    store.showToast("Unlocked")
                }
                .padding(.bottom, 28)
            }
        }
    }

    private var afkBlackoutOverlay: some View {
        ZStack {
            Color.black
            VStack(spacing: 10) {
                Image(systemName: "moon.stars.fill")
                    .font(.system(size: 32))
                    .foregroundStyle(.white.opacity(0.65))
                Text(store.tr("AFK Blackout")).font(.headline).foregroundStyle(.white.opacity(0.85))
                Text(store.tr("Double-tap to wake")).font(.caption).foregroundStyle(.white.opacity(0.45))
            }
        }
        .contentShape(Rectangle())
        .onTapGesture(count: 2) {
            store.afkBlackout = false
        }
    }

    private func toastView(_ text: String) -> some View {
        Text(text)
            .font(.caption.weight(.semibold))
            .foregroundStyle(.white)
            .padding(.horizontal, 14).padding(.vertical, 8)
            .background(AssistMatte.panel, in: Capsule())
            .overlay(Capsule().strokeBorder(AssistMatte.border, lineWidth: 1))
            .shadow(color: .black.opacity(0.35), radius: 8, y: 2)
    }
}

// MARK: - Isolated 1Hz Session Timer Leaf View

private struct SessionTimerBadgeView: View {
    @ObservedObject var clock: NviryaSessionClock

    var body: some View {
        let color: Color = clock.warningLevel == 2 ? .red : (clock.warningLevel == 1 ? .orange : .white)
        HStack(spacing: 5) {
            Circle().fill(color).frame(width: 6, height: 6)
            Text(clock.remainingText)
                .font(.system(size: 11, weight: .semibold, design: .monospaced))
                .foregroundStyle(color)
        }
        .padding(.horizontal, 10).padding(.vertical, 4)
        .background(AssistMatte.panel, in: Capsule())
        .overlay(Capsule().strokeBorder(AssistMatte.border, lineWidth: 1))
    }
}

// MARK: - Macro Floating Button Leaf

private struct MacroFloatingButton: View {
    let macro: NviryaMacro
    let isRunning: Bool
    let editing: Bool
    let idleFaded: Bool
    let onTap: () -> Void
    let onHoldChanged: (Bool) -> Void
    let onDrag: (CGPoint) -> Void
    let onDragEnd: () -> Void

    var body: some View {
        VStack(spacing: 2) {
            Image(systemName: isRunning ? "stop.fill" : (macro.mode == .hold ? "hand.tap.fill" : "play.fill"))
                .font(.system(size: 13, weight: .bold))
            Text(macro.name)
                .font(.system(size: 9, weight: .semibold))
                .lineLimit(1)
        }
        .foregroundStyle(isRunning ? .black : .white)
        .frame(width: 46, height: 46)
        .background(isRunning ? AssistMatte.accent : AssistMatte.panel, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .strokeBorder(editing ? Color.accentColor : (isRunning ? AssistMatte.accent : AssistMatte.border),
                              style: editing ? StrokeStyle(lineWidth: 2, dash: [4, 2]) : StrokeStyle(lineWidth: 1))
        )
        .opacity((idleFaded && !isRunning && !editing) ? 0.35 : 0.94)
        .onTapGesture { onTap() }
        .onLongPressGesture(minimumDuration: 0.01, maximumDistance: 30, pressing: onHoldChanged, perform: {})
        .simultaneousGesture(
            DragGesture(minimumDistance: editing ? 2 : 9999, coordinateSpace: .global)
                .onChanged { v in onDrag(v.location) }
                .onEnded { _ in onDragEnd() }
        )
    }
}

// MARK: - Isolated Lyre Floating Bar & Calibration Hosts (Zero Lag)

private struct LyreFloatingBarHost: View {
    @ObservedObject var store: NviryaToolkitStore
    @ObservedObject var lyre: NviryaLyreEngine
    let screenSize: CGSize

    var body: some View {
        if lyre.barOpen {
            lyreMusicBarView(in: screenSize)
        }
    }

    @ViewBuilder
    private func lyreMusicBarView(in size: CGSize) -> some View {
        if lyre.stealth {
            VStack {
                HStack {
                    Button { lyre.stealth = false } label: {
                        Image(systemName: "music.note")
                            .font(.caption.bold())
                            .foregroundStyle(.white)
                            .frame(width: 34, height: 34)
                            .background(lyre.playing ? AssistMatte.accent : AssistMatte.panel, in: Circle())
                            .overlay(Circle().strokeBorder(AssistMatte.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 14)
                }
                Spacer()
            }
        } else {
            VStack(spacing: 8) {
                HStack(spacing: 8) {
                    Button { lyre.drawerOpen.toggle() } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "music.note").foregroundStyle(AssistMatte.accent)
                            Text(lyre.activeSongName)
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.white)
                                .lineLimit(1)
                                .frame(maxWidth: 112, alignment: .leading)
                            Image(systemName: lyre.drawerOpen ? "chevron.up" : "chevron.down")
                                .font(.system(size: 10, weight: .bold))
                                .foregroundStyle(.white.opacity(0.65))
                        }
                    }.buttonStyle(.plain)

                    Slider(
                        value: Binding(
                            get: { lyre.totalDurMs > 0 ? lyre.elapsedMs / lyre.totalDurMs : 0 },
                            set: { lyre.seek(toRatio: $0) }
                        ),
                        in: 0...1
                    )
                    .tint(AssistMatte.accent)
                    .frame(minWidth: 74, maxWidth: 130)

                    Text("\(NviryaLyreEngine.formatTime(lyre.elapsedMs))/\(NviryaLyreEngine.formatTime(lyre.totalDurMs))")
                        .font(.system(size: 10, weight: .medium, design: .monospaced))
                        .foregroundStyle(.white.opacity(0.75))

                    Button { lyre.advance(by: -1) } label: { Image(systemName: "backward.end.fill").foregroundStyle(.white) }.buttonStyle(.plain)
                    Button { lyre.togglePlayPause() } label: {
                        Image(systemName: (lyre.playing && !lyre.paused) ? "pause.fill" : "play.fill")
                            .foregroundStyle(AssistMatte.accent)
                            .font(.subheadline.bold())
                    }.buttonStyle(.plain)
                    Button { lyre.advance(by: 1) } label: { Image(systemName: "forward.end.fill").foregroundStyle(.white) }.buttonStyle(.plain)
                    Button { lyre.stealth = true } label: { Image(systemName: "eye.slash").foregroundStyle(.white.opacity(0.8)) }.buttonStyle(.plain)
                    Button { lyre.stop(keepBarVisible: false) } label: { Image(systemName: "xmark").foregroundStyle(.white.opacity(0.8)) }.buttonStyle(.plain)
                }
                .font(.caption)
                .padding(.horizontal, 12).padding(.vertical, 8)

                if lyre.drawerOpen {
                    VStack(spacing: 8) {
                        HStack(spacing: 6) {
                            TextField(store.tr("Search songs..."), text: $lyre.searchQuery)
                                .font(.caption)
                                .foregroundStyle(.white)
                                .padding(.horizontal, 10).padding(.vertical, 6)
                                .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            Button("Auto-Key") { lyre.autoFitKey() }
                                .font(.caption2.weight(.semibold))
                                .padding(.horizontal, 8).padding(.vertical, 6)
                                .background(AssistMatte.accent.opacity(0.22), in: RoundedRectangle(cornerRadius: 8))
                                .foregroundStyle(AssistMatte.accent)
                            Button("A-B") { lyre.toggleABLoop() }
                                .font(.caption2.weight(.semibold))
                                .padding(.horizontal, 8).padding(.vertical, 6)
                                .background((lyre.loopAMs != nil ? Color.orange : Color.white).opacity(0.20), in: RoundedRectangle(cornerRadius: 8))
                                .foregroundStyle(lyre.loopAMs != nil ? .orange : .white)
                            Button { lyre.calibratingGrid.toggle() } label: {
                                Image(systemName: "grid")
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 8).padding(.vertical, 6)
                                    .background(Color.blue.opacity(0.22), in: RoundedRectangle(cornerRadius: 8))
                                    .foregroundStyle(.cyan)
                            }
                        }
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                ForEach(lyre.availableTags(), id: \.self) { tag in
                                    Button(tag) { lyre.activeTag = tag }
                                        .font(.caption2.weight(.semibold))
                                        .padding(.horizontal, 10).padding(.vertical, 4)
                                        .background(lyre.activeTag == tag ? AssistMatte.accent : AssistMatte.field, in: Capsule())
                                        .foregroundStyle(lyre.activeTag == tag ? .black : .white.opacity(0.85))
                                }
                            }
                        }
                        ScrollView {
                            LazyVStack(spacing: 4) {
                                ForEach(lyre.filteredSongs()) { song in
                                    HStack {
                                        VStack(alignment: .leading, spacing: 1) {
                                            Text(song.name)
                                                .font(.caption.weight(.semibold))
                                                .foregroundStyle(.white)
                                                .lineLimit(1)
                                            Text("\(song.tag) · \(song.bpm) BPM · \(NviryaLyreEngine.formatTime(song.durMs))")
                                                .font(.system(size: 10))
                                                .foregroundStyle(.white.opacity(0.55))
                                        }
                                        Spacer()
                                        Button { lyre.toggleFavorite(song.id) } label: {
                                            Image(systemName: lyre.isFavorite(song.id) ? "star.fill" : "star")
                                                .font(.caption)
                                                .foregroundStyle(lyre.isFavorite(song.id) ? .yellow : .white.opacity(0.45))
                                        }.buttonStyle(.plain)
                                        Button { lyre.playSong(song) } label: {
                                            Image(systemName: (lyre.activeSongId == song.id && lyre.playing && !lyre.paused) ? "pause.circle.fill" : "play.circle.fill")
                                                .font(.title3)
                                                .foregroundStyle(AssistMatte.accent)
                                        }.buttonStyle(.plain)
                                    }
                                    .padding(.horizontal, 10).padding(.vertical, 6)
                                    .background(lyre.activeSongId == song.id ? AssistMatte.accent.opacity(0.16) : AssistMatte.card, in: RoundedRectangle(cornerRadius: 8))
                                }
                            }
                        }
                        .frame(maxHeight: min(210, size.height * 0.44))
                    }
                    .padding(.horizontal, 10).padding(.bottom, 10)
                }
            }
            .frame(maxWidth: min(500, size.width - 28))
            .background(AssistMatte.panel, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
            .shadow(color: .black.opacity(0.45), radius: 14, y: 6)
            .padding(.top, 10)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }
}

private struct LyreCalibrationHost: View {
    @ObservedObject var store: NviryaToolkitStore
    @ObservedObject var lyre: NviryaLyreEngine
    let screenSize: CGSize

    var body: some View {
        if lyre.calibratingGrid {
            let g = store.cfg.lyreGrid
            let gx = CGFloat(g.x / 100.0) * screenSize.width
            let gy = CGFloat(g.y / 100.0) * screenSize.height
            let gw = max(120, CGFloat(g.w / 100.0) * screenSize.width)
            let gh = max(60, CGFloat(g.h / 100.0) * screenSize.height)

            ZStack {
                ZStack(alignment: .bottomTrailing) {
                    RoundedRectangle(cornerRadius: 12)
                        .fill(Color.black.opacity(0.32))
                        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color.white.opacity(0.85), style: StrokeStyle(lineWidth: 2, dash: [6, 4])))
                    VStack(spacing: 0) {
                        ForEach(0..<3, id: \.self) { row in
                            HStack(spacing: 0) {
                                ForEach(0..<7, id: \.self) { col in
                                    let idx = row * 7 + col
                                    let lbl = NviryaLyreEngine.keyLabels[idx]
                                    let lit = lyre.litKeys.contains(idx)
                                    VStack(spacing: 1) {
                                        Text("\(idx + 1)").font(.system(size: 10, weight: .bold))
                                        Text(lbl.0).font(.system(size: 8))
                                    }
                                    .foregroundStyle(lit ? .black : .white)
                                    .frame(width: 28, height: 28)
                                    .background(lit ? AssistMatte.accent : Color.black.opacity(0.65), in: Circle())
                                    .overlay(Circle().strokeBorder(.white.opacity(0.8), lineWidth: 1))
                                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                                    .onTapGesture { lyre.strikeKey(idx, holdMs: 45, isSlip: false) }
                                }
                            }
                        }
                    }
                    Circle()
                        .fill(AssistMatte.accent)
                        .frame(width: 26, height: 26)
                        .overlay(Circle().strokeBorder(.white, lineWidth: 2))
                        .offset(x: 8, y: 8)
                        .gesture(
                            DragGesture(coordinateSpace: .global).onChanged { v in
                                store.cfg.lyreGrid.w = nvClamp(Double((v.location.x - gx) / screenSize.width) * 100.0, 20, 96)
                                store.cfg.lyreGrid.h = nvClamp(Double((v.location.y - gy) / screenSize.height) * 100.0, 12, 72)
                            }
                        )
                }
                .frame(width: gw, height: gh)
                .position(x: gx + gw / 2, y: gy + gh / 2)
                .gesture(
                    DragGesture(coordinateSpace: .global).onChanged { v in
                        store.cfg.lyreGrid.x = nvClamp(Double((v.location.x - gw / 2) / screenSize.width) * 100.0, 1, 95 - store.cfg.lyreGrid.w)
                        store.cfg.lyreGrid.y = nvClamp(Double((v.location.y - gh / 2) / screenSize.height) * 100.0, 1, 98 - store.cfg.lyreGrid.h)
                    }
                )

                VStack {
                    HStack(spacing: 12) {
                        Button(store.tr("Reset Grid")) { store.cfg.lyreGrid = NviryaLyreGridRect() }
                            .font(.caption.weight(.semibold)).foregroundStyle(AssistMatte.accent)
                        Button(store.tr("Done")) { lyre.calibratingGrid = false }
                            .font(.caption.weight(.bold))
                            .padding(.horizontal, 14).padding(.vertical, 6)
                            .background(AssistMatte.accent, in: Capsule())
                            .foregroundStyle(.black)
                    }
                    .padding(.horizontal, 14).padding(.vertical, 8)
                    .background(AssistMatte.panel, in: Capsule())
                    .overlay(Capsule().strokeBorder(AssistMatte.border, lineWidth: 1))
                    .padding(.top, 14)
                    Spacer()
                }
            }
        }
    }
}

// MARK: - Native Stream Controls Tab 1: Macros (Full v4.7 Builder)

struct StreamControlsMacrosTab: View {
    @ObservedObject private var store = NviryaToolkitStore.shared
    var onDismissPanel: () -> Void
    @State private var expandedMacroID: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(spacing: 0) {
                Toggle(store.tr("Enable Macros"), isOn: $store.cfg.macroEnabled)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                Divider().overlay(AssistMatte.border)
                Toggle(store.tr("Human Cadence"), isOn: $store.cfg.macroHumanCadence)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                if store.cfg.macroHumanCadence {
                    Divider().overlay(AssistMatte.border)
                    Stepper(value: $store.cfg.macroMicroBreakEvery, in: 0...40, step: 2) {
                        HStack {
                            Text(store.tr("Micro-Break Every")).font(.subheadline)
                            Spacer()
                            Text(store.cfg.macroMicroBreakEvery == 0 ? "Off" : "\(store.cfg.macroMicroBreakEvery)")
                                .font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                        }
                    }
                    .padding(.horizontal, 12).padding(.vertical, 8)
                }
                Divider().overlay(AssistMatte.border)
                Toggle(store.tr("Edge-Snap Buttons"), isOn: $store.cfg.btnEdgeSnap)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                Divider().overlay(AssistMatte.border)
                Toggle(store.tr("Auto-Fade Idle"), isOn: $store.cfg.btnAutoFade)
                    .padding(.horizontal, 12).padding(.vertical, 10)
            }
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))

            HStack(spacing: 8) {
                Button {
                    store.cfg.macroEnabled = true
                    store.editingLayout = true
                    onDismissPanel()
                } label: {
                    Label(store.tr("Edit Layout"), systemImage: "viewfinder")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(AssistMatte.accent, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .foregroundStyle(.black)
                }.buttonStyle(.plain)

                Button {
                    store.stopAllMacros()
                } label: {
                    Label(store.tr("Stop All"), systemImage: "stop.circle")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(Color.red.opacity(0.22), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .foregroundStyle(.red)
                }.buttonStyle(.plain)
            }

            HStack {
                Text(store.tr("Macros"))
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .textCase(.uppercase)
                Spacer()
                Button {
                    store.addMacro()
                    expandedMacroID = store.cfg.macros.last?.id
                } label: {
                    Label(store.tr("Add Macro"), systemImage: "plus.circle.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(AssistMatte.accent)
                }.buttonStyle(.plain)
            }

            ForEach($store.cfg.macros) { $macro in
                MacroEditorCard(
                    macro: $macro,
                    isRunning: store.runningMacroIDs.contains(macro.id),
                    isExpanded: expandedMacroID == macro.id,
                    store: store,
                    onToggleExpand: {
                        expandedMacroID = (expandedMacroID == macro.id) ? nil : macro.id
                    }
                )
            }

            Button {
                store.resetDefaultMacros()
            } label: {
                Text(store.tr("Reset Defaults"))
                    .font(.caption.weight(.medium))
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
            }.buttonStyle(.plain)
        }
    }
}

private struct MacroEditorCard: View {
    @Binding var macro: NviryaMacro
    let isRunning: Bool
    let isExpanded: Bool
    @ObservedObject var store: NviryaToolkitStore
    let onToggleExpand: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Button(action: onToggleExpand) {
                    HStack(spacing: 6) {
                        Image(systemName: isExpanded ? "chevron.down" : "chevron.right")
                            .font(.caption2.bold())
                            .foregroundStyle(.secondary)
                        VStack(alignment: .leading, spacing: 1) {
                            Text(macro.name).font(.subheadline.weight(.semibold)).foregroundStyle(.white)
                            Text("\(macro.mode.rawValue.uppercased()) · \(macro.steps.count) \(store.tr("Steps").lowercased()) · \(Int(macro.interval))ms")
                                .font(.caption2).foregroundStyle(.secondary)
                        }
                    }
                }.buttonStyle(.plain)
                Spacer()
                Toggle("", isOn: $macro.on).labelsHidden()
                Button {
                    store.toggleMacro(macro)
                } label: {
                    Image(systemName: isRunning ? "stop.circle.fill" : "play.circle.fill")
                        .font(.title3)
                        .foregroundStyle(isRunning ? .red : AssistMatte.accent)
                }.buttonStyle(.plain)
            }

            if isExpanded {
                Divider().overlay(AssistMatte.border)
                HStack(spacing: 8) {
                    TextField("Name", text: $macro.name)
                        .font(.subheadline)
                        .padding(.horizontal, 10).padding(.vertical, 6)
                        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                    Picker("", selection: $macro.mode) {
                        ForEach(NviryaMacroMode.allCases, id: \.self) { m in
                            Text(m.rawValue.capitalized).tag(m)
                        }
                    }
                    .pickerStyle(.menu)
                    .tint(AssistMatte.accent)
                }

                HStack {
                    Text("\(store.tr("Interval")): \(Int(macro.interval))ms").font(.caption)
                    Slider(value: $macro.interval, in: 15...500, step: 5).tint(AssistMatte.accent)
                }
                HStack {
                    Text("\(store.tr("Speed")): \(String(format: "%.2fx", macro.speed))").font(.caption)
                    Slider(value: $macro.speed, in: 0.5...2.5, step: 0.1).tint(AssistMatte.accent)
                }
                Stepper(value: $macro.loops, in: 0...999) {
                    Text("\(store.tr("Loops (0 = ∞)")): \(macro.loops == 0 ? "∞" : "\(macro.loops)")")
                        .font(.caption)
                }

                HStack {
                    Text(store.tr("Steps")).font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                    Spacer()
                    Menu {
                        ForEach(NviryaStepType.allCases, id: \.self) { st in
                            Button(st.label) { store.addStep(toMacroId: macro.id, type: st) }
                        }
                    } label: {
                        Label(store.tr("Add Step"), systemImage: "plus")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(AssistMatte.accent)
                    }
                }

                ForEach(Array($macro.steps.enumerated()), id: \.element.id) { idx, $step in
                    MacroStepRow(index: idx + 1, step: $step) {
                        store.deleteStep(macroId: macro.id, stepId: step.id)
                    }
                }

                HStack(spacing: 8) {
                    Button {
                        store.duplicateMacro(id: macro.id)
                    } label: {
                        Label(store.tr("Duplicate"), systemImage: "doc.on.doc")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 7)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.white)
                    }.buttonStyle(.plain)

                    Button {
                        store.deleteMacro(id: macro.id)
                    } label: {
                        Label(store.tr("Delete"), systemImage: "trash")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 7)
                            .background(Color.red.opacity(0.20), in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.red)
                    }.buttonStyle(.plain)
                }
            }
        }
        .padding(12)
        .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
    }
}

private struct MacroStepRow: View {
    let index: Int
    @Binding var step: NviryaMacroStep
    let onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text("#\(index) · \(step.t.label)")
                    .font(.caption.weight(.semibold)).foregroundStyle(.white)
                Spacer()
                Text("(\(Int(step.x))%, \(Int(step.y))%)")
                    .font(.system(size: 10, design: .monospaced)).foregroundStyle(.secondary)
                Button(action: onDelete) {
                    Image(systemName: "minus.circle.fill").font(.caption).foregroundStyle(.red.opacity(0.85))
                }.buttonStyle(.plain)
            }
            if step.t == .bar {
                HStack(spacing: 8) {
                    Stepper("Opts: \(step.opts)", value: $step.opts, in: 2...8).font(.caption2)
                    Picker("", selection: $step.pick) {
                        ForEach(NviryaBarPick.allCases, id: \.self) { p in
                            Text(p.label).tag(p)
                        }
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }
            } else if step.t == .burst {
                Stepper("Burst count: \(step.cnt)", value: $step.cnt, in: 2...20).font(.caption2)
            } else if step.t == .wait {
                HStack {
                    Text("Wait: \(Int(step.wait))ms").font(.caption2)
                    Slider(value: $step.wait, in: 10...2000, step: 10).tint(AssistMatte.accent)
                }
            } else if step.t == .swipe || step.t == .elastic || step.t == .circle {
                HStack {
                    Text("Dur: \(Int(step.dur))ms").font(.caption2)
                    Slider(value: $step.dur, in: 50...3000, step: 25).tint(AssistMatte.accent)
                }
            } else {
                HStack {
                    Text("Hold: \(Int(step.hold))ms").font(.caption2)
                    Slider(value: $step.hold, in: 10...300, step: 2).tint(AssistMatte.accent)
                }
            }
        }
        .padding(8)
        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
    }
}

// MARK: - Native Stream Controls Tab 2: Auto Lyre (Full v4.7 Humanizer + Sheet Import)

struct StreamControlsLyreTab: View {
    @ObservedObject private var store = NviryaToolkitStore.shared
    @ObservedObject private var lyre = NviryaToolkitStore.shared.lyre
    var onDismissPanel: () -> Void
    @State private var showAdvancedHumanizer = false
    @State private var showSheetImporter = false
    @State private var sheetTitle = ""
    @State private var sheetBpm = 140
    @State private var sheetBody = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Button {
                    lyre.openBar(withDrawer: true)
                    onDismissPanel()
                } label: {
                    Label(store.tr("Music Bar"), systemImage: "music.note.list")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 10)
                        .background(AssistMatte.accent, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .foregroundStyle(.black)
                }.buttonStyle(.plain)

                Button {
                    lyre.calibratingGrid = true
                    onDismissPanel()
                } label: {
                    Label(store.tr("Calibrate Grid"), systemImage: "grid")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 10)
                        .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
                        .foregroundStyle(.white)
                }.buttonStyle(.plain)
            }

            HStack(spacing: 8) {
                Button {
                    Task { await lyre.syncCloud(force: true, notify: true) }
                } label: {
                    Label(lyre.syncing ? "Syncing..." : "\(store.tr("Sync Cloud")) (\(lyre.songs.count))", systemImage: "icloud.and.arrow.down")
                        .font(.caption.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 9)
                        .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 10))
                        .foregroundStyle(.white)
                }.buttonStyle(.plain)

                Button {
                    showSheetImporter.toggle()
                } label: {
                    Label(store.tr("Paste Sheet"), systemImage: "doc.text.fill")
                        .font(.caption.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 9)
                        .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 10))
                        .foregroundStyle(AssistMatte.accent)
                }.buttonStyle(.plain)
            }

            if showSheetImporter {
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        TextField("Song title", text: $sheetTitle)
                            .font(.caption)
                            .padding(.horizontal, 10).padding(.vertical, 6)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                        Stepper("BPM \(sheetBpm)", value: $sheetBpm, in: 40...360, step: 10)
                            .font(.caption2)
                            .fixedSize()
                    }
                    TextEditor(text: $sheetBody)
                        .font(.system(size: 12, design: .monospaced))
                        .frame(height: 82)
                        .scrollContentBackground(.hidden)
                        .padding(6)
                        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                    HStack {
                        Button("Paste Clipboard") {
                            if let s = UIPasteboard.general.string { sheetBody = s }
                        }
                        .font(.caption.weight(.semibold)).foregroundStyle(.cyan)
                        Spacer()
                        Button("Import") {
                            if lyre.importCustomSheet(name: sheetTitle, bpm: sheetBpm, rawText: sheetBody) {
                                sheetTitle = ""
                                sheetBody = ""
                                showSheetImporter = false
                            }
                        }
                        .font(.caption.weight(.bold))
                        .padding(.horizontal, 14).padding(.vertical, 6)
                        .background(AssistMatte.accent, in: Capsule())
                        .foregroundStyle(.black)
                    }
                }
                .padding(12)
                .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
            }

            VStack(spacing: 10) {
                HStack {
                    Text(store.tr("Play Style")).font(.subheadline)
                    Spacer()
                    Picker("", selection: Binding(
                        get: { store.cfg.lyreHumanStyle },
                        set: { lyre.applyHumanStyle($0) }
                    )) {
                        ForEach(NviryaLyreEngine.humanPresets, id: \.id) { p in
                            Text(p.label).tag(p.id)
                        }
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }

                Divider().overlay(AssistMatte.border)

                HStack {
                    Text(store.tr("Queue Mode")).font(.subheadline)
                    Spacer()
                    Picker("", selection: $store.cfg.lyreQueueMode) {
                        Text("Loop All").tag("loopAll")
                        Text("Loop One").tag("loopOne")
                        Text("Shuffle").tag("shuffle")
                        Text("Play Once").tag("once")
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }

                Divider().overlay(AssistMatte.border)

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Speed")).font(.subheadline)
                        Spacer()
                        Text("\(String(format: "%.2fx", store.cfg.lyreSpeed))").font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                    }
                    Slider(value: $store.cfg.lyreSpeed, in: 0.5...1.5, step: 0.05).tint(AssistMatte.accent)
                }

                Divider().overlay(AssistMatte.border)

                HStack {
                    Stepper("\(store.tr("Transpose")): \(store.cfg.lyreTranspose > 0 ? "+" : "")\(store.cfg.lyreTranspose)",
                            value: Binding(
                                get: { store.cfg.lyreTranspose },
                                set: { store.cfg.lyreTranspose = $0; lyre.rebuildLiveEvents() }
                            ), in: -12...12)
                    .font(.subheadline)
                }

                HStack(spacing: 8) {
                    Button(store.tr("Auto-Fit Key")) { lyre.autoFitKey() }
                        .font(.caption.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 8)
                        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                        .foregroundStyle(AssistMatte.accent)
                    Button(lyre.loopAMs == nil ? "Set A-B Loop" : (lyre.loopBMs == nil ? "Set Point B" : "Clear A-B")) {
                        lyre.toggleABLoop()
                    }
                    .font(.caption.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                    .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                    .foregroundStyle(lyre.loopAMs != nil ? .orange : .white)
                }
            }
            .padding(12)
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))

            DisclosureGroup(store.tr("Advanced Humanizer"), isExpanded: $showAdvancedHumanizer) {
                VStack(alignment: .leading, spacing: 10) {
                    sliderRow(store.tr("Timing Jitter"), value: $store.cfg.lyreTimingJitter, range: 0...25, step: 0.5, unit: "ms")
                    sliderRow(store.tr("Rubato Sway"), value: $store.cfg.lyreRubato, range: 0...12, step: 0.5, unit: "%")
                    sliderRow(store.tr("Chord Spread"), value: $store.cfg.lyreChordSpread, range: 2...22, step: 1, unit: "ms")
                    sliderRow(store.tr("Hand Drift"), value: $store.cfg.lyreHandDrift, range: 0...10, step: 0.5, unit: "px")
                    Toggle(store.tr("Two-Thumb Cap"), isOn: $store.cfg.lyreTwoThumbCap).font(.subheadline)
                    Toggle(store.tr("Breath Pause"), isOn: $store.cfg.lyreBreathPause).font(.subheadline)

                    HStack {
                        Text(store.tr("Slip Mode")).font(.subheadline)
                        Spacer()
                        Picker("", selection: $store.cfg.lyreSlipMode) {
                            Text("Off").tag("off")
                            Text("Grace Note").tag("grace")
                            Text("Neighbor").tag("neighbor")
                            Text("Chord Drop").tag("drop")
                        }.pickerStyle(.menu).tint(AssistMatte.accent)
                    }
                    if store.cfg.lyreSlipMode != "off" {
                        sliderRow(store.tr("Slip Rate"), value: $store.cfg.lyreSlipRate, range: 0...12, step: 0.5, unit: "%")
                    }

                    HStack {
                        Text(store.tr("Touch Mode")).font(.subheadline)
                        Spacer()
                        Picker("", selection: $store.cfg.lyreTouchMode) {
                            Text("Pluck").tag("pluck")
                            Text("Hold").tag("hold")
                        }.pickerStyle(.segmented).frame(width: 150)
                    }
                    HStack {
                        Text(store.tr("Sharp Notes")).font(.subheadline)
                        Spacer()
                        Picker("", selection: Binding(
                            get: { store.cfg.lyreSharpMode },
                            set: { store.cfg.lyreSharpMode = $0; lyre.rebuildLiveEvents() }
                        )) {
                            Text("Nearest").tag("nearest")
                            Text("Up").tag("up")
                            Text("Skip").tag("skip")
                        }.pickerStyle(.menu).tint(AssistMatte.accent)
                    }
                    HStack {
                        Text(store.tr("Row Order")).font(.subheadline)
                        Spacer()
                        Picker("", selection: Binding(
                            get: { store.cfg.lyreRowOrder },
                            set: { store.cfg.lyreRowOrder = $0; lyre.rebuildLiveEvents() }
                        )) {
                            Text("High Top (Q-U)").tag("highTop")
                            Text("Low Top (Z-M)").tag("lowTop")
                        }.pickerStyle(.menu).tint(AssistMatte.accent)
                    }
                }
                .padding(.top, 8)
            }
            .font(.subheadline.weight(.semibold))
            .tint(AssistMatte.accent)
            .padding(12)
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
        }
    }

    private func sliderRow(_ title: String, value: Binding<Double>, range: ClosedRange<Double>, step: Double, unit: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text(title).font(.caption)
                Spacer()
                Text("\(String(format: "%.1f", value.wrappedValue))\(unit)")
                    .font(.caption2.monospacedDigit()).foregroundStyle(.secondary)
            }
            Slider(value: value, in: range, step: step).tint(AssistMatte.accent)
        }
    }
}

// MARK: - Native Stream Controls Tab 3: Assist (All 24 Filters, Aim, Display, Session, Gesture)

struct StreamControlsAssistTab: View {
    @ObservedObject private var store = NviryaToolkitStore.shared
    var onDismissPanel: () -> Void
    @State private var importSheet = false
    @State private var importDraft = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // Quick Profiles
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                profileButton("Balanced", icon: "sparkles", id: "balanced")
                profileButton("Cinema", icon: "film", id: "cinema")
                profileButton("Co-op Lyre", icon: "music.note", id: "lyre")
                profileButton("AFK Eco", icon: "moon.stars", id: "afk")
            }

            // Studio Color Filters (All 24) & GPU Picture Tuning
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text(store.tr("Color Preset")).font(.subheadline.weight(.semibold))
                    Spacer()
                    Button(store.tr("Reset Picture")) { store.resetPictureSettings() }
                        .font(.caption.weight(.semibold)).foregroundStyle(AssistMatte.accent)
                }

                Picker(store.tr("Color Preset"), selection: Binding(
                    get: { store.cfg.fxPresetId },
                    set: { store.applyFilterPreset($0) }
                )) {
                    ForEach(NviryaFilters.all) { p in
                        Text(p.name).tag(p.id)
                    }
                }
                .pickerStyle(.menu)
                .tint(AssistMatte.accent)

                pctSlider(store.tr("Brightness"), value: $store.cfg.fxBrightness, range: -0.35...0.35, step: 0.01, format: { String(format: "%+.0f%%", $0 * 100) })
                pctSlider(store.tr("Contrast"), value: $store.cfg.fxContrast, range: 0.6...1.6, step: 0.02, format: { "\(Int($0 * 100))%" })
                pctSlider(store.tr("Saturation"), value: $store.cfg.fxSaturation, range: 0.0...1.8, step: 0.02, format: { "\(Int($0 * 100))%" })
                pctSlider(store.tr("Tint Strength"), value: $store.cfg.fxTintAlpha, range: 0...0.35, step: 0.01, format: { "\(Int($0 * 100))%" })
                pctSlider(store.tr("Cinema Vignette"), value: $store.cfg.fxVignette, range: 0...0.50, step: 0.02, format: { "\(Int($0 * 100))%" })
                pctSlider(store.tr("OLED Night Dimmer"), value: $store.cfg.oledDim, range: 0...0.75, step: 0.05, format: { "\(Int($0 * 100))%" })
            }
            .padding(12)
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))

            // Aim & Crosshair
            VStack(alignment: .leading, spacing: 10) {
                Toggle(store.tr("Gyro Motion Aim"), isOn: $store.cfg.gyroAim).font(.subheadline.weight(.semibold))
                if store.cfg.gyroAim {
                    pctSlider(store.tr("Gyro Sensitivity"), value: $store.cfg.gyroSens, range: 0.3...4.0, step: 0.1, format: { String(format: "%.1fx", $0) })
                    pctSlider(store.tr("Gyro Smoothing"), value: $store.cfg.gyroSmoothing, range: 0.1...0.9, step: 0.05, format: { "\(Int($0 * 100))%" })
                    pctSlider(store.tr("Gyro Deadzone"), value: $store.cfg.gyroDeadzone, range: 0.0...0.8, step: 0.05, format: { String(format: "%.2f", $0) })
                    Toggle(store.tr("Invert Y-Axis"), isOn: $store.cfg.gyroInvertY).font(.subheadline)
                }

                Divider().overlay(AssistMatte.border)

                HStack {
                    Text(store.tr("Crosshair")).font(.subheadline.weight(.semibold))
                    Spacer()
                    Picker("", selection: $store.cfg.crosshair) {
                        ForEach(NviryaCrosshairStyle.allCases, id: \.self) { st in
                            Text(st.rawValue.uppercased()).tag(st)
                        }
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }
                if store.cfg.crosshair != .off {
                    pctSlider(store.tr("Crosshair Size"), value: $store.cfg.crosshairSize, range: 6...36, step: 1, format: { "\(Int($0))pt" })
                    pctSlider(store.tr("Crosshair Opacity"), value: $store.cfg.crosshairOpacity, range: 0.2...1.0, step: 0.05, format: { "\(Int($0 * 100))%" })
                    HStack(spacing: 10) {
                        Text(store.tr("Crosshair Color")).font(.caption)
                        Spacer()
                        ForEach(NviryaFilters.crosshairSwatches, id: \.1) { item in
                            Button {
                                store.cfg.crosshairHex = item.1
                            } label: {
                                Circle()
                                    .fill(NviryaFilters.color(hex: item.1))
                                    .frame(width: 20, height: 20)
                                    .overlay(Circle().strokeBorder(.white, lineWidth: store.cfg.crosshairHex == item.1 ? 2.5 : 0.6))
                            }.buttonStyle(.plain)
                        }
                    }
                }
            }
            .padding(12)
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))

            // Session, Gesture & Protection
            VStack(alignment: .leading, spacing: 10) {
                Toggle(store.tr("3-Finger Double-Tap UI"), isOn: $store.cfg.threeFingerToggleUI).font(.subheadline)
                Toggle(store.tr("Session Countdown"), isOn: $store.cfg.sessionTimer).font(.subheadline)
                if store.cfg.sessionTimer {
                    HStack {
                        Text(store.tr("Tier Limit")).font(.caption)
                        Spacer()
                        Picker("", selection: $store.cfg.sessionLimitMin) {
                            Text("60 min").tag(60)
                            Text("3h").tag(180)
                            Text("6h").tag(360)
                            Text("8h").tag(480)
                        }.pickerStyle(.menu).tint(AssistMatte.accent)
                        Button(store.tr("Reset Timer")) { store.resetSessionTimer(notify: true) }
                            .font(.caption2.weight(.semibold))
                            .padding(.horizontal, 8).padding(.vertical, 4)
                            .background(AssistMatte.field, in: Capsule())
                            .foregroundStyle(.white)
                    }
                }
                Toggle(store.tr("Anti-AFK Guard"), isOn: $store.cfg.afkGuard).font(.subheadline)
                Toggle(store.tr("Floating Quick Ball"), isOn: $store.cfg.quickBall).font(.subheadline)

                Divider().overlay(AssistMatte.border)

                HStack(spacing: 8) {
                    Button {
                        store.afkBlackout = true
                        onDismissPanel()
                    } label: {
                        Label(store.tr("AFK Blackout"), systemImage: "moon.fill")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 8)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.white)
                    }.buttonStyle(.plain)

                    Button {
                        store.touchLocked = true
                        onDismissPanel()
                    } label: {
                        Label(store.tr("Touch Lock"), systemImage: "lock.fill")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 8)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.white)
                    }.buttonStyle(.plain)
                }

                Button {
                    store.unstickInput()
                } label: {
                    Label(store.tr("Unstick Touch"), systemImage: "hand.raised.slash")
                        .font(.caption.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 9)
                        .background(Color.orange.opacity(0.20), in: RoundedRectangle(cornerRadius: 10))
                        .foregroundStyle(.orange)
                }.buttonStyle(.plain)

                Divider().overlay(AssistMatte.border)

                HStack {
                    Text(store.tr("Language")).font(.subheadline)
                    Spacer()
                    Picker("", selection: $store.cfg.lang) {
                        Text("Auto").tag(NviryaLang.auto)
                        Text("Tiếng Việt").tag(NviryaLang.vi)
                        Text("English").tag(NviryaLang.en)
                        Text("中文").tag(NviryaLang.zh)
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }

                HStack(spacing: 8) {
                    Button(store.tr("Copy Config")) {
                        UIPasteboard.general.string = store.exportConfigJSON()
                        store.showToast("JSON copied")
                    }
                    .font(.caption.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                    .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                    .foregroundStyle(.white)

                    Button(store.tr("Import Config")) {
                        importDraft = UIPasteboard.general.string ?? ""
                        importSheet = true
                    }
                    .font(.caption.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                    .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                    .foregroundStyle(AssistMatte.accent)
                }
            }
            .padding(12)
            .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
        }
        .sheet(isPresented: $importSheet) {
            NavigationStack {
                VStack(spacing: 12) {
                    TextEditor(text: $importDraft)
                        .font(.system(.caption, design: .monospaced))
                        .padding(8)
                        .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Color.secondary.opacity(0.3)))
                }
                .padding()
                .navigationTitle(store.tr("Import Config"))
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("Cancel") { importSheet = false } }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Apply") {
                            if store.importConfigJSON(importDraft) { importSheet = false }
                        }
                    }
                }
            }
        }
    }

    private func profileButton(_ key: String, icon: String, id: String) -> some View {
        Button {
            store.applyQuickProfile(id)
            if id == "lyre" { onDismissPanel() }
        } label: {
            Label(store.tr(key), systemImage: icon)
                .font(.caption.weight(.semibold))
                .frame(maxWidth: .infinity).padding(.vertical, 10)
                .background(AssistMatte.card, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(AssistMatte.border, lineWidth: 1))
                .foregroundStyle(.white)
        }.buttonStyle(.plain)
    }

    private func pctSlider(_ title: String, value: Binding<Double>, range: ClosedRange<Double>, step: Double, format: (Double) -> String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text(title).font(.caption)
                Spacer()
                Text(format(value.wrappedValue)).font(.caption2.monospacedDigit()).foregroundStyle(.secondary)
            }
            Slider(value: value, in: range, step: step).tint(AssistMatte.accent)
        }
    }
}

// MARK: - Settings Tab Detail View (Official Built-in "Game Assist")

struct GameAssistSettingsView: View {
    @ObservedObject private var store = NviryaToolkitStore.shared
    @ObservedObject private var lyre = NviryaToolkitStore.shared.lyre
    @State private var importSheet = false
    @State private var importDraft = ""

    var body: some View {
        Section(store.tr("General")) {
            Picker(store.tr("Language"), selection: $store.cfg.lang) {
                Text("Auto").tag(NviryaLang.auto)
                Text("Tiếng Việt").tag(NviryaLang.vi)
                Text("English").tag(NviryaLang.en)
                Text("中文").tag(NviryaLang.zh)
            }
            Toggle(store.tr("3-Finger Double-Tap UI"), isOn: $store.cfg.threeFingerToggleUI)
            Toggle(store.tr("Session Countdown"), isOn: $store.cfg.sessionTimer)
            Picker(store.tr("Tier Limit"), selection: $store.cfg.sessionLimitMin) {
                Text("60 min").tag(60)
                Text("3 hours").tag(180)
                Text("6 hours").tag(360)
                Text("8 hours").tag(480)
            }
            Toggle(store.tr("Anti-AFK Guard"), isOn: $store.cfg.afkGuard)
            Toggle(store.tr("Floating Quick Ball"), isOn: $store.cfg.quickBall)
        }

        Section(store.tr("Macros")) {
            Toggle(store.tr("Enable Macros"), isOn: $store.cfg.macroEnabled)
            Toggle(store.tr("Human Cadence"), isOn: $store.cfg.macroHumanCadence)
            Toggle(store.tr("Edge-Snap Buttons"), isOn: $store.cfg.btnEdgeSnap)
            Toggle(store.tr("Auto-Fade Idle"), isOn: $store.cfg.btnAutoFade)
            Button(store.tr("Reset Defaults")) { store.resetDefaultMacros() }
        }

        Section(store.tr("Aim")) {
            Toggle(store.tr("Gyro Motion Aim"), isOn: $store.cfg.gyroAim)
            if store.cfg.gyroAim {
                VStack(alignment: .leading) {
                    Text("\(store.tr("Gyro Sensitivity")): \(String(format: "%.1fx", store.cfg.gyroSens))").font(.caption)
                    Slider(value: $store.cfg.gyroSens, in: 0.3...4.0, step: 0.1)
                }
                VStack(alignment: .leading) {
                    Text("\(store.tr("Gyro Smoothing")): \(Int(store.cfg.gyroSmoothing * 100))%").font(.caption)
                    Slider(value: $store.cfg.gyroSmoothing, in: 0.1...0.9, step: 0.05)
                }
                Toggle(store.tr("Invert Y-Axis"), isOn: $store.cfg.gyroInvertY)
            }
            Picker(store.tr("Crosshair"), selection: $store.cfg.crosshair) {
                ForEach(NviryaCrosshairStyle.allCases, id: \.self) { st in
                    Text(st.rawValue.uppercased()).tag(st)
                }
            }
            if store.cfg.crosshair != .off {
                VStack(alignment: .leading) {
                    Text("\(store.tr("Crosshair Size")): \(Int(store.cfg.crosshairSize))pt").font(.caption)
                    Slider(value: $store.cfg.crosshairSize, in: 6...36, step: 1)
                }
            }
        }

        Section(store.tr("Picture")) {
            Picker(store.tr("Color Preset"), selection: Binding(
                get: { store.cfg.fxPresetId },
                set: { store.applyFilterPreset($0) }
            )) {
                ForEach(NviryaFilters.all) { p in
                    Text(p.name).tag(p.id)
                }
            }
            VStack(alignment: .leading) {
                Text("\(store.tr("OLED Night Dimmer")): \(Int(store.cfg.oledDim * 100))%").font(.caption)
                Slider(value: $store.cfg.oledDim, in: 0...0.75, step: 0.05)
            }
            Button(store.tr("Reset Picture")) { store.resetPictureSettings() }
        }

        Section(store.tr("Lyre")) {
            Picker(store.tr("Play Style"), selection: Binding(
                get: { store.cfg.lyreHumanStyle },
                set: { lyre.applyHumanStyle($0) }
            )) {
                ForEach(NviryaLyreEngine.humanPresets, id: \.id) { p in
                    Text(p.label).tag(p.id)
                }
            }
            Picker(store.tr("Queue Mode"), selection: $store.cfg.lyreQueueMode) {
                Text("Loop All").tag("loopAll")
                Text("Loop One").tag("loopOne")
                Text("Shuffle").tag("shuffle")
                Text("Play Once").tag("once")
            }
            Toggle(store.tr("Two-Thumb Cap"), isOn: $store.cfg.lyreTwoThumbCap)
            Toggle(store.tr("Breath Pause"), isOn: $store.cfg.lyreBreathPause)
            Button {
                Task { await lyre.syncCloud(force: true, notify: true) }
            } label: {
                Label("\(store.tr("Sync Cloud")) (\(lyre.songs.count))", systemImage: "icloud.and.arrow.down")
            }
        }

        Section(store.tr("Backup JSON")) {
            Button(store.tr("Copy Config")) {
                UIPasteboard.general.string = store.exportConfigJSON()
                store.showToast("JSON copied")
            }
            Button(store.tr("Import Config")) {
                importDraft = UIPasteboard.general.string ?? ""
                importSheet = true
            }
        }
        .sheet(isPresented: $importSheet) {
            NavigationStack {
                VStack(spacing: 12) {
                    TextEditor(text: $importDraft)
                        .font(.system(.caption, design: .monospaced))
                        .padding(8)
                        .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Color.secondary.opacity(0.3)))
                }
                .padding()
                .navigationTitle(store.tr("Import Config"))
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("Cancel") { importSheet = false } }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Apply") {
                            if store.importConfigJSON(importDraft) { importSheet = false }
                        }
                    }
                }
            }
        }
    }
}


// MARK: - Split Macro Layout Editor Subviews (Fast Swift 5.0 Type-Checking)

private struct MacroLayoutEditorLayer: View {
    @ObservedObject var store: NviryaToolkitStore
    let screenSize: CGSize

    var body: some View {
        ZStack {
            ForEach(Array(store.cfg.macros.indices), id: \.self) { mIdx in
                MacroStepsEditorGroup(store: store, macroIndex: mIdx, screenSize: screenSize)
            }
            VStack {
                HStack(spacing: 12) {
                    Text(store.tr("Edit Layout")).font(.subheadline.weight(.semibold)).foregroundStyle(.white)
                    Button(store.tr("Done")) { store.editingLayout = false }
                        .font(.subheadline.weight(.bold))
                        .padding(.horizontal, 14).padding(.vertical, 6)
                        .background(AssistMatte.accent, in: Capsule())
                        .foregroundStyle(.black)
                }
                .padding(.horizontal, 16).padding(.vertical, 8)
                .background(AssistMatte.panel, in: Capsule())
                .overlay(Capsule().strokeBorder(AssistMatte.border, lineWidth: 1))
                .padding(.top, 16)
                Spacer()
            }
        }
    }
}

private struct MacroStepsEditorGroup: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    let screenSize: CGSize

    var body: some View {
        let steps = store.cfg.macros[macroIndex].steps
        ForEach(Array(steps.indices), id: \.self) { sIdx in
            MacroSingleStepHandle(store: store, macroIndex: macroIndex, stepIndex: sIdx, screenSize: screenSize)
        }
    }
}

private struct MacroSingleStepHandle: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    let stepIndex: Int
    let screenSize: CGSize

    var body: some View {
        let step = store.cfg.macros[macroIndex].steps[stepIndex]
        if step.t == .tap || step.t == .burst || step.t == .circle {
            pointHandle(step: step)
        } else if step.t == .bar || step.t == .zone {
            boxHandle(step: step)
        }
    }

    private func pointHandle(step: NviryaMacroStep) -> some View {
        let px = CGFloat(step.x / 100.0) * screenSize.width
        let py = CGFloat(step.y / 100.0) * screenSize.height
        return Circle()
            .fill(Color.accentColor.opacity(0.9))
            .frame(width: 30, height: 30)
            .overlay(Text("\(stepIndex + 1)").font(.caption2.bold()).foregroundStyle(.white))
            .overlay(Circle().strokeBorder(.white, lineWidth: 2))
            .position(x: px, y: py)
            .gesture(
                DragGesture(coordinateSpace: .global).onChanged { v in
                    let nx = Double(v.location.x / max(1, screenSize.width)) * 100.0
                    let ny = Double(v.location.y / max(1, screenSize.height)) * 100.0
                    store.cfg.macros[macroIndex].steps[stepIndex].x = nvClamp(nx, 1, 99)
                    store.cfg.macros[macroIndex].steps[stepIndex].y = nvClamp(ny, 1, 99)
                }
            )
    }

    private func boxHandle(step: NviryaMacroStep) -> some View {
        let bx = CGFloat(step.x / 100.0) * screenSize.width
        let by = CGFloat(step.y / 100.0) * screenSize.height
        let bw = max(44, CGFloat(step.w / 100.0) * screenSize.width)
        let bh = max(36, CGFloat(step.h / 100.0) * screenSize.height)
        return ZStack(alignment: .bottomTrailing) {
            RoundedRectangle(cornerRadius: 8)
                .fill(Color.accentColor.opacity(0.22))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .strokeBorder(Color.accentColor, style: StrokeStyle(lineWidth: 2, dash: [5, 3]))
                )
            if step.t == .bar {
                VStack(spacing: 3) {
                    ForEach(0..<nvClamp(step.opts, 2, 6), id: \.self) { i in
                        RoundedRectangle(cornerRadius: 4)
                            .strokeBorder(Color.accentColor.opacity(0.85), lineWidth: 1)
                            .overlay(Text("\(i + 1)").font(.caption2.bold()).foregroundStyle(.white))
                    }
                }
                .padding(4)
            }
            Circle()
                .fill(Color.accentColor)
                .frame(width: 24, height: 24)
                .overlay(Circle().strokeBorder(.white, lineWidth: 2))
                .gesture(
                    DragGesture(coordinateSpace: .global).onChanged { v in
                        let nw = Double((v.location.x - bx) / max(1, screenSize.width)) * 100.0
                        let nh = Double((v.location.y - by) / max(1, screenSize.height)) * 100.0
                        store.cfg.macros[macroIndex].steps[stepIndex].w = nvClamp(nw, 6, 85)
                        store.cfg.macros[macroIndex].steps[stepIndex].h = nvClamp(nh, 6, 85)
                    }
                )
        }
        .frame(width: bw, height: bh)
        .position(x: bx + bw / 2, y: by + bh / 2)
        .gesture(
            DragGesture(coordinateSpace: .global).onChanged { v in
                let nx = Double((v.location.x - bw / 2) / max(1, screenSize.width)) * 100.0
                let ny = Double((v.location.y - bh / 2) / max(1, screenSize.height)) * 100.0
                store.cfg.macros[macroIndex].steps[stepIndex].x = nvClamp(nx, 1, 95)
                store.cfg.macros[macroIndex].steps[stepIndex].y = nvClamp(ny, 1, 95)
            }
        )
    }
}
