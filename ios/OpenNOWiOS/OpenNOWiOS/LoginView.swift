import AuthenticationServices
import CoreImage.CIFilterBuiltins
import SwiftUI

struct LoginView: View {
    @EnvironmentObject private var store: OpenNOWStore
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var signInTask: Task<Void, Never>?
    @State private var showingProviderChooser = false
    private static let qrContext = CIContext()

    var body: some View {
        NavigationStack {
            ZStack {
                OpenNOWPalette.surfaceBase.ignoresSafeArea()

                ScrollView {
                    VStack(spacing: 32) {
                        Spacer(minLength: 48)

                        // Centered brand lockup
                        VStack(spacing: 12) {
                            BrandLogoView(size: 72)
                                .accessibilityHidden(true)
                            Text("NvisNOW")
                                .font(.largeTitle.weight(.bold))
                                .tracking(-0.4)
                                .foregroundStyle(OpenNOWPalette.textPrimary)
                            Text("Cloud gaming on iOS")
                                .font(.subheadline)
                                .foregroundStyle(OpenNOWPalette.textMuted)
                        }

                        if let error = store.authError {
                            HStack(spacing: 10) {
                                Image(systemName: "exclamationmark.triangle.fill")
                                    .foregroundStyle(OpenNOWPalette.statusPoor)
                                Text(error)
                                    .font(.footnote)
                                    .foregroundStyle(OpenNOWPalette.onErrorContainer)
                                    .multilineTextAlignment(.leading)
                                Spacer(minLength: 0)
                            }
                            .padding(14)
                            .background(OpenNOWPalette.errorContainer, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                            .overlay {
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .strokeBorder(OpenNOWPalette.statusPoor.opacity(0.25), lineWidth: 1)
                            }
                        }

                        if let prompt = store.deviceLoginPrompt {
                            VStack(spacing: 18) {
                                Text("Finish sign-in")
                                    .font(.headline.weight(.semibold))
                                    .foregroundStyle(OpenNOWPalette.textPrimary)

                                ViewThatFits(in: .horizontal) {
                                    if !dynamicTypeSize.isAccessibilitySize {
                                        HStack(alignment: .center, spacing: 20) {
                                            qrImage(for: prompt).frame(width: 156, height: 156)
                                            codeInstructions(prompt)
                                        }
                                    }
                                    VStack(spacing: 16) {
                                        qrImage(for: prompt).frame(width: 168, height: 168)
                                        codeInstructions(prompt)
                                    }
                                }

                                signInProgress(fallback: "Waiting for approval")

                                Button("Cancel", role: .cancel) {
                                    signInTask?.cancel()
                                }
                                .buttonStyle(NvisSecondaryButtonStyle())
                            }
                            .padding(20)
                            .frame(maxWidth: .infinity)
                            .background(OpenNOWPalette.surfaceRaised, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                            .overlay {
                                RoundedRectangle(cornerRadius: 18, style: .continuous)
                                    .strokeBorder(OpenNOWPalette.hairline, lineWidth: 1)
                            }
                        } else {
                            loginActionStack
                        }

                        Spacer(minLength: 24)
                    }
                    .padding(.horizontal, 24)
                    .frame(maxWidth: 440)
                    .frame(maxWidth: .infinity)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
            .sheet(isPresented: $showingProviderChooser) {
                ProviderChooserSheet(
                    selectedProviderId: store.settings.selectedProviderIdpId,
                    onContinue: { provider in store.selectProvider(provider) }
                )
                .environmentObject(store)
            }
        }
    }

    private var loginActionStack: some View {
        VStack(spacing: 12) {
            #if os(tvOS)
            if !store.tvAuthLogs.isEmpty {
                DisclosureGroup("Authentication Log") {
                    ForEach(Array(store.tvAuthLogs.enumerated()), id: \.offset) { _, line in
                        Text(line)
                            .font(.footnote.monospaced())
                            .foregroundStyle(.secondary)
                    }
                }
            }
            #else
            if !store.supportsNativeOAuth {
                Label("Sign in is unavailable in this build.", systemImage: "lock.slash")
                    .font(.footnote)
                    .foregroundStyle(OpenNOWPalette.textMuted)
            }
            #endif

            if store.isAuthenticating {
                signInProgress(fallback: "Connecting")
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .background(OpenNOWPalette.surfaceRaised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(OpenNOWPalette.hairline, lineWidth: 1)
                    }
            } else {
                Button(action: handleSignIn) {
                    Label("Sign In with \(selectedProviderName)",
                          systemImage: store.supportsNativeOAuth ? "arrow.right.circle.fill" : "lock.slash")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(NvisPrimaryButtonStyle())
                .disabled(!store.supportsNativeOAuth)
            }

            if (selectedProvider?.code ?? "NVIDIA").uppercased() == "NVIDIA" {
                Button {
                    Haptics.medium()
                    signInTask?.cancel()
                    signInTask = Task { await store.signInWithCode() }
                } label: {
                    Label("Sign In with a QR Code", systemImage: "qrcode")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(NvisSecondaryButtonStyle())
                .disabled(store.isAuthenticating)
            }

            Button {
                Haptics.light()
                showingProviderChooser = true
            } label: {
                HStack(spacing: 6) {
                    Text("Provider")
                        .foregroundStyle(OpenNOWPalette.textFaint)
                    Text(selectedProviderName)
                        .fontWeight(.semibold)
                        .foregroundStyle(OpenNOWPalette.textPrimary)
                    Image(systemName: "chevron.down")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(OpenNOWPalette.textFaint)
                }
                .font(.footnote)
                .padding(.horizontal, 14)
                .padding(.vertical, 9)
                .background(OpenNOWPalette.surfaceRaised, in: Capsule())
                .overlay {
                    Capsule().strokeBorder(OpenNOWPalette.hairline, lineWidth: 1)
                }
            }
            .buttonStyle(.plain)
            .disabled(store.isAuthenticating)
            .padding(.top, 8)
            .accessibilityLabel("Choose Provider")
            .accessibilityValue(selectedProviderName)
        }
    }

    private func handleSignIn() {
        Haptics.medium()
        signInTask?.cancel()
        signInTask = Task { await store.signIn() }
    }

    private var selectedProvider: LoginProvider? {
        store.providers.first(where: { $0.idpId == store.settings.selectedProviderIdpId })
    }

    private var selectedProviderName: String {
        selectedProvider?.displayName ?? "NVIDIA"
    }

    private func signInProgress(fallback: String.LocalizationValue) -> some View {
        HStack(spacing: 10) {
            ProgressView()
                .accessibilityHidden(true)
            Text(store.authenticationPhase ?? String(localized: fallback))
                .foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .combine)
    }

    private func codeInstructions(_ prompt: DeviceLoginPrompt) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Scan or enter this code.")
                .font(.subheadline).foregroundStyle(.secondary)
            Text(prompt.userCode)
                .font(.title.monospaced().bold())
                .textSelection(.enabled)
                .accessibilityLabel("Sign-in code")
                .accessibilityValue(Text(prompt.userCode).speechSpellsOutCharacters())
            Link(destination: prompt.verificationURL) {
                Label("Open NVIDIA sign-in", systemImage: "arrow.up.right.square")
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func qrImage(for prompt: DeviceLoginPrompt) -> some View {
        Group {
            if let image = makeQRCode(prompt.verificationURL.absoluteString) {
                Image(uiImage: image).interpolation(.none).resizable().scaledToFit()
            } else {
                Image(systemName: "qrcode").resizable().scaledToFit()
            }
        }
        .padding(12)
        .background(.white, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .accessibilityLabel("QR code for NVIDIA sign-in")
    }

    private func makeQRCode(_ value: String) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(value.utf8)
        filter.correctionLevel = "M"
        guard let output = filter.outputImage,
              let image = Self.qrContext.createCGImage(output, from: output.extent) else { return nil }
        return UIImage(cgImage: image)
    }
}

struct ProviderChooserSheet: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var store: OpenNOWStore
    let confirmationTitle: LocalizedStringKey
    let onContinue: (LoginProvider) -> Void
    @State private var choiceId: String

    init(selectedProviderId: String, confirmationTitle: LocalizedStringKey = "Done",
         onContinue: @escaping (LoginProvider) -> Void) {
        _choiceId = State(initialValue: selectedProviderId)
        self.confirmationTitle = confirmationTitle
        self.onContinue = onContinue
    }

    private var selectedChoice: LoginProvider? {
        store.providers.first { $0.idpId == choiceId }
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(store.providers) { provider in
                        let isSelected = choiceId == provider.idpId
                        Button {
                            choiceId = provider.idpId
                        } label: {
                            HStack {
                                Text(provider.displayName)
                                    .foregroundStyle(.primary)
                                Spacer()
                                if isSelected {
                                    Image(systemName: "checkmark.circle.fill")
                                        .foregroundStyle(.tint)
                                        .accessibilityHidden(true)
                                }
                            }
                        }
                        .accessibilityAddTraits(isSelected ? .isSelected : [])
                    }
                }
                if store.isRefreshingProviders {
                    Section { ProgressView("Refreshing providers…") }
                } else if store.providerRefreshFailed {
                    Section {
                        Text("Couldn’t refresh providers.")
                            .foregroundStyle(.secondary)
                        Button("Retry") { Task { await store.refreshProviders() } }
                    }
                }
            }
            .navigationTitle("Choose Provider")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(confirmationTitle) {
                        guard let provider = selectedChoice else { return }
                        onContinue(provider)
                        dismiss()
                    }
                    .disabled(selectedChoice == nil)
                }
            }
            .task { await store.refreshProviders() }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }
}

#Preview {
    LoginView()
        .environmentObject(OpenNOWStore())
}
