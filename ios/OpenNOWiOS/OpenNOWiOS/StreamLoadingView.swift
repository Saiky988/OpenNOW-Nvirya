import AVKit
import SwiftUI

struct StreamLoadingView: View {
  @EnvironmentObject private var store: OpenNOWStore
  @Environment(\.openNowAccent) private var accent
  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @Environment(\.accessibilityReduceMotion) private var reduceMotion
  @State private var isAdMuted = false
  @State private var pendingEnd: SessionEndTarget?
  @State private var pulse = false
  var coversBottomBar = false

  var body: some View {
    let isPastQueue = store.activeSession.map(QueueSessionPhase.isPastQueue) ?? false
    let ad = store.activeQueueAd
    let adState = store.effectiveAdState
    let isPaused = !isPastQueue && (adState?.opportunity?.queuePaused == true || adState?.isQueuePaused == true)
    let needsAd = !isPastQueue && ad != nil && (adState?.sessionAdsRequired ?? adState?.isAdsRequired ?? false)
    let status = queueStatus(isPastQueue: isPastQueue, isPaused: isPaused)

    GeometryReader { proxy in
      let isWide = proxy.size.width >= 600 && !dynamicTypeSize.isAccessibilitySize
      ScrollView {
        queuePanel(
          ad: ad,
          adMessage: adState?.message,
          status: status,
          isPaused: isPaused,
          needsAd: needsAd,
          isWide: isWide
        )
        .padding(.horizontal, isWide ? 36 : 24)
        .padding(.vertical, 28)
        .frame(maxWidth: .infinity)
        .frame(minHeight: proxy.size.height)
      }
      .scrollBounceBehavior(.basedOnSize)
    }
    .environment(\.colorScheme, .dark)
    .background {
      cinematicBackdrop
        .ignoresSafeArea(edges: coversBottomBar ? .all : [.top, .leading, .trailing])
    }
    .onAppear {
      guard !isPastQueue, !reduceMotion else {
        pulse = false
        return
      }
      withAnimation(.easeInOut(duration: 1.4).repeatForever(autoreverses: true)) {
        pulse = true
      }
    }
    .onChangeCompat(of: isPastQueue) { past in
      if past || reduceMotion {
        withAnimation(.linear(duration: 0.1)) { pulse = false }
      }
    }
    .confirmationDialog(
      pendingEnd?.title ?? "Leave Queue?",
      isPresented: Binding(get: { pendingEnd != nil }, set: { if !$0 { pendingEnd = nil } }),
      titleVisibility: .visible,
      presenting: pendingEnd
    ) { target in
      Button(target.actionTitle, role: .destructive) {
        guard target.matches(activeSession: store.activeSession, remoteSessions: store.resumableSessions) else { return }
        Task { await store.endSession() }
      }
      Button("Keep Waiting", role: .cancel) {}
    } message: { target in
      Text(target.message)
    }
  }

  private var cinematicBackdrop: some View {
    ZStack {
      Color(hex: 0x080A0D)

      // Zero heavy GPU blur: crisp static Obsidian scrim keeps VideoToolbox/WebRTC init fast
      RadialGradient(
        stops: [
          .init(color: accent.color.opacity(0.10), location: 0.0),
          .init(color: Color(hex: 0x080A0D).opacity(0.0), location: 0.65)
        ],
        center: .top,
        startRadius: 20,
        endRadius: 420
      )

      LinearGradient(
        stops: [
          .init(color: Color(hex: 0x080A0D).opacity(0.85), location: 0.0),
          .init(color: Color(hex: 0x080A0D).opacity(0.95), location: 0.55),
          .init(color: Color(hex: 0x080A0D), location: 1.0)
        ],
        startPoint: .top,
        endPoint: .bottom
      )
    }
  }

  private func queueStatus(isPastQueue: Bool, isPaused: Bool) -> QueueStatus {
    if isPastQueue {
      return store.activeSession?.status == 1 ? .settingUp : .connecting
    }
    if let position = store.displayQueuePosition, position > 0 {
      return .position(position)
    }
    if isPaused { return .paused }
    if store.activeSession?.seatSetupStep == 1 { return .waitingForRig }
    return store.isLaunchingSession ? .starting : .waiting
  }

  private func queuePanel(
    ad: SessionAdInfo?, adMessage: String?, status: QueueStatus, isPaused: Bool,
    needsAd: Bool, isWide: Bool
  ) -> some View {
    let layout = isWide
      ? AnyLayout(HStackLayout(alignment: .center, spacing: 40))
      : AnyLayout(VStackLayout(spacing: 24))
    return layout {
      VStack(spacing: 14) {
        if let ad {
          QueueAdPlayerCard(ad: ad, message: adMessage, isMuted: $isAdMuted)
            .id(ad.adId)
            .frame(maxWidth: 460)
        } else {
          queueGameArtwork(isWide: isWide)
        }

        if isWide {
          VStack(spacing: 4) {
            Text("NVISNOW CLOUD")
              .font(.system(size: 10, weight: .bold))
              .tracking(1.6)
              .foregroundStyle(OpenNOWPalette.textMuted)

            if let game = store.activeSession?.game {
              Text(verbatim: game.title)
                .font(.title3.weight(.bold))
                .foregroundStyle(OpenNOWPalette.textPrimary)
                .multilineTextAlignment(.center)
                .lineLimit(2)
                .accessibilityAddTraits(.isHeader)
            }
          }
        }
      }

      VStack(spacing: 20) {
        if !isWide {
          VStack(spacing: 5) {
            Text("NVISNOW CLOUD")
              .font(.system(size: 10, weight: .bold))
              .tracking(1.6)
              .foregroundStyle(accent.color.opacity(0.9))

            if let game = store.activeSession?.game {
              Text(verbatim: game.title)
                .font(.title2.weight(.bold))
                .foregroundStyle(OpenNOWPalette.textPrimary)
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            }
          }
        }

        statusHeroCard(status: status, isPaused: isPaused, needsAd: needsAd)

        actionButtons
        queueQuickToggles
        queueError
      }
      .frame(maxWidth: isWide && ad != nil ? 330 : 380)
    }
    .frame(maxWidth: isWide ? 860 : 440)
  }

  @ViewBuilder
  private func statusHeroCard(status: QueueStatus, isPaused: Bool, needsAd: Bool) -> some View {
    VStack(spacing: 14) {
      switch status {
      case .position(let pos):
        HStack(spacing: 7) {
          Circle()
            .fill(isPaused ? OpenNOWPalette.statusNotice : accent.color)
            .frame(width: 7, height: 7)
            .scaleEffect(pulse ? 1.2 : 0.85)
            .opacity(pulse ? 1.0 : 0.55)
          Text(isPaused ? "QUEUE PAUSED" : "IN QUEUE")
            .font(.system(size: 11, weight: .bold))
            .tracking(1.2)
            .foregroundStyle(isPaused ? OpenNOWPalette.statusNotice : accent.color)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 5)
        .background((isPaused ? OpenNOWPalette.statusNotice : accent.color).opacity(0.12), in: Capsule())

        HStack(alignment: .firstTextBaseline, spacing: 3) {
          Text("#")
            .font(.system(size: 28, weight: .semibold, design: .rounded))
            .foregroundStyle(OpenNOWPalette.textFaint)
          Text("\(pos)")
            .font(.system(size: 58, weight: .bold, design: .rounded))
            .monospacedDigit()
            .foregroundStyle(OpenNOWPalette.textPrimary)
            .contentTransition(.numericText())
        }

        if let progress = store.queueTrend.progress(), progress > 0 {
          NvisQueueProgressBar(progress: progress)
            .padding(.horizontal, 8)
        }

        if needsAd {
          Label("Watch ad to continue", systemImage: "play.rectangle.fill")
            .font(.footnote.weight(.semibold))
            .foregroundStyle(OpenNOWPalette.statusNotice)
        } else if isPaused {
          Text("Queue paused")
            .font(.footnote.weight(.medium))
            .foregroundStyle(OpenNOWPalette.statusNotice)
        } else {
          QueueTrendLine(trend: store.queueTrend)
            .font(.footnote.weight(.medium))
            .foregroundStyle(OpenNOWPalette.textMuted)
        }

      default:
        HStack(spacing: 10) {
          ProgressView()
            .controlSize(.regular)
            .tint(accent.color)
          Text(LocalizedStringKey(statusTitle(for: status)))
            .font(.headline.weight(.semibold))
            .foregroundStyle(OpenNOWPalette.textPrimary)
        }

        Text(LocalizedStringKey(statusSubtitle(for: status)))
          .font(.footnote)
          .foregroundStyle(OpenNOWPalette.textMuted)
          .multilineTextAlignment(.center)
      }
    }
    .padding(.horizontal, 22)
    .padding(.vertical, 22)
    .frame(maxWidth: .infinity)
    .background(Color.white.opacity(0.055), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    .overlay(
      RoundedRectangle(cornerRadius: 20, style: .continuous)
        .strokeBorder(Color.white.opacity(0.10), lineWidth: 1)
    )
  }

  private func statusTitle(for status: QueueStatus) -> String {
    switch status {
    case .connecting: return "Connecting stream"
    case .settingUp: return "Setting up rig"
    case .waitingForRig: return "Allocating cloud GPU"
    case .starting: return "Starting session"
    case .paused: return "Queue paused"
    case .waiting: return "Joining queue"
    case .position(let n): return "Queue position \(n)"
    }
  }

  private func statusSubtitle(for status: QueueStatus) -> String {
    switch status {
    case .connecting: return "Establishing low-latency video & native touch link"
    case .settingUp: return "Preparing your cloud gaming session"
    case .waitingForRig: return "Finding the nearest available server"
    case .starting: return "Launching game on cloud hardware"
    case .paused: return "Waiting to resume your place in line"
    case .waiting: return "Checking queue status with server"
    case .position: return ""
    }
  }

  private func queueGameArtwork(isWide: Bool) -> some View {
    ZStack {
      if let game = store.activeSession?.game {
        GameArtworkView(
          game: game,
          iconSize: 56,
          role: .queue
        )
      } else {
        BrandLogoView(size: 60)
          .frame(maxWidth: .infinity, maxHeight: .infinity)
          .background(Color.white.opacity(0.06))
      }
    }
    .aspectRatio(16.0 / 9.0, contentMode: .fit)
    .frame(maxWidth: isWide ? 340 : 320)
    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    .overlay {
      RoundedRectangle(cornerRadius: 16, style: .continuous)
        .strokeBorder(Color.white.opacity(0.12), lineWidth: 1)
    }
    .shadow(color: .black.opacity(0.45), radius: 20, y: 10)
    .accessibilityHidden(true)
  }

  private var actionButtons: some View {
    let layout = dynamicTypeSize.isAccessibilitySize
      ? AnyLayout(VStackLayout(spacing: 10))
      : AnyLayout(HStackLayout(spacing: 10))
    return layout {
      Button {
        Haptics.light()
        store.minimizeQueueOverlay()
      } label: {
        Label("Minimize", systemImage: "arrow.down.right.and.arrow.up.left")
          .frame(maxWidth: .infinity)
      }
      .accessibilityHint("Keep waiting while browsing NvisNOW")

      Button(role: .destructive) {
        Haptics.medium()
        if let session = store.activeSession {
          pendingEnd = .current(session)
        } else {
          Task { await store.endSession() }
        }
      } label: {
        if let session = store.activeSession {
          Label(SessionEndTarget.current(session).actionTitle, systemImage: "xmark.circle")
            .frame(maxWidth: .infinity)
        } else {
          Label("Cancel Launch", systemImage: "xmark.circle")
            .frame(maxWidth: .infinity)
        }
      }
    }
    .buttonStyle(QueueActionButtonStyle())
  }

  private var queueQuickToggles: some View {
    HStack(spacing: 8) {
      queueTogglePill(
        title: "Live Activity",
        systemImage: store.settings.queueLiveActivitiesEnabled ? "bell.badge.fill" : "bell.slash",
        isOn: store.settings.queueLiveActivitiesEnabled
      ) {
        Haptics.light()
        store.settings.queueLiveActivitiesEnabled.toggle()
        store.persistSettings()
        store.refreshTrackedSessionSurface()
      }

      queueTogglePill(
        title: "Ready Chime",
        systemImage: store.settings.queueReadySound ? "speaker.wave.2.fill" : "speaker.slash",
        isOn: store.settings.queueReadySound
      ) {
        Haptics.light()
        store.settings.queueReadySound.toggle()
        store.persistSettings()
      }
    }
  }

  private func queueTogglePill(
    title: LocalizedStringKey,
    systemImage: String,
    isOn: Bool,
    action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      HStack(spacing: 6) {
        Image(systemName: systemImage)
          .font(.caption.weight(.semibold))
        Text(title)
          .font(.caption.weight(.semibold))
          .lineLimit(1)
      }
      .foregroundStyle(isOn ? accent.color : OpenNOWPalette.textMuted)
      .padding(.horizontal, 12)
      .padding(.vertical, 8)
      .background(
        isOn ? accent.color.opacity(0.14) : Color.white.opacity(0.06),
        in: Capsule()
      )
      .overlay {
        Capsule()
          .strokeBorder(isOn ? accent.color.opacity(0.40) : Color.white.opacity(0.12), lineWidth: 1)
      }
    }
    .buttonStyle(.plain)
    .accessibilityAddTraits(isOn ? .isSelected : [])
  }

  @ViewBuilder private var queueError: some View {
    if let error = store.sessionError, !error.isEmpty {
      Text(error)
        .font(.footnote)
        .foregroundStyle(OpenNOWPalette.statusPoor)
        .multilineTextAlignment(.center)
    }
  }
}

struct QueueActionButtonStyle: ButtonStyle {
  @Environment(\.openNowAccent) private var accent

  func makeBody(configuration: Configuration) -> some View {
    let isDestructive = configuration.role == .destructive
    let fg: Color = isDestructive ? Color(hex: 0xFFB8BF) : Color(hex: 0xF4F6F8)
    let bg: Color = isDestructive
      ? Color(hex: 0x33181C).opacity(configuration.isPressed ? 0.85 : 1.0)
      : Color(hex: 0x1C212A).opacity(configuration.isPressed ? 0.82 : 1.0)
    let border: Color = isDestructive ? Color(hex: 0xFFB8BF).opacity(0.28) : Color.white.opacity(0.12)

    configuration.label
      .font(.subheadline.weight(.semibold))
      .foregroundStyle(fg)
      .padding(.horizontal, 14)
      .padding(.vertical, 11)
      .background(bg, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
      .overlay(
        RoundedRectangle(cornerRadius: 12, style: .continuous)
          .strokeBorder(border, lineWidth: 1)
      )
      .scaleEffect(configuration.isPressed ? 0.985 : 1.0)
      .animation(OpenNOWMotion.fast, value: configuration.isPressed)
      .frame(minWidth: OpenNOWSpacing.hitTarget, minHeight: OpenNOWSpacing.hitTarget)
      .contentShape(Rectangle())
  }
}

// Bare AVPlayerViewController wrapper — no system transport controls so only
// our custom play/pause button is visible (no ±10s skip buttons).
private struct AdVideoView: UIViewControllerRepresentable {
  let player: AVPlayer

  func makeUIViewController(context: Context) -> AVPlayerViewController {
    let vc = AVPlayerViewController()
    vc.player = player
    vc.showsPlaybackControls = false
    vc.videoGravity = .resizeAspect
    return vc
  }

  func updateUIViewController(_ vc: AVPlayerViewController, context: Context) {
    if vc.player !== player {
      vc.player = player
    }
  }
}

private struct QueueAdPlayerCard: View {
  private enum ReplacementRequest {
    case idle, sending, requested, failed
  }

  @EnvironmentObject private var store: OpenNOWStore
  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @Environment(\.openURL) private var openURL
  let ad: SessionAdInfo
  let message: String?
  @Binding var isMuted: Bool

  @State private var player = AVPlayer()
  @State private var adDurationObserver: Any?
  @State private var adEndObserver: NSObjectProtocol?
  @State private var adStatusObservation: NSKeyValueObservation?
  @State private var didSendFinish = false
  @State private var hasReportedPlaying = false
  @State private var isPaused = false
  @State private var isPlaying = false
  @State private var isShowingReportConfirmation = false
  @State private var playbackFailed = false
  @State private var replacementRequest = ReplacementRequest.idle

  private var mediaURL: URL? {
    let sources = ad.adMediaFiles.map(\.mediaFileUrl) + [ad.adUrl, ad.mediaUrl]
    return sources.compactMap { source -> URL? in
      guard let source, let url = URL(string: source), let scheme = url.scheme?.lowercased(),
            scheme == "https" || scheme == "http", url.host != nil else { return nil }
      return url
    }.first
  }

  var body: some View {
    if !didSendFinish {
      VStack(alignment: .leading, spacing: OpenNOWSpacing.sm) {
        adHeader

        Group {
          if let url = mediaURL {
            ZStack(alignment: .bottom) {
              AdVideoView(player: player)
                .aspectRatio(16.0 / 9.0, contentMode: .fit)
                .clipShape(RoundedRectangle(cornerRadius: 12))

              if !playbackFailed { adPlaybackControls }
            }
            .onAppear {
              configurePlayer(url: url)
            }
            .onChangeCompat(of: url) { updatedURL in
              configurePlayer(url: updatedURL)
            }
            .onDisappear {
              teardownPlayer()
            }
            .onReceive(NotificationCenter.default.publisher(for: .AVPlayerItemFailedToPlayToEndTime)) { note in
              guard let item = note.object as? AVPlayerItem, player.currentItem === item else { return }
              showPlaybackFailure()
            }
          }
          if playbackFailed || mediaURL == nil {
            adRecovery
          }
        }

        if let message, !message.isEmpty {
          Text(message)
            .font(.caption)
            .foregroundStyle(.secondary)
            .fixedSize(horizontal: false, vertical: true)
        }
      }
      .padding(OpenNOWSpacing.md)
      .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 18, style: .continuous))
      .overlay(
        RoundedRectangle(cornerRadius: 18, style: .continuous)
          .strokeBorder(Color.white.opacity(0.14), lineWidth: 1)
      )
      .frame(maxWidth: .infinity)
      .confirmationDialog(
        "Report this ad?",
        isPresented: $isShowingReportConfirmation,
        titleVisibility: .visible
      ) {
        Button("Open NVIDIA Support") {
          if let supportURL = URL(string: "https://www.nvidia.com/en-us/support/consumer/") {
            openURL(supportURL)
          }
        }
        Button("Cancel", role: .cancel) {}
      }
    }
  }

  private var adHeader: some View {
    let layout = dynamicTypeSize.isAccessibilitySize
      ? AnyLayout(VStackLayout(alignment: .leading))
      : AnyLayout(HStackLayout(spacing: OpenNOWSpacing.sm))
    return layout {
      Text("Advertisement")
        .font(.subheadline.weight(.semibold))
        .frame(maxWidth: .infinity, alignment: .leading)

      Button {
        isShowingReportConfirmation = true
      } label: {
        Label("Report Ad", systemImage: "exclamationmark.bubble")
      }
      .font(.subheadline)
      .minimumHitTarget()
      .accessibilityHint("Opens NVIDIA Support after confirmation")
    }
  }

  private var adPlaybackControls: some View {
    HStack {
      Button {
        if isPlaying {
          player.pause()
        } else {
          player.play()
        }
      } label: {
        Image(systemName: isPlaying ? "pause.fill" : "play.fill")
          .font(.caption.bold())
          .foregroundStyle(.white)
          .frame(width: OpenNOWSpacing.hitTarget, height: OpenNOWSpacing.hitTarget)
          .background(Color.black.opacity(0.65), in: Circle())
      }
      .accessibilityLabel(isPlaying ? "Pause ad" : "Play ad")

      Spacer()

      Button {
        toggleMute()
      } label: {
        Image(systemName: isMuted ? "speaker.slash.fill" : "speaker.wave.2.fill")
          .font(.caption.bold())
          .foregroundStyle(.white)
          .frame(width: OpenNOWSpacing.hitTarget, height: OpenNOWSpacing.hitTarget)
          .background(Color.black.opacity(0.65), in: Circle())
      }
      .accessibilityLabel(isMuted ? "Unmute ad" : "Mute ad")
    }
    .padding(8)
  }

  private var adRecovery: some View {
    VStack(alignment: .leading, spacing: 6) {
      if replacementRequest == .requested {
        Label("Waiting for a new ad", systemImage: "hourglass")
      } else {
        Label(replacementRequest == .failed ? "Couldn’t request another ad" : "Ad couldn’t play", systemImage: "video.slash")
        if let mediaURL, replacementRequest != .sending {
          Button("Retry Playback") { configurePlayer(url: mediaURL) }
            .buttonStyle(.borderedProminent)
        }
        Button {
          replacementRequest = .sending
          Task { @MainActor in
            replacementRequest = await store.requestReplacementQueueAd(adId: ad.adId) ? .requested : .failed
          }
        } label: {
          if replacementRequest == .sending {
            ProgressView().accessibilityLabel("Requesting another ad")
          } else {
            Text("Request Another Ad")
          }
        }
        .buttonStyle(.bordered)
        .disabled(replacementRequest == .sending)
      }
    }
    .font(.subheadline)
  }

  private func showPlaybackFailure() {
    guard !didSendFinish, !playbackFailed else { return }
    playbackFailed = true
    player.pause()
  }

  private func configurePlayer(url: URL) {
    teardownPlayer()
    hasReportedPlaying = false
    isPaused = false
    isPlaying = false
    playbackFailed = false
    replacementRequest = .idle

    let item = AVPlayerItem(url: url)
    player.replaceCurrentItem(with: item)
    adStatusObservation = item.observe(\.status, options: [.initial, .new]) { item, _ in
      guard item.status == .failed else { return }
      Task { @MainActor in
        guard player.currentItem === item else { return }
        showPlaybackFailure()
      }
    }
    player.isMuted = isMuted
    player.volume = 0.3
    player.play()

    adDurationObserver = player.addPeriodicTimeObserver(
      forInterval: CMTime(seconds: 0.25, preferredTimescale: 600),
      queue: .main
    ) { _ in
      guard player.currentItem === item, !playbackFailed else { return }
      let nowPlaying = player.rate > 0.01
      if isPlaying != nowPlaying { isPlaying = nowPlaying }
      if nowPlaying, !hasReportedPlaying {
        hasReportedPlaying = true
        isPaused = false
        Task { @MainActor in
          store.reportQueueAdStarted(adId: ad.adId)
        }
      } else if !nowPlaying, hasReportedPlaying, !didSendFinish, !isPaused {
        isPaused = true
        Task { @MainActor in
          store.reportQueueAdPaused(adId: ad.adId)
        }
      } else if nowPlaying {
        isPaused = false
      }
    }

    adEndObserver = NotificationCenter.default.addObserver(
      forName: .AVPlayerItemDidPlayToEndTime,
      object: item,
      queue: .main
    ) { _ in
      guard player.currentItem === item, !didSendFinish else { return }
      let watchedTimeMs = max(0, Int(exactly: (item.currentTime().seconds * 1000).rounded()) ?? 0)
      didSendFinish = true
      isPlaying = false
      Task { @MainActor in
        store.reportQueueAdFinished(adId: ad.adId, watchedTimeInMs: watchedTimeMs)
      }
    }
  }

  private func teardownPlayer() {
    player.pause()
    adStatusObservation = nil
    if let observer = adDurationObserver {
      player.removeTimeObserver(observer)
      adDurationObserver = nil
    }
    if let observer = adEndObserver {
      NotificationCenter.default.removeObserver(observer)
      adEndObserver = nil
    }
    player.replaceCurrentItem(with: nil)
  }

  private func toggleMute() {
    isMuted.toggle()
    player.isMuted = isMuted
  }
}
