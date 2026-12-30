/*
 * Selectable Voice Assistant Pipeline
 * Selects existing speaker, STT, TTS and LLM devices, subscribes to their
 * event attributes, and coordinates one correlated turn at a time.
 * Voice speakers must expose the opt-in capturedAudioHex contract.
 */
definition(
    name: "Selectable Voice Assistant Pipeline",
    namespace: "hubitat-evolution",
    author: "Hubitat Voice Project",
    description: "Routes selected Voice Assistant audio through selected STT, LLM and TTS devices, then plays the response.",
    singleInstance: false
)

preferences {
    page(name: "mainPage")
}

def mainPage() {
    dynamicPage(name: "mainPage", title: "Selectable Voice Assistant Pipeline", install: true, uninstall: true) {
        section("Voice Assistant Devices") {
            input name: "voiceAssistantDevices", type: "capability.speechRecognition", title: "Voice Assistant Devices (must also support SpeechSynthesis)", multiple: true, required: true
            paragraph "The selected speaker devices receive captured PCM, get phase updates, receive the recognized transcript, and play the final audio URL. The device driver must expose capturedAudioHex; the Satellite1 Full Bridge driver supports this through External Pipeline Mode."
            input name: "refreshVoicePipeline", type: "button", title: "Reconnect selected voice devices"
            input name: "processStoredCapture", type: "button", title: "Replay stored captured audio"
        }
        section("Speech services") {
            input name: "sttDevice", type: "capability.speechRecognition", title: "Speech Recognition service device", required: true
            input name: "sttCommand", type: "text", title: "STT command name", defaultValue: "transcribeHex", required: true
            input name: "sttPassPipelineId", type: "bool", title: "Pass pipeline ID as the STT command's second argument", defaultValue: false, required: true
            input name: "transcriptAttribute", type: "enum", title: "STT transcript result attribute", options: [transcriptEnvelope: "transcriptEnvelope", phraseSpoken: "phraseSpoken", lastTranscript: "lastTranscript"], defaultValue: "transcriptEnvelope", required: true
            input name: "ttsDevice", type: "capability.speechSynthesis", title: "Speech Synthesis service device", required: true
            input name: "ttsCommand", type: "text", title: "TTS command name", defaultValue: "speak", required: true
            input name: "ttsVoice", type: "text", title: "TTS voice/model ID", defaultValue: "en_US-lessac-medium", required: false
            input name: "ttsVolume", type: "number", title: "TTS volume (1–100)", defaultValue: 100, range: "1..100", required: true
            input name: "audioUrlAttribute", type: "text", title: "TTS audio URL attribute", defaultValue: "audioUrl", required: true
        }
        section("Large Language Model") {
            input name: "llmDevice", type: "capability.*", title: "LLM device (select any device)", required: true, showFilter: true
            input name: "llmCommand", type: "text", title: "LLM prompt command", defaultValue: "askQuestion", required: true
            input name: "llmResponseAttribute", type: "text", title: "LLM response attribute", defaultValue: "response", required: true
            input name: "llmStatusAttribute", type: "text", title: "LLM status attribute", defaultValue: "status", required: false
            input name: "llmErrorAttribute", type: "text", title: "LLM error attribute", defaultValue: "lastError", required: false
        }
        section("Playback and queue") {
            input name: "playbackCommand", type: "enum", title: "Voice Assistant playback command", options: [playAudioUrl: "playAudioUrl", playFile: "playFile"], defaultValue: "playAudioUrl", required: true
            input name: "reconcilePlayback", type: "button", title: "Resume queued requests if playback is idle"
            input name: "maxQueuedRequests", type: "number", title: "Maximum waiting voice requests", defaultValue: 3, range: "0..10", required: true
            input name: "debugLogging", type: "bool", title: "Verbose logging", defaultValue: false, required: true
            paragraph "All orchestration and event handling run in this Hubitat app. It makes no HTTP/API calls. Select STT, LLM and TTS devices configured for local or LAN-only services if you want inference to remain off cloud."
            paragraph "The app subscribes to each selected speaker's capturedAudioHex, the selected STT transcript attribute, the LLM response/status/error attributes, the TTS audio URL attribute, and speaker playback/connection status."
        }
        section("Pipeline status") {
            Map activeTurn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
            int queuedRequests = state.pendingAudioQueue instanceof List ? state.pendingAudioQueue.size() : 0
            paragraph "Active pipeline: ${activeTurn?.id ?: 'none'} (${activeTurn?.stage ?: 'idle'}); queued requests: ${queuedRequests}"
            paragraph "${state.pipelineStatus ?: 'Waiting for configuration'}"
            if (state.pipelineWarnings instanceof List && state.pipelineWarnings) {
                state.pipelineWarnings.each { warning -> paragraph warning.toString() }
            }
        }
        section("Selected speaker diagnostics") {
            selectedVoiceDevices().each { device -> paragraph speakerDiagnostic(device) }
        }
    }
}

void installed() {
    initialize()
}

void updated() {
    initialize()
}

void appButtonHandler(String buttonName) {
    if (buttonName == "refreshVoicePipeline") initialize()
    else if (buttonName == "processStoredCapture") processStoredCapture()
    else if (buttonName == "reconcilePlayback") reconcilePlayback()
}

void reconcilePlayback() {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "playback") {
        state.pipelineStatus = "No active playback to reconcile"
        return
    }
    def speaker = speakerById(turn.speakerId?.toString())
    String currentStatus = ""
    String currentUrl = ""
    String expectedUrl = turn.playbackUrl?.toString() ?: ""
    try { currentStatus = speaker?.currentValue("playbackStatus")?.toString()?.toLowerCase() ?: "" } catch (ignored) { }
    try { currentUrl = speaker?.currentValue("lastAudioURL")?.toString() ?: "" } catch (ignored) { }
    if (!expectedUrl && ttsDevice) {
        try { expectedUrl = ttsDevice.currentValue(audioUrlAttribute?.toString() ?: "audioUrl")?.toString() ?: "" } catch (ignored) { }
    }
    if (speaker && currentStatus in ["idle", "off"] && expectedUrl && currentUrl == expectedUrl) {
        turn.playbackRequested = true
        turn.playbackUrl = expectedUrl
        turn.playbackStarted = true
        state.activeTurn = turn
        finishAndContinue()
    } else {
        state.pipelineStatus = "Playback still active (status=${currentStatus ?: 'unknown'}); queued requests retained"
    }
}

void processStoredCapture() {
    def speaker = selectedVoiceDevices().find { device ->
        String payload = device.currentValue("capturedAudioHex")?.toString() ?: ""
        payload.trim()
    }
    if (!speaker) {
        state.pipelineStatus = "No stored captured audio to replay"
        return
    }
    String audioHex = speaker.currentValue("capturedAudioHex")?.toString() ?: ""
    if (!audioHex) {
        state.pipelineStatus = "Stored capture is empty"
        return
    }
    capturedAudioHandler([deviceId: speaker.id.toString(), value: audioHex])
}

void uninstalled() {
    unsubscribe()
    List ids = state.configuredVoiceDeviceIds instanceof List ? new ArrayList(state.configuredVoiceDeviceIds as List) : selectedVoiceDevices().collect { it.id.toString() }
    disableExternalModeForIds(ids)
    unschedule()
}

void initialize() {
    unschedule()
    unsubscribe()
    configureSelectedVoiceDevices()
    state.activeTurn = null
    state.pendingAudioQueue = []
    state.pipelineStatus = "Subscribing to selected devices"
    subscribeSelectedDevices()
    state.pipelineStatus = state.pipelineWarnings instanceof List && state.pipelineWarnings ? "Ready with device compatibility warnings" : "Ready; waiting for voice audio"
}

private List selectedVoiceDevices() {
    def selected = settings.voiceAssistantDevices
    if (selected == null) return []
    if (selected instanceof Collection) return selected.findAll { it != null } as List
    return [selected]
}

private void configureSelectedVoiceDevices() {
    List priorIds = state.configuredVoiceDeviceIds instanceof List ? new ArrayList(state.configuredVoiceDeviceIds as List) : []
    List selected = selectedVoiceDevices()
    List selectedIds = selected.collect { it.id.toString() }
    List removedIds = priorIds.findAll { !(it.toString() in selectedIds) }
    if (removedIds) disableExternalModeForIds(removedIds)

    List warnings = []
    selected.each { device ->
        if (!device.hasCapability("SpeechSynthesis")) {
            warnings << "${device.displayName} is missing SpeechSynthesis; it will be ignored."
            return
        }
        try {
            def externalMode = device.getSetting("externalPipelineMode")
            if (externalMode == null) {
                warnings << "${device.displayName} does not expose the externalPipelineMode/capturedAudioHex driver contract."
                return
            }
            if (externalMode.toString() != "true") {
                device.updateSetting("externalPipelineMode", [type: "bool", value: true])
            }
            device.initialize()
        } catch (e) {
            warnings << "${device.displayName} could not enable external capture mode: ${e.class.simpleName}."
            if (debugLogging) log.warn "Could not configure external capture on ${device.displayName}: ${e.message}"
        }
    }
    state.pipelineWarnings = warnings
    state.configuredVoiceDeviceIds = selectedIds
}

private void disableExternalModeForIds(List ids) {
    List numericIds = []
    ids.each { raw ->
        try { numericIds << (raw as Long) } catch (ignored) { }
    }
    if (!numericIds) return
    (getDevicesByIds(numericIds) ?: []).each { device ->
        try {
            def externalMode = device.getSetting("externalPipelineMode")
            if (externalMode != null && externalMode.toString() == "true") {
                device.updateSetting("externalPipelineMode", [type: "bool", value: false])
                device.initialize()
            }
        } catch (e) {
            log.warn "Could not disable external capture on ${device.displayName}: ${e.class.simpleName}"
        }
    }
}

private void subscribeSelectedDevices() {
    List speakers = selectedVoiceDevices()
    speakers.each { device ->
        if (device.hasCapability("SpeechSynthesis")) {
            subscribe(device, "capturedAudioHex", "capturedAudioHandler")
            subscribe(device, "connectionStatus", "voiceDeviceStatusHandler")
            subscribe(device, "playbackStatus", "voiceDeviceStatusHandler")
        }
    }
    if (sttDevice) {
        String transcriptAttr = transcriptAttribute?.toString() ?: "transcriptEnvelope"
        subscribe(sttDevice, transcriptAttr, "transcriptHandler")
        subscribe(sttDevice, "connectionStatus", "serviceStatusHandler")
        subscribe(sttDevice, "lastError", "serviceErrorHandler")
    }
    if (llmDevice) {
        subscribe(llmDevice, (llmResponseAttribute?.toString() ?: "response"), "llmResponseHandler")
        if (llmStatusAttribute?.toString()?.trim()) subscribe(llmDevice, llmStatusAttribute.toString(), "llmStatusHandler")
        if (llmErrorAttribute?.toString()?.trim()) subscribe(llmDevice, llmErrorAttribute.toString(), "llmErrorHandler")
    }
    if (ttsDevice) {
        subscribe(ttsDevice, (audioUrlAttribute?.toString() ?: "audioUrl"), "ttsAudioHandler")
        subscribe(ttsDevice, "speechStatus", "ttsStatusHandler")
        subscribe(ttsDevice, "lastError", "serviceErrorHandler")
    }
}

void capturedAudioHandler(evt) {
    String audioHex = evt?.value?.toString() ?: ""
    String speakerId = evt?.deviceId?.toString() ?: ""
    def speaker = selectedVoiceDevices().find { it.id.toString() == speakerId }
    if (!speaker || !audioHex) return
    try { speaker.clearCapturedAudio() } catch (ignored) { }
    if ((audioHex.length() % 2) != 0 || !(audioHex ==~ /(?i)[0-9a-f]+/)) {
        reportSpeakerStatus(speaker, "Error: invalid captured PCM")
        log.warn "Ignored malformed captured audio from ${speaker.displayName}"
        return
    }
    Map turn = [speakerId: speakerId, audioHex: audioHex, queuedAt: now()]
    if (state.activeTurn != null) {
        List queue = state.pendingAudioQueue instanceof List ? new ArrayList(state.pendingAudioQueue as List) : []
        int maxQueue = clamp(settings.maxQueuedRequests, 3, 0, 10)
        if (queue.size() >= maxQueue) {
            reportSpeakerStatus(speaker, "Busy: request queue is full")
            state.pipelineStatus = "Queue full; dropped audio from ${speaker.displayName}"
            return
        }
        queue << turn
        state.pendingAudioQueue = queue
        reportSpeakerStatus(speaker, "Queued for processing")
        state.pipelineStatus = "Queued voice request (${queue.size()} waiting)"
        return
    }
    startVoiceTurn(turn)
}

private void startVoiceTurn(Map queuedTurn) {
    def speaker = speakerById(queuedTurn.speakerId?.toString())
    if (!speaker || !sttDevice) {
        state.pipelineStatus = "Cannot start voice turn: speaker or STT device is missing"
        finishAndContinue()
        return
    }
    Long id = ((state.pipelineSequence ?: 0L) as Long) + 1L
    state.pipelineSequence = id
    state.activeTurn = [id: id, speakerId: speaker.id.toString(), stage: "stt", startedAt: now()]
    state.pipelineStatus = "Transcribing audio (pipeline ${id})"
    reportSpeakerStatus(speaker, "Transcribing")
    String commandName = sttCommand?.toString()?.trim() ?: "transcribeHex"
    try {
        if (sttPassPipelineId == true) sttDevice."${commandName}"(queuedTurn.audioHex.toString(), id)
        else sttDevice."${commandName}"(queuedTurn.audioHex.toString())
    } catch (e) {
        failTurn("STT submit failed: ${e.class.simpleName}")
        if (debugLogging) log.error "STT command ${commandName} failed: ${e.message}"
        return
    }
    runIn(75, "stageWatchdog", [overwrite: true])
}

void transcriptHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "stt") return
    if (sttDevice && evt?.deviceId?.toString() && evt.deviceId.toString() != sttDevice.id.toString()) return
    String text = evt?.value?.toString() ?: ""
    boolean isEnvelopeEvent = evt?.name?.toString() == "transcriptEnvelope"
    if (isEnvelopeEvent || (transcriptAttribute?.toString() ?: "phraseSpoken") == "transcriptEnvelope") {
        try {
            Map envelope = new groovy.json.JsonSlurper().parseText(text) as Map
            if (envelope.pipelineId != null && (envelope.pipelineId as Long) != (turn.id as Long)) return
            text = envelope.text?.toString() ?: ""
        } catch (e) {
            failTurn("STT returned an invalid transcript envelope")
            return
        }
    }
    if (!text.trim()) {
        failTurn("STT returned an empty transcript")
        return
    }
    if (turn.llmSubmitted == true) return
    turn.llmSubmitted = true
    unschedule("stageWatchdog")
    turn.transcript = text.trim()
    turn.stage = "llm"
    state.activeTurn = turn
    state.pipelineStatus = "Waiting for LLM response (pipeline ${turn.id})"
    def speaker = speakerById(turn.speakerId?.toString())
    if (speaker) {
        reportSpeakerStatus(speaker, "Processing request")
        try { speaker.sendTranscript(text.trim()) } catch (ignored) { }
    }
    if (!llmDevice) {
        failTurn("LLM device is not selected")
        return
    }
    String commandName = llmCommand?.toString()?.trim() ?: "askQuestion"
    try { llmDevice."${commandName}"(text.trim()) }
    catch (e) {
        failTurn("LLM command failed: ${e.class.simpleName}")
        if (debugLogging) log.error "LLM command ${commandName} failed: ${e.message}"
        return
    }
    runIn(180, "stageWatchdog", [overwrite: true])
}

void llmResponseHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "llm") return
    String answer = evt?.value?.toString()?.trim() ?: ""
    if (!answer) return
    unschedule("stageWatchdog")
    turn.answer = answer
    turn.stage = "tts"
    state.activeTurn = turn
    state.pipelineStatus = "Synthesizing response (pipeline ${turn.id})"
    def speaker = speakerById(turn.speakerId?.toString())
    if (speaker) reportSpeakerStatus(speaker, "Synthesizing response")
    if (!ttsDevice) {
        failTurn("TTS device is not selected")
        return
    }
    String commandName = ttsCommand?.toString()?.trim() ?: "speak"
    String voice = ttsVoice?.toString()?.trim() ?: "en_US-lessac-medium"
    int volume = clamp(settings.ttsVolume, 100, 1, 100)
    try { ttsDevice."${commandName}"(answer, volume, voice) }
    catch (e) {
        failTurn("TTS command failed: ${e.class.simpleName}")
        if (debugLogging) log.error "TTS command ${commandName} failed: ${e.message}"
        return
    }
    runIn(180, "stageWatchdog", [overwrite: true])
}

void ttsAudioHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "tts") return
    if (ttsDevice && evt?.deviceId?.toString() && evt.deviceId.toString() != ttsDevice.id.toString()) return
    String url = evt?.value?.toString()?.trim() ?: ""
    if (!(url.startsWith("http://") || url.startsWith("https://"))) return
    unschedule("stageWatchdog")
    turn.stage = "playback"
    turn.playbackRequested = true
    turn.playbackUrl = url
    turn.playbackStarted = false
    turn.playbackStartedAt = now()
    state.activeTurn = turn
    state.pipelineStatus = "Playing response (pipeline ${turn.id})"
    def speaker = speakerById(turn.speakerId?.toString())
    if (!speaker) {
        failTurn("Selected Voice Assistant device is no longer available")
        return
    }
    reportSpeakerStatus(speaker, "Playing response")
    String commandName = playbackCommand?.toString()?.trim() ?: "playAudioUrl"
    try { speaker."${commandName}"(url) }
    catch (e) {
        failTurn("Voice playback command failed: ${e.class.simpleName}")
        if (debugLogging) log.error "Voice playback command ${commandName} failed: ${e.message}"
        return
    }
    runIn(2, "playbackStatusReconciler", [overwrite: true])
    runIn(150, "stageWatchdog", [overwrite: true])
}

void voiceDeviceStatusHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "playback") return
    if (evt?.deviceId?.toString() && evt.deviceId.toString() != turn.speakerId?.toString()) return
    String status = evt?.value?.toString()?.toLowerCase() ?: ""
    if (evt?.name?.toString() == "playbackStatus") {
        if (status in ["playing", "announcing"]) {
            turn.playbackStarted = true
            state.activeTurn = turn
        } else if (turn.playbackRequested == true && status in ["idle", "off"]) {
            finishAndContinue()
        }
    } else if (evt?.name?.toString() == "connectionStatus" && status == "error") {
        failTurn("Voice Assistant device reported a connection error")
    }
}

void playbackStatusReconciler() {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn || turn.stage?.toString() != "playback") return
    def speaker = speakerById(turn.speakerId?.toString())
    if (!speaker) {
        failTurn("Selected Voice Assistant device is no longer available")
        return
    }
    String status = ""
    String currentUrl = ""
    try { status = speaker.currentValue("playbackStatus")?.toString()?.toLowerCase() ?: "" } catch (ignored) { }
    try { currentUrl = speaker.currentValue("lastAudioURL")?.toString() ?: "" } catch (ignored) { }
    if (status in ["playing", "announcing"]) {
        turn.playbackStarted = true
        state.activeTurn = turn
    } else if (turn.playbackRequested == true && status in ["idle", "off"] &&
               (turn.playbackStarted == true || (turn.playbackUrl && currentUrl == turn.playbackUrl.toString()))) {
        finishAndContinue()
        return
    }
    runIn(2, "playbackStatusReconciler", [overwrite: true])
}

void serviceStatusHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn) return
    if (evt?.value?.toString()?.equalsIgnoreCase("error")) failTurn("Speech service reported an error")
}

void serviceErrorHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn) return
    String err = evt?.value?.toString()?.trim() ?: ""
    if (err && !(err.equalsIgnoreCase("none")) && !(err.equalsIgnoreCase("null"))) failTurn("Speech service error")
}

void llmStatusHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (turn?.stage?.toString() != "llm") return
    String status = evt?.value?.toString()?.trim()?.toLowerCase() ?: ""
    if (status == "error") {
        String detail = "LLM reported an error"
        try { detail += ": " + (llmDevice.currentValue(llmErrorAttribute?.toString() ?: "lastError") ?: "") } catch (ignored) { }
        failTurn(detail)
        return
    }
    if (status in ["starting", "loading mcp tools", "waiting for llm", "running mcp tool"]) {
        turn.llmObservedActive = true
        state.activeTurn = turn
        return
    }
    if (status == "ready" && turn.llmObservedActive == true) {
        String responseAttributeName = llmResponseAttribute?.toString() ?: "response"
        String response = ""
        try { response = llmDevice.currentValue(responseAttributeName)?.toString()?.trim() ?: "" } catch (ignored) { }
        if (response) llmResponseHandler([deviceId: llmDevice?.id?.toString(), name: responseAttributeName, value: response])
    }
}

void llmErrorHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (turn?.stage?.toString() != "llm") return
    String err = evt?.value?.toString()?.trim() ?: ""
    if (err && !(err.equalsIgnoreCase("none")) && !(err.equalsIgnoreCase("null"))) failTurn("LLM request failed")
}

void ttsStatusHandler(evt) {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (turn?.stage?.toString() != "tts") return
    String status = evt?.value?.toString()?.toLowerCase() ?: ""
    if (status.contains("error") || status.contains("failed")) failTurn("TTS synthesis failed")
}

void stageWatchdog() {
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (!turn) return
    failTurn("Timed out during ${turn.stage} stage")
}

private void failTurn(String reason) {
    unschedule("stageWatchdog")
    Map turn = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (turn) {
        def speaker = speakerById(turn.speakerId?.toString())
        if (speaker) {
            reportSpeakerStatus(speaker, "Error: ${reason}")
            try { speaker.cancelVoiceRun() } catch (ignored) { }
        }
    }
    state.pipelineStatus = reason
    if (debugLogging) log.warn "Voice pipeline failed: ${reason}"
    finishAndContinue()
}

private void finishAndContinue() {
    unschedule("stageWatchdog")
    unschedule("playbackStatusReconciler")
    Map prior = state.activeTurn instanceof Map ? state.activeTurn as Map : null
    if (prior) {
        def speaker = speakerById(prior.speakerId?.toString())
        if (speaker && prior.stage?.toString() == "playback") reportSpeakerStatus(speaker, "Complete")
    }
    state.activeTurn = null
    List queue = state.pendingAudioQueue instanceof List ? new ArrayList(state.pendingAudioQueue as List) : []
    if (queue) {
        state.pendingAudioQueue = queue
        runIn(1, "startNextQueuedTurn", [overwrite: true])
    } else if (state.pipelineStatus?.toString()?.startsWith("Playing response")) {
        state.pipelineStatus = "Complete; waiting for voice audio"
    }
}

void startNextQueuedTurn() {
    List queue = state.pendingAudioQueue instanceof List ? new ArrayList(state.pendingAudioQueue as List) : []
    if (!queue) return
    Map next = queue.remove(0) as Map
    state.pendingAudioQueue = queue
    startVoiceTurn(next)
}

private String speakerDiagnostic(device) {
    String connection = "unknown"
    String pipeline = "unknown"
    String externalMode = "unavailable"
    String subscribed = "unknown"
    List appLabels = []
    try { connection = device.currentValue("connectionStatus")?.toString() ?: "unknown" } catch (ignored) { }
    try { pipeline = device.currentValue("voicePipelineStatus")?.toString() ?: "unknown" } catch (ignored) { }
    try { externalMode = device.getSetting("externalPipelineMode")?.toString() ?: "unset" } catch (ignored) { }
    try { subscribed = getSubscribedDeviceById(device.id as Long) != null ? "yes" : "no" } catch (ignored) { }
    try {
        (getAppsUsingDevice(device.id as Long) ?: []).each { app ->
            String label = app.label?.toString() ?: app.name?.toString()
            if (label) appLabels << "${label}#${app.id}"
        }
    } catch (ignored) { }
    return "${device.displayName} (#${device.id}): connection=${connection}, pipeline=${pipeline}, externalMode=${externalMode}, subscribed=${subscribed}, appsUsing=${appLabels.join(', ') ?: 'none'}"
}

private def speakerById(String id) {
    if (!id) return null
    return selectedVoiceDevices().find { it.id.toString() == id }
}

private void reportSpeakerStatus(device, String status) {
    try { device.reportVoicePipelineStatus(status) }
    catch (ignored) { }
}

private int clamp(Object value, int fallback, int min, int max) {
    int n
    try { n = value == null ? fallback : (value as Number).intValue() }
    catch (ignored) { n = fallback }
    return Math.max(min, Math.min(max, n))
}
