import AudioToolbox
import AVFoundation
import Foundation

#if os(iOS) && canImport(WebRTC)
@preconcurrency import WebRTC

final class NativeStreamMutedAudioDevice: NSObject, RTCAudioDevice {
    private weak var delegate: RTCAudioDeviceDelegate?
    private var initialized = false
    private var playoutInitialized = false
    private var recordingInitialized = false
    private var playing = false
    private var recording = false

    var deviceInputSampleRate: Double { 48_000 }
    var inputIOBufferDuration: TimeInterval { 0.01 }
    var inputNumberOfChannels: Int { 1 }
    var inputLatency: TimeInterval { 0 }
    var deviceOutputSampleRate: Double { 48_000 }
    var outputIOBufferDuration: TimeInterval { 0.01 }
    var outputNumberOfChannels: Int { 2 }
    var outputLatency: TimeInterval { 0 }
    var isInitialized: Bool { initialized }
    var isPlayoutInitialized: Bool { playoutInitialized }
    var isPlaying: Bool { playing }
    var isRecordingInitialized: Bool { recordingInitialized }
    var isRecording: Bool { recording }

    func initialize(with delegate: RTCAudioDeviceDelegate) -> Bool {
        self.delegate = delegate
        initialized = true
        return true
    }

    func terminateDevice() -> Bool {
        recording = false
        playing = false
        recordingInitialized = false
        playoutInitialized = false
        initialized = false
        delegate = nil
        return true
    }

    func initializePlayout() -> Bool {
        playoutInitialized = true
        return true
    }

    func startPlayout() -> Bool {
        playoutInitialized = true
        playing = true
        return true
    }

    func stopPlayout() -> Bool {
        playing = false
        return true
    }

    func initializeRecording() -> Bool {
        recordingInitialized = true
        return true
    }

    func startRecording() -> Bool {
        recordingInitialized = true
        recording = true
        return true
    }

    func stopRecording() -> Bool {
        recording = false
        return true
    }
}

/// Output-only WebRTC audio for game streaming.
///
/// WebRTC's built-in iOS device is a VoiceProcessingIO unit and therefore makes iOS treat remote
/// game audio like a call even when the app never publishes a microphone track. This device pulls
/// the same decoded PCM from WebRTC into an `AVAudioEngine` source node while owning a normal
/// playback-category audio session. It never opens an input node or asks for microphone access.
final class NativeStreamPlaybackAudioDevice: NSObject, RTCAudioDevice {
    // Retain the callback bridge for the full custom-device lifecycle, matching WebRTC's reference
    // implementation. The output render block cannot pull decoded PCM after this bridge is gone.
    private var delegate: RTCAudioDeviceDelegate?
    private var engine: AVAudioEngine?
    private var sourceNode: AVAudioSourceNode?
    private var eqNode: AVAudioUnitEQ?
    private var dynamicsNode: AVAudioUnitEffect?
    private var dspAttached = false
    private var initialized = false
    private var playoutInitialized = false
    private var recordingInitialized = false
    private var playoutRequested = false
    private var recordingRequested = false
    private var playbackEnabled: Bool
    private var dspSilent = false
    private var dspBoost: Float = 1.0
    private var dspEqMode: String = "flat"
    private var dspCompressor = false
    private var outputSampleRate = 48_000.0
    private var outputChannelCount = 2
    private let onEvent: @Sendable (String) -> Void

    private var needsDspNodes: Bool {
        dspBoost > 1.01 || dspEqMode != "flat" || dspCompressor
    }

    init(
        playbackEnabled: Bool,
        onEvent: @escaping @Sendable (String) -> Void = { _ in }
    ) {
        self.playbackEnabled = playbackEnabled
        self.onEvent = onEvent
        super.init()
    }

    var deviceInputSampleRate: Double { 48_000 }
    var inputIOBufferDuration: TimeInterval { 0.01 }
    var inputNumberOfChannels: Int { 1 }
    var inputLatency: TimeInterval { 0 }
    var deviceOutputSampleRate: Double { outputSampleRate }
    var outputIOBufferDuration: TimeInterval {
        let duration = AVAudioSession.sharedInstance().ioBufferDuration
        return duration > 0 ? duration : 0.01
    }
    var outputNumberOfChannels: Int { outputChannelCount }
    var outputLatency: TimeInterval { AVAudioSession.sharedInstance().outputLatency }
    var isInitialized: Bool { initialized }
    var isPlayoutInitialized: Bool { playoutInitialized }
    var isPlaying: Bool { playoutRequested }
    var isRecordingInitialized: Bool { recordingInitialized }
    var isRecording: Bool { recordingRequested }

    func initialize(with delegate: RTCAudioDeviceDelegate) -> Bool {
        guard self.delegate == nil else { return false }
        self.delegate = delegate
        initialized = true
        onEvent("Media audio device initialized")
        return true
    }

    func terminateDevice() -> Bool {
        stopEngine(deactivateSession: true)
        recordingRequested = false
        playoutRequested = false
        recordingInitialized = false
        playoutInitialized = false
        initialized = false
        delegate = nil
        return true
    }

    func initializePlayout() -> Bool {
        guard initialized else { return false }
        playoutInitialized = true
        return true
    }

    func startPlayout() -> Bool {
        guard initialized else { return false }
        playoutInitialized = true
        playoutRequested = true
        guard playbackEnabled else { return true }
        let started = startEngine()
        onEvent("Media audio playout requested started=\(started)")
        return started
    }

    func stopPlayout() -> Bool {
        playoutRequested = false
        stopEngine(deactivateSession: true)
        return true
    }

    // OpenNOW never publishes an upstream audio track. Satisfy the ADM lifecycle without opening
    // AVAudioEngine's input node, so an unexpected WebRTC recording request remains silent.
    func initializeRecording() -> Bool {
        recordingInitialized = true
        return true
    }

    func startRecording() -> Bool {
        recordingInitialized = true
        recordingRequested = true
        return true
    }

    func stopRecording() -> Bool {
        recordingRequested = false
        return true
    }

    /// May be called from the main actor. Marshal engine changes onto WebRTC's ADM thread once the
    /// device has been initialized so the render callback and lifecycle cannot race each other.
    func setPlaybackEnabled(_ enabled: Bool) {
        guard let delegate else {
            playbackEnabled = enabled
            return
        }
        delegate.dispatchAsync { [weak self] in
            guard let self else { return }
            self.playbackEnabled = enabled
            if enabled, self.playoutRequested {
                _ = self.startEngine()
                self.updateOutputGainAndSession()
            } else if !enabled {
                self.stopEngine(deactivateSession: true)
            }
        }
    }

    /// Configures real-time stream audio DSP (silent mute, gain boost 1.0–2.5x, 5-band EQ, anti-clip limiter).
    /// When `boost <= 1.01`, `eq == "flat"`, and `!compressor`, DSP nodes stay detached (zero DSP CPU).
    func applyAudioDsp(silent: Bool, boost: Float, eq: String, compressor: Bool) {
        let clampedBoost = max(1.0, min(2.5, boost.isFinite ? boost : 1.0))
        let normalizedEq: String = ["flat", "voice", "bass", "crisp"].contains(eq) ? eq : "flat"
        guard let delegate else {
            dspSilent = silent
            dspBoost = clampedBoost
            dspEqMode = normalizedEq
            dspCompressor = compressor
            return
        }
        delegate.dispatchAsync { [weak self] in
            guard let self else { return }
            let prevSilent = self.dspSilent
            let wasNeeded = self.needsDspNodes
            self.dspSilent = silent
            self.dspBoost = clampedBoost
            self.dspEqMode = normalizedEq
            self.dspCompressor = compressor
            if self.engine?.isRunning == true {
                if wasNeeded != self.needsDspNodes {
                    self.stopEngine(deactivateSession: false)
                    if self.playbackEnabled, self.playoutRequested {
                        _ = self.startEngine()
                    }
                } else {
                    self.configureDspParameters()
                    self.updateOutputGainAndSession(updateSessionCategory: prevSilent != silent)
                }
            } else if prevSilent != silent && self.playbackEnabled && self.playoutRequested {
                self.updateOutputGainAndSession(updateSessionCategory: true)
            }
        }
    }

    func recoverAudioOutput() {
        guard let delegate else { return }
        delegate.dispatchAsync { [weak self, weak delegate] in
            guard let self, let delegate else { return }
            delegate.notifyAudioOutputInterrupted()
            self.stopEngine(deactivateSession: false)
            if self.playbackEnabled, self.playoutRequested {
                _ = self.startEngine()
            }
        }
    }

    private func startEngine() -> Bool {
        if engine?.isRunning == true { return true }
        guard let delegate else { return false }

        stopEngine(deactivateSession: false)
        let session = AVAudioSession.sharedInstance()
        do {
            let options: AVAudioSession.CategoryOptions = dspSilent
                ? [.mixWithOthers]
                : NativeStreamAudioSessionPolicy.options(enableMic: false)
            try session.setCategory(
                NativeStreamAudioSessionPolicy.category(enableMic: false),
                mode: NativeStreamAudioSessionPolicy.mode(enableMic: false),
                options: options
            )
            try? session.setPreferredSampleRate(48_000)
            try? session.setPreferredIOBufferDuration(0.01)
            if session.maximumOutputNumberOfChannels >= 2 {
                try? session.setPreferredOutputNumberOfChannels(2)
            }
            try session.setActive(true)
        } catch {
            onEvent("Media audio session failed: \(error.localizedDescription)")
            return false
        }

        let engine = AVAudioEngine()
        let hardwareFormat = engine.outputNode.outputFormat(forBus: 0)
        guard hardwareFormat.sampleRate > 0, hardwareFormat.channelCount > 0 else {
            onEvent("Media audio output has no active hardware format")
            return false
        }
        outputSampleRate = hardwareFormat.sampleRate
        outputChannelCount = Int(hardwareFormat.channelCount)
        guard let renderFormat = AVAudioFormat(
            commonFormat: .pcmFormatInt16,
            sampleRate: outputSampleRate,
            channels: AVAudioChannelCount(outputChannelCount),
            interleaved: true
        ) else {
            onEvent("Media audio output could not create WebRTC PCM format")
            return false
        }

        let sourceNode = AVAudioSourceNode(format: renderFormat) {
            [weak delegate] isSilence, timestamp, frameCount, outputData in
            guard let delegate else {
                let buffers = UnsafeMutableAudioBufferListPointer(outputData)
                for buffer in buffers {
                    guard let data = buffer.mData else { continue }
                    memset(data, 0, Int(buffer.mDataByteSize))
                }
                isSilence.pointee = true
                return noErr
            }
            var actionFlags = AudioUnitRenderActionFlags()
            let status = delegate.getPlayoutData(
                &actionFlags,
                timestamp,
                0,
                frameCount,
                outputData
            )
            isSilence.pointee = ObjCBool(
                actionFlags.contains(.unitRenderAction_OutputIsSilence)
            )
            return status
        }
        engine.attach(sourceNode)
        // AVAudioEngine's output graph must use the route's native format. The source node still
        // asks WebRTC for interleaved Int16 PCM, while the engine performs the conversion into the
        // hardware format. Only insert EQ/Dynamics nodes when DSP is actively requested so default
        // playback costs zero DSP CPU.
        engine.connect(engine.mainMixerNode, to: engine.outputNode, format: hardwareFormat)
        if needsDspNodes {
            let eq = AVAudioUnitEQ(numberOfBands: 4)
            let dynDesc = AudioComponentDescription(
                componentType: kAudioUnitType_Effect,
                componentSubType: kAudioUnitSubType_DynamicsProcessor,
                componentManufacturer: kAudioUnitManufacturer_Apple,
                componentFlags: 0,
                componentFlagsMask: 0
            )
            let dyn = AVAudioUnitEffect(audioComponentDescription: dynDesc)
            engine.attach(eq)
            engine.attach(dyn)
            engine.connect(sourceNode, to: eq, format: hardwareFormat)
            engine.connect(eq, to: dyn, format: hardwareFormat)
            engine.connect(dyn, to: engine.mainMixerNode, format: hardwareFormat)
            eqNode = eq
            dynamicsNode = dyn
            dspAttached = true
            configureDspParameters()
        } else {
            engine.connect(sourceNode, to: engine.mainMixerNode, format: hardwareFormat)
            eqNode = nil
            dynamicsNode = nil
            dspAttached = false
        }
        engine.mainMixerNode.outputVolume = dspSilent ? 0.0 : dspBoost
        engine.prepare()
        // The device properties now reflect the active route. WebRTC must see those values before
        // the source node begins requesting PCM, especially when A2DP changes 48 kHz stereo to a
        // different hardware rate.
        delegate.notifyAudioOutputParametersChange()
        do {
            try engine.start()
        } catch {
            if let eq = eqNode { engine.detach(eq) }
            if let dyn = dynamicsNode { engine.detach(dyn) }
            eqNode = nil
            dynamicsNode = nil
            dspAttached = false
            engine.detach(sourceNode)
            onEvent("Media audio engine failed: \(error.localizedDescription)")
            return false
        }
        self.engine = engine
        self.sourceNode = sourceNode
        onEvent(
            "Media audio output started sampleRate=\(Int(outputSampleRate)) "
                + "channels=\(outputChannelCount) dsp=\(dspAttached) route=\(session.currentRoute.outputs.map(\.portType.rawValue).joined(separator: ","))"
        )
        return true
    }

    private func configureDspParameters() {
        guard dspAttached else { return }
        if let eq = eqNode, eq.bands.count >= 4 {
            eq.globalGain = 0
            // 4-band parametric curve: low shelf, low-mid, presence, air
            let specs: [(AVAudioUnitEQFilterType, Float, Float, Float)]
            switch dspEqMode {
            case "voice":
                specs = [
                    (.lowShelf, 140, 0.7, -3.5),
                    (.parametric, 1200, 1.1, 4.0),
                    (.parametric, 3200, 1.0, 5.0),
                    (.highShelf, 8500, 0.7, -1.5)
                ]
            case "bass":
                specs = [
                    (.lowShelf, 110, 0.8, 6.5),
                    (.parametric, 320, 1.0, 2.0),
                    (.parametric, 2400, 1.2, -1.5),
                    (.highShelf, 9000, 0.7, 0.5)
                ]
            case "crisp":
                specs = [
                    (.lowShelf, 120, 0.8, 1.5),
                    (.parametric, 900, 1.0, -1.0),
                    (.parametric, 4200, 1.0, 4.5),
                    (.highShelf, 10000, 0.7, 5.0)
                ]
            default:
                specs = [
                    (.lowShelf, 120, 0.7, 0),
                    (.parametric, 1000, 1.0, 0),
                    (.parametric, 3500, 1.0, 0),
                    (.highShelf, 9000, 0.7, 0)
                ]
            }
            for (idx, spec) in specs.enumerated() {
                let b = eq.bands[idx]
                b.filterType = spec.0
                b.frequency = spec.1
                b.bandwidth = spec.2
                b.gain = spec.3
                b.bypass = (dspEqMode == "flat")
            }
            eq.bypass = (dspEqMode == "flat")
        }
        if let dyn = dynamicsNode {
            let active = dspCompressor || dspBoost > 1.08
            dyn.bypass = !active
            let threshold: AudioUnitParameterValue = dspBoost > 1.4 ? -8.0 : -4.0
            let headRoom: AudioUnitParameterValue = 3.0
            let expansionRatio: AudioUnitParameterValue = 1.0
            let attackTime: AudioUnitParameterValue = 0.004
            let releaseTime: AudioUnitParameterValue = 0.08
            AudioUnitSetParameter(dyn.audioUnit, kDynamicsProcessorParam_Threshold, kAudioUnitScope_Global, 0, threshold, 0)
            AudioUnitSetParameter(dyn.audioUnit, kDynamicsProcessorParam_HeadRoom, kAudioUnitScope_Global, 0, headRoom, 0)
            AudioUnitSetParameter(dyn.audioUnit, kDynamicsProcessorParam_ExpansionRatio, kAudioUnitScope_Global, 0, expansionRatio, 0)
            AudioUnitSetParameter(dyn.audioUnit, kDynamicsProcessorParam_AttackTime, kAudioUnitScope_Global, 0, attackTime, 0)
            AudioUnitSetParameter(dyn.audioUnit, kDynamicsProcessorParam_ReleaseTime, kAudioUnitScope_Global, 0, releaseTime, 0)
        }
    }

    private func updateOutputGainAndSession(updateSessionCategory: Bool = false) {
        engine?.mainMixerNode.outputVolume = dspSilent ? 0.0 : dspBoost
        guard updateSessionCategory else { return }
        let session = AVAudioSession.sharedInstance()
        let options: AVAudioSession.CategoryOptions = dspSilent
            ? [.mixWithOthers]
            : NativeStreamAudioSessionPolicy.options(enableMic: false)
        try? session.setCategory(
            NativeStreamAudioSessionPolicy.category(enableMic: false),
            mode: NativeStreamAudioSessionPolicy.mode(enableMic: false),
            options: options
        )
        try? session.setActive(true)
    }

    private func stopEngine(deactivateSession: Bool) {
        engine?.stop()
        if let engine {
            if let sourceNode {
                engine.disconnectNodeOutput(sourceNode)
                engine.detach(sourceNode)
            }
            if let eq = eqNode {
                engine.disconnectNodeOutput(eq)
                engine.detach(eq)
            }
            if let dyn = dynamicsNode {
                engine.disconnectNodeOutput(dyn)
                engine.detach(dyn)
            }
        }
        sourceNode = nil
        eqNode = nil
        dynamicsNode = nil
        dspAttached = false
        engine = nil
        guard deactivateSession else { return }
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }
}
#endif
