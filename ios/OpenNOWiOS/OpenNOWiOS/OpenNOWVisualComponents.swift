import SwiftUI

/// Animate the path's width, preserving a radius of half its height even during the countdown.
/// Scaling a capsule horizontally also scales its end caps into nearly flat edges.
struct HeroPageProgressFill: Shape {
    var progress: CGFloat
    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }

    func path(in rect: CGRect) -> Path {
        guard rect.width.isFinite, rect.height.isFinite, rect.width > 0, rect.height > 0 else { return Path() }
        let fraction = progress.isFinite ? min(max(progress, 0), 1) : 0
        let dotWidth = min(rect.height, rect.width)
        let width = dotWidth + (rect.width - dotWidth) * fraction
        return Capsule().path(in: CGRect(x: rect.minX, y: rect.minY, width: width, height: rect.height))
    }
}

/// The single sweep that says "this whole screen is still loading".
///
/// Applied once, to a container — never per cell. The phase comes from the clock rather than a
/// `@State` toggle with `repeatForever`, because every screen that shows a skeleton also observes
/// the store, and each re-render used to re-evaluate the implicit animation and restart the sweep
/// mid-flight. A timeline cannot be interrupted by anything a parent does.
struct SkeletonShimmerModifier: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private let period: TimeInterval = 1.35

    func body(content: Content) -> some View {
        content
            .overlay {
                if !reduceMotion {
                    GeometryReader { proxy in
                        // Let the display choose its native cadence. Hard-capping this at 30 Hz
                        // made a lightweight layer transform look visibly stepped on ProMotion.
                        TimelineView(.animation(paused: reduceMotion)) { context in
                            let phase = context.date.timeIntervalSinceReferenceDate
                                .truncatingRemainder(dividingBy: period) / period
                            LinearGradient(
                                colors: [
                                    .clear,
                                    OpenNOWPalette.textPrimary.opacity(0.025),
                                    OpenNOWPalette.textPrimary.opacity(0.075),
                                    OpenNOWPalette.textPrimary.opacity(0.025),
                                    .clear
                                ],
                                startPoint: .top,
                                endPoint: .bottom
                            )
                            .rotationEffect(.degrees(18))
                            .frame(width: max(80, proxy.size.width * 0.48))
                            .offset(x: (CGFloat(phase) * 2.4 - 1) * proxy.size.width * 1.7)
                        }
                        // The sweep is decoration laid over a skeleton, so nothing an ancestor
                        // animates should reinterpolate a position already derived from the clock.
                        .transaction { $0.animation = nil }
                    }
                    .allowsHitTesting(false)
                }
            }
            .mask(content)
    }
}

/// The circular chip a control sits on when it sits on box art.
///
/// A material is the obvious choice, and it was the first one — but a material is a backdrop
/// capture, and a catalog page holds one per visible card. Twenty backdrop captures recomposited on
/// every scroll frame was the most expensive thing the grid did, in exchange for a blur that is
/// invisible behind an opaque glyph anyway. An opaque scrim with a hairline reads identically at
/// 30–42 points and costs a single fill, with no offscreen pass and no shadow.
struct ArtworkControlChipModifier: ViewModifier {
    let diameter: CGFloat
    var fill: Color = .black.opacity(0.46)

    func body(content: Content) -> some View {
        content
            .frame(width: diameter, height: diameter)
            .background(fill, in: Circle())
            .overlay {
                Circle().strokeBorder(Color.white.opacity(0.18), lineWidth: 0.5)
            }
    }
}

extension View {
    func artworkControlChip(diameter: CGFloat, fill: Color = .black.opacity(0.46)) -> some View {
        modifier(ArtworkControlChipModifier(diameter: diameter, fill: fill))
    }
}

/// The lift under a piece of artwork, drawn as the shadow of a shape rather than of the card.
///
/// `.shadow` applied to a composed subtree has to rasterise that subtree offscreen to find the
/// alpha it should blur, once per view per frame — a catalog page of twenty cards is twenty
/// offscreen passes on every scroll tick. The cards are opaque and already clipped to a rounded
/// rectangle, so the same shadow can come from an opaque shape sitting behind them, which Core
/// Animation draws from a path with no offscreen pass at all.
///
/// This is the same rule that removed the per-cell shimmer and the per-cell material: anything
/// costing a render pass per visible cell has to earn it, and decoration never does.
struct ArtworkCardShadowModifier: ViewModifier {
    let cornerRadius: CGFloat
    var opacity: Double = 0.14
    var radius: CGFloat = 8
    var offsetY: CGFloat = 4

    func body(content: Content) -> some View {
        content
            .background {
                // The shape has to be opaque for its shadow to match the card's, and it is filled
                // with the same ground the artwork itself uses rather than plain black: a card
                // whose image has not arrived is not fully opaque, and this is the colour its own
                // placeholder gradient resolves to, so the corner it lets through is unchanged.
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(OpenNOWPalette.imagePlaceholder)
                    .shadow(color: .black.opacity(opacity), radius: radius, y: offsetY)
            }
    }
}

extension View {
    func artworkCardShadow(
        cornerRadius: CGFloat,
        opacity: Double = 0.14,
        radius: CGFloat = 8,
        offsetY: CGFloat = 4
    ) -> some View {
        modifier(
            ArtworkCardShadowModifier(
                cornerRadius: cornerRadius,
                opacity: opacity,
                radius: radius,
                offsetY: offsetY
            )
        )
    }
}

struct GlassCardModifier: ViewModifier {
    let cornerRadius: CGFloat

    @ViewBuilder
    func body(content: Content) -> some View {
        if #available(iOS 26, *) {
            content
                .glassEffect(.regular, in: .rect(cornerRadius: cornerRadius))
        } else {
            content
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                        .stroke(OpenNOWPalette.hairline, lineWidth: 1)
                )
                .shadow(color: .black.opacity(0.10), radius: 8, y: 4)
        }
    }
}

private struct AdaptiveGlassButtonModifier: ViewModifier {
    let prominent: Bool

    @ViewBuilder
    func body(content: Content) -> some View {
        if #available(iOS 26, *) {
            if prominent {
                content.buttonStyle(.glassProminent)
            } else {
                content.buttonStyle(.glass)
            }
        } else if prominent {
            content.buttonStyle(.borderedProminent)
        } else {
            content.buttonStyle(.bordered)
        }
    }
}

extension View {
    func adaptiveGlassButton(prominent: Bool = false) -> some View {
        modifier(AdaptiveGlassButtonModifier(prominent: prominent))
    }
}

// MARK: - NvisNOW Product Design Components

/// Centralizes storefront & metadata sanitization so raw backend values ("Unknown", "None",
/// "AUTO", "NULL", "N/A") never leak onto cards, chips, or detail headers.
enum NvisStoreFormatter {
    private static let hiddenTokens: Set<String> = [
        "", "UNKNOWN", "NONE", "AUTO", "NULL", "NIL", "N/A", "NA", "UNDEFINED", "OTHER"
    ]

    static func isMeaningful(_ raw: String?) -> Bool {
        guard let raw else { return false }
        let normalized = normalizeGameStore(raw)
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard !hiddenTokens.contains(normalized) else { return false }
        let display = gameStoreDisplayName(raw)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .uppercased()
        return !hiddenTokens.contains(display)
    }

    static func displayName(_ raw: String?) -> String? {
        guard isMeaningful(raw), let raw else { return nil }
        let parts = raw
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { isMeaningful($0) }
        guard !parts.isEmpty else { return nil }
        let formatted = gameStoreDisplayName(parts.joined(separator: ","))
            .trimmingCharacters(in: .whitespacesAndNewlines)
        return hiddenTokens.contains(formatted.uppercased()) ? nil : formatted
    }

    static func cleanStores(_ rawStores: [String]) -> [String] {
        var seen = Set<String>()
        return rawStores.filter { raw in
            guard isMeaningful(raw) else { return false }
            return seen.insert(normalizeGameStore(raw)).inserted
        }
    }

    static func cleanSubtitle(stores: [String], genre: String? = nil, limit: Int = 2) -> String {
        let names = cleanStores(stores)
            .compactMap { displayName($0) }
            .prefix(limit)
        if !names.isEmpty {
            return names.joined(separator: " · ")
        }
        if let genre = genre?.trimmingCharacters(in: .whitespacesAndNewlines),
           !genre.isEmpty,
           genre.caseInsensitiveCompare("Cloud Game") != .orderedSame,
           isMeaningful(genre) {
            return genre
        }
        return ""
    }

    static func cleanTier(_ raw: String?) -> String? {
        guard let raw = raw?.trimmingCharacters(in: .whitespacesAndNewlines), !raw.isEmpty else {
            return nil
        }
        return raw.uppercased()
    }
}

/// Crisp membership tier pill used on account rows & the home status badge.
struct NvisTierBadge: View {
    let tier: String
    @Environment(\.openNowAccent) private var accent

    private var isPaidTier: Bool {
        let upper = tier.uppercased()
        return upper.contains("ULTIMATE") || upper.contains("PRIORITY") || upper.contains("PERFORMANCE")
    }

    var body: some View {
        Text(tier.uppercased())
            .font(.system(size: 10, weight: .bold))
            .tracking(0.6)
            .foregroundStyle(isPaidTier ? accent.onAccent : OpenNOWPalette.textMuted)
            .padding(.horizontal, 7)
            .padding(.vertical, 3)
            .background(
                isPaidTier ? accent.color : OpenNOWPalette.surfaceInset,
                in: Capsule()
            )
            .overlay {
                if !isPaidTier {
                    Capsule().strokeBorder(OpenNOWPalette.hairline, lineWidth: 1)
                }
            }
            .accessibilityLabel(tier)
    }
}

/// Clean typographic section header with optional trailing caption or control.
struct NvisSectionHeader<Trailing: View>: View {
    let title: LocalizedStringKey
    var caption: String? = nil
    @ViewBuilder let trailing: () -> Trailing

    init(_ title: LocalizedStringKey, caption: String? = nil, @ViewBuilder trailing: @escaping () -> Trailing) {
        self.title = title
        self.caption = caption
        self.trailing = trailing
    }

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: OpenNOWSpacing.sm) {
            Text(title)
                .font(.title3.weight(.bold))
                .foregroundStyle(OpenNOWPalette.textPrimary)
                .accessibilityAddTraits(.isHeader)

            if let caption, !caption.isEmpty {
                Text(caption)
                    .font(.caption.weight(.medium))
                    .foregroundStyle(OpenNOWPalette.textFaint)
                    .monospacedDigit()
            }

            Spacer(minLength: OpenNOWSpacing.sm)

            trailing()
        }
    }
}

extension NvisSectionHeader where Trailing == EmptyView {
    init(_ title: LocalizedStringKey, caption: String? = nil) {
        self.init(title, caption: caption) { EmptyView() }
    }
}

/// Four-bar network latency signal indicator for server selection rows.
struct NvisSignalBars: View {
    let pingMs: Int?
    let isMeasuring: Bool
    @Environment(\.openNowAccent) private var accent

    private var activeBars: Int {
        guard let pingMs else { return 0 }
        if pingMs < 40 { return 4 }
        if pingMs < 75 { return 3 }
        if pingMs < 130 { return 2 }
        return 1
    }

    private var barColor: Color {
        guard let pingMs else { return OpenNOWPalette.textFaint.opacity(0.4) }
        switch StreamQuality.serverPing(pingMs) {
        case .good: return accent.color
        case .fair: return OpenNOWPalette.statusFair
        case .poor: return OpenNOWPalette.statusPoor
        }
    }

    var body: some View {
        HStack(alignment: .bottom, spacing: 2) {
            ForEach(1...4, id: \.self) { index in
                RoundedRectangle(cornerRadius: 1, style: .continuous)
                    .fill(index <= activeBars && !isMeasuring ? barColor : OpenNOWPalette.textFaint.opacity(0.28))
                    .frame(width: 3, height: CGFloat(4.0 + Double(index) * 2.5))
            }
        }
        .frame(height: 14, alignment: .bottom)
        .accessibilityHidden(true)
    }
}

/// Minimal pill chip for quick filters in Catalog & Library.
struct NvisFilterPill: View {
    let title: String
    let isSelected: Bool
    var systemImage: String? = nil
    let action: () -> Void
    @Environment(\.openNowAccent) private var accent

    var body: some View {
        Button {
            Haptics.light()
            action()
        } label: {
            HStack(spacing: 5) {
                if let systemImage {
                    Image(systemName: systemImage)
                        .font(.caption.weight(.semibold))
                }
                Text(title)
                    .font(.subheadline.weight(.medium))
                    .lineLimit(1)
            }
            .foregroundStyle(isSelected ? accent.onAccent : OpenNOWPalette.textPrimary)
            .padding(.horizontal, 13)
            .padding(.vertical, 8)
            .background(
                isSelected ? accent.color : OpenNOWPalette.surfaceRaised,
                in: Capsule()
            )
            .overlay {
                if !isSelected {
                    Capsule().strokeBorder(OpenNOWPalette.hairline, lineWidth: 1)
                }
            }
            .frame(minHeight: 36)
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

/// Clean flat button styles for primary and secondary CTAs across sheets & overlays.
struct NvisPrimaryButtonStyle: ButtonStyle {
    @Environment(\.openNowAccent) private var accent
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline.weight(.semibold))
            .foregroundStyle(isEnabled ? accent.onAccent : OpenNOWPalette.textFaint)
            .frame(minHeight: 50)
            .padding(.horizontal, 18)
            .background(
                isEnabled
                    ? accent.color.opacity(configuration.isPressed ? 0.84 : 1)
                    : OpenNOWPalette.surfaceInset,
                in: RoundedRectangle(cornerRadius: 14, style: .continuous)
            )
            .scaleEffect(configuration.isPressed ? 0.985 : 1)
            .animation(OpenNOWMotion.fast, value: configuration.isPressed)
    }
}

struct NvisSecondaryButtonStyle: ButtonStyle {
    var destructive: Bool = false

    func makeBody(configuration: Configuration) -> some View {
        let fg: Color = destructive ? OpenNOWPalette.statusPoor : OpenNOWPalette.textPrimary
        let bg: Color = destructive
            ? OpenNOWPalette.errorContainer.opacity(configuration.isPressed ? 0.95 : 0.72)
            : OpenNOWPalette.surfaceInset.opacity(configuration.isPressed ? 0.85 : 1)
        let stroke: Color = destructive
            ? OpenNOWPalette.statusPoor.opacity(0.28)
            : OpenNOWPalette.hairline

        return configuration.label
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(fg)
            .frame(minHeight: 46)
            .padding(.horizontal, 14)
            .background(bg, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .strokeBorder(stroke, lineWidth: 1)
            }
            .scaleEffect(configuration.isPressed ? 0.985 : 1)
            .animation(OpenNOWMotion.fast, value: configuration.isPressed)
    }
}

/// Thin progress bar driven by `QueueTrendEstimator.progress()` — hidden when nil so we never
/// fabricate fake completion percentages.
struct NvisQueueProgressBar: View {
    let progress: Double
    @Environment(\.openNowAccent) private var accent

    var body: some View {
        GeometryReader { proxy in
            let clamped = min(max(progress, 0), 1)
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(OpenNOWPalette.surfaceInset)
                Capsule()
                    .fill(accent.color)
                    .frame(width: max(6, proxy.size.width * CGFloat(clamped)))
                    .animation(OpenNOWMotion.standard, value: clamped)
            }
        }
        .frame(height: 4)
        .accessibilityLabel("Queue progress")
        .accessibilityValue("\(Int((min(max(progress, 0), 1) * 100).rounded()))%")
    }
}
