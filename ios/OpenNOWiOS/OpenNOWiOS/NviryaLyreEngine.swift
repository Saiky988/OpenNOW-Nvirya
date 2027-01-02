import Combine
import Foundation

// MARK: - Cloud Lyre Models

struct NviryaLyreNote: Equatable {
    let value: Int      // MIDI note (if isKeyIndex == false) or 0..20 key index
    let timeMs: Double
    let holdMs: Double
    let isKeyIndex: Bool
}

struct NviryaLyreSong: Identifiable, Equatable {
    let id: String
    var name: String
    var bpm: Int
    var durMs: Double
    var noteCount: Int
    var tag: String
    var updatedAt: Double
    var source: String // "cloud", "local", "builtin"
    var notes: [NviryaLyreNote]?
}

struct NviryaLyreEvent {
    let baseTimeMs: Double
    let strikeTimeMs: Double
    let keyIdx: Int
    let holdMs: Double
    let isSlip: Bool
}

struct NviryaHumanPreset {
    let id: String
    let label: String
    let jitter: Double
    let rubato: Double
    let spread: Double
    let twoThumb: Bool
    let slipMode: String
    let slipRate: Double
    let breath: Bool
    let drift: Double
}

// MARK: - Cloud Lyre Studio Engine (https://lyre.nvirya.com via native URLSession)

@MainActor
final class NviryaLyreEngine: ObservableObject {
    static let apiBase = "https://lyre.nvirya.com"
    static let keyLabels: [(String, String)] = [
        ("Q", "C5"), ("W", "D5"), ("E", "E5"), ("R", "F5"), ("T", "G5"), ("Y", "A5"), ("U", "B5"),
        ("A", "C4"), ("S", "D4"), ("D", "E4"), ("F", "F4"), ("G", "G4"), ("H", "A4"), ("J", "B4"),
        ("Z", "C3"), ("X", "D3"), ("C", "E3"), ("V", "F3"), ("B", "G3"), ("N", "A3"), ("M", "B3")
    ]
    static let humanPresets: [NviryaHumanPreset] = [
        .init(id: "pro", label: "Master Bard", jitter: 3.5, rubato: 2.2, spread: 6, twoThumb: false, slipMode: "off", slipRate: 0, breath: true, drift: 3.2),
        .init(id: "expressive", label: "Expressive Rubato", jitter: 5.5, rubato: 5.5, spread: 9, twoThumb: false, slipMode: "off", slipRate: 0, breath: true, drift: 4.0),
        .init(id: "casual", label: "Casual Co-op (2-Thumb)", jitter: 9.0, rubato: 3.8, spread: 11, twoThumb: true, slipMode: "grace", slipRate: 1.5, breath: true, drift: 5.0),
        .init(id: "learner", label: "Sight-Reading Learner", jitter: 14.5, rubato: 6.5, spread: 14, twoThumb: true, slipMode: "grace", slipRate: 4.2, breath: true, drift: 6.0),
        .init(id: "drunk", label: "Venti Drunk Bard", jitter: 19.0, rubato: 9.5, spread: 15, twoThumb: false, slipMode: "neighbor", slipRate: 5.5, breath: true, drift: 7.5),
        .init(id: "off", label: "Exact (0%)", jitter: 0, rubato: 0, spread: 4, twoThumb: false, slipMode: "off", slipRate: 0, breath: false, drift: 1.5)
    ]

    private static let semiToCol = [0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6]
    private static let semiToColUp = [0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6]
    private static let semiNatural = [0, -1, 1, -1, 2, 3, -1, 4, -1, 5, -1, 6]

    @Published var songs: [NviryaLyreSong] = []
    @Published var cloudLoaded = false
    @Published var syncing = false
    @Published var syncError: String?
    @Published var barOpen = false
    @Published var drawerOpen = false
    @Published var stealth = false
    @Published var calibratingGrid = false

    @Published var activeSongId: String?
    @Published var activeSongName: String = "Select Song"
    @Published var loadingSongId: String?
    @Published var playing = false
    @Published var paused = false
    @Published var elapsedMs: Double = 0
    @Published var totalDurMs: Double = 1000
    @Published var loopAMs: Double?
    @Published var loopBMs: Double?
    @Published var searchQuery: String = ""
    @Published var activeTag: String = "All"
    @Published var litKeys: Set<Int> = []
    @Published var slippedKeys: Set<Int> = []
    @Published var countdownSec: Int = 0

    private weak var store: NviryaToolkitStore?
    private var cloudSongs: [NviryaLyreSong] = []
    private var localSongs: [NviryaLyreSong] = []
    private var noteCache: [String: [NviryaLyreNote]] = [:]
    private var noteCacheOrder: [String] = []
    private var rawActiveSong: NviryaLyreSong?
    private var events: [NviryaLyreEvent] = []
    private var eventIndex = 0
    private var playbackTask: Task<Void, Never>?
    private var countdownTask: Task<Void, Never>?
    private var startMonotonic: Double = 0
    private var lastStruckPct: (Double, Double)?
    private var loadSeq = 0
    private var lastSyncStartedAt: Date?
    private var prefetchedNextId: String?
    private var pendingReleases: [(releaseMs: Double, slot: Int, x: Double, y: Double, keyIdx: Int)] = []

    init() {
        rebuildCatalog()
    }

    func attach(store: NviryaToolkitStore) {
        self.store = store
        rebuildCatalog()
    }

    func openBar(withDrawer: Bool = false) {
        barOpen = true
        stealth = false
        if withDrawer { drawerOpen = true }
        syncCloudIfNeeded()
    }

    func syncCloudIfNeeded() {
        if !cloudLoaded && !syncing {
            Task { await syncCloud(force: false, notify: false) }
        }
    }

    func syncCloud(force: Bool, notify: Bool) async {
        // Stall-recovery: allow restarting if a previous sync hung > 10s
        if syncing {
            if let started = lastSyncStartedAt, Date().timeIntervalSince(started) > 10.0 {
                syncing = false
                lastSyncStartedAt = nil
            } else {
                return
            }
        }
        syncing = true
        lastSyncStartedAt = Date()
        syncError = nil
        defer {
            syncing = false
            lastSyncStartedAt = nil
            rebuildCatalog()
        }
        guard let url = URL(string: Self.apiBase + "/api/gfn/lyre/index") else { return }
        var req = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 9.0)
        req.httpMethod = "GET"
        do {
            // Non-blocking lightweight manifest check
            if let manifestURL = URL(string: Self.apiBase + "/api/gfn/manifest") {
                var mReq = URLRequest(url: manifestURL, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 4.0)
                mReq.httpMethod = "GET"
                _ = try? await URLSession.shared.data(for: mReq)
            }
            let (data, resp) = try await URLSession.shared.data(for: req)
            guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                throw URLError(.badServerResponse)
            }
            guard let obj = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let arr = obj["songs"] as? [[String: Any]] else {
                throw URLError(.cannotDecodeContentData)
            }
            cloudSongs = arr.compactMap { d in
                guard let id = d["id"] else { return nil }
                return NviryaLyreSong(
                    id: String(describing: id),
                    name: String((d["name"] as? String ?? "Untitled").prefix(48)),
                    bpm: nvClamp(Int((d["bpm"] as? Double) ?? Double(d["bpm"] as? Int ?? 120)), 20, 600),
                    durMs: max(0, (d["durMs"] as? Double) ?? Double(d["durMs"] as? Int ?? 0)),
                    noteCount: max(0, (d["noteCount"] as? Int) ?? 0),
                    tag: String((d["tag"] as? String ?? "Cloud").prefix(18)),
                    updatedAt: (d["updatedAt"] as? Double) ?? 0,
                    source: "cloud",
                    notes: nil
                )
            }
            cloudLoaded = true
            if notify { store?.showToast("Synced \(cloudSongs.count) cloud songs") }
        } catch {
            syncError = error.localizedDescription
            if notify { store?.showToast("Cloud sync failed") }
        }
    }

    func rebuildCatalog() {
        let test = make21KeyTestSong()
        songs = localSongs + cloudSongs + [test]
        if activeSongId == nil, let first = songs.first {
            activeSongId = first.id
            activeSongName = first.name
            totalDurMs = max(1000, first.durMs)
        }
    }

    func availableTags() -> [String] {
        var tags = ["All"]
        let favs = Set(store?.cfg.lyreFavs ?? [])
        if songs.contains(where: { favs.contains($0.id) }) { tags.append("Favorites") }
        var seen = Set(tags)
        for s in songs {
            if !seen.contains(s.tag) {
                seen.insert(s.tag)
                tags.append(s.tag)
            }
        }
        return tags
    }

    func filteredSongs() -> [NviryaLyreSong] {
        let q = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let favs = Set(store?.cfg.lyreFavs ?? [])
        return songs
            .sorted { (favs.contains($0.id) ? 1 : 0) > (favs.contains($1.id) ? 1 : 0) }
            .filter { s in
                if activeTag == "Favorites" && !favs.contains(s.id) { return false }
                if activeTag != "All" && activeTag != "Favorites" && s.tag != activeTag { return false }
                if !q.isEmpty && !s.name.lowercased().contains(q) && !s.tag.lowercased().contains(q) { return false }
                return true
            }
    }

    func isFavorite(_ id: String) -> Bool {
        store?.cfg.lyreFavs.contains(id) ?? false
    }

    func toggleFavorite(_ id: String) {
        guard let store else { return }
        if let idx = store.cfg.lyreFavs.firstIndex(of: id) {
            store.cfg.lyreFavs.remove(at: idx)
        } else {
            store.cfg.lyreFavs.insert(id, at: 0)
            if store.cfg.lyreFavs.count > 200 { store.cfg.lyreFavs.removeLast() }
        }
        objectWillChange.send()
    }

    func applyHumanStyle(_ styleId: String, silent: Bool = false) {
        guard let store else { return }
        let p = Self.humanPresets.first(where: { $0.id == styleId }) ?? Self.humanPresets[0]
        store.cfg.lyreHumanStyle = p.id
        store.cfg.lyreTimingJitter = p.jitter
        store.cfg.lyreRubato = p.rubato
        store.cfg.lyreChordSpread = p.spread
        store.cfg.lyreTwoThumbCap = p.twoThumb
        store.cfg.lyreSlipMode = p.slipMode
        store.cfg.lyreSlipRate = p.slipRate
        store.cfg.lyreBreathPause = p.breath
        store.cfg.lyreHandDrift = p.drift
        rebuildLiveEvents()
        if !silent { store.showToast("Humanizer: \(p.label)") }
    }

    func autoFitKey() {
        guard let store, let notes = rawActiveSong?.notes, !notes.isEmpty else {
            store?.showToast("Play or select a song first")
            return
        }
        let midiNotes = notes.filter { !$0.isKeyIndex }
        if midiNotes.isEmpty {
            store.cfg.lyreTranspose = 0
            rebuildLiveEvents()
            store.showToast("Song uses pre-mapped keys (0 st)")
            return
        }
        var bestSt = 0
        var bestScore = -1e9
        var bestNat = 100
        for st in -12...12 {
            var nat = 0, inRange = 0
            for n in midiNotes {
                let shifted = n.value + st
                if shifted >= 48 && shifted <= 83 { inRange += 1 }
                var w = shifted
                while w < 48 { w += 12 }
                while w > 83 { w -= 12 }
                let semi = ((w - 48) % 12 + 12) % 12
                if Self.semiNatural[semi] >= 0 { nat += 1 }
            }
            let natRatio = Double(nat) / Double(midiNotes.count)
            let rngRatio = Double(inRange) / Double(midiNotes.count)
            let score = natRatio * 100.0 + rngRatio * 28.0 - Double(abs(st)) * 0.35
            if score > bestScore {
                bestScore = score
                bestSt = st
                bestNat = Int((natRatio * 100.0).rounded())
            }
        }
        store.cfg.lyreTranspose = bestSt
        rebuildLiveEvents()
        store.showToast("Auto-Key: \(bestSt > 0 ? "+\(bestSt)" : "\(bestSt)") st (\(bestNat)% natural)")
    }

    // MARK: Playback

    func playSong(_ song: NviryaLyreSong, withCountdown: Bool = false) {
        stop(keepBarVisible: true)
        loadSeq += 1
        let seq = loadSeq
        barOpen = true
        stealth = false
        activeSongId = song.id
        activeSongName = song.name
        totalDurMs = max(1000, song.durMs)
        elapsedMs = 0
        loopAMs = nil
        loopBMs = nil
        prefetchedNextId = nil

        Task { [weak self] in
            guard let self else { return }
            let full: NviryaLyreSong
            if let existing = song.notes, !existing.isEmpty {
                full = song
            } else {
                self.loadingSongId = song.id
                guard let loaded = await self.fetchSongNotes(song) else {
                    if seq == self.loadSeq {
                        self.loadingSongId = nil
                        self.store?.showToast("Failed to load \(song.name)")
                    }
                    return
                }
                full = loaded
            }
            guard seq == self.loadSeq else { return }
            self.loadingSongId = nil
            self.rawActiveSong = full
            self.events = self.buildEvents(from: full)
            guard !self.events.isEmpty else {
                self.store?.showToast("No playable notes")
                return
            }
            self.totalDurMs = max(full.durMs, (self.events.last?.strikeTimeMs ?? 0) + 200)
            self.eventIndex = 0
            self.elapsedMs = 0
            if withCountdown {
                for s in stride(from: 3, through: 1, by: -1) {
                    guard seq == self.loadSeq else { return }
                    self.countdownSec = s
                    try? await Task.sleep(nanoseconds: 1_000_000_000)
                }
                self.countdownSec = 0
                guard seq == self.loadSeq else { return }
            }
            self.paused = false
            self.playing = true
            self.startPlaybackLoop(fromMs: 0)
        }
    }

    func playWithCountdown() {
        if let cur = songs.first(where: { $0.id == activeSongId }) ?? songs.first {
            playSong(cur, withCountdown: true)
        }
    }

    func skipSeconds(_ delta: Double) {
        let target = nvClamp(elapsedMs + delta * 1000.0, 0, max(1, totalDurMs - 100))
        seek(toRatio: target / max(1, totalDurMs))
    }

    var activeNoteDensity: Double {
        let active = rawActiveSong ?? songs.first(where: { $0.id == activeSongId })
        guard let active, active.durMs > 500 else { return 0 }
        return Double(active.noteCount) / (active.durMs / 1000.0)
    }

    func togglePlayPause() {
        if !playing {
            if let cur = songs.first(where: { $0.id == activeSongId }) ?? songs.first {
                playSong(cur)
            }
            return
        }
        if !paused {
            paused = true
            playbackTask?.cancel()
            playbackTask = nil
            store?.touchEngine.releaseAll()
        } else {
            paused = false
            startPlaybackLoop(fromMs: elapsedMs)
        }
    }

    func stop(keepBarVisible: Bool = true) {
        loadSeq += 1
        countdownTask?.cancel()
        countdownTask = nil
        countdownSec = 0
        playbackTask?.cancel()
        playbackTask = nil
        pendingReleases.removeAll()
        playing = false
        paused = false
        loadingSongId = nil
        elapsedMs = 0
        eventIndex = 0
        litKeys.removeAll()
        slippedKeys.removeAll()
        if !keepBarVisible {
            barOpen = false
            drawerOpen = false
            stealth = false
        }
        store?.touchEngine.releaseAll()
    }

    func seek(toRatio ratio: Double) {
        let target = nvClamp(ratio, 0, 0.995) * max(1, totalDurMs)
        elapsedMs = target
        var idx = 0
        while idx < events.count && events[idx].strikeTimeMs < target { idx += 1 }
        eventIndex = idx
        if playing && !paused {
            startPlaybackLoop(fromMs: target)
        }
    }

    func advance(by delta: Int) {
        let list = filteredSongs()
        let pool = list.isEmpty ? songs : list
        guard !pool.isEmpty else { return }
        let curIdx = pool.firstIndex(where: { $0.id == activeSongId }) ?? 0
        if store?.cfg.lyreQueueMode == "shuffle" && pool.count > 1 {
            var r = curIdx
            while r == curIdx { r = Int.random(in: 0..<pool.count) }
            playSong(pool[r])
            return
        }
        let nextIdx = (curIdx + delta + pool.count) % pool.count
        playSong(pool[nextIdx])
    }

    func toggleABLoop() {
        if loopAMs == nil {
            loopAMs = elapsedMs
            loopBMs = nil
            store?.showToast("Loop A: \(Self.formatTime(elapsedMs))")
        } else if loopBMs == nil {
            let a = loopAMs ?? 0
            loopBMs = elapsedMs <= a + 500 ? min(totalDurMs, a + 5000) : elapsedMs
            store?.showToast("A-B Loop set")
        } else {
            loopAMs = nil
            loopBMs = nil
            store?.showToast("A-B Loop cleared")
        }
    }

    func rebuildLiveEvents() {
        guard let rawActiveSong else { return }
        events = buildEvents(from: rawActiveSong)
        var idx = 0
        while idx < events.count && events[idx].strikeTimeMs < elapsedMs { idx += 1 }
        eventIndex = idx
    }

    func strikeKey(_ keyIdx: Int, holdMs: Double = 36, isSlip: Bool = false, scheduledFromLoop: Bool = false) {
        guard let store else { return }
        let g = store.cfg.lyreGrid
        let row = keyIdx / 7
        let col = keyIdx % 7
        let baseX = g.x + g.w * (Double(col) + 0.5) / 7.0
        let baseY = g.y + g.h * (Double(row) + 0.5) / 3.0

        let humanOn = store.cfg.lyreHumanStyle != "off"
        let driftAmp = humanOn ? nvClamp(store.cfg.lyreHandDrift, 0.5, 8.5) : 1.2
        var pullX = 0.0, pullY = 0.0
        if let prev = lastStruckPct, driftAmp > 2 {
            pullX = nvClamp((prev.0 - baseX) * 0.04, -0.35, 0.35)
            pullY = nvClamp((prev.1 - baseY) * 0.04, -0.35, 0.35)
        }
        let fx = nvClamp(baseX + pullX, 1, 99)
        let fy = nvClamp(baseY + pullY, 1, 99)
        lastStruckPct = (fx, fy)

        let slot = store.touchEngine.nextSlot()
        let speed = nvClamp(store.cfg.lyreSpeed, 0.5, 1.5)
        let actualHold: Double
        if store.cfg.lyreTouchMode == "sustain" {
            actualHold = nvClamp(holdMs / speed, 24, 2200)
        } else {
            actualHold = isSlip ? 20 : nvRandRange(24, 42)
        }

        litKeys.insert(keyIdx)
        if isSlip { slippedKeys.insert(keyIdx) }
        store.touchEngine.send(phase: NativeTouchPhase.down, xPct: fx, yPct: fy, slot: slot, jitterPx: nvRandGauss() * driftAmp, owner: "lyre")
        if scheduledFromLoop {
            let nowMs = ProcessInfo.processInfo.systemUptime * 1000.0
            pendingReleases.append((releaseMs: nowMs + actualHold, slot: slot, x: fx, y: fy, keyIdx: keyIdx))
        } else {
            Task { [weak self, weak store] in
                try? await Task.sleep(nanoseconds: UInt64(actualHold * 1_000_000))
                store?.touchEngine.send(phase: NativeTouchPhase.up, xPct: fx, yPct: fy, slot: slot, owner: "lyre")
                self?.litKeys.remove(keyIdx)
                self?.slippedKeys.remove(keyIdx)
            }
        }
    }

    private func flushPendingReleases(nowMs: Double) {
        guard !pendingReleases.isEmpty else { return }
        var remaining: [(releaseMs: Double, slot: Int, x: Double, y: Double, keyIdx: Int)] = []
        remaining.reserveCapacity(pendingReleases.count)
        for item in pendingReleases {
            if nowMs >= item.releaseMs {
                store?.touchEngine.send(phase: NativeTouchPhase.up, xPct: item.x, yPct: item.y, slot: item.slot, owner: "lyre")
                litKeys.remove(item.keyIdx)
                slippedKeys.remove(item.keyIdx)
            } else {
                remaining.append(item)
            }
        }
        pendingReleases = remaining
    }

    private func prefetchNextSongIfNeeded() {
        let mode = store?.cfg.lyreQueueMode ?? "loopAll"
        guard mode == "loopAll" || mode == "shuffle" else { return }
        let list = filteredSongs()
        let pool = list.isEmpty ? songs : list
        guard pool.count > 1 else { return }
        let curIdx = pool.firstIndex(where: { $0.id == activeSongId }) ?? 0
        let next = pool[(curIdx + 1) % pool.count]
        guard prefetchedNextId != next.id, next.notes == nil else { return }
        prefetchedNextId = next.id
        Task { [weak self] in
            _ = await self?.fetchSongNotes(next)
        }
    }

    private func startPlaybackLoop(fromMs: Double) {
        playbackTask?.cancel()
        pendingReleases.removeAll()
        let speed = nvClamp(store?.cfg.lyreSpeed ?? 1.0, 0.5, 1.5)
        startMonotonic = ProcessInfo.processInfo.systemUptime * 1000.0 - (fromMs / speed)
        var lastUiPublish: Double = 0

        playbackTask = Task { [weak self] in
            while !Task.isCancelled {
                guard let self, self.playing, !self.paused else { break }
                let spd = nvClamp(self.store?.cfg.lyreSpeed ?? 1.0, 0.5, 1.5)
                let nowMs = ProcessInfo.processInfo.systemUptime * 1000.0
                self.flushPendingReleases(nowMs: nowMs)
                let baseElapsed = max(0, (nowMs - self.startMonotonic) * spd)
                let rubatoPct = (self.store?.cfg.lyreHumanStyle != "off") ? nvClamp(self.store?.cfg.lyreRubato ?? 0, 0, 12) : 0
                let rubato = rubatoPct > 0
                    ? (sin(baseElapsed / 1600.0) * 0.65 + sin(baseElapsed / 680.0) * 0.35) * (rubatoPct * 6.5)
                    : 0
                let songElapsed = max(0, baseElapsed + rubato)
                if nowMs - lastUiPublish >= 110.0 {
                    lastUiPublish = nowMs
                    self.elapsedMs = min(songElapsed, self.totalDurMs)
                    if self.totalDurMs > 3000 && songElapsed >= self.totalDurMs * 0.80 {
                        self.prefetchNextSongIfNeeded()
                    }
                }

                if let a = self.loopAMs, let b = self.loopBMs, b > a, songElapsed >= b {
                    self.seek(toRatio: a / max(1, self.totalDurMs))
                    return
                }

                let maxPerTick = (self.store?.cfg.lyreHumanStyle != "off" && self.store?.cfg.lyreTwoThumbCap == true) ? 2 : 7
                var fired = 0
                while self.eventIndex < self.events.count && self.events[self.eventIndex].strikeTimeMs <= songElapsed + 2.0 {
                    let ev = self.events[self.eventIndex]
                    self.eventIndex += 1
                    if songElapsed - ev.strikeTimeMs <= 120 && fired < maxPerTick {
                        self.strikeKey(ev.keyIdx, holdMs: ev.holdMs, isSlip: ev.isSlip, scheduledFromLoop: true)
                        fired += 1
                    }
                }

                if self.eventIndex >= self.events.count && songElapsed >= self.totalDurMs + 80 {
                    self.flushPendingReleases(nowMs: .infinity)
                    let mode = self.store?.cfg.lyreQueueMode ?? "loopAll"
                    if mode == "loopOne" {
                        self.seek(toRatio: 0)
                    } else if mode == "loopAll" || mode == "shuffle" {
                        self.advance(by: 1)
                    } else {
                        self.stop(keepBarVisible: true)
                    }
                    return
                }

                try? await Task.sleep(nanoseconds: 8_000_000) // ~120Hz scheduler
            }
        }
    }

    private func fetchSongNotes(_ song: NviryaLyreSong) async -> NviryaLyreSong? {
        let cacheKey = "\(song.id)@\(Int(song.updatedAt))"
        if let cached = noteCache[cacheKey] {
            var copy = song
            copy.notes = cached
            return copy
        }
        guard let encodedId = song.id.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let url = URL(string: Self.apiBase + "/api/gfn/lyre/songs/\(encodedId)") else { return nil }
        do {
            let (data, resp) = try await URLSession.shared.data(from: url)
            guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode),
                  let obj = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let rawNotes = obj["notes"] as? [[Any]] else { return nil }
            let parsed: [NviryaLyreNote] = rawNotes.compactMap { arr in
                guard arr.count >= 2 else { return nil }
                let v = (arr[0] as? Int) ?? Int((arr[0] as? Double) ?? 60)
                let t = (arr[1] as? Double) ?? Double((arr[1] as? Int) ?? 0)
                let h = arr.count >= 3 ? ((arr[2] as? Double) ?? Double((arr[2] as? Int) ?? 35)) : 35
                let isK = arr.count >= 4 ? (((arr[3] as? Int) ?? 0) == 1) : false
                return NviryaLyreNote(value: v, timeMs: max(0, t), holdMs: nvClamp(h, 10, 10000), isKeyIndex: isK)
            }
            guard !parsed.isEmpty else { return nil }
            noteCache[cacheKey] = parsed
            noteCacheOrder.removeAll(where: { $0 == cacheKey })
            noteCacheOrder.append(cacheKey)
            if noteCacheOrder.count > 15, let oldest = noteCacheOrder.first {
                noteCacheOrder.removeFirst()
                noteCache.removeValue(forKey: oldest)
            }
            var copy = song
            copy.notes = parsed
            copy.noteCount = parsed.count
            return copy
        } catch {
            return nil
        }
    }

    private func buildEvents(from song: NviryaLyreSong) -> [NviryaLyreEvent] {
        guard let notes = song.notes else { return [] }
        let cfg = store?.cfg ?? NviryaConfig()
        var mapped: [(Double, Int, Double)] = []
        mapped.reserveCapacity(notes.count)
        for n in notes {
            let k: Int
            if n.isKeyIndex {
                let oct = nvClamp(n.value / 7, 0, 2)
                let col = nvClamp(n.value % 7, 0, 6)
                let row = cfg.lyreRowOrder == "lowTop" ? oct : (2 - oct)
                k = row * 7 + col
            } else {
                var midi = n.value + nvClamp(cfg.lyreTranspose, -12, 12)
                while midi < 48 { midi += 12 }
                while midi > 83 { midi -= 12 }
                let oct = nvClamp((midi - 48) / 12, 0, 2)
                let semi = ((midi - 48) % 12 + 12) % 12
                let col: Int
                if cfg.lyreSharpMode == "skip" {
                    col = Self.semiNatural[semi]
                    if col < 0 { continue }
                } else if cfg.lyreSharpMode == "up" {
                    col = Self.semiToColUp[semi]
                } else {
                    col = Self.semiToCol[semi]
                }
                let row = cfg.lyreRowOrder == "lowTop" ? oct : (2 - oct)
                k = row * 7 + col
            }
            if (0...20).contains(k) { mapped.append((n.timeMs, k, n.holdMs)) }
        }
        mapped.sort { $0.0 == $1.0 ? $0.1 < $1.1 : $0.0 < $1.0 }

        let humanOn = cfg.lyreHumanStyle != "off"
        let spreadMs = nvClamp(cfg.lyreChordSpread, 2, 22)
        let jitterAmp = humanOn ? nvClamp(cfg.lyreTimingJitter, 0, 25) : 0
        let twoThumb = humanOn && cfg.lyreTwoThumbCap
        let slipMode = humanOn ? cfg.lyreSlipMode : "off"
        let slipProb = slipMode != "off" ? nvClamp(cfg.lyreSlipRate, 0, 12) / 100.0 : 0
        let breathOn = humanOn && cfg.lyreBreathPause

        var prevT = -999.0
        var chordIdx = 0
        var prevRow = 1
        var cumBreath = 0.0
        var out: [NviryaLyreEvent] = []
        out.reserveCapacity(mapped.count)

        for item in mapped {
            let curRow = item.1 / 7
            if abs(item.0 - prevT) <= 3 {
                if let last = out.last, last.keyIdx == item.1 && abs(last.baseTimeMs - item.0) <= 3 { continue }
                chordIdx += 1
            } else {
                if breathOn && (item.0 - prevT > 220) && abs(curRow - prevRow) >= 2 {
                    cumBreath += nvRandRange(12, 26)
                } else if item.0 - prevT > 600 && cumBreath > 0 {
                    cumBreath = max(0, cumBreath - 18)
                }
                prevT = item.0
                chordIdx = 0
            }
            prevRow = curRow
            if slipMode == "drop" && chordIdx >= 2 && Double.random(in: 0..<1) < slipProb * 2.2 { continue }

            let extraThumb = (twoThumb && chordIdx >= 2) ? Double(chordIdx - 1) * 13.0 : 0
            let tJitter = jitterAmp > 0 ? nvRandGauss() * jitterAmp : 0
            let strikeT = max(0, item.0 + cumBreath + Double(chordIdx) * spreadMs + extraThumb + tJitter)
            let hold = humanOn ? nvClamp(item.2 * (1.0 + nvRandGauss() * 0.14), 18, 2500) : item.2

            if slipProb > 0 && Double.random(in: 0..<1) < slipProb {
                let col = item.1 % 7
                let dir = col == 0 ? 1 : (col == 6 ? -1 : (Bool.random() ? -1 : 1))
                let wrong = nvClamp(item.1 + dir, 0, 20)
                if slipMode == "neighbor" {
                    out.append(.init(baseTimeMs: item.0, strikeTimeMs: strikeT, keyIdx: wrong, holdMs: hold, isSlip: true))
                    continue
                } else if slipMode == "grace" {
                    out.append(.init(baseTimeMs: item.0, strikeTimeMs: strikeT, keyIdx: wrong, holdMs: 20, isSlip: true))
                    out.append(.init(baseTimeMs: item.0, strikeTimeMs: strikeT + nvRandRange(30, 42), keyIdx: item.1, holdMs: hold, isSlip: false))
                    continue
                }
            }
            out.append(.init(baseTimeMs: item.0, strikeTimeMs: strikeT, keyIdx: item.1, holdMs: hold, isSlip: false))
        }
        out.sort { $0.strikeTimeMs < $1.strikeTimeMs }
        return out
    }

    private func make21KeyTestSong() -> NviryaLyreSong {
        let order = [14,15,16,17,18,19,20, 7,8,9,10,11,12,13, 0,1,2,3,4,5,6]
        var notes: [NviryaLyreNote] = []
        var t = 80.0
        for k in order {
            notes.append(NviryaLyreNote(value: k, timeMs: t, holdMs: 45, isKeyIndex: true))
            t += 160
        }
        return NviryaLyreSong(
            id: "builtin_21test",
            name: "21-Key Scale Test",
            bpm: 150,
            durMs: t + 120,
            noteCount: notes.count,
            tag: "Built-in",
            updatedAt: 0,
            source: "builtin",
            notes: notes
        )
    }

    @discardableResult
    func importSheetData(_ data: Data, fallbackName: String) -> Bool {
        // Support UTF-8 (with/without BOM) and UTF-16 LE/BE BOM JSON files
        let decodedString: String?
        if data.starts(with: [0xFF, 0xFE]) {
            decodedString = String(data: data, encoding: .utf16LittleEndian)
        } else if data.starts(with: [0xFE, 0xFF]) {
            decodedString = String(data: data, encoding: .utf16BigEndian)
        } else if data.starts(with: [0xEF, 0xBB, 0xBF]) {
            decodedString = String(data: data.dropFirst(3), encoding: .utf8)
        } else {
            decodedString = String(data: data, encoding: .utf8)
                ?? String(data: data, encoding: .utf16)
        }
        guard let raw = decodedString?.trimmingCharacters(in: .whitespacesAndNewlines), !raw.isEmpty else {
            store?.showToast("Unreadable song file")
            return false
        }
        if raw.hasPrefix("{") || raw.hasPrefix("["),
           let jsonData = raw.data(using: .utf8),
           let obj = try? JSONSerialization.jsonObject(with: jsonData) {
            return importJSONObject(obj, fallbackName: fallbackName)
        }
        return importCustomSheet(name: fallbackName, bpm: 120, rawText: raw)
    }

    private func importJSONObject(_ obj: Any, fallbackName: String) -> Bool {
        let dict: [String: Any]?
        if let arr = obj as? [[String: Any]] {
            dict = arr.first
        } else {
            dict = obj as? [String: Any]
        }
        guard let d = dict else {
            store?.showToast("Invalid JSON song format")
            return false
        }
        let name = (d["name"] as? String) ?? fallbackName
        let bpm = nvClamp((d["bpm"] as? Int) ?? Int((d["bpm"] as? Double) ?? 120), 30, 480)
        var parsedNotes: [NviryaLyreNote] = []
        if let songNotes = d["songNotes"] as? [[String: Any]] {
            // Genshin Sky / Specy JSON format: { time, key: "1Key0" }
            for n in songNotes {
                let t = (n["time"] as? Double) ?? Double((n["time"] as? Int) ?? 0)
                if let keyStr = n["key"] as? String,
                   let range = keyStr.range(of: #"\d+$"#, options: .regularExpression),
                   let k = Int(keyStr[range]) {
                    let row = k / 7
                    let col = k % 7
                    let mappedRow = nvClamp(2 - row, 0, 2)
                    parsedNotes.append(NviryaLyreNote(value: mappedRow * 7 + col, timeMs: max(0, t), holdMs: 42, isKeyIndex: true))
                }
            }
        } else if let rawNotes = d["notes"] as? [[Any]] {
            for arr in rawNotes where arr.count >= 2 {
                let v = (arr[0] as? Int) ?? Int((arr[0] as? Double) ?? 60)
                let t = (arr[1] as? Double) ?? Double((arr[1] as? Int) ?? 0)
                let h = arr.count >= 3 ? ((arr[2] as? Double) ?? Double((arr[2] as? Int) ?? 35)) : 35
                let isK = arr.count >= 4 ? (((arr[3] as? Int) ?? 0) == 1) : false
                parsedNotes.append(NviryaLyreNote(value: v, timeMs: max(0, t), holdMs: nvClamp(h, 10, 10000), isKeyIndex: isK))
            }
        }
        guard !parsedNotes.isEmpty else {
            store?.showToast("No playable notes found in JSON")
            return false
        }
        let dur = max(1000, (parsedNotes.map { $0.timeMs + $0.holdMs }.max() ?? 0) + 200)
        let song = NviryaLyreSong(
            id: "local_\(UUID().uuidString.prefix(8))",
            name: String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(48)),
            bpm: bpm,
            durMs: dur,
            noteCount: parsedNotes.count,
            tag: "Custom",
            updatedAt: Date().timeIntervalSince1970,
            source: "local",
            notes: parsedNotes
        )
        localSongs.insert(song, at: 0)
        rebuildCatalog()
        activeSongId = song.id
        activeSongName = song.name
        totalDurMs = dur
        store?.showToast("Imported \(song.name) (\(parsedNotes.count) notes)")
        return true
    }

    @discardableResult
    func importCustomSheet(name: String, bpm: Int, rawText: String) -> Bool {
        let keyMap: [Character: Int] = [
            "Q": 0, "W": 1, "E": 2, "R": 3, "T": 4, "Y": 5, "U": 6,
            "A": 7, "S": 8, "D": 9, "F": 10, "G": 11, "H": 12, "J": 13,
            "Z": 14, "X": 15, "C": 16, "V": 17, "B": 18, "N": 19, "M": 20
        ]
        let cleanBpm = nvClamp(bpm, 30, 480)
        let stepMs = 60_000.0 / Double(cleanBpm) / 2.0
        var notes: [NviryaLyreNote] = []
        var t = 120.0
        let chars = Array(rawText.uppercased())
        var i = 0
        while i < chars.count {
            let ch = chars[i]
            if ch == "[" || ch == "(" {
                let close: Character = (ch == "[") ? "]" : ")"
                i += 1
                var added = false
                while i < chars.count && chars[i] != close {
                    if let k = keyMap[chars[i]] {
                        notes.append(NviryaLyreNote(value: k, timeMs: t, holdMs: 42, isKeyIndex: true))
                        added = true
                    }
                    i += 1
                }
                if added { t += stepMs }
            } else if let k = keyMap[ch] {
                notes.append(NviryaLyreNote(value: k, timeMs: t, holdMs: 42, isKeyIndex: true))
                t += stepMs
            } else if ch == "-" || ch == "." || ch == "_" {
                t += stepMs * 0.75
            } else if ch == "\n" || ch == "|" {
                t += stepMs * 0.5
            }
            i += 1
        }
        guard !notes.isEmpty else {
            store?.showToast("No valid Lyre keys (Q-U, A-J, Z-M) found")
            return false
        }
        let title = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let song = NviryaLyreSong(
            id: "local_\(UUID().uuidString.prefix(8))",
            name: title.isEmpty ? "Custom Sheet \(localSongs.count + 1)" : String(title.prefix(48)),
            bpm: cleanBpm,
            durMs: t + 200,
            noteCount: notes.count,
            tag: "Custom",
            updatedAt: Date().timeIntervalSince1970,
            source: "local",
            notes: notes
        )
        localSongs.insert(song, at: 0)
        rebuildCatalog()
        activeSongId = song.id
        activeSongName = song.name
        totalDurMs = max(1000, song.durMs)
        store?.showToast("Imported \(song.name) (\(notes.count) notes)")
        return true
    }

    func deleteLocalSong(id: String) {
        if activeSongId == id { stop(keepBarVisible: true) }
        localSongs.removeAll(where: { $0.id == id })
        rebuildCatalog()
    }

    static func formatTime(_ ms: Double) -> String {
        let sec = max(0, Int(ms / 1000.0))
        return String(format: "%02d:%02d", sec / 60, sec % 60)
    }
}
