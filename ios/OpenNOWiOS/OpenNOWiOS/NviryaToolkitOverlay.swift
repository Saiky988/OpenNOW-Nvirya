import SwiftUI
import UIKit

// MARK: - Main Nvirya Overlay Container (Mounted inside StreamerView)

struct NviryaToolkitOverlay: View {
    @ObservedObject var store: NviryaToolkitStore
    @ObservedObject var lyre: NviryaLyreEngine
    let inputBridge: NativeStreamInputBridge
    let isStreaming: Bool

    @State private var selectedTab: NviryaPanelTab = .general
    @State private var selectedMacroId: String?
    @State private var importText: String = ""
    @State private var showImportAlert = false
    @State private var unlockProgress: CGFloat = 0
    @State private var unlockTimer: Timer?
    @State private var lastBlackoutTap = Date.distantPast
    @State private var lastQuickBallTap = Date.distantPast

    enum NviryaPanelTab: String, CaseIterable {
        case general = "General"
        case aim = "Aim"
        case picture = "Picture"
        case lyre = "Lyre"
        case macros = "Macros"
    }

    var body: some View {
        GeometryReader { proxy in
            ZStack {
                // 1. Visual Color Filter + Vignette + OLED Night Dimmer (Non-blocking)
                visualFilterLayer
                    .allowsHitTesting(false)

                // 2. Custom Crosshair (Non-blocking)
                if isStreaming && store.cfg.crosshair != .off {
                    crosshairView
                        .allowsHitTesting(false)
                }

                // 3. On-Screen Layout Edit Mode (Dialog Boxes + Zone + Tap Markers)
                if isStreaming && store.editingLayout {
                    macroEditOverlay(in: proxy.size)
                }

                // 4. 21-Dot Interactive Lyre Calibration Grid
                if isStreaming && lyre.calibratingGrid {
                    lyreCalibrationOverlay(in: proxy.size)
                }

                // 5. Floating Macro Buttons + Quick Ball
                if isStreaming && !lyre.calibratingGrid {
                    floatingButtonsLayer(in: proxy.size)
                }

                // 6. Floating Lyre Music Capsule + Cloud Drawer
                if isStreaming && lyre.barOpen && !lyre.calibratingGrid {
                    lyreFloatingBar(in: proxy.size, safeArea: proxy.safeAreaInsets)
                }

                // 7. Stop Running Macros Pill
                if isStreaming && !store.runningMacroIDs.isEmpty && !store.editingLayout {
                    VStack {
                        Button {
                            store.stopAllMacros()
                        } label: {
                            Label(store.tr("Stop All"), systemImage: "stop.fill")
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 7)
                                .background(Color.red, in: Capsule())
                        }
                        .padding(.top, max(10, proxy.safeAreaInsets.top + 4))
                        Spacer()
                    }
                }

                // 8. Nvirya Control Panel (iOS 18 Inset Grouped Sheet)
                if store.panelOpen {
                    panelOverlay(in: proxy.size, safeArea: proxy.safeAreaInsets)
                }

                // 9. Touch Lock (Pocket Shield)
                if isStreaming && store.touchLocked {
                    touchLockOverlay(safeArea: proxy.safeAreaInsets)
                }

                // 10. AFK OLED Blackout Shield (98.5% black)
                if isStreaming && store.afkBlackout {
                    afkBlackoutOverlay(safeArea: proxy.safeAreaInsets)
                }

                // 11. Toast Banner
                if let msg = store.toastMessage {
                    VStack {
                        Spacer()
                        Text(msg)
                            .font(.system(size: 12, weight: .semibold))
                            .padding(.horizontal, 14)
                            .padding(.vertical, 8)
                            .background(.ultraThinMaterial, in: Capsule())
                            .overlay(Capsule().stroke(Color.primary.opacity(0.12), lineWidth: 0.5))
                            .padding(.bottom, max(20, proxy.safeAreaInsets.bottom + 12))
                    }
                    .allowsHitTesting(false)
                    .transition(.opacity)
                }
            }
            .preferredColorScheme(resolvedColorScheme)
            .onAppear {
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
                if selectedMacroId == nil { selectedMacroId = store.cfg.macros.first?.id }
            }
            .onChangeCompat(of: isStreaming) { active in
                store.bind(inputBridge: inputBridge, isStreaming: active)
            }
            .onChangeCompat(of: store.cfg.gyroAim) { _ in
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
            .onChangeCompat(of: store.panelOpen) { _ in
                store.bind(inputBridge: inputBridge, isStreaming: isStreaming)
            }
            .alert(store.tr("Import Config"), isPresented: $showImportAlert) {
                TextField("JSON", text: $importText)
                Button("OK") {
                    _ = store.importConfigJSON(importText)
                    importText = ""
                }
                Button("Cancel", role: .cancel) { importText = "" }
            }
        }
    }

    private var resolvedColorScheme: ColorScheme? {
        switch store.cfg.uiTheme {
        case .light: return .light
        case .dark: return .dark
        case .auto: return nil
        }
    }

    // MARK: - 1. Visual Filter Layer

    @ViewBuilder
    private var visualFilterLayer: some View {
        let preset = NviryaFilters.all.first(where: { $0.id == store.cfg.fxPresetId })
        ZStack {
            if isStreaming, let hex = preset?.tintHex, store.cfg.fxTintAlpha > 0.005 {
                NviryaFilters.color(hex: hex)
                    .opacity(store.cfg.fxTintAlpha)
                    .blendMode(.softLight)
                    .ignoresSafeArea()
            }
            if isStreaming, store.cfg.fxVignette > 0.01 {
                RadialGradient(
                    colors: [.clear, .black.opacity(store.cfg.fxVignette * 0.85)],
                    center: .center,
                    startRadius: 140,
                    endRadius: 520
                )
                .ignoresSafeArea()
            }
            if isStreaming, store.cfg.oledDim > 0.01 {
                Color.black.opacity(nvClamp(store.cfg.oledDim, 0, 0.75))
                    .ignoresSafeArea()
            }
        }
    }

    // MARK: - 2. Custom Crosshair

    private var crosshairView: some View {
        let sz = CGFloat(nvClamp(store.cfg.crosshairSize, 8, 32))
        let col = NviryaFilters.color(hex: store.cfg.crosshairHex)
        return ZStack {
            switch store.cfg.crosshair {
            case .off:
                EmptyView()
            case .dot:
                Circle().fill(col).frame(width: sz * 0.35, height: sz * 0.35)
            case .cross:
                ZStack {
                    Rectangle().fill(col).frame(width: 2, height: sz * 1.4)
                    Rectangle().fill(col).frame(width: sz * 1.4, height: 2)
                }
            case .circle:
                ZStack {
                    Circle().stroke(col, lineWidth: 1.8).frame(width: sz * 1.2, height: sz * 1.2)
                    Circle().fill(col).frame(width: 3.5, height: 3.5)
                }
            case .tcross:
                ZStack {
                    Rectangle().fill(col).frame(width: sz * 1.4, height: 2)
                    Rectangle().fill(col).frame(width: 2, height: sz * 0.7).offset(y: sz * 0.35)
                    Circle().fill(col).frame(width: 3, height: 3)
                }
            }
        }
        .shadow(color: .black.opacity(0.65), radius: 1.5, x: 0, y: 1)
    }

    // MARK: - 3. Floating Macro Buttons & Quick Ball

    private func floatingButtonsLayer(in size: CGSize) -> some View {
        ZStack {
            if store.cfg.macroEnabled || store.editingLayout {
                ForEach(store.cfg.macros.indices, id: \.self) { idx in
                    let m = store.cfg.macros[idx]
                    if m.on || store.editingLayout {
                        let isRun = store.runningMacroIDs.contains(m.id)
                        Button {
                            if store.editingLayout {
                                selectedMacroId = m.id
                            } else {
                                store.bumpIdleFade()
                                store.toggleMacro(m)
                            }
                        } label: {
                            VStack(spacing: 2) {
                                Image(systemName: m.mode == .hold ? "hand.tap.fill" : (m.mode == .once ? "bolt.fill" : "play.fill"))
                                    .font(.system(size: 14, weight: .semibold))
                                Text(m.name)
                                    .font(.system(size: 9, weight: .semibold))
                                    .lineLimit(1)
                            }
                            .frame(width: 46, height: 46)
                            .foregroundStyle(isRun ? .white : .primary)
                            .background(isRun ? AnyShapeStyle(Color.accentColor) : AnyShapeStyle(.ultraThinMaterial), in: RoundedRectangle(cornerRadius: 13, style: .continuous))
                            .overlay(
                                RoundedRectangle(cornerRadius: 13, style: .continuous)
                                    .stroke(store.editingLayout ? Color.accentColor : Color.primary.opacity(0.15), style: StrokeStyle(lineWidth: store.editingLayout ? 1.5 : 0.5, dash: store.editingLayout ? [4, 3] : []))
                            )
                        }
                        .opacity(store.idleFaded && !isRun && !store.editingLayout ? 0.30 : 0.92)
                        .position(x: size.width * m.btnX / 100.0, y: size.height * m.btnY / 100.0)
                        .gesture(
                            DragGesture(minimumDistance: 6)
                                .onChanged { val in
                                    guard store.editingLayout else { return }
                                    store.cfg.macros[idx].btnX = nvClamp(val.location.x / max(1, size.width) * 100.0, 3, 97)
                                    store.cfg.macros[idx].btnY = nvClamp(val.location.y / max(1, size.height) * 100.0, 6, 94)
                                }
                                .onEnded { _ in
                                    guard store.editingLayout, store.cfg.btnEdgeSnap else { return }
                                    let x = store.cfg.macros[idx].btnX
                                    if x <= 12 { store.cfg.macros[idx].btnX = 4.5 }
                                    else if x >= 88 { store.cfg.macros[idx].btnX = 95.5 }
                                }
                        )
                    }
                }
            }

            if store.cfg.quickBall {
                Button {
                    let now = Date()
                    if now.timeIntervalSince(lastQuickBallTap) < 0.32 {
                        lastQuickBallTap = .distantPast
                        store.unstickInput()
                    } else {
                        lastQuickBallTap = now
                        store.panelOpen.toggle()
                    }
                    store.bumpIdleFade()
                } label: {
                    Image(systemName: "slider.horizontal.3")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundStyle(Color.accentColor)
                        .frame(width: 38, height: 38)
                        .background(.ultraThinMaterial, in: Circle())
                        .overlay(Circle().stroke(Color.primary.opacity(0.16), lineWidth: 0.5))
                        .shadow(color: .black.opacity(0.18), radius: 6, y: 2)
                }
                .opacity(store.idleFaded && !store.editingLayout ? 0.32 : 0.94)
                .position(x: size.width * store.cfg.quickBallX / 100.0, y: size.height * store.cfg.quickBallY / 100.0)
                .gesture(
                    DragGesture(minimumDistance: 6)
                        .onChanged { val in
                            store.cfg.quickBallX = nvClamp(val.location.x / max(1, size.width) * 100.0, 3, 97)
                            store.cfg.quickBallY = nvClamp(val.location.y / max(1, size.height) * 100.0, 6, 94)
                        }
                        .onEnded { _ in
                            guard store.cfg.btnEdgeSnap else { return }
                            if store.cfg.quickBallX <= 12 { store.cfg.quickBallX = 4 }
                            else if store.cfg.quickBallX >= 88 { store.cfg.quickBallX = 96 }
                        }
                )
            }
        }
    }

    // MARK: - 4. On-Screen Macro Edit Mode (Dialog Boxes + Tap/Zone)

    private func macroEditOverlay(in size: CGSize) -> some View {
        let mIdx = store.cfg.macros.firstIndex(where: { $0.id == selectedMacroId }) ?? 0
        return ZStack {
            Color.black.opacity(0.18).ignoresSafeArea()

            if store.cfg.macros.indices.contains(mIdx) {
                ForEach(store.cfg.macros[mIdx].steps.indices, id: \.self) { sIdx in
                    let step = store.cfg.macros[mIdx].steps[sIdx]
                    if step.t == .bar {
                        let bw = size.width * step.w / 100.0
                        let bh = size.height * step.h / 100.0
                        let cx = size.width * step.x / 100.0 + bw / 2
                        let cy = size.height * step.y / 100.0 + bh / 2
                        ZStack(alignment: .bottomTrailing) {
                            VStack(spacing: max(2, CGFloat(step.gap) * 3)) {
                                ForEach(0..<nvClamp(step.opts, 2, 8), id: \.self) { bIdx in
                                    RoundedRectangle(cornerRadius: 6, style: .continuous)
                                        .fill(Color.accentColor.opacity(0.18))
                                        .overlay(RoundedRectangle(cornerRadius: 6).stroke(Color.accentColor, lineWidth: 1.5))
                                        .overlay(Text("\(bIdx + 1)").font(.system(size: 10, weight: .bold)).foregroundStyle(Color.accentColor))
                                }
                            }
                            .padding(3)
                            .frame(width: bw, height: bh)
                            .background(Color.accentColor.opacity(0.06), in: RoundedRectangle(cornerRadius: 9))
                            .overlay(RoundedRectangle(cornerRadius: 9).stroke(Color.accentColor, style: StrokeStyle(lineWidth: 1.5, dash: [5, 3])))

                            Circle()
                                .fill(Color.accentColor)
                                .frame(width: 22, height: 22)
                                .overlay(Circle().stroke(.white, lineWidth: 2))
                                .gesture(
                                    DragGesture()
                                        .onChanged { val in
                                            let nw = nvClamp((bw + val.translation.width) / max(1, size.width) * 100.0, 10, 95 - step.x)
                                            let nh = nvClamp((bh + val.translation.height) / max(1, size.height) * 100.0, 10, 95 - step.y)
                                            store.cfg.macros[mIdx].steps[sIdx].w = nw
                                            store.cfg.macros[mIdx].steps[sIdx].h = nh
                                        }
                                )
                        }
                        .position(x: cx, y: cy)
                        .gesture(
                            DragGesture()
                                .onChanged { val in
                                    let nx = nvClamp((val.location.x - bw / 2) / max(1, size.width) * 100.0, 0, 100 - step.w)
                                    let ny = nvClamp((val.location.y - bh / 2) / max(1, size.height) * 100.0, 0, 100 - step.h)
                                    store.cfg.macros[mIdx].steps[sIdx].x = nx
                                    store.cfg.macros[mIdx].steps[sIdx].y = ny
                                }
                        )
                    } else if step.t != .wait {
                        Circle()
                            .fill(Color.accentColor)
                            .frame(width: 30, height: 30)
                            .overlay(Text("\(sIdx + 1)").font(.system(size: 12, weight: .bold)).foregroundStyle(.white))
                            .overlay(Circle().stroke(.white, lineWidth: 2))
                            .position(x: size.width * step.x / 100.0, y: size.height * step.y / 100.0)
                            .gesture(
                                DragGesture()
                                    .onChanged { val in
                                        store.cfg.macros[mIdx].steps[sIdx].x = nvClamp(val.location.x / max(1, size.width) * 100.0, 1, 99)
                                        store.cfg.macros[mIdx].steps[sIdx].y = nvClamp(val.location.y / max(1, size.height) * 100.0, 1, 99)
                                    }
                            )
                    }
                }
            }

            VStack {
                HStack(spacing: 8) {
                    Text(store.tr("Edit Layout"))
                        .font(.system(size: 12, weight: .semibold))
                    Button(store.tr("Done")) {
                        store.editingLayout = false
                    }
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(Color.accentColor, in: Capsule())
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(.ultraThinMaterial, in: Capsule())
                .padding(.top, 12)
                Spacer()
            }
        }
    }

    // MARK: - 5. 21-Dot Lyre Calibration Grid (3x7)

    private func lyreCalibrationOverlay(in size: CGSize) -> some View {
        let g = store.cfg.lyreGrid
        let gw = size.width * g.w / 100.0
        let gh = size.height * g.h / 100.0
        let cx = size.width * g.x / 100.0 + gw / 2
        let cy = size.height * g.y / 100.0 + gh / 2

        return ZStack {
            Color.black.opacity(0.22).ignoresSafeArea()

            ZStack(alignment: .bottomTrailing) {
                VStack(spacing: 0) {
                    ForEach(0..<3, id: \.self) { r in
                        HStack(spacing: 0) {
                            ForEach(0..<7, id: \.self) { c in
                                let k = r * 7 + c
                                let lbl = NviryaLyreEngine.keyLabels[k]
                                Button {
                                    lyre.strikeKey(k, holdMs: 45)
                                } label: {
                                    VStack(spacing: 0) {
                                        Text("\(k + 1)").font(.system(size: 8.5, weight: .bold))
                                        Text(lbl.0).font(.system(size: 6.5, weight: .semibold)).opacity(0.75)
                                    }
                                    .foregroundStyle(.white)
                                    .frame(width: 24, height: 24)
                                    .background(lyre.litKeys.contains(k) ? Color.accentColor : Color.black.opacity(0.82), in: Circle())
                                    .overlay(Circle().stroke(.white, lineWidth: 1.4))
                                }
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                            }
                        }
                    }
                }
                .frame(width: gw, height: gh)
                .background(Color.black.opacity(0.10), in: RoundedRectangle(cornerRadius: 12))
                .overlay(RoundedRectangle(cornerRadius: 12).stroke(Color.white.opacity(0.8), style: StrokeStyle(lineWidth: 1.2, dash: [6, 4])))

                Circle()
                    .fill(Color.accentColor)
                    .frame(width: 24, height: 24)
                    .overlay(Circle().stroke(.white, lineWidth: 2))
                    .offset(x: 6, y: 6)
                    .gesture(
                        DragGesture()
                            .onChanged { val in
                                store.cfg.lyreGrid.w = nvClamp((gw + val.translation.width) / max(1, size.width) * 100.0, 25, 98 - store.cfg.lyreGrid.x)
                                store.cfg.lyreGrid.h = nvClamp((gh + val.translation.height) / max(1, size.height) * 100.0, 16, 96 - store.cfg.lyreGrid.y)
                            }
                    )
            }
            .position(x: cx, y: cy)
            .gesture(
                DragGesture()
                    .onChanged { val in
                        store.cfg.lyreGrid.x = nvClamp((val.location.x - gw / 2) / max(1, size.width) * 100.0, 1, 99 - store.cfg.lyreGrid.w)
                        store.cfg.lyreGrid.y = nvClamp((val.location.y - gh / 2) / max(1, size.height) * 100.0, 5, 99 - store.cfg.lyreGrid.h)
                    }
            )

            VStack {
                HStack(spacing: 10) {
                    Button(store.tr("Reset Grid")) {
                        store.cfg.lyreGrid = NviryaLyreGridRect()
                    }
                    .font(.system(size: 12, weight: .medium))
                    Button(store.tr("Done")) {
                        lyre.calibratingGrid = false
                    }
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(Color.accentColor, in: Capsule())
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(.ultraThinMaterial, in: Capsule())
                .padding(.top, 12)
                Spacer()
            }
        }
    }

    // MARK: - 6. Floating Lyre Music Capsule + Cloud Drawer

    private func lyreFloatingBar(in size: CGSize, safeArea: EdgeInsets) -> some View {
        VStack(spacing: 0) {
            if lyre.stealth {
                Button {
                    lyre.stealth = false
                } label: {
                    Image(systemName: "music.note")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(Color.accentColor)
                        .frame(width: 34, height: 34)
                        .background(.ultraThinMaterial, in: Circle())
                        .opacity(0.42)
                }
            } else {
                VStack(spacing: 7) {
                    HStack(spacing: 6) {
                        Button {
                            lyre.drawerOpen.toggle()
                        } label: {
                            HStack(spacing: 4) {
                                Image(systemName: "music.note")
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundStyle(Color.accentColor)
                                Text(lyre.loadingSongId != nil ? "Loading..." : lyre.activeSongName)
                                    .font(.system(size: 11.5, weight: .semibold))
                                    .lineLimit(1)
                                Image(systemName: lyre.drawerOpen ? "chevron.up" : "chevron.down")
                                    .font(.system(size: 10, weight: .semibold))
                                    .foregroundStyle(.secondary)
                            }
                            .padding(.horizontal, 8)
                            .padding(.vertical, 5)
                            .background(Color.primary.opacity(0.06), in: RoundedRectangle(cornerRadius: 8))
                        }
                        .buttonStyle(.plain)
                        .frame(maxWidth: 155, alignment: .leading)

                        // Progress Slider
                        Slider(
                            value: Binding(
                                get: { lyre.elapsedMs / max(1, lyre.totalDurMs) },
                                set: { lyre.seek(toRatio: $0) }
                            ),
                            in: 0...1
                        )
                        .frame(minWidth: 64)

                        Text("\(NviryaLyreEngine.formatTime(lyre.elapsedMs))/\(NviryaLyreEngine.formatTime(lyre.totalDurMs))")
                            .font(.system(size: 10, weight: .medium).monospacedDigit())
                            .foregroundStyle(.secondary)

                        HStack(spacing: 3) {
                            miniIconBtn("backward.end.fill") { lyre.advance(by: -1) }
                            miniIconBtn(lyre.playing && !lyre.paused ? "pause.fill" : "play.fill", filled: lyre.playing && !lyre.paused) {
                                lyre.togglePlayPause()
                            }
                            miniIconBtn("forward.end.fill") { lyre.advance(by: 1) }
                            miniIconBtn("eye.slash") {
                                lyre.drawerOpen = false
                                lyre.stealth = true
                            }
                            miniIconBtn("xmark") { lyre.stop(keepBarVisible: false) }
                        }
                    }

                    if lyre.drawerOpen {
                        Divider()
                        HStack(spacing: 6) {
                            TextField(store.tr("Search songs..."), text: $lyre.searchQuery)
                                .textFieldStyle(.roundedBorder)
                                .font(.system(size: 11.5))
                            Button {
                                lyre.autoFitKey()
                            } label: {
                                Text("Auto-Key").font(.system(size: 10.5, weight: .semibold))
                                    .padding(.horizontal, 7).padding(.vertical, 5)
                                    .background(Color.accentColor.opacity(0.14), in: RoundedRectangle(cornerRadius: 7))
                            }
                            Button {
                                lyre.toggleABLoop()
                            } label: {
                                Text(lyre.loopAMs == nil ? "A-B" : "A-B*").font(.system(size: 10.5, weight: .semibold))
                                    .padding(.horizontal, 7).padding(.vertical, 5)
                                    .background(Color.orange.opacity(0.15), in: RoundedRectangle(cornerRadius: 7))
                            }
                            Button {
                                lyre.calibratingGrid = true
                                lyre.drawerOpen = false
                            } label: {
                                Image(systemName: "grid")
                                    .font(.system(size: 11, weight: .semibold))
                                    .padding(6)
                                    .background(Color.primary.opacity(0.08), in: RoundedRectangle(cornerRadius: 7))
                            }
                        }

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 5) {
                                ForEach(lyre.availableTags(), id: \.self) { tg in
                                    Button(tg) { lyre.activeTag = tg }
                                        .font(.system(size: 10, weight: .semibold))
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 4)
                                        .background(lyre.activeTag == tg ? Color.primary : Color.primary.opacity(0.08), in: Capsule())
                                        .foregroundStyle(lyre.activeTag == tg ? Color(UIColor.systemBackground) : .primary)
                                }
                            }
                        }

                        ScrollView {
                            LazyVStack(spacing: 4) {
                                ForEach(lyre.filteredSongs()) { song in
                                    let isCur = song.id == lyre.activeSongId
                                    HStack {
                                        VStack(alignment: .leading, spacing: 1) {
                                            Text(song.name).font(.system(size: 11.5, weight: .semibold)).lineLimit(1)
                                            Text("\(song.tag) · \(song.bpm) BPM · \(NviryaLyreEngine.formatTime(song.durMs))")
                                                .font(.system(size: 9.5)).foregroundStyle(.secondary)
                                        }
                                        Spacer()
                                        Button {
                                            lyre.toggleFavorite(song.id)
                                        } label: {
                                            Image(systemName: lyre.isFavorite(song.id) ? "star.fill" : "star")
                                                .font(.system(size: 12))
                                                .foregroundStyle(lyre.isFavorite(song.id) ? .orange : .secondary)
                                        }
                                        .buttonStyle(.plain)
                                        Button {
                                            lyre.playSong(song)
                                        } label: {
                                            Image(systemName: isCur && lyre.playing && !lyre.paused ? "pause.circle.fill" : "play.circle.fill")
                                                .font(.system(size: 18))
                                                .foregroundStyle(Color.accentColor)
                                        }
                                        .buttonStyle(.plain)
                                    }
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 5)
                                    .background(isCur ? Color.accentColor.opacity(0.10) : Color.primary.opacity(0.04), in: RoundedRectangle(cornerRadius: 8))
                                }
                            }
                        }
                        .frame(maxHeight: 135)
                    }
                }
                .padding(8)
                .frame(width: min(460, size.width - 24))
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 15, style: .continuous).stroke(Color.primary.opacity(0.14), lineWidth: 0.5))
                .shadow(color: .black.opacity(0.22), radius: 14, y: 4)
            }
            Spacer()
        }
        .padding(.top, max(8, safeArea.top + 4))
    }

    private func miniIconBtn(_ icon: String, filled: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(filled ? .white : .primary)
                .frame(width: 25, height: 25)
                .background(filled ? Color.accentColor : Color.primary.opacity(0.08), in: Circle())
        }
        .buttonStyle(.plain)
    }

    // MARK: - 7. Main Control Panel (iOS 18 Inset Grouped Sheet)

    private func panelOverlay(in size: CGSize, safeArea: EdgeInsets) -> some View {
        HStack {
            Spacer()
            VStack(spacing: 0) {
                // Header
                HStack(spacing: 8) {
                    Text("Nvirya Toolkit")
                        .font(.system(size: 14.5, weight: .bold))
                    Text("v4.7")
                        .font(.system(size: 11, weight: .medium).monospacedDigit())
                        .foregroundStyle(.secondary)
                    Button(store.cfg.lang.shortCode) {
                        let all: [NviryaLang] = [.vi, .en, .zh]
                        let cur = all.firstIndex(of: store.cfg.lang.resolved) ?? 0
                        store.cfg.lang = all[(cur + 1) % all.count]
                    }
                    .font(.system(size: 10.5, weight: .semibold))
                    .padding(.horizontal, 6).padding(.vertical, 3)
                    .background(Color.primary.opacity(0.08), in: RoundedRectangle(cornerRadius: 6))

                    if store.cfg.sessionTimer {
                        Button(store.sessionRemainingText) {
                            store.resetSessionTimer(notify: true)
                        }
                        .font(.system(size: 10.5, weight: .semibold).monospacedDigit())
                        .foregroundStyle(store.sessionWarningLevel == 2 ? .red : (store.sessionWarningLevel == 1 ? .orange : .primary))
                        .padding(.horizontal, 6).padding(.vertical, 3)
                        .background(Color.primary.opacity(0.08), in: RoundedRectangle(cornerRadius: 6))
                    }

                    Spacer()
                    Button {
                        store.panelOpen = false
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 12, weight: .bold))
                            .frame(width: 26, height: 26)
                            .background(Color.primary.opacity(0.08), in: Circle())
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 10)

                // Quick Strip
                HStack(spacing: 6) {
                    quickStripBtn(store.tr("Lyre"), icon: "music.note") {
                        store.panelOpen = false
                        lyre.openBar(withDrawer: true)
                    }
                    quickStripBtn(store.tr("Touch Lock"), icon: "lock.fill") {
                        store.panelOpen = false
                        store.touchLocked = true
                    }
                    quickStripBtn(store.tr("AFK Blackout"), icon: "moon.fill") {
                        store.panelOpen = false
                        store.afkBlackout = true
                    }
                    quickStripBtn(store.tr("Edit Layout"), icon: "arrow.up.and.down.and.arrow.left.and.right") {
                        store.panelOpen = false
                        store.editingLayout = true
                    }
                }
                .padding(.horizontal, 10)
                .padding(.bottom, 8)

                // Tabs
                Picker("", selection: $selectedTab) {
                    ForEach(NviryaPanelTab.allCases, id: \.self) { tab in
                        Text(store.tr(tab.rawValue)).tag(tab)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 10)
                .padding(.bottom, 8)

                Divider()

                ScrollView {
                    VStack(alignment: .leading, spacing: 10) {
                        switch selectedTab {
                        case .general: generalTab
                        case .aim: aimTab
                        case .picture: pictureTab
                        case .lyre: lyreTab
                        case .macros: macrosTab
                        }
                    }
                    .padding(12)
                }
            }
            .frame(width: min(390, size.width - 20))
            .frame(maxHeight: size.height - max(20, safeArea.top + safeArea.bottom + 12))
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(Color.primary.opacity(0.14), lineWidth: 0.5))
            .shadow(color: .black.opacity(0.28), radius: 22, y: 8)
            .padding(.trailing, max(10, safeArea.trailing + 6))
        }
    }

    private func quickStripBtn(_ title: String, icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 4) {
                Image(systemName: icon).font(.system(size: 11, weight: .semibold))
                Text(title).font(.system(size: 10.5, weight: .semibold)).lineLimit(1)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 6)
            .background(Color.primary.opacity(0.07), in: RoundedRectangle(cornerRadius: 8))
        }
        .buttonStyle(.plain)
    }

    // MARK: Tabs

    private var generalTab: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(store.tr("Quick Modes")).font(.caption.weight(.semibold)).foregroundStyle(.secondary)
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 6) {
                quickStripBtn(store.tr("Balanced"), icon: "slider.horizontal.3") { store.applyQuickProfile("balanced") }
                quickStripBtn(store.tr("Cinema"), icon: "sparkles") { store.applyQuickProfile("cinema") }
                quickStripBtn(store.tr("Co-op Lyre"), icon: "music.note") { store.applyQuickProfile("lyre") }
                quickStripBtn(store.tr("AFK Eco"), icon: "leaf.fill") { store.applyQuickProfile("afk") }
            }

            Toggle(store.tr("Floating Quick Ball"), isOn: $store.cfg.quickBall)
            Toggle(store.tr("Session Countdown"), isOn: $store.cfg.sessionTimer)
            if store.cfg.sessionTimer {
                Picker(store.tr("Tier Limit"), selection: $store.cfg.sessionLimitMin) {
                    Text("30m").tag(30)
                    Text("1h").tag(60)
                    Text("2h").tag(120)
                    Text("6h").tag(360)
                }
                .pickerStyle(.segmented)
            }
            Toggle(store.tr("Anti-AFK Guard"), isOn: $store.cfg.afkGuard)

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(store.tr("OLED Night Dimmer")).font(.subheadline)
                    Spacer()
                    Text("\(Int(store.cfg.oledDim * 100))%").font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                }
                Slider(value: $store.cfg.oledDim, in: 0...0.75, step: 0.05)
            }

            Picker(store.tr("UI Theme"), selection: $store.cfg.uiTheme) {
                Text("Auto").tag(NviryaUITheme.auto)
                Text("Light").tag(NviryaUITheme.light)
                Text("Dark").tag(NviryaUITheme.dark)
            }
            .pickerStyle(.segmented)

            HStack(spacing: 8) {
                Button(store.tr("Unstick Touch")) { store.unstickInput() }
                    .buttonStyle(.bordered)
                Button(store.tr("Copy Config")) {
                    UIPasteboard.general.string = store.exportConfigJSON()
                    store.showToast("Config copied")
                }
                .buttonStyle(.bordered)
                Button(store.tr("Import Config")) { showImportAlert = true }
                    .buttonStyle(.bordered)
            }
            .font(.caption)
        }
    }

    private var aimTab: some View {
        VStack(alignment: .leading, spacing: 10) {
            Toggle(store.tr("Gyro Motion Aim"), isOn: $store.cfg.gyroAim)
            if store.cfg.gyroAim {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Gyro Sensitivity")).font(.subheadline)
                        Spacer()
                        Text(String(format: "%.1fx", store.cfg.gyroSens)).font(.caption.monospacedDigit())
                    }
                    Slider(value: $store.cfg.gyroSens, in: 0.4...4.5, step: 0.1)
                }
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Gyro Smoothing")).font(.subheadline)
                        Spacer()
                        Text("\(Int(store.cfg.gyroSmoothing * 100))%").font(.caption.monospacedDigit())
                    }
                    Slider(value: $store.cfg.gyroSmoothing, in: 0.2...0.95, step: 0.05)
                }
                Toggle(store.tr("Invert Y-Axis"), isOn: $store.cfg.gyroInvertY)
            }

            Divider()
            Picker(store.tr("Crosshair"), selection: $store.cfg.crosshair) {
                Text("Off").tag(NviryaCrosshairStyle.off)
                Text("Dot").tag(NviryaCrosshairStyle.dot)
                Text("Cross").tag(NviryaCrosshairStyle.cross)
                Text("Circle").tag(NviryaCrosshairStyle.circle)
                Text("T").tag(NviryaCrosshairStyle.tcross)
            }
            .pickerStyle(.segmented)

            if store.cfg.crosshair != .off {
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Crosshair Size")).font(.subheadline)
                        Spacer()
                        Text("\(Int(store.cfg.crosshairSize)) px").font(.caption.monospacedDigit())
                    }
                    Slider(value: $store.cfg.crosshairSize, in: 8...30, step: 1)
                }
            }
        }
    }

    private var pictureTab: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(store.tr("Color Preset")).font(.caption.weight(.semibold)).foregroundStyle(.secondary)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(NviryaFilters.all) { p in
                        Button(p.name) { store.applyFilterPreset(p.id) }
                            .font(.system(size: 11, weight: .semibold))
                            .padding(.horizontal, 10).padding(.vertical, 6)
                            .background(store.cfg.fxPresetId == p.id ? Color.accentColor : Color.primary.opacity(0.08), in: RoundedRectangle(cornerRadius: 8))
                            .foregroundStyle(store.cfg.fxPresetId == p.id ? .white : .primary)
                    }
                }
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(store.tr("Tint Strength")).font(.subheadline)
                    Spacer()
                    Text("\(Int(store.cfg.fxTintAlpha * 100))%").font(.caption.monospacedDigit())
                }
                Slider(value: $store.cfg.fxTintAlpha, in: 0...0.35, step: 0.01)
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(store.tr("Cinema Vignette")).font(.subheadline)
                    Spacer()
                    Text("\(Int(store.cfg.fxVignette * 100))%").font(.caption.monospacedDigit())
                }
                Slider(value: $store.cfg.fxVignette, in: 0...0.75, step: 0.05)
            }
        }
    }

    private var lyreTab: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Button(store.tr("Music Bar")) {
                    store.panelOpen = false
                    lyre.openBar(withDrawer: true)
                }
                .buttonStyle(.borderedProminent)
                Button(store.tr("Calibrate Grid")) {
                    store.panelOpen = false
                    lyre.calibratingGrid = true
                }
                .buttonStyle(.bordered)
                Button(store.tr("Sync Cloud")) {
                    Task { await lyre.syncCloud(force: true, notify: true) }
                }
                .buttonStyle(.bordered)
            }
            .font(.caption)

            Picker(store.tr("Play Style"), selection: Binding(
                get: { store.cfg.lyreHumanStyle },
                set: { lyre.applyHumanStyle($0) }
            )) {
                ForEach(NviryaLyreEngine.humanPresets, id: \.id) { p in
                    Text(p.label).tag(p.id)
                }
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(store.tr("Speed")).font(.subheadline)
                    Spacer()
                    Text(String(format: "%.2fx", store.cfg.lyreSpeed)).font(.caption.monospacedDigit())
                }
                Slider(value: $store.cfg.lyreSpeed, in: 0.5...1.5, step: 0.05)
            }

            HStack {
                Text("\(store.tr("Transpose")): \(store.cfg.lyreTranspose > 0 ? "+\(store.cfg.lyreTranspose)" : "\(store.cfg.lyreTranspose)") st")
                    .font(.subheadline)
                Spacer()
                Stepper("", value: Binding(
                    get: { store.cfg.lyreTranspose },
                    set: { store.cfg.lyreTranspose = $0; lyre.rebuildLiveEvents() }
                ), in: -12...12)
                .labelsHidden()
                Button(store.tr("Auto-Fit Key")) { lyre.autoFitKey() }
                    .font(.caption).buttonStyle(.bordered)
            }
        }
    }

    private var macrosTab: some View {
        VStack(alignment: .leading, spacing: 10) {
            Toggle(store.tr("Enable Macros"), isOn: $store.cfg.macroEnabled)
            Toggle(store.tr("Human Cadence"), isOn: $store.cfg.macroHumanCadence)
            Toggle(store.tr("Edge-Snap Buttons"), isOn: $store.cfg.btnEdgeSnap)
            Toggle(store.tr("Auto-Fade Idle"), isOn: $store.cfg.btnAutoFade)

            HStack(spacing: 8) {
                Button(store.tr("Edit Layout")) {
                    store.panelOpen = false
                    store.editingLayout = true
                }
                .buttonStyle(.borderedProminent)
                Button(store.tr("Stop All")) { store.stopAllMacros() }
                    .buttonStyle(.bordered)
            }
            .font(.caption)

            Divider()
            ForEach(store.cfg.macros.indices, id: \.self) { idx in
                let m = store.cfg.macros[idx]
                HStack {
                    Toggle(m.name, isOn: $store.cfg.macros[idx].on)
                        .font(.subheadline.weight(.medium))
                    Button {
                        selectedMacroId = m.id
                        store.startMacro(m, once: true)
                    } label: {
                        Image(systemName: "play.fill")
                            .font(.caption)
                    }
                    .buttonStyle(.bordered)
                }
            }
        }
    }

    // MARK: - 8. Touch Lock & AFK OLED Blackout

    private func touchLockOverlay(safeArea: EdgeInsets) -> some View {
        ZStack(alignment: .bottomTrailing) {
            Color.black.opacity(0.01)
                .ignoresSafeArea()
                .contentShape(Rectangle())

            ZStack(alignment: .leading) {
                Capsule().fill(.ultraThinMaterial)
                Capsule()
                    .fill(Color.accentColor.opacity(0.28))
                    .frame(width: 148 * unlockProgress)
                HStack(spacing: 6) {
                    Image(systemName: "lock.fill").font(.system(size: 12, weight: .semibold))
                    Text(store.tr("Hold to Unlock")).font(.system(size: 11.5, weight: .semibold))
                }
                .padding(.horizontal, 14)
            }
            .frame(width: 148, height: 34)
            .clipShape(Capsule())
            .overlay(Capsule().stroke(Color.primary.opacity(0.18), lineWidth: 0.5))
            .padding(.trailing, max(16, safeArea.trailing + 12))
            .padding(.bottom, max(16, safeArea.bottom + 12))
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { _ in
                        guard unlockTimer == nil else { return }
                        unlockProgress = 0
                        unlockTimer = Timer.scheduledTimer(withTimeInterval: 0.04, repeats: true) { t in
                            DispatchQueue.main.async {
                                unlockProgress = min(1.0, unlockProgress + 0.04 / 1.2)
                                if unlockProgress >= 1.0 {
                                    t.invalidate()
                                    unlockTimer = nil
                                    unlockProgress = 0
                                    store.touchLocked = false
                                }
                            }
                        }
                    }
                    .onEnded { _ in
                        unlockTimer?.invalidate()
                        unlockTimer = nil
                        unlockProgress = 0
                    }
            )
        }
    }

    private func afkBlackoutOverlay(safeArea: EdgeInsets) -> some View {
        ZStack(alignment: .bottomTrailing) {
            Color.black.opacity(0.985)
                .ignoresSafeArea()
                .contentShape(Rectangle())

            HStack(spacing: 6) {
                Image(systemName: "moon.fill").font(.system(size: 11))
                Text("\(store.sessionRemainingText) · \(store.tr("Double-tap to wake"))")
                    .font(.system(size: 11, weight: .semibold).monospacedDigit())
            }
            .foregroundStyle(.gray)
            .padding(.horizontal, 12)
            .padding(.vertical, 7)
            .background(Color.white.opacity(0.08), in: Capsule())
            .padding(.trailing, max(16, safeArea.trailing + 12))
            .padding(.bottom, max(16, safeArea.bottom + 12))
            .onTapGesture {
                let now = Date()
                if now.timeIntervalSince(lastBlackoutTap) < 0.38 {
                    lastBlackoutTap = .distantPast
                    store.afkBlackout = false
                } else {
                    lastBlackoutTap = now
                }
            }
        }
    }
}


// MARK: - Native Settings Tab View (Nvirya Toolkit)

struct NviryaSettingsDetailView: View {
    @ObservedObject private var store = NviryaToolkitStore.shared
    @ObservedObject private var lyre = NviryaToolkitStore.shared.lyre
    @State private var showImportAlert = false
    @State private var importJSONText = ""
    @State private var showResetConfirm = false
    @State private var statusBanner: String?

    var body: some View {
        Group {
            if let banner = statusBanner {
                Section {
                    Label(banner, systemImage: "checkmark.circle.fill")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }

            Section(store.tr("Quick Modes")) {
                HStack(spacing: 8) {
                    quickModeButton("Balanced", id: "balanced", icon: "slider.horizontal.3")
                    quickModeButton("Cinema", id: "cinema", icon: "film")
                }
                HStack(spacing: 8) {
                    quickModeButton("Co-op Lyre", id: "lyre", icon: "music.note")
                    quickModeButton("AFK Eco", id: "afk", icon: "moon.fill")
                }
            }

            Section(store.tr("General")) {
                Picker(store.tr("Language"), selection: $store.cfg.lang) {
                    Text("Auto").tag(NviryaLang.auto)
                    Text("Tiếng Việt").tag(NviryaLang.vi)
                    Text("English").tag(NviryaLang.en)
                    Text("中文").tag(NviryaLang.zh)
                }

                Picker(store.tr("UI Theme"), selection: $store.cfg.uiTheme) {
                    Text("Auto").tag(NviryaUITheme.auto)
                    Text("Light").tag(NviryaUITheme.light)
                    Text("Dark").tag(NviryaUITheme.dark)
                }

                Toggle(store.tr("Floating Quick Ball"), isOn: $store.cfg.quickBall)
                Toggle(store.tr("Session Countdown"), isOn: $store.cfg.sessionTimer)

                Picker(store.tr("Tier Limit"), selection: $store.cfg.sessionLimitMin) {
                    Text("30 min").tag(30)
                    Text("60 min").tag(60)
                    Text("180 min").tag(180)
                    Text("360 min").tag(360)
                }

                Toggle(store.tr("Anti-AFK Guard"), isOn: $store.cfg.afkGuard)
            }

            Section(store.tr("Aim")) {
                Toggle(store.tr("Gyro Motion Aim"), isOn: $store.cfg.gyroAim)
                if store.cfg.gyroAim {
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(store.tr("Gyro Sensitivity"))
                            Spacer()
                            Text(String(format: "%.2fx", store.cfg.gyroSens))
                                .foregroundStyle(.secondary)
                                .monospacedDigit()
                        }
                        Slider(value: $store.cfg.gyroSens, in: 0.2...4.0, step: 0.05)
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(store.tr("Gyro Smoothing"))
                            Spacer()
                            Text(String(format: "%.2f", store.cfg.gyroSmoothing))
                                .foregroundStyle(.secondary)
                                .monospacedDigit()
                        }
                        Slider(value: $store.cfg.gyroSmoothing, in: 0.0...0.95, step: 0.05)
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(store.tr("Gyro Deadzone"))
                            Spacer()
                            Text(String(format: "%.2f", store.cfg.gyroDeadzone))
                                .foregroundStyle(.secondary)
                                .monospacedDigit()
                        }
                        Slider(value: $store.cfg.gyroDeadzone, in: 0.0...1.0, step: 0.05)
                    }
                    Toggle(store.tr("Invert Y-Axis"), isOn: $store.cfg.gyroInvertY)
                }

                Picker(store.tr("Crosshair"), selection: $store.cfg.crosshair) {
                    Text("Off").tag(NviryaCrosshairStyle.off)
                    Text("Dot").tag(NviryaCrosshairStyle.dot)
                    Text("Cross").tag(NviryaCrosshairStyle.cross)
                    Text("Circle").tag(NviryaCrosshairStyle.circle)
                    Text("Tactical").tag(NviryaCrosshairStyle.tcross)
                }

                if store.cfg.crosshair != .off {
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(store.tr("Crosshair Size"))
                            Spacer()
                            Text("\(Int(store.cfg.crosshairSize)) pt")
                                .foregroundStyle(.secondary)
                                .monospacedDigit()
                        }
                        Slider(value: $store.cfg.crosshairSize, in: 6...36, step: 1)
                    }
                }
            }

            Section(store.tr("Picture")) {
                Picker(store.tr("Color Preset"), selection: Binding(
                    get: { store.cfg.fxPresetId },
                    set: { store.applyFilterPreset($0) }
                )) {
                    ForEach(NviryaFilters.all) { preset in
                        Text(preset.name).tag(preset.id)
                    }
                }

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Tint Strength"))
                        Spacer()
                        Text("\(Int(store.cfg.fxTintAlpha * 100))%")
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                    Slider(value: $store.cfg.fxTintAlpha, in: 0.0...0.35, step: 0.01)
                }

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Cinema Vignette"))
                        Spacer()
                        Text("\(Int(store.cfg.fxVignette * 100))%")
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                    Slider(value: $store.cfg.fxVignette, in: 0.0...0.65, step: 0.02)
                }

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("OLED Night Dimmer"))
                        Spacer()
                        Text("\(Int(store.cfg.oledDim * 100))%")
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                    Slider(value: $store.cfg.oledDim, in: 0.0...0.85, step: 0.05)
                }
            }

            Section(store.tr("Lyre")) {
                Picker(store.tr("Play Style"), selection: $store.cfg.lyreHumanStyle) {
                    Text("Studio Pro").tag("pro")
                    Text("Natural").tag("natural")
                    Text("Mechanical").tag("robot")
                }

                Picker(store.tr("Queue Mode"), selection: $store.cfg.lyreQueueMode) {
                    Text("Loop All").tag("loopAll")
                    Text("Loop One").tag("loopOne")
                    Text("Shuffle").tag("shuffle")
                    Text("Once").tag("once")
                }

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(store.tr("Speed"))
                        Spacer()
                        Text(String(format: "%.2fx", store.cfg.lyreSpeed))
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                    Slider(value: $store.cfg.lyreSpeed, in: 0.5...2.0, step: 0.05)
                }

                Stepper(value: $store.cfg.lyreTranspose, in: -12...12) {
                    HStack {
                        Text(store.tr("Transpose"))
                        Spacer()
                        Text("\(store.cfg.lyreTranspose >= 0 ? "+" : "")\(store.cfg.lyreTranspose)")
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                }

                Button {
                    Task { await lyre.syncCloud(force: true, notify: false) }
                    flashStatus(store.tr("Sync Cloud"))
                } label: {
                    HStack {
                        Label(store.tr("Sync Cloud"), systemImage: "icloud.and.arrow.down")
                        Spacer()
                        Text("\(lyre.songs.count)")
                            .foregroundStyle(.secondary)
                            .monospacedDigit()
                    }
                }
            }

            Section(store.tr("Macros")) {
                Toggle(store.tr("Enable Macros"), isOn: $store.cfg.macroEnabled)
                Toggle(store.tr("Human Cadence"), isOn: $store.cfg.macroHumanCadence)
                Toggle(store.tr("Edge-Snap Buttons"), isOn: $store.cfg.btnEdgeSnap)
                Toggle(store.tr("Auto-Fade Idle"), isOn: $store.cfg.btnAutoFade)

                ForEach($store.cfg.macros) { $macro in
                    Toggle(isOn: $macro.on) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(macro.name)
                            Text(macro.mode.rawValue.uppercased())
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }

            Section(store.tr("Backup JSON")) {
                Button {
                    #if os(iOS)
                    UIPasteboard.general.string = store.exportConfigJSON()
                    #endif
                    flashStatus(store.tr("Copy Config"))
                } label: {
                    Label(store.tr("Copy Config"), systemImage: "doc.on.doc")
                }

                Button {
                    #if os(iOS)
                    importJSONText = UIPasteboard.general.string ?? ""
                    #endif
                    showImportAlert = true
                } label: {
                    Label(store.tr("Import Config"), systemImage: "square.and.arrow.down")
                }

                Button(role: .destructive) {
                    showResetConfirm = true
                } label: {
                    Label("Reset Nvirya Toolkit", systemImage: "arrow.counterclockwise")
                }
            }
        }
        .alert(store.tr("Import Config"), isPresented: $showImportAlert) {
            TextField("JSON", text: $importJSONText)
            Button("Import") {
                if store.importConfigJSON(importJSONText) {
                    flashStatus("Imported")
                } else {
                    flashStatus("Invalid JSON")
                }
            }
            Button("Cancel", role: .cancel) {}
        }
        .confirmationDialog("Reset Nvirya Toolkit?", isPresented: $showResetConfirm, titleVisibility: .visible) {
            Button("Reset", role: .destructive) {
                store.cfg = NviryaConfig()
                flashStatus("Reset complete")
            }
            Button("Cancel", role: .cancel) {}
        }
    }

    private func quickModeButton(_ titleKey: String, id: String, icon: String) -> some View {
        Button {
            store.applyQuickProfile(id)
            flashStatus(store.tr(titleKey))
        } label: {
            Label(store.tr(titleKey), systemImage: icon)
                .font(.subheadline.weight(.medium))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8)
                .background(Color.secondary.opacity(0.12), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private func flashStatus(_ text: String) {
        statusBanner = text
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.2) {
            if statusBanner == text { statusBanner = nil }
        }
    }
}
