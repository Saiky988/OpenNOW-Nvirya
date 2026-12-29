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
    var hudHidden: Bool = false
    var onOpenControls: () -> Void = {}

    private var captureHidden: Bool {
        store.isCaptureHidingAllUI
    }

    private var menuHidden: Bool {
        captureHidden || store.uiHiddenByGesture || hudHidden
    }

    private var macrosHidden: Bool {
        captureHidden || (menuHidden && !store.cfg.keepMacrosWhenUiHidden)
    }

    var body: some View {
        GeometryReader { geo in
            ZStack {
                videoFilterOverlay
                    .allowsHitTesting(false)

                if store.cfg.crosshair != .off && isStreaming && !captureHidden {
                    crosshairView
                        .allowsHitTesting(false)
                }

                if isStreaming && store.cfg.sessionTimer && !menuHidden {
                    SessionTimerBadgeView(clock: store.sessionClock)
                        .position(x: geo.size.width * 0.5, y: max(14, geo.safeAreaInsets.top + 10))
                        .allowsHitTesting(false)
                }

                if isStreaming && store.cfg.macroEnabled && (!macrosHidden || store.editingLayout) {
                    floatingMacroButtons(in: geo.size)
                }

                if isStreaming && store.cfg.quickBall && !menuHidden && !store.editingLayout {
                    quickBallView(in: geo.size)
                }

                if isStreaming {
                    if !macrosHidden {
                        LyreFloatingBarHost(store: store, lyre: store.lyre, screenSize: geo.size)
                    }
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

                if !captureHidden, let msg = store.toastMessage {
                    toastView(msg)
                        .position(x: geo.size.width * 0.5, y: geo.size.height - 56)
                        .allowsHitTesting(false)
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
            .onAppear {
                store.isSystemCaptured = UIScreen.main.isCaptured
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
            .onReceive(NotificationCenter.default.publisher(for: UIScreen.capturedDidChangeNotification)) { _ in
                let captured = UIScreen.main.isCaptured
                if captured && !store.isSystemCaptured {
                    store.captureTempReveal = false
                    if store.cfg.hideUiWhenCapturing {
                        store.toastMessage = nil
                    }
                } else if !captured {
                    store.captureTempReveal = false
                }
                store.isSystemCaptured = captured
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
        ForEach(store.cfg.macros.filter { ($0.on && store.macroMatchesScope($0)) || store.editingLayout }) { macro in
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
        let btnColor = NviryaFilters.color(hex: macro.btnColorHex)
        let sz = CGFloat(nvClamp(macro.btnSize, 32, 72))
        let w: CGFloat = macro.btnShape == "pill" ? sz * 1.48 : sz
        let corner: CGFloat = macro.btnShape == "circle" ? sz / 2 : (macro.btnShape == "pill" ? sz / 2 : 10)
        VStack(spacing: 1) {
            Image(systemName: isRunning ? "stop.fill" : (macro.mode == .hold ? "hand.tap.fill" : "play.fill"))
                .font(.system(size: max(8, sz * 0.24), weight: .bold))
            Text(macro.name)
                .font(.system(size: max(7, sz * 0.20), weight: .semibold, design: .rounded))
                .lineLimit(1)
                .minimumScaleFactor(0.65)
        }
        .foregroundStyle(isRunning ? Color(hex: 0x07090D) : .white.opacity(0.92))
        .frame(width: w, height: sz)
        .background(
            isRunning ? btnColor : Color(hex: 0x0A0E14, opacity: 0.78),
            in: RoundedRectangle(cornerRadius: corner, style: .continuous)
        )
        .overlay(
            RoundedRectangle(cornerRadius: corner, style: .continuous)
                .strokeBorder(
                    editing ? btnColor : (isRunning ? btnColor : btnColor.opacity(0.55)),
                    style: editing ? StrokeStyle(lineWidth: 1.5, dash: [3, 2]) : StrokeStyle(lineWidth: 1.0)
                )
        )
        .opacity((idleFaded && !isRunning && !editing) ? 0.24 : nvClamp(macro.btnOpacity, 0.35, 1.0))
        .onTapGesture { onTap() }
        .onLongPressGesture(minimumDuration: 0.01, maximumDistance: 24, pressing: onHoldChanged, perform: {})
        .simultaneousGesture(
            DragGesture(minimumDistance: editing ? 2 : 9999, coordinateSpace: .global)
                .onChanged { v in onDrag(v.location) }
                .onEnded { _ in onDragEnd() }
        )
    }
}

// MARK: - Ultra-Compact Custom Scrub Track (No Oversized System Slider Knob)

private struct LyreScrubTrack: View {
    let progress: Double
    let onSeek: (Double) -> Void

    var body: some View {
        GeometryReader { geo in
            let clamped = min(max(progress, 0), 1)
            let w = max(1, geo.size.width)
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(Color.white.opacity(0.16))
                    .frame(height: 3)
                Capsule()
                    .fill(AssistMatte.accent)
                    .frame(width: max(3, w * CGFloat(clamped)), height: 3)
                Circle()
                    .fill(AssistMatte.accent)
                    .frame(width: 8, height: 8)
                    .shadow(color: AssistMatte.accent.opacity(0.45), radius: 3)
                    .offset(x: max(0, min(w - 8, w * CGFloat(clamped) - 4)))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        let ratio = Double(v.location.x / w)
                        onSeek(min(max(ratio, 0), 1))
                    }
            )
        }
        .frame(height: 16)
    }
}

// MARK: - Isolated Lyre Micro-Bar & Calibration Hosts (Zero Lag)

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
                            .font(.system(size: 10, weight: .bold))
                            .foregroundStyle(lyre.playing ? Color(hex: 0x07090D) : .white.opacity(0.85))
                            .frame(width: 26, height: 26)
                            .background(lyre.playing ? AssistMatte.accent : Color(hex: 0x0A0E14, opacity: 0.76), in: Circle())
                            .overlay(Circle().strokeBorder(Color.white.opacity(0.16), lineWidth: 0.8))
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 8)
                }
                Spacer()
            }
        } else {
            VStack(spacing: 6) {
                HStack(spacing: 6) {
                    Button { lyre.drawerOpen.toggle() } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "music.note")
                                .font(.system(size: 10, weight: .bold))
                                .foregroundStyle(AssistMatte.accent)
                            Text(lyre.activeSongName)
                                .font(.system(size: 10.5, weight: .semibold))
                                .foregroundStyle(.white)
                                .lineLimit(1)
                                .frame(maxWidth: 84, alignment: .leading)
                            Image(systemName: lyre.drawerOpen ? "chevron.up" : "chevron.down")
                                .font(.system(size: 8.5, weight: .bold))
                                .foregroundStyle(.white.opacity(0.55))
                        }
                    }.buttonStyle(.plain)

                    LyreScrubTrack(
                        progress: lyre.totalDurMs > 0 ? lyre.elapsedMs / lyre.totalDurMs : 0,
                        onSeek: { lyre.seek(toRatio: $0) }
                    )
                    .frame(minWidth: 56, maxWidth: 96)

                    Text("\(NviryaLyreEngine.formatTime(lyre.elapsedMs))/\(NviryaLyreEngine.formatTime(lyre.totalDurMs))")
                        .font(.system(size: 9, weight: .medium, design: .monospaced))
                        .foregroundStyle(.white.opacity(0.68))

                    HStack(spacing: 6) {
                        Button { lyre.advance(by: -1) } label: {
                            Image(systemName: "backward.end.fill").font(.system(size: 10)).foregroundStyle(.white.opacity(0.86))
                        }.buttonStyle(.plain)
                        Button { lyre.togglePlayPause() } label: {
                            Image(systemName: (lyre.playing && !lyre.paused) ? "pause.fill" : "play.fill")
                                .font(.system(size: 11, weight: .bold))
                                .foregroundStyle(AssistMatte.accent)
                        }.buttonStyle(.plain)
                        Button { lyre.advance(by: 1) } label: {
                            Image(systemName: "forward.end.fill").font(.system(size: 10)).foregroundStyle(.white.opacity(0.86))
                        }.buttonStyle(.plain)
                        Button { lyre.stealth = true } label: {
                            Image(systemName: "eye.slash").font(.system(size: 10)).foregroundStyle(.white.opacity(0.65))
                        }.buttonStyle(.plain)
                        Button { lyre.stop(keepBarVisible: false) } label: {
                            Image(systemName: "xmark").font(.system(size: 10, weight: .semibold)).foregroundStyle(.white.opacity(0.65))
                        }.buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 5)

                if lyre.drawerOpen {
                    VStack(spacing: 6) {
                        HStack(spacing: 5) {
                            TextField(store.tr("Search songs..."), text: $lyre.searchQuery)
                                .font(.system(size: 11))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 8).padding(.vertical, 5)
                                .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 7))
                            Button("Auto-Key") { lyre.autoFitKey() }
                                .font(.system(size: 10, weight: .semibold))
                                .padding(.horizontal, 7).padding(.vertical, 5)
                                .background(AssistMatte.accent.opacity(0.18), in: RoundedRectangle(cornerRadius: 7))
                                .foregroundStyle(AssistMatte.accent)
                            Button("A-B") { lyre.toggleABLoop() }
                                .font(.system(size: 10, weight: .semibold))
                                .padding(.horizontal, 7).padding(.vertical, 5)
                                .background((lyre.loopAMs != nil ? Color.orange : Color.white).opacity(0.16), in: RoundedRectangle(cornerRadius: 7))
                                .foregroundStyle(lyre.loopAMs != nil ? .orange : .white)
                            Button { lyre.calibratingGrid.toggle() } label: {
                                Image(systemName: "grid")
                                    .font(.system(size: 10, weight: .semibold))
                                    .padding(.horizontal, 7).padding(.vertical, 5)
                                    .background(Color.cyan.opacity(0.18), in: RoundedRectangle(cornerRadius: 7))
                                    .foregroundStyle(.cyan)
                            }
                        }
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 5) {
                                ForEach(lyre.availableTags(), id: \.self) { tag in
                                    Button(tag) { lyre.activeTag = tag }
                                        .font(.system(size: 10, weight: .semibold))
                                        .padding(.horizontal, 8).padding(.vertical, 3)
                                        .background(lyre.activeTag == tag ? AssistMatte.accent : Color.white.opacity(0.08), in: Capsule())
                                        .foregroundStyle(lyre.activeTag == tag ? Color(hex: 0x07090D) : .white.opacity(0.82))
                                }
                            }
                        }
                        ScrollView {
                            LazyVStack(spacing: 3) {
                                ForEach(lyre.filteredSongs()) { song in
                                    HStack {
                                        VStack(alignment: .leading, spacing: 1) {
                                            Text(song.name)
                                                .font(.system(size: 11, weight: .semibold))
                                                .foregroundStyle(.white)
                                                .lineLimit(1)
                                            Text("\(song.tag) · \(song.bpm) BPM · \(NviryaLyreEngine.formatTime(song.durMs))")
                                                .font(.system(size: 9.5))
                                                .foregroundStyle(.white.opacity(0.50))
                                        }
                                        Spacer()
                                        Button { lyre.toggleFavorite(song.id) } label: {
                                            Image(systemName: lyre.isFavorite(song.id) ? "star.fill" : "star")
                                                .font(.system(size: 10))
                                                .foregroundStyle(lyre.isFavorite(song.id) ? .yellow : .white.opacity(0.40))
                                        }.buttonStyle(.plain)
                                        Button { lyre.playSong(song) } label: {
                                            Image(systemName: (lyre.activeSongId == song.id && lyre.playing && !lyre.paused) ? "pause.circle.fill" : "play.circle.fill")
                                                .font(.system(size: 17))
                                                .foregroundStyle(AssistMatte.accent)
                                        }.buttonStyle(.plain)
                                    }
                                    .padding(.horizontal, 8).padding(.vertical, 5)
                                    .background(lyre.activeSongId == song.id ? AssistMatte.accent.opacity(0.14) : Color.white.opacity(0.05), in: RoundedRectangle(cornerRadius: 7))
                                }
                            }
                        }
                        .frame(maxHeight: min(175, size.height * 0.38))
                    }
                    .padding(.horizontal, 8).padding(.bottom, 8)
                }
            }
            .frame(maxWidth: min(350, size.width - 28))
            .background(Color(hex: 0x0A0E14, opacity: 0.90), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Color.white.opacity(0.14), lineWidth: 0.8))
            .shadow(color: .black.opacity(0.45), radius: 10, y: 4)
            .padding(.top, 8)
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
    @State private var scopeFilter: Int = 0 // 0=All, 1=This Game, 2=Global
    @State private var showImportSheet = false
    @State private var importDraft = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(spacing: 0) {
                Toggle(store.tr("Enable Macros"), isOn: $store.cfg.macroEnabled)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                    .controllerHUDControl(activate: { store.cfg.macroEnabled.toggle() })
                Divider().overlay(AssistMatte.border)
                Toggle(store.tr("Human Cadence"), isOn: $store.cfg.macroHumanCadence)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                    .controllerHUDControl(activate: { store.cfg.macroHumanCadence.toggle() })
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
                    .controllerHUDControl(activate: { store.cfg.btnEdgeSnap.toggle() })
                Divider().overlay(AssistMatte.border)
                Toggle(store.tr("Auto-Fade Idle"), isOn: $store.cfg.btnAutoFade)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                    .controllerHUDControl(activate: { store.cfg.btnAutoFade.toggle() })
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
                .controllerHUDControl(activate: {
                    store.cfg.macroEnabled = true
                    store.editingLayout = true
                    onDismissPanel()
                })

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
                .controllerHUDControl(activate: { store.stopAllMacros() })
            }

            HStack(spacing: 6) {
                Button(store.tr("All")) { scopeFilter = 0 }
                    .font(.caption2.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 5)
                    .background(scopeFilter == 0 ? AssistMatte.accent : AssistMatte.field, in: Capsule())
                    .foregroundStyle(scopeFilter == 0 ? Color(hex: 0x07090D) : .white)
                    .buttonStyle(.plain)
                Button(store.tr("This Game")) { scopeFilter = 1 }
                    .font(.caption2.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 5)
                    .background(scopeFilter == 1 ? AssistMatte.accent : AssistMatte.field, in: Capsule())
                    .foregroundStyle(scopeFilter == 1 ? Color(hex: 0x07090D) : .white)
                    .buttonStyle(.plain)
                Button("Global") { scopeFilter = 2 }
                    .font(.caption2.weight(.semibold))
                    .frame(maxWidth: .infinity).padding(.vertical, 5)
                    .background(scopeFilter == 2 ? AssistMatte.accent : AssistMatte.field, in: Capsule())
                    .foregroundStyle(scopeFilter == 2 ? Color(hex: 0x07090D) : .white)
                    .buttonStyle(.plain)
            }

            HStack(spacing: 6) {
                Menu {
                    ForEach(NviryaMacro.presets(), id: \.id) { preset in
                        Button(preset.title) {
                            store.addMacro(fromPreset: preset.id)
                            expandedMacroID = store.cfg.macros.last?.id
                        }
                    }
                } label: {
                    Label(store.tr("Presets"), systemImage: "sparkles")
                        .font(.caption.weight(.semibold))
                        .padding(.horizontal, 10).padding(.vertical, 6)
                        .background(AssistMatte.field, in: Capsule())
                        .foregroundStyle(.white)
                }

                Button {
                    importDraft = UIPasteboard.general.string ?? ""
                    showImportSheet = true
                } label: {
                    Text(store.tr("Import"))
                        .font(.caption.weight(.semibold))
                        .padding(.horizontal, 10).padding(.vertical, 6)
                        .background(AssistMatte.field, in: Capsule())
                        .foregroundStyle(.white)
                }.buttonStyle(.plain)

                Spacer()

                if store.macroUndoCount > 0 {
                    Button { store.undoMacros() } label: {
                        Image(systemName: "arrow.uturn.backward").font(.caption.bold()).foregroundStyle(.white)
                            .padding(6).background(AssistMatte.field, in: Circle())
                    }.buttonStyle(.plain)
                }
                if store.macroRedoCount > 0 {
                    Button { store.redoMacros() } label: {
                        Image(systemName: "arrow.uturn.forward").font(.caption.bold()).foregroundStyle(.white)
                            .padding(6).background(AssistMatte.field, in: Circle())
                    }.buttonStyle(.plain)
                }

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
                let matches = scopeFilter == 0 ||
                    (scopeFilter == 1 && macro.gameScope == store.activeGameKey) ||
                    (scopeFilter == 2 && (macro.gameScope.isEmpty || macro.gameScope == "global"))
                if matches {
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
        .sheet(isPresented: $showImportSheet) {
            NavigationStack {
                TextEditor(text: $importDraft)
                    .font(.system(.caption, design: .monospaced))
                    .padding(10)
                    .navigationTitle(store.tr("Import Macro"))
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) { Button("Cancel") { showImportSheet = false } }
                        ToolbarItem(placement: .confirmationAction) {
                            Button("Import") {
                                if store.importSingleMacroJSON(importDraft) {
                                    expandedMacroID = store.cfg.macros.last?.id
                                    showImportSheet = false
                                }
                            }
                        }
                    }
            }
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
                    Text("\(store.tr("Auto-Stop (min)")): \(macro.autoStopMin == 0 ? "Off" : "\(macro.autoStopMin)m")").font(.caption)
                    Slider(value: Binding(get: { Double(macro.autoStopMin) }, set: { macro.autoStopMin = Int($0.rounded()) }), in: 0...180, step: 5).tint(AssistMatte.accent)
                }
                HStack {
                    Text("\(store.tr("Button Size")): \(Int(macro.btnSize))pt").font(.caption)
                    Slider(value: $macro.btnSize, in: 32...72, step: 2).tint(AssistMatte.accent)
                }
                HStack {
                    Text("\(store.tr("Opacity")): \(Int(macro.btnOpacity * 100))%").font(.caption)
                    Slider(value: $macro.btnOpacity, in: 0.35...1.0, step: 0.05).tint(AssistMatte.accent)
                }
                HStack(spacing: 6) {
                    ForEach(NviryaMacro.shapeOptions, id: \.0) { sid, label in
                        Button(label) { macro.btnShape = sid }
                            .font(.caption2.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 5)
                            .background(macro.btnShape == sid ? AssistMatte.accent : AssistMatte.field, in: Capsule())
                            .foregroundStyle(macro.btnShape == sid ? Color(hex: 0x07090D) : .white)
                            .buttonStyle(.plain)
                    }
                }
                HStack(spacing: 8) {
                    Text(store.tr("Color")).font(.caption).foregroundStyle(.secondary)
                    Spacer()
                    ForEach(NviryaMacro.colorSwatches, id: \.1) { _, hex in
                        Circle()
                            .fill(NviryaFilters.color(hex: hex))
                            .frame(width: 18, height: 18)
                            .overlay(Circle().strokeBorder(.white, lineWidth: (macro.btnColorHex & 0xFFFFFF) == hex ? 2 : 0.6))
                            .onTapGesture { macro.btnColorHex = hex }
                    }
                }
                HStack {
                    Text(store.tr("Scope")).font(.caption)
                    Spacer()
                    Picker("", selection: $macro.gameScope) {
                        Text("Global").tag("global")
                        Text(store.tr("This Game")).tag(store.activeGameKey.isEmpty ? "global" : store.activeGameKey)
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
                }
                HStack {
                    Text(store.tr("Hotkey")).font(.caption)
                    Spacer()
                    Picker("", selection: $macro.hotkey) {
                        ForEach(NviryaMacro.hotkeyOptions, id: \.0) { code, label in
                            Text(label).tag(code)
                        }
                    }.pickerStyle(.menu).tint(AssistMatte.accent)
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
                    MacroStepRow(
                        index: idx + 1,
                        total: macro.steps.count,
                        isActiveStep: store.runningStepIndex[macro.id] == idx,
                        step: $step,
                        onMoveUp: { store.moveStep(macroId: macro.id, from: idx, to: idx - 1) },
                        onMoveDown: { store.moveStep(macroId: macro.id, from: idx, to: idx + 1) },
                        onDuplicate: { store.duplicateStep(macroId: macro.id, stepId: step.id) },
                        onDelete: { store.deleteStep(macroId: macro.id, stepId: step.id) }
                    )
                }

                HStack(spacing: 6) {
                    Button {
                        store.testRunMacro(macro)
                    } label: {
                        Label(store.tr("Test Run"), systemImage: "play.fill")
                            .font(.caption2.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 7)
                            .background(AssistMatte.accent.opacity(0.18), in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(AssistMatte.accent)
                    }.buttonStyle(.plain)

                    Button {
                        UIPasteboard.general.string = store.exportSingleMacroJSON(macro)
                        store.showToast("Macro JSON copied")
                    } label: {
                        Text("JSON")
                            .font(.caption2.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 7)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.white)
                    }.buttonStyle(.plain)

                    Button {
                        store.duplicateMacro(id: macro.id)
                    } label: {
                        Label(store.tr("Duplicate"), systemImage: "doc.on.doc")
                            .font(.caption2.weight(.semibold))
                            .frame(maxWidth: .infinity).padding(.vertical, 7)
                            .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(.white)
                    }.buttonStyle(.plain)

                    Button {
                        store.deleteMacro(id: macro.id)
                    } label: {
                        Image(systemName: "trash")
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 12).padding(.vertical, 7)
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
    let total: Int
    let isActiveStep: Bool
    @Binding var step: NviryaMacroStep
    let onMoveUp: () -> Void
    let onMoveDown: () -> Void
    let onDuplicate: () -> Void
    let onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            HStack(spacing: 6) {
                Text("#\(index) · \(step.t.label)")
                    .font(.caption.weight(.semibold)).foregroundStyle(isActiveStep ? AssistMatte.accent : .white)
                Spacer()
                if index > 1 {
                    Button(action: onMoveUp) { Image(systemName: "chevron.up").font(.caption2).foregroundStyle(.secondary) }.buttonStyle(.plain)
                }
                if index < total {
                    Button(action: onMoveDown) { Image(systemName: "chevron.down").font(.caption2).foregroundStyle(.secondary) }.buttonStyle(.plain)
                }
                Button(action: onDuplicate) { Image(systemName: "doc.on.doc").font(.caption2).foregroundStyle(.secondary) }.buttonStyle(.plain)
                Button(action: onDelete) {
                    Image(systemName: "minus.circle.fill").font(.caption).foregroundStyle(.red.opacity(0.85))
                }.buttonStyle(.plain)
            }
            if step.t != .wait {
                HStack(spacing: 6) {
                    Text("X \(Int(step.x))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.secondary)
                    Slider(value: $step.x, in: 1...99, step: 1).tint(AssistMatte.accent)
                    Text("Y \(Int(step.y))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.secondary)
                    Slider(value: $step.y, in: 1...99, step: 1).tint(AssistMatte.accent)
                }
            }
            if step.t == .swipe || step.t == .elastic || step.t == .multi {
                HStack(spacing: 6) {
                    Text("X2 \(Int(step.x2))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.orange)
                    Slider(value: $step.x2, in: 1...99, step: 1).tint(.orange)
                    Text("Y2 \(Int(step.y2))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.orange)
                    Slider(value: $step.y2, in: 1...99, step: 1).tint(.orange)
                }
            }
            if step.t == .bar || step.t == .zone {
                HStack(spacing: 6) {
                    Text("W \(Int(step.w))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.secondary)
                    Slider(value: $step.w, in: 4...85, step: 1).tint(AssistMatte.accent)
                    Text("H \(Int(step.h))%").font(.system(size: 10, design: .monospaced)).foregroundStyle(.secondary)
                    Slider(value: $step.h, in: 4...85, step: 1).tint(AssistMatte.accent)
                }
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
            } else if step.t == .zone {
                HStack(spacing: 8) {
                    Stepper("R:\(step.rows)", value: $step.rows, in: 1...8).font(.caption2)
                    Stepper("C:\(step.cols)", value: $step.cols, in: 1...8).font(.caption2)
                }
            } else if step.t == .burst {
                HStack(spacing: 8) {
                    Stepper("Cnt:\(step.cnt)", value: $step.cnt, in: 2...24).font(.caption2)
                    Slider(value: $step.spread, in: 0...10, step: 0.5).tint(AssistMatte.accent)
                }
            } else if step.t == .circle {
                HStack(spacing: 6) {
                    Text("R \(Int(step.rad))%").font(.caption2)
                    Slider(value: $step.rad, in: 2...30, step: 1).tint(AssistMatte.accent)
                }
            }
            if step.t == .hold || step.t == .swipe || step.t == .elastic || step.t == .circle {
                HStack {
                    Text("Dur: \(Int(step.dur))ms").font(.caption2)
                    Slider(value: $step.dur, in: 40...3000, step: 20).tint(AssistMatte.accent)
                }
            } else if step.t != .wait {
                HStack {
                    Text("Hold: \(Int(step.hold))ms").font(.caption2)
                    Slider(value: $step.hold, in: 10...400, step: 2).tint(AssistMatte.accent)
                }
            }
            HStack(spacing: 6) {
                Text("Wait \(Int(step.wait))ms").font(.caption2)
                Slider(value: $step.wait, in: 0...2000, step: 10).tint(AssistMatte.accent)
                Stepper("×\(step.rep)", value: $step.rep, in: 1...10).font(.caption2).fixedSize()
            }
        }
        .padding(8)
        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 8))
        .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(isActiveStep ? AssistMatte.accent : .clear, lineWidth: 1.2))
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
                .controllerHUDControl(activate: {
                    lyre.openBar(withDrawer: true)
                    onDismissPanel()
                })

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
                .controllerHUDControl(activate: {
                    lyre.calibratingGrid = true
                    onDismissPanel()
                })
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
                    .controllerHUDControl(activate: { store.cfg.gyroAim.toggle() })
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
                    .controllerHUDControl(activate: { store.cfg.threeFingerToggleUI.toggle() })
                Toggle(store.tr("Keep Macros When UI Hidden"), isOn: $store.cfg.keepMacrosWhenUiHidden).font(.subheadline)
                    .controllerHUDControl(activate: { store.cfg.keepMacrosWhenUiHidden.toggle() })
                Toggle(store.tr("Hide UI When Capturing"), isOn: $store.cfg.hideUiWhenCapturing).font(.subheadline)
                    .controllerHUDControl(activate: { store.cfg.hideUiWhenCapturing.toggle() })
                Toggle(store.tr("Session Countdown"), isOn: $store.cfg.sessionTimer).font(.subheadline)
                    .controllerHUDControl(activate: { store.cfg.sessionTimer.toggle() })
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
                    store.enterCleanCaptureMode()
                    onDismissPanel()
                } label: {
                    Label(store.tr("Clean Capture Mode"), systemImage: "camera.viewfinder")
                        .font(.caption.weight(.semibold))
                        .frame(maxWidth: .infinity).padding(.vertical, 9)
                        .background(AssistMatte.field, in: RoundedRectangle(cornerRadius: 10))
                        .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(AssistMatte.border, lineWidth: 1))
                        .foregroundStyle(AssistMatte.accent)
                }.buttonStyle(.plain)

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
        .padding(.vertical, 2)
        .controllerHUDControl(
            activate: {},
            adjust: { dir in
                let next = nvClamp(value.wrappedValue + dir * max(step, (range.upperBound - range.lowerBound) / 20.0), range.lowerBound, range.upperBound)
                value.wrappedValue = next
            }
        )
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
            Toggle(store.tr("Keep Macros When UI Hidden"), isOn: $store.cfg.keepMacrosWhenUiHidden)
            Toggle(store.tr("Hide UI When Capturing"), isOn: $store.cfg.hideUiWhenCapturing)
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


// MARK: - Split Macro Layout Studio + Live Touch Recorder (Fast Swift 5.0 Type-Checking)

private struct MacroLayoutEditorLayer: View {
    @ObservedObject var store: NviryaToolkitStore
    let screenSize: CGSize
    @State private var activeMacroIdx: Int = 0
    @State private var selectedStepIdx: Int? = nil
    @State private var buttonSelected: Bool = false
    @State private var showGrid: Bool = false
    @State private var recordingMode: Bool = false
    @State private var recordedCount: Int = 0
    @State private var lastRecUpTime: TimeInterval = 0
    @State private var dragReadout: String? = nil

    private var safeMacroIdx: Int {
        guard !store.cfg.macros.isEmpty else { return 0 }
        return min(max(activeMacroIdx, 0), store.cfg.macros.count - 1)
    }

    var body: some View {
        ZStack {
            Color.black.opacity(recordingMode ? 0.14 : 0.28)
                .allowsHitTesting(false)

            if !store.cfg.macros.isEmpty {
                let mIdx = safeMacroIdx
                MacroLayoutCanvasLinks(
                    macro: store.cfg.macros[mIdx],
                    selectedStepIdx: selectedStepIdx,
                    runningStepIdx: store.runningStepIndex[store.cfg.macros[mIdx].id],
                    showGrid: showGrid || dragReadout != nil,
                    screenSize: screenSize
                )
            }

            if recordingMode && !store.cfg.macros.isEmpty {
                MacroTouchRecorderLayer(
                    store: store,
                    macroIndex: safeMacroIdx,
                    screenSize: screenSize,
                    recordedCount: $recordedCount,
                    lastRecUpTime: $lastRecUpTime,
                    dragReadout: $dragReadout
                )
            } else if !store.cfg.macros.isEmpty {
                let mIdx = safeMacroIdx
                MacroStepsEditorGroup(
                    store: store,
                    macroIndex: mIdx,
                    selectedStepIdx: $selectedStepIdx,
                    buttonSelected: $buttonSelected,
                    dragReadout: $dragReadout,
                    screenSize: screenSize
                )
            }

            VStack(spacing: 6) {
                MacroLayoutToolbar(
                    store: store,
                    activeMacroIdx: $activeMacroIdx,
                    selectedStepIdx: $selectedStepIdx,
                    buttonSelected: $buttonSelected,
                    showGrid: $showGrid,
                    recordingMode: $recordingMode,
                    recordedCount: $recordedCount,
                    lastRecUpTime: $lastRecUpTime,
                    dragReadout: $dragReadout
                )
                .padding(.top, 10)

                if let readout = dragReadout {
                    Text(readout)
                        .font(.system(size: 10.5, weight: .bold, design: .monospaced))
                        .foregroundStyle(AssistMatte.accent)
                        .padding(.horizontal, 10).padding(.vertical, 3)
                        .background(Color(hex: 0x0A0E14, opacity: 0.85), in: Capsule())
                        .overlay(Capsule().strokeBorder(AssistMatte.accent.opacity(0.6), lineWidth: 0.8))
                        .allowsHitTesting(false)
                }

                Spacer()

                if recordingMode {
                    Text("\(store.tr("Recording")) (\(recordedCount)) — \(store.tr("Tap, Hold or Swipe anywhere"))")
                        .font(.system(size: 11.5, weight: .semibold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 14).padding(.vertical, 7)
                        .background(Color(hex: 0xB71C1C, opacity: 0.92), in: Capsule())
                        .padding(.bottom, 16)
                        .allowsHitTesting(false)
                } else if dragReadout == nil && !store.cfg.macros.isEmpty && (selectedStepIdx != nil || buttonSelected) {
                    MacroLayoutInspector(
                        store: store,
                        macroIndex: safeMacroIdx,
                        selectedStepIdx: $selectedStepIdx,
                        buttonSelected: $buttonSelected
                    )
                    .padding(.bottom, 12)
                }
            }
        }
    }
}

private struct MacroLayoutCanvasLinks: View {
    let macro: NviryaMacro
    let selectedStepIdx: Int?
    let runningStepIdx: Int?
    let showGrid: Bool
    let screenSize: CGSize

    var body: some View {
        let accent = NviryaFilters.color(hex: macro.btnColorHex)
        Canvas { ctx, size in
            if showGrid {
                let gridCol = Color.white.opacity(0.16)
                for f in [CGFloat(0.25), CGFloat(0.5), CGFloat(0.75)] {
                    var vPath = Path()
                    vPath.move(to: CGPoint(x: size.width * f, y: 0))
                    vPath.addLine(to: CGPoint(x: size.width * f, y: size.height))
                    ctx.stroke(vPath, with: .color(gridCol), style: StrokeStyle(lineWidth: 0.8, dash: [6, 6]))

                    var hPath = Path()
                    hPath.move(to: CGPoint(x: 0, y: size.height * f))
                    hPath.addLine(to: CGPoint(x: size.width, y: size.height * f))
                    ctx.stroke(hPath, with: .color(gridCol), style: StrokeStyle(lineWidth: 0.8, dash: [6, 6]))
                }
            }

            if let first = macro.steps.first(where: { $0.t != .wait }) {
                var link = Path()
                link.move(to: CGPoint(x: CGFloat(macro.btnX / 100.0) * size.width, y: CGFloat(macro.btnY / 100.0) * size.height))
                link.addLine(to: CGPoint(x: CGFloat(first.x / 100.0) * size.width, y: CGFloat(first.y / 100.0) * size.height))
                ctx.stroke(link, with: .color(accent.opacity(0.45)), style: StrokeStyle(lineWidth: 1.5, dash: [5, 5]))
            }

            for (idx, step) in macro.steps.enumerated() {
                let isSel = selectedStepIdx == idx
                let isLive = runningStepIdx == idx
                if step.t == .swipe || step.t == .elastic || step.t == .multi {
                    let p1 = CGPoint(x: CGFloat(step.x / 100.0) * size.width, y: CGFloat(step.y / 100.0) * size.height)
                    let p2 = CGPoint(x: CGFloat(step.x2 / 100.0) * size.width, y: CGFloat(step.y2 / 100.0) * size.height)
                    let col: Color = isLive ? AssistMatte.accent : (step.t == .multi ? .purple : (isSel ? .orange : .cyan))
                    var p = Path()
                    p.move(to: p1)
                    p.addLine(to: p2)
                    ctx.stroke(p, with: .color(col), style: StrokeStyle(lineWidth: (isSel || isLive) ? 3.2 : 2.2, dash: step.t == .multi ? [6, 5] : []))
                    if step.t != .multi {
                        let dx = p2.x - p1.x
                        let dy = p2.y - p1.y
                        let len = hypot(dx, dy)
                        if len > 18 {
                            let ux = dx / len, uy = dy / len, h: CGFloat = 11
                            let b = CGPoint(x: p2.x - ux * h, y: p2.y - uy * h)
                            let perp = CGPoint(x: -uy * h * 0.55, y: ux * h * 0.55)
                            var arr = Path()
                            arr.move(to: CGPoint(x: b.x + perp.x, y: b.y + perp.y))
                            arr.addLine(to: p2)
                            arr.addLine(to: CGPoint(x: b.x - perp.x, y: b.y - perp.y))
                            ctx.stroke(arr, with: .color(col), lineWidth: 2.5)
                        }
                    }
                } else if step.t == .circle {
                    let cx = CGFloat(step.x / 100.0) * size.width
                    let cy = CGFloat(step.y / 100.0) * size.height
                    let r = max(14, CGFloat(step.rad / 100.0) * size.width)
                    let rect = CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2)
                    ctx.stroke(Path(ellipseIn: rect), with: .color((isLive || isSel) ? AssistMatte.accent : .cyan), style: StrokeStyle(lineWidth: isSel ? 2.6 : 1.6, dash: [6, 5]))
                } else if step.t == .burst && step.spread > 0.2 {
                    let cx = CGFloat(step.x / 100.0) * size.width
                    let cy = CGFloat(step.y / 100.0) * size.height
                    let r = max(12, CGFloat(step.spread / 100.0) * size.width)
                    let rect = CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2)
                    ctx.stroke(Path(ellipseIn: rect), with: .color(Color.orange.opacity(0.5)), style: StrokeStyle(lineWidth: 1.4, dash: [4, 4]))
                }
            }
        }
        .frame(width: screenSize.width, height: screenSize.height)
        .allowsHitTesting(false)
    }
}

private struct MacroTouchRecorderLayer: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    let screenSize: CGSize
    @Binding var recordedCount: Int
    @Binding var lastRecUpTime: TimeInterval
    @Binding var dragReadout: String?
    @State private var downTime: TimeInterval? = nil

    var body: some View {
        Color.clear
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .global)
                    .onChanged { _ in
                        if downTime == nil {
                            downTime = ProcessInfo.processInfo.systemUptime
                        }
                    }
                    .onEnded { v in
                        guard macroIndex < store.cfg.macros.count else { return }
                        let upT = ProcessInfo.processInfo.systemUptime
                        let startT = downTime ?? upT
                        downTime = nil
                        let durMs = nvClamp((upT - startT) * 1000.0, 18, 3500)
                        let w = max(1, screenSize.width)
                        let h = max(1, screenSize.height)
                        let x1 = nvClamp(Double(v.startLocation.x / w) * 100.0, 1, 99)
                        let y1 = nvClamp(Double(v.startLocation.y / h) * 100.0, 2, 98)
                        let x2 = nvClamp(Double(v.location.x / w) * 100.0, 1, 99)
                        let y2 = nvClamp(Double(v.location.y / h) * 100.0, 2, 98)
                        let dist = hypot(x2 - x1, y2 - y1)
                        let gapMs = lastRecUpTime > 0 ? nvClamp((startT - lastRecUpTime) * 1000.0, 0, 3000) : 0
                        lastRecUpTime = upT

                        store.pushMacroUndo()
                        if gapMs >= 120, !store.cfg.macros[macroIndex].steps.isEmpty {
                            let lastIdx = store.cfg.macros[macroIndex].steps.count - 1
                            store.cfg.macros[macroIndex].steps[lastIdx].wait = gapMs
                        }
                        let step: NviryaMacroStep
                        if dist >= 4.0 {
                            step = NviryaMacroStep(t: .swipe, x: x1, y: y1, x2: x2, y2: y2, dur: max(80, durMs), wait: 40)
                        } else if durMs >= 180 {
                            step = NviryaMacroStep(t: .hold, x: x1, y: y1, dur: durMs, wait: 40)
                        } else {
                            step = NviryaMacroStep(t: .tap, x: x1, y: y1, hold: nvClamp(durMs, 18, 120), wait: 40)
                        }
                        store.cfg.macros[macroIndex].steps.append(step)
                        recordedCount += 1
                        dragReadout = "\(step.t.label) (\(Int(x1))%, \(Int(y1))%)"
                    }
            )
    }
}

private struct MacroLayoutToolbar: View {
    @ObservedObject var store: NviryaToolkitStore
    @Binding var activeMacroIdx: Int
    @Binding var selectedStepIdx: Int?
    @Binding var buttonSelected: Bool
    @Binding var showGrid: Bool
    @Binding var recordingMode: Bool
    @Binding var recordedCount: Int
    @Binding var lastRecUpTime: TimeInterval
    @Binding var dragReadout: String?

    private var safeIdx: Int {
        guard !store.cfg.macros.isEmpty else { return 0 }
        return min(max(activeMacroIdx, 0), store.cfg.macros.count - 1)
    }

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                if !store.cfg.macros.isEmpty {
                    let mIdx = safeIdx
                    let active = store.cfg.macros[mIdx]
                    let isTesting = store.runningMacroIDs.contains(active.id)

                    Menu {
                        ForEach(Array(store.cfg.macros.enumerated()), id: \.offset) { idx, m in
                            Button("\(m.name) (\(m.steps.count))") {
                                activeMacroIdx = idx
                                selectedStepIdx = nil
                                buttonSelected = false
                            }
                        }
                        Divider()
                        Button {
                            store.addMacro()
                            activeMacroIdx = max(0, store.cfg.macros.count - 1)
                            selectedStepIdx = 0
                        } label: { Label(store.tr("New Macro"), systemImage: "plus.circle") }
                        Button {
                            store.duplicateMacro(id: active.id)
                            activeMacroIdx = max(0, store.cfg.macros.count - 1)
                            selectedStepIdx = nil
                        } label: { Label(store.tr("Duplicate Macro"), systemImage: "doc.on.doc") }
                        if store.cfg.macros.count > 1 {
                            Button(role: .destructive) {
                                store.deleteMacro(id: active.id)
                                activeMacroIdx = max(0, min(activeMacroIdx, store.cfg.macros.count - 1))
                                selectedStepIdx = nil
                            } label: { Label(store.tr("Delete Macro"), systemImage: "trash") }
                        }
                    } label: {
                        HStack(spacing: 4) {
                            Circle().fill(NviryaFilters.color(hex: active.btnColorHex)).frame(width: 7, height: 7)
                            Text("\(active.name) (\(active.steps.count))").font(.system(size: 11, weight: .bold))
                            Image(systemName: "chevron.down").font(.system(size: 8.5, weight: .bold))
                        }
                        .foregroundStyle(.white)
                        .padding(.horizontal, 9).padding(.vertical, 5)
                        .background(Color.white.opacity(0.10), in: Capsule())
                    }

                    Menu {
                        ForEach(NviryaMacro.presets(), id: \.id) { preset in
                            Button(preset.title) {
                                store.addMacro(fromPreset: preset.id)
                                activeMacroIdx = max(0, store.cfg.macros.count - 1)
                                selectedStepIdx = nil
                            }
                        }
                    } label: {
                        Label(store.tr("Presets"), systemImage: "sparkles")
                            .font(.system(size: 10.5, weight: .semibold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 8).padding(.vertical, 5)
                            .background(Color.white.opacity(0.08), in: Capsule())
                    }

                    if !recordingMode {
                        Menu {
                            ForEach(NviryaStepType.allCases, id: \.self) { st in
                                Button(st.label) {
                                    store.addStep(toMacroId: active.id, type: st)
                                    selectedStepIdx = max(0, store.cfg.macros[safeIdx].steps.count - 1)
                                    buttonSelected = false
                                }
                            }
                        } label: {
                            HStack(spacing: 3) {
                                Image(systemName: "plus.circle.fill").font(.system(size: 10))
                                Text(store.tr("Step")).font(.system(size: 10.5, weight: .semibold))
                            }
                            .foregroundStyle(AssistMatte.accent)
                            .padding(.horizontal, 8).padding(.vertical, 5)
                            .background(AssistMatte.accent.opacity(0.18), in: Capsule())
                        }
                    }

                    Button {
                        recordingMode.toggle()
                        if recordingMode {
                            recordedCount = 0
                            lastRecUpTime = 0
                            selectedStepIdx = nil
                            buttonSelected = false
                        } else {
                            dragReadout = nil
                        }
                    } label: {
                        HStack(spacing: 3) {
                            Image(systemName: recordingMode ? "stop.fill" : "record.circle.fill").font(.system(size: 10))
                            Text(recordingMode ? store.tr("Stop") : store.tr("Record")).font(.system(size: 10.5, weight: .semibold))
                        }
                        .foregroundStyle(recordingMode ? .white : Color(hex: 0xFF6B72))
                        .padding(.horizontal, 8).padding(.vertical, 5)
                        .background(recordingMode ? Color(hex: 0xD32F2F) : Color(hex: 0xFF453A).opacity(0.18), in: Capsule())
                    }.buttonStyle(.plain)

                    if !recordingMode {
                        Button {
                            if isTesting { store.stopMacro(id: active.id) }
                            else { store.testRunMacro(active) }
                        } label: {
                            HStack(spacing: 3) {
                                Image(systemName: isTesting ? "stop.fill" : "play.fill").font(.system(size: 10))
                                Text(isTesting ? store.tr("Stop") : store.tr("Test Run")).font(.system(size: 10.5, weight: .semibold))
                            }
                            .foregroundStyle(isTesting ? Color(hex: 0xFF6B72) : AssistMatte.accent)
                            .padding(.horizontal, 8).padding(.vertical, 5)
                            .background(Color.white.opacity(0.08), in: Capsule())
                        }.buttonStyle(.plain)
                    }
                }

                Button { showGrid.toggle() } label: {
                    Image(systemName: "grid")
                        .font(.system(size: 10.5, weight: .semibold))
                        .foregroundStyle(showGrid ? AssistMatte.accent : .white.opacity(0.78))
                        .padding(6)
                        .background(showGrid ? AssistMatte.accent.opacity(0.22) : Color.white.opacity(0.08), in: Circle())
                }.buttonStyle(.plain)

                if store.macroUndoCount > 0 {
                    Button { store.undoMacros() } label: {
                        Image(systemName: "arrow.uturn.backward")
                            .font(.system(size: 10.5, weight: .semibold)).foregroundStyle(.white)
                            .padding(6).background(Color.white.opacity(0.08), in: Circle())
                    }.buttonStyle(.plain)
                }
                if store.macroRedoCount > 0 {
                    Button { store.redoMacros() } label: {
                        Image(systemName: "arrow.uturn.forward")
                            .font(.system(size: 10.5, weight: .semibold)).foregroundStyle(.white)
                            .padding(6).background(Color.white.opacity(0.08), in: Circle())
                    }.buttonStyle(.plain)
                }

                Button(store.tr("Done")) {
                    recordingMode = false
                    store.editingLayout = false
                }
                .font(.system(size: 11, weight: .bold))
                .padding(.horizontal, 12).padding(.vertical, 5)
                .background(AssistMatte.accent, in: Capsule())
                .foregroundStyle(Color(hex: 0x07090D))
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 10).padding(.vertical, 6)
        }
        .fixedSize(horizontal: false, vertical: true)
        .background(Color(hex: 0x0A0E14, opacity: 0.92), in: Capsule())
        .overlay(Capsule().strokeBorder(Color.white.opacity(0.16), lineWidth: 0.8))
        .shadow(color: .black.opacity(0.45), radius: 10, y: 4)
        .padding(.horizontal, 10)
    }
}

private struct MacroLayoutInspector: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    @Binding var selectedStepIdx: Int?
    @Binding var buttonSelected: Bool

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                if let sIdx = selectedStepIdx, sIdx < store.cfg.macros[macroIndex].steps.count {
                    let step = store.cfg.macros[macroIndex].steps[sIdx]
                    let isDur = step.t == .hold || step.t == .swipe || step.t == .elastic || step.t == .circle
                    Text("S\(sIdx + 1) · \(step.t.label)")
                        .font(.system(size: 11, weight: .bold))
                        .foregroundStyle(AssistMatte.accent)
                    if step.t != .wait {
                        compactStep(
                            label: isDur ? store.tr("Dur") : store.tr("Hold"),
                            value: "\(Int(isDur ? step.dur : step.hold))ms",
                            minus: {
                                if isDur { store.cfg.macros[macroIndex].steps[sIdx].dur = max(20, step.dur - 40) }
                                else { store.cfg.macros[macroIndex].steps[sIdx].hold = max(10, step.hold - 6) }
                            },
                            plus: {
                                if isDur { store.cfg.macros[macroIndex].steps[sIdx].dur = min(3500, step.dur + 40) }
                                else { store.cfg.macros[macroIndex].steps[sIdx].hold = min(600, step.hold + 6) }
                            }
                        )
                    }
                    compactStep(
                        label: store.tr("Wait"),
                        value: "\(Int(step.wait))ms",
                        minus: { store.cfg.macros[macroIndex].steps[sIdx].wait = max(0, step.wait - 20) },
                        plus: { store.cfg.macros[macroIndex].steps[sIdx].wait = min(3000, step.wait + 20) }
                    )
                    if step.t == .bar {
                        compactStep(
                            label: store.tr("Opts"),
                            value: "\(step.opts)",
                            minus: { store.cfg.macros[macroIndex].steps[sIdx].opts = max(2, step.opts - 1) },
                            plus: { store.cfg.macros[macroIndex].steps[sIdx].opts = min(8, step.opts + 1) }
                        )
                    } else if step.t == .burst {
                        compactStep(
                            label: store.tr("Cnt"),
                            value: "\(step.cnt)",
                            minus: { store.cfg.macros[macroIndex].steps[sIdx].cnt = max(2, step.cnt - 1) },
                            plus: { store.cfg.macros[macroIndex].steps[sIdx].cnt = min(24, step.cnt + 1) }
                        )
                    }
                    compactStep(
                        label: store.tr("Rep"),
                        value: "×\(step.rep)",
                        minus: { store.cfg.macros[macroIndex].steps[sIdx].rep = max(1, step.rep - 1) },
                        plus: { store.cfg.macros[macroIndex].steps[sIdx].rep = min(10, step.rep + 1) }
                    )
                    if sIdx > 0 {
                        iconBtn("chevron.up") {
                            store.moveStep(macroId: store.cfg.macros[macroIndex].id, from: sIdx, to: sIdx - 1)
                            selectedStepIdx = sIdx - 1
                        }
                    }
                    if sIdx < store.cfg.macros[macroIndex].steps.count - 1 {
                        iconBtn("chevron.down") {
                            store.moveStep(macroId: store.cfg.macros[macroIndex].id, from: sIdx, to: sIdx + 1)
                            selectedStepIdx = sIdx + 1
                        }
                    }
                    iconBtn("doc.on.doc") {
                        store.duplicateStep(macroId: store.cfg.macros[macroIndex].id, stepId: step.id)
                        selectedStepIdx = sIdx + 1
                    }
                    iconBtn("trash", tint: Color(hex: 0xFF6B72)) {
                        store.deleteStep(macroId: store.cfg.macros[macroIndex].id, stepId: step.id)
                        selectedStepIdx = nil
                    }
                    iconBtn("xmark") { selectedStepIdx = nil }
                } else if buttonSelected {
                    let m = store.cfg.macros[macroIndex]
                    Text(m.name).font(.system(size: 11, weight: .bold)).foregroundStyle(NviryaFilters.color(hex: m.btnColorHex))
                    compactStep(
                        label: store.tr("Size"),
                        value: "\(Int(m.btnSize))pt",
                        minus: { store.cfg.macros[macroIndex].btnSize = max(32, m.btnSize - 4) },
                        plus: { store.cfg.macros[macroIndex].btnSize = min(72, m.btnSize + 4) }
                    )
                    compactStep(
                        label: store.tr("Alpha"),
                        value: "\(Int(m.btnOpacity * 100))%",
                        minus: { store.cfg.macros[macroIndex].btnOpacity = max(0.35, m.btnOpacity - 0.1) },
                        plus: { store.cfg.macros[macroIndex].btnOpacity = min(1.0, m.btnOpacity + 0.1) }
                    )
                    iconBtn("xmark") { buttonSelected = false }
                }
            }
            .padding(.horizontal, 10).padding(.vertical, 6)
        }
        .fixedSize(horizontal: false, vertical: true)
        .background(Color(hex: 0x0A0E14, opacity: 0.92), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Color.white.opacity(0.14), lineWidth: 0.8))
        .padding(.horizontal, 12)
    }

    private func compactStep(label: String, value: String, minus: @escaping () -> Void, plus: @escaping () -> Void) -> some View {
        HStack(spacing: 4) {
            Button(action: minus) { Image(systemName: "minus").font(.system(size: 10, weight: .bold)).frame(width: 20, height: 20) }
                .buttonStyle(.plain)
            VStack(spacing: 0) {
                Text(label).font(.system(size: 8.5)).foregroundStyle(.white.opacity(0.6))
                Text(value).font(.system(size: 9.5, weight: .semibold, design: .monospaced)).foregroundStyle(.white)
            }
            Button(action: plus) { Image(systemName: "plus").font(.system(size: 10, weight: .bold)).frame(width: 20, height: 20) }
                .buttonStyle(.plain)
        }
        .foregroundStyle(.white)
        .padding(.horizontal, 5).padding(.vertical, 3)
        .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 8))
    }

    private func iconBtn(_ system: String, tint: Color = .white, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: system).font(.system(size: 11, weight: .semibold)).foregroundStyle(tint)
                .frame(width: 24, height: 24)
                .background(Color.white.opacity(0.08), in: Circle())
        }.buttonStyle(.plain)
    }
}

private struct MacroStepsEditorGroup: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    @Binding var selectedStepIdx: Int?
    @Binding var buttonSelected: Bool
    @Binding var dragReadout: String?
    let screenSize: CGSize

    var body: some View {
        let m = store.cfg.macros[macroIndex]
        let steps = m.steps
        let liveIdx = store.runningStepIndex[m.id]
        ZStack {
            ForEach(Array(steps.indices), id: \.self) { sIdx in
                MacroSingleStepHandle(
                    store: store,
                    macroIndex: macroIndex,
                    stepIndex: sIdx,
                    isSelected: selectedStepIdx == sIdx,
                    isLive: liveIdx == sIdx,
                    onSelect: { selectedStepIdx = sIdx; buttonSelected = false },
                    onDelete: {
                        if sIdx < store.cfg.macros[macroIndex].steps.count {
                            store.deleteStep(macroId: m.id, stepId: store.cfg.macros[macroIndex].steps[sIdx].id)
                            selectedStepIdx = nil
                        }
                    },
                    dragReadout: $dragReadout,
                    screenSize: screenSize
                )
            }
        }
    }
}

private struct MacroSingleStepHandle: View {
    @ObservedObject var store: NviryaToolkitStore
    let macroIndex: Int
    let stepIndex: Int
    let isSelected: Bool
    let isLive: Bool
    let onSelect: () -> Void
    let onDelete: () -> Void
    @Binding var dragReadout: String?
    let screenSize: CGSize

    var body: some View {
        let step = store.cfg.macros[macroIndex].steps[stepIndex]
        if step.t == .bar || step.t == .zone {
            boxHandle(step: step)
        } else if step.t != .wait {
            pointAndExtraHandles(step: step)
        }
    }

    @ViewBuilder
    private func pointAndExtraHandles(step: NviryaMacroStep) -> some View {
        let w = max(1, screenSize.width)
        let h = max(1, screenSize.height)
        let px = CGFloat(step.x / 100.0) * w
        let py = CGFloat(step.y / 100.0) * h
        let bg: Color = (isSelected || isLive) ? AssistMatte.accent : (step.t == .hold ? .orange : (step.t == .multi ? .purple : Color(hex: 0x1E90FF)))

        Circle()
            .fill(bg.opacity(0.92))
            .frame(width: 26, height: 26)
            .overlay(Text("\(stepIndex + 1)").font(.system(size: 10, weight: .bold)).foregroundStyle((isSelected || isLive) ? Color(hex: 0x07090D) : .white))
            .overlay(Circle().strokeBorder(.white, lineWidth: (isSelected || isLive) ? 2.2 : 1.3))
            .position(x: px, y: py)
            .onTapGesture { onSelect() }
            .gesture(
                DragGesture(coordinateSpace: .global)
                    .onChanged { v in
                        onSelect()
                        let nx = nvClamp(Double(v.location.x / w) * 100.0, 1.5, 98.5)
                        let ny = nvClamp(Double(v.location.y / h) * 100.0, 3.0, 97.0)
                        store.cfg.macros[macroIndex].steps[stepIndex].x = nx
                        store.cfg.macros[macroIndex].steps[stepIndex].y = ny
                        dragReadout = "S\(stepIndex + 1)  X:\(Int(nx))%  Y:\(Int(ny))%"
                    }
                    .onEnded { _ in dragReadout = nil }
            )

        if step.t == .swipe || step.t == .elastic || step.t == .multi {
            let ex = CGFloat(step.x2 / 100.0) * w
            let ey = CGFloat(step.y2 / 100.0) * h
            Circle()
                .fill(Color.orange)
                .frame(width: 24, height: 24)
                .overlay(Text("\(stepIndex + 1)B").font(.system(size: 8.5, weight: .bold)).foregroundStyle(.white))
                .overlay(Circle().strokeBorder(.white, lineWidth: 1.4))
                .position(x: ex, y: ey)
                .onTapGesture { onSelect() }
                .gesture(
                    DragGesture(coordinateSpace: .global)
                        .onChanged { v in
                            onSelect()
                            let nx = nvClamp(Double(v.location.x / w) * 100.0, 1.5, 98.5)
                            let ny = nvClamp(Double(v.location.y / h) * 100.0, 3.0, 97.0)
                            store.cfg.macros[macroIndex].steps[stepIndex].x2 = nx
                            store.cfg.macros[macroIndex].steps[stepIndex].y2 = ny
                            dragReadout = "S\(stepIndex + 1)B  X2:\(Int(nx))%  Y2:\(Int(ny))%"
                        }
                        .onEnded { _ in dragReadout = nil }
                )
        }

        if step.t == .circle {
            let rx = CGFloat((step.x + step.rad) / 100.0) * w
            Circle()
                .fill(Color.cyan)
                .frame(width: 20, height: 20)
                .overlay(Circle().strokeBorder(.white, lineWidth: 1.5))
                .position(x: rx, y: py)
                .gesture(
                    DragGesture(coordinateSpace: .global)
                        .onChanged { v in
                            onSelect()
                            let nr = nvClamp(Double((v.location.x - px) / w) * 100.0, 2, 32)
                            store.cfg.macros[macroIndex].steps[stepIndex].rad = nr
                            dragReadout = "S\(stepIndex + 1)  R:\(Int(nr))%"
                        }
                        .onEnded { _ in dragReadout = nil }
                )
        }
    }

    private func boxHandle(step: NviryaMacroStep) -> some View {
        let w = max(1, screenSize.width)
        let h = max(1, screenSize.height)
        let bx = CGFloat(step.x / 100.0) * w
        let by = CGFloat(step.y / 100.0) * h
        let bw = max(44, CGFloat(step.w / 100.0) * w)
        let bh = max(34, CGFloat(step.h / 100.0) * h)
        let tint: Color = (isSelected || isLive) ? AssistMatte.accent : Color(hex: 0x32D7FF)
        return ZStack(alignment: .bottomTrailing) {
            RoundedRectangle(cornerRadius: 7)
                .fill(tint.opacity(0.16))
                .overlay(
                    RoundedRectangle(cornerRadius: 7)
                        .strokeBorder(tint, style: StrokeStyle(lineWidth: (isSelected || isLive) ? 2.0 : 1.2, dash: [4, 3]))
                )
            if step.t == .bar {
                VStack(spacing: 2) {
                    ForEach(0..<nvClamp(step.opts, 2, 8), id: \.self) { i in
                        RoundedRectangle(cornerRadius: 4)
                            .strokeBorder(tint.opacity(0.75), lineWidth: 0.8)
                            .overlay(Text("\(i + 1)").font(.system(size: 8.5, weight: .bold)).foregroundStyle(.white))
                    }
                }
                .padding(3)
            } else {
                VStack(spacing: 0) {
                    ForEach(0..<nvClamp(step.rows, 1, 6), id: \.self) { _ in
                        HStack(spacing: 0) {
                            ForEach(0..<nvClamp(step.cols, 1, 6), id: \.self) { _ in
                                Rectangle().strokeBorder(tint.opacity(0.45), lineWidth: 0.5)
                            }
                        }
                    }
                }
                .padding(2)
            }
            Text("\(stepIndex + 1)")
                .font(.system(size: 9, weight: .bold))
                .foregroundStyle(Color(hex: 0x07090D))
                .frame(width: 17, height: 17)
                .background(tint, in: Circle())
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .padding(2)
            Circle()
                .fill(tint)
                .frame(width: 20, height: 20)
                .overlay(Circle().strokeBorder(.white, lineWidth: 1.5))
                .gesture(
                    DragGesture(coordinateSpace: .global)
                        .onChanged { v in
                            onSelect()
                            let nw = nvClamp(Double((v.location.x - bx) / w) * 100.0, 6, 85)
                            let nh = nvClamp(Double((v.location.y - by) / h) * 100.0, 6, 85)
                            store.cfg.macros[macroIndex].steps[stepIndex].w = nw
                            store.cfg.macros[macroIndex].steps[stepIndex].h = nh
                            dragReadout = "S\(stepIndex + 1)  W:\(Int(nw))%  H:\(Int(nh))%"
                        }
                        .onEnded { _ in dragReadout = nil }
                )
        }
        .frame(width: bw, height: bh)
        .position(x: bx + bw / 2, y: by + bh / 2)
        .onTapGesture { onSelect() }
        .gesture(
            DragGesture(coordinateSpace: .global)
                .onChanged { v in
                    onSelect()
                    let nx = nvClamp(Double((v.location.x - bw / 2) / w) * 100.0, 1, max(1, 98 - step.w))
                    let ny = nvClamp(Double((v.location.y - bh / 2) / h) * 100.0, 2, max(2, 98 - step.h))
                    store.cfg.macros[macroIndex].steps[stepIndex].x = nx
                    store.cfg.macros[macroIndex].steps[stepIndex].y = ny
                    dragReadout = "S\(stepIndex + 1)  X:\(Int(nx))%  Y:\(Int(ny))%"
                }
                .onEnded { _ in dragReadout = nil }
        )
    }
}
