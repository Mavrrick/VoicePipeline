/*
 * FutureProofHomes Satellite1 full-feature voice and sensor bridge for Hubitat.
 * Uses the ESPHome native API to capture Voice PE PCM and emit it as a
 * bounded Hubitat event for the selected local voice-pipeline app. Plays the
 * synthesized audio URL returned by the app's selected TTS service.
 */
metadata {
    definition(name: "FutureProofHomes Satellite1 Full Bridge", namespace: "hubitat-evolution", author: "Hubitat Voice Project", description: "ESPHome native API driver with Satellite1 sensors, controls, media, and Hubitat voice-pipeline audio handoff.") {
        capability "Initialize"
        capability "TemperatureMeasurement"
        capability "RelativeHumidityMeasurement"
        capability "IlluminanceMeasurement"
        capability "MotionSensor"
        capability "PresenceSensor"
        capability "Switch"
        capability "ColorControl"
        capability "MusicPlayer"
        capability "AudioVolume"
        capability "SpeechRecognition"
        capability "SpeechSynthesis"
        command "connect"
        command "disconnect"
        command "cancelVoiceRun"
        command "clearCapturedAudio"
        command "reportVoicePipelineStatus", [[name: "status", type: "STRING", description: "Voice pipeline phase status"]]
        command "playAudioUrl", [[name: "url", type: "STRING", description: "Reachable FLAC URL (Voice PE announcement format)"]]
        command "playAudioUrlTimed", [[name: "url", type: "STRING", description: "Reachable FLAC URL"], [name: "audioBytes", type: "NUMBER", description: "Source PCM bytes"], [name: "sampleRate", type: "NUMBER", description: "Source PCM sample rate"]]
        command "playFile", [[name: "url", type: "STRING", description: "Reachable FLAC URL (alias for playAudioUrl)"]]
        command "sendTranscript", [[name: "transcript", type: "STRING", description: "Deliver recognized text from the selected Hubitat STT service to Voice PE"]]
        command "stopPlayback"
        command "protocolSelfTest"
        command "refreshEntities"
        command "setEntity", [[name: "entityName", type: "STRING", description: "Discovered ESPHome entity name"], [name: "value", type: "STRING", description: "Switch state, select option, or player action"]]
        command "setNumberEntity", [[name: "entityName", type: "STRING"], [name: "value", type: "NUMBER"]]
        command "setTemperatureOffset", [[name: "offsetC", type: "NUMBER", description: "Additional firmware temperature correction in °C"]]
        command "setHumidityOffset", [[name: "offsetPercent", type: "NUMBER", description: "Additional firmware humidity correction in percentage points"]]
        command "selectEntityOption", [[name: "entityName", type: "STRING"], [name: "option", type: "STRING"]]
        command "pressEntityButton", [[name: "entityName", type: "STRING", description: "Press an advertised ESPHome button entity"]]
        command "callService", [[name: "serviceName", type: "STRING", description: "Call an advertised no-argument ESPHome action"]]
        command "setLedRing", [[name: "Enabled*", type: "ENUM", description: "LED ring power state", constraints: ["on", "off"]], [name: "Brightness*", type: "NUMBER", description: "Brightness in percent (0-100; outside values are clamped)"]]
        command "setLedBrightness", [[name: "brightness", type: "NUMBER", description: "LED ring brightness, 0-100"]]
        command "setRadarTunerEnabled", [[name: "enabled", type: "NUMBER", description: "1 enables the FutureProofHomes Radar Tuner WebUI; 0 disables it"]]
        command "playMediaUrl", [[name: "url", type: "STRING", description: "Play one HTTP(S) media file on the Satellite1"]]
        command "installEntityUpdate", [[name: "entityName", type: "STRING", description: "Install a discovered ESPHome update; may reboot the device"]]
        attribute "connectionStatus", "string"
        attribute "lastError", "string"
        attribute "deviceName", "string"
        attribute "serverInfo", "string"
        attribute "voiceAssistantFlags", "number"
        attribute "lastWakeWord", "string"
        attribute "lastTranscript", "string"
        attribute "phraseSpoken", "string"
        attribute "lastAudioBytes", "number"
        attribute "playbackStatus", "string"
        attribute "lastAudioURL", "string"
        attribute "codecSelfTest", "string"
        attribute "vadRms", "number"
        attribute "vadPeakRms", "number"
        attribute "vadSpeechSeen", "string"
        attribute "vadFirstSpeechMs", "number"
        attribute "vadSilenceMs", "number"
        attribute "vadCaptureMs", "number"
        attribute "vadThreshold", "number"
        attribute "captureSequence", "number"
        attribute "capturedAudioHex", "string"
        attribute "capturedAudioRate", "number"
        attribute "capturedAudioWidth", "number"
        attribute "capturedAudioChannels", "number"
        attribute "voicePipelineStatus", "string"
        attribute "captureActive", "string"
        attribute "captureStopReason", "string"
        attribute "captureEndSignal", "string"
        attribute "lateAudioFrames", "number"
        attribute "lateAudioBytes", "number"
        attribute "lastButtonEvent", "string"
        attribute "wifiSignalStrength", "number"
        attribute "temperatureScale", "string"
        attribute "temperatureOffset", "number"
        attribute "humidityOffset", "number"
        attribute "radarModel", "string"
        attribute "radarFirmware", "string"
        attribute "radarTargetState", "string"
        attribute "radarTargetCount", "number"
        attribute "radarMovingTargetCount", "number"
        attribute "radarStillTargetCount", "number"
        attribute "radarStillTargetState", "string"
        attribute "radarTunerEnabled", "string"
        attribute "radarTunerUrl", "string"
        attribute "radarMovingDistance", "number"
        attribute "radarStillDistance", "number"
        attribute "radarMovingEnergy", "number"
        attribute "radarStillEnergy", "number"
        attribute "radarDetectionDistance", "number"
        (1..3).each { target ->
            ["X", "Y", "Speed", "Angle", "Distance", "Resolution"].each { metric ->
                attribute "radarTarget${target}${metric}", "number"
            }
            attribute "radarTarget${target}Direction", "string"
        }
        (1..3).each { zone ->
            ["All", "Still", "Moving"].each { kind ->
                attribute "radarZone${zone}${kind}TargetCount", "number"
            }
        }
        attribute "hardwareMuteState", "string"
        attribute "lineOutConnected", "string"
        attribute "usbPowerSupply", "string"
        attribute "firmwareVersion", "string"
        attribute "xmosFirmware", "string"
        attribute "networkInterface", "string"
        attribute "ledRingOn", "string"
        attribute "ledBrightness", "number"
        attribute "microphoneMuteState", "string"
        attribute "wakeSoundState", "string"
        attribute "audioFrameCount", "number"
        attribute "audioDataBytes", "number"
        attribute "audioData2Bytes", "number"
        attribute "audioTotalBytes", "number"
        attribute "lastAudioFrameAt", "string"
    }
    preferences {
        input name: "apiHost", type: "text", title: "Satellite1 IP/host", defaultValue: "192.168.86.21", required: true
        input name: "apiPort", type: "number", title: "ESPHome API port", defaultValue: 6053, range: "1..65535", required: true
        input name: "temperatureUnit", type: "enum", title: "Temperature unit", options: ["Hubitat default", "Celsius", "Fahrenheit"], defaultValue: "Hubitat default", required: true
        input name: "enableTempHumidity", type: "bool", title: "Publish temperature and humidity updates", defaultValue: true, required: true, description: "Disable if this Satellite1 is installed where its temperature/humidity readings are not representative."
        input name: "audioChannel", type: "enum", title: "Microphone channel", options: ["Auto", "Primary", "Secondary"], defaultValue: "Auto", required: true
        input name: "sampleRate", type: "number", title: "Microphone sample rate (Hz)", defaultValue: 16000, range: "8000..96000", required: true
        input name: "sampleWidth", type: "number", title: "Microphone sample width (bytes)", defaultValue: 2, range: "1..4", required: true
        input name: "maxAudioBytes", type: "number", title: "Maximum utterance bytes", defaultValue: 1000000, range: "1024..2000000", required: true
        input name: "externalPipelineMode", type: "bool", title: "Enable selected Hubitat voice-pipeline handoff", defaultValue: false, required: true
        input name: "maxExternalAudioBytes", type: "number", title: "Maximum PCM bytes emitted in one Hubitat event", defaultValue: 500000, range: "1024..1000000", required: true
        input name: "vadThreshold", type: "number", title: "Voice activity RMS threshold", defaultValue: 500, range: "1..10000", required: true
        input name: "endSilenceMs", type: "number", title: "End utterance after silence (ms)", defaultValue: 2500, range: "200..5000", required: true
        input name: "minimumListenWindowMs", type: "number", title: "Minimum listening window after wake/capture start (ms)", defaultValue: 15000, range: "0..30000", required: true
        input name: "noSpeechTimeoutMs", type: "number", title: "Cancel if no speech (ms)", defaultValue: 18000, range: "1000..30000", required: true
        input name: "mediaPlayerKey", type: "number", title: "Voice PE media-player key", defaultValue: 2232357057, required: true
        input name: "mediaPlayerEntityName", type: "text", title: "Media player entity name", defaultValue: "Media Player", required: true
        input name: "muteEntityName", type: "text", title: "Microphone mute switch entity", defaultValue: "Mute Microphones", required: true
        input name: "ledRingEntityName", type: "text", title: "LED ring entity", defaultValue: "LED Ring", required: true
        input name: "allowDestructiveCommands", type: "bool", title: "Allow firmware reset/flash commands (dangerous)", defaultValue: false, required: true
        input name: "debugLogging", type: "bool", title: "Enable debug logging", defaultValue: false, required: true
    }
}

def installed() { initialize() }
def updated() { initialize() }
def initialize() {
    sendEvent(name: "voicePipelineStatus", value: settings.externalPipelineMode == true ? "External pipeline enabled" : "Ready")
    ["lastContextUsage", "lastContextUsageMode", "lastContextPipelineId", "lastContextLlmRequests", "lastContextLastPromptTokens", "lastContextPeakPromptTokens", "lastContextTotalPromptTokens", "lastContextTotalCompletionTokens", "lastContextWindowTokens", "lastContextUsagePercent"].each { device.deleteCurrentState(it) }
    device.deleteCurrentState("entitiesJson")
    device.deleteCurrentState("entityStatesJson")
    device.deleteCurrentState("servicesJson")
    device.deleteCurrentState("entityCount")
    device.deleteCurrentState("lastEntityUpdate")
    unschedule()
    state.userDisconnected = false
    state.reconnectPending = false
    state.lastApiTraffic = now()
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    state.rxBufferHex = ""
    state.apiReady = false
    state.helloSent = false
    state.deviceInfoRequested = false
    state.entityListRequested = false
    state.entityStatesSubscribed = false
    state.esphomeEntities = [:]
    state.esphomeServices = [:]
    state.esphomeEntityStates = [:]
    state.voiceAudioFrames = 0
    state.voiceAudioDataBytes = 0
    state.voiceAudioData2Bytes = 0
    state.voiceAudioProgressAt = 0L
    sendEvent(name: "temperatureScale", value: activeTemperatureScale())
    if (settings.enableTempHumidity != true) {
        device.deleteCurrentState("temperature")
        device.deleteCurrentState("humidity")
    }
    sendEvent(name: "radarTunerUrl", value: radarTunerUrl(settings.apiHost?.toString() ?: ""))
    sendEvent(name: "audioFrameCount", value: 0)
    sendEvent(name: "audioDataBytes", value: 0)
    sendEvent(name: "audioData2Bytes", value: 0)
    sendEvent(name: "audioTotalBytes", value: 0)
    state.audioActive = false
    state.audioChunks = []
    state.audioBytes = 0
    state.playbackGuardUntil = 0L
    sendEvent(name: "lastAudioBytes", value: 0)
    state.audioCaptureMs = 0
    state.speechSeen = false
    state.silenceMs = 0
    state.audioFinalizing = false
    state.audioLastProgressAt = 0L
    resetVadTelemetry()
    state.captureActive = false
    state.captureSequence = (state.captureSequence ?: 0) as Integer
    state.activeCaptureSequence = null
    state.captureStopReason = state.captureStopReason ?: "initialized"
    state.lateAudioFrames = (state.lateAudioFrames ?: 0) as Integer
    state.lateAudioBytes = (state.lateAudioBytes ?: 0) as Integer
    state.lateAudioProgressAt = 0L
    sendEvent(name: "captureSequence", value: state.captureSequence)
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    sendEvent(name: "captureEndSignal", value: "none")
    sendEvent(name: "lateAudioFrames", value: state.lateAudioFrames)
    sendEvent(name: "lateAudioBytes", value: state.lateAudioBytes)
    state.awaitingResponse = false
    state.sttPending = false
    state.conversationId = ""
    state.helloTries = 0
    if (!settings.apiHost || !settings.apiPort) {
        sendEvent(name: "connectionStatus", value: "Not configured")
        return
    }
    try {
        Map opts = [byteInterface: true, convertReceivedDataToString: false,
                    readDelay: 30, bufferSize: 65536, receiveBufferSize: 262144,
                    keepAlive: true]
        interfaces.rawSocket.connect(opts, settings.apiHost.toString(), (settings.apiPort ?: 6053) as Integer)
        sendEvent(name: "connectionStatus", value: "Connecting")
        sendEvent(name: "lastError", value: "None")
        runIn(1, "sendHello")
        runIn(25, "connectionWatchdog")
    } catch (e) {
        failConnection("Connect failed: ${e.message}")
    }
}

def connect() { initialize() }
def disconnect() {
    unschedule()
    state.userDisconnected = true
    state.reconnectPending = false
    try {
        if (rawConnected()) setVoiceAssistantSubscription(false)
    } catch (ignored) { }
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    state.apiReady = false
    state.audioActive = false
    state.captureActive = false
    state.captureStopReason = "disconnected"
    state.audioChunks = []
    state.audioBytes = 0
    sendEvent(name: "lastAudioBytes", value: 0)
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    state.audioCaptureMs = 0
    state.speechSeen = false
    state.silenceMs = 0
    state.audioFinalizing = false
    state.awaitingResponse = false
    state.playbackGuardUntil = 0L
    state.rxBufferHex = ""
    sendEvent(name: "connectionStatus", value: "Disconnected")
    sendEvent(name: "playbackStatus", value: "idle")
}

def cancelVoiceRun() {
    unschedule("captureWallWatchdog")
    unschedule("noSpeechWallWatchdog")
    unschedule("voiceSilenceWatchdog")
    unschedule("minimumListenWindowWatchdog")
    unschedule("finishConversation")
    unschedule("finishVoicePlayback")
    state.audioActive = false
    state.captureActive = false
    state.captureStopReason = "cancelled"
    state.audioFinalizing = false
    state.captureEndRequested = false
    state.audioChunks = []
    state.audioBytes = 0
    state.audioCaptureMs = 0
    state.captureStartedAt = 0L
    state.speechSeen = false
    state.silenceMs = 0
    state.awaitingResponse = false
    state.playbackGuardUntil = 0L
    state.conversationId = ""
    sendEvent(name: "lastAudioBytes", value: 0)
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    if (state.apiReady) {
        sendVoiceEvent(12, [:])
        sendVoiceEvent(2, [:])
        setVoiceAssistantSubscription(true)
    }
    sendEvent(name: "playbackStatus", value: "idle")
    sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Disconnected")
}

def socketStatus(String message) {
    if (message) {
        failConnection("Socket error: ${message}")
        return
    }
    if (!state.helloSent) runIn(1, "sendHello")
}

def connectionWatchdog() {
    if (!state.apiReady) failConnection("ESPHome API handshake timed out")
}
def helloWatchdog() {
    if (state.helloSent && !state.deviceInfoRequested) failConnection("Timed out waiting for ESPHome HelloResponse")
}
def deviceInfoWatchdog() {
    if (!state.apiReady && state.deviceInfoRequested) failConnection("Timed out waiting for ESPHome DeviceInfoResponse")
}

def sendHello() {
    if (state.apiReady || state.helloSent) return
    if (!rawConnected()) {
        int tries = ((state.helloTries ?: 0) as Integer) + 1
        state.helloTries = tries
        if (tries < 20) runIn(1, "sendHello")
        else failConnection("Timed out waiting for ESPHome TCP connection")
        return
    }
    byte[] payload = concatBytes(protoString(1, "Hubitat Voice PE"), protoVarint(2, 1), protoVarint(3, 19))
    if (sendApiFrame(1, payload)) {
        state.helloSent = true
        runIn(15, "helloWatchdog")
    }
}

def sendPing() {
    if (!state.apiReady || !rawConnected()) return
    sendApiFrame(7, new byte[0])
    int interval = ((state.keepAliveSeconds ?: 60) as Integer) >> 1
    if (interval < 10) interval = 10
    if (interval > 50) interval = 50
    runIn(interval, "sendPing")
}

def parse(String message) {
    if (!message) return
    try {
        String incoming = message.toLowerCase()
        if (!(incoming ==~ /[0-9a-f]+/)) throw new IOException("RawSocket delivered non-hex data")
        String combined = (state.rxBufferHex ?: "") + incoming
        if (combined.length() > 2200000) throw new IOException("ESPHome receive buffer limit exceeded")
        Map decoded = decodeApiFrames(hexToBytes(combined))
        (decoded.frames ?: []).each { item ->
            handleApiMessage(item.type as long, item.payload as byte[])
        }
        byte[] remainder = decoded.remainder as byte[]
        state.rxBufferHex = remainder.length ? bytesToHex(remainder) : ""
    } catch (e) {
        state.rxBufferHex = ""
        failConnection("Invalid ESPHome API frame: ${e.message}")
    }
}

private void handleApiMessage(long messageType, byte[] payload) {
    state.lastApiTraffic = now()
    if (debugLogging) log.debug "ESPHome API message ${messageType}, payload=${payload.length} bytes"
    Map fields = parseProto(payload)
    if (messageType == 2) {
        String server = protoText(fields, 3, "")
        String name = protoText(fields, 4, "")
        long keepAlive = protoNumber(fields, 5, 60L)
        state.keepAliveSeconds = keepAlive > 0 ? keepAlive : 60
        if (server) sendEvent(name: "serverInfo", value: server)
        if (name) sendEvent(name: "deviceName", value: name)
        unschedule("helloWatchdog")
        state.deviceInfoRequested = true
        sendApiFrame(9, new byte[0])
        runIn(15, "deviceInfoWatchdog")
    } else if (messageType == 10) {
        unschedule("connectionWatchdog")
        unschedule("deviceInfoWatchdog")
        unschedule("pingWatchdog")
        long flags = protoNumber(fields, 17, 0L)
        sendEvent(name: "voiceAssistantFlags", value: flags)
        if ((flags & 4L) == 0L) {
            failConnection("Voice PE does not advertise API_AUDIO (feature flags ${flags})")
            return
        }
        if (!setVoiceAssistantSubscription(true)) return
        state.apiReady = true
        state.reconnectAttempts = 0
        state.lastApiTraffic = now()
        requestEntityList()
        // runIn(30, "pingWatchdog")
        sendEvent(name: "connectionStatus", value: "Ready")
        sendEvent(name: "lastError", value: "None")
        sendEvent(name: "playbackStatus", value: "idle")
        int interval = ((state.keepAliveSeconds ?: 60) as Integer) >> 1
        if (interval < 10) interval = 10
        if (interval > 50) interval = 50
        runIn(interval, "sendPing")
    } else if (messageType == 19) {
        state.entityInventoryReady = true
        state.discoveredEntityCount = (state.esphomeEntities ?: [:]).size()
        if (!state.entityStatesSubscribed) {
            if (sendApiFrame(20, new byte[0])) state.entityStatesSubscribed = true
        }
    } else if (messageType == 41) {
        handleServiceInfo(fields)
    } else if ([12L, 13L, 14L, 15L, 16L, 17L, 18L, 49L, 52L, 55L, 58L, 61L, 63L, 97L, 100L, 103L, 107L, 109L, 112L, 116L].contains(messageType)) {
        handleEntityInfo(messageType, fields)
    } else if ([21L, 22L, 23L, 24L, 25L, 26L, 27L, 50L, 53L, 108L, 117L].contains(messageType)) {
        handleEntityState(messageType, fields)
    } else if (messageType == 7) {
        sendApiFrame(8, new byte[0])
    } else if (messageType == 8) {
        state.lastPingResponse = now()
    } else if (messageType == 90) {
        handleVoiceAssistantRequest(fields)
    } else if (messageType == 106) {
        handleVoiceAssistantAudio(fields)
    } else if (messageType == 64) {
        handleEntityState(messageType, fields)
        long playerState = protoNumber(fields, 2, 0L)
        String value = playerState == 2 ? "playing" : playerState == 3 ? "paused" : playerState == 4 ? "announcing" : playerState == 5 ? "off" : "idle"
        sendEvent(name: "playbackStatus", value: value)
        // The wake chime also transitions playing -> idle while the microphone is listening.
        // Only the response URL's playback guard may end the voice run.
        boolean responsePlaybackActive = playbackGuardActive(now(), (state.playbackGuardUntil ?: 0L) as long)
        if ((value == "idle" || value == "off") && responsePlaybackActive &&
                state.audioActive != true && state.captureActive != true) {
            state.playbackGuardUntil = 0L
            unschedule("finishVoicePlayback")
            if (state.apiReady) {
                sendVoiceEvent(12, [:])
                sendVoiceEvent(2, [:])
                setVoiceAssistantSubscription(true)
            }
        }
    }
}

private void requestEntityList() {
    if (!state.apiReady || !rawConnected()) return
    state.entityListRequested = true
    state.entityStatesSubscribed = false
    state.radarRoomPresenceSeen = false
    state.esphomeEntities = [:]
    state.esphomeServices = [:]
    state.esphomeEntityStates = [:]
    if (!sendApiFrame(11, new byte[0])) reportError("Could not request ESPHome entity inventory")
}

def refreshEntities() {
    if (!state.apiReady) { reportError("ESPHome API is not connected"); return }
    requestEntityList()
}

private void handleEntityInfo(long messageType, Map fields) {
    Map meta = decodeEntityInfo(messageType, fields)
    if (!meta) return
    state.esphomeEntities = (state.esphomeEntities ?: [:]) as Map
    state.esphomeEntities[(meta.key as long).toString()] = meta
}

private void handleServiceInfo(Map fields) {
    long key = protoFixed32Long(fields, 2, -1L)
    String name = protoText(fields, 1, "")
    if (key < 0L || !name) return
    List args = []
    def rawArgs = fields[3]
    if (rawArgs instanceof List) rawArgs.each { item ->
        if (item.value instanceof byte[]) {
            Map arg = parseProto(item.value as byte[])
            args << [name:protoText(arg, 1, ""), type:protoNumber(arg, 2, 0L)]
        }
    }
    state.esphomeServices = (state.esphomeServices ?: [:]) as Map
    state.esphomeServices[key.toString()] = [key:key, name:name, args:args]
}

private void handleEntityState(long messageType, Map fields) {
    if (messageType == 108L) {
        handleDeviceEvent(fields)
        return
    }
    Map decoded = decodeEntityState(messageType, fields)
    if (!decoded) return
    long key = decoded.key as long
    String keyText = key.toString()
    Map meta = (state.esphomeEntities ?: [:])[keyText] as Map
    if (!meta) meta = [key:key, type:"unknown", name:"Entity ${key}", unit:"", deviceClass:""]
    Object value = decoded.value
    state.esphomeEntityStates = (state.esphomeEntityStates ?: [:]) as Map
    state.esphomeEntityStates[keyText] = value
    publishStandardEntity(meta, value)
}

private void handleDeviceEvent(Map fields) {
    long key = protoFixed32Long(fields, 1, -1L)
    String eventType = protoText(fields, 2, "")
    if (key < 0L || !eventType) return
    Map meta = (state.esphomeEntities ?: [:])[key.toString()] as Map
    String label = meta?.name?.toString() ?: "ESPHome event"
    String value = "${label}: ${eventType}"
    state.esphomeEntityStates = (state.esphomeEntityStates ?: [:]) as Map
    state.esphomeEntityStates[key.toString()] = eventType
    sendEvent(name: "lastButtonEvent", value: value, isStateChange: true)
}

private void publishStandardEntity(Map meta, Object value) {
    String name = meta?.name?.toString() ?: ""
    String normalized = name.toLowerCase().replaceAll(/[^a-z0-9]+/, " ").trim()
    String type = meta?.type?.toString() ?: ""
    String radarAttribute = radarAttributeForName(name, type)
    if (type == "sensor" && value instanceof Number) {
        boolean isTemperature = normalized == "temperature" || normalized.contains("room temperature")
        boolean isHumidity = normalized == "humidity" || normalized.contains("relative humidity")
        if ((isTemperature || isHumidity) && settings.enableTempHumidity != true) return
        if (isTemperature) {
            String sourceScale = normalizeTemperatureScale(meta.unit?.toString() ?: "C")
            String targetScale = activeTemperatureScale()
            double converted = convertTemperatureValue((value as Number).doubleValue(), sourceScale, targetScale)
            sendEvent(name: "temperature", value: roundTemperatureValue(converted, 1), unit: targetScale == "F" ? "°F" : "°C")
            sendEvent(name: "temperatureScale", value: targetScale)
        } else if (isHumidity) sendEvent(name: "humidity", value: roundTemperatureValue((value as Number).doubleValue(), 1), unit: meta.unit ?: "%")
        else if (normalized.contains("ambient light") || normalized == "illuminance") sendEvent(name: "illuminance", value: value, unit: meta.unit ?: "lx")
        else if (normalized.contains("wi fi signal") || normalized.contains("wifi signal")) sendEvent(name: "wifiSignalStrength", value: value, unit: meta.unit ?: "dBm")
        if (radarAttribute && value instanceof Number) {
            if (meta.unit) sendEvent(name: radarAttribute, value: value, unit: meta.unit)
            else sendEvent(name: radarAttribute, value: value)
            if (radarAttribute == "radarTargetCount" && state.radarRoomPresenceSeen != true) sendEvent(name: "presence", value: radarPresenceFromTargetCount(value))
            if (radarAttribute == "radarMovingTargetCount") sendEvent(name: "motion", value: radarMotionValue(value))
        }
    }
    if (type == "number" && value instanceof Number) {
        if (normalized == "offset temperature") sendEvent(name: "temperatureOffset", value: roundTemperatureValue((value as Number).doubleValue(), 1), unit: "°C")
        else if (normalized == "offset humidity") sendEvent(name: "humidityOffset", value: roundTemperatureValue((value as Number).doubleValue(), 1), unit: "%")
    }
    if (type == "binary_sensor" && value instanceof Boolean) {
        boolean active = value as Boolean
        if (radarAttribute == "presence") {
            state.radarRoomPresenceSeen = true
            sendEvent(name: "presence", value: radarPresenceValue(active))
        } else if (radarAttribute == "motion") {
            sendEvent(name: "motion", value: radarMotionValue(active ? 1 : 0))
        } else if (radarAttribute == "radarStillTargetState") {
            sendEvent(name: radarAttribute, value: active ? "active" : "inactive")
        } else if (normalized.contains("hw mute")) {
            sendEvent(name: "hardwareMuteState", value: active ? "muted" : "unmuted")
        } else if (normalized.contains("line out connected")) {
            sendEvent(name: "lineOutConnected", value: active ? "true" : "false")
        }
    }
    if (type == "switch" && value instanceof Boolean) {
        boolean onState = value as Boolean
        if (normalized == (settings.muteEntityName?.toString()?.toLowerCase() ?: "mute microphones")) {
            sendEvent(name: "switch", value: onState ? "on" : "off")
            sendEvent(name: "microphoneMuteState", value: onState ? "muted" : "unmuted")
        }
        if (radarAttribute == "radarTunerEnabled") sendEvent(name: radarAttribute, value: onState ? "on" : "off")
        if (normalized == "wake sound") sendEvent(name: "wakeSoundState", value: onState ? "on" : "off")
    }
    if (type == "text_sensor" && value instanceof String) {
        if (normalized == "xmos firmware") sendEvent(name: "xmosFirmware", value: value)
        else if (normalized == "usb c power supply" || normalized == "usb c power supply status") sendEvent(name: "usbPowerSupply", value: value)
        else if (normalized == "network interface") sendEvent(name: "networkInterface", value: value)
        else if (normalized == "firmware version") sendEvent(name: "firmwareVersion", value: value)
        if (radarAttribute && value instanceof String) sendEvent(name: radarAttribute, value: value)
    }
    if (type == "light" && value instanceof Map && normalized == (settings.ledRingEntityName?.toString()?.toLowerCase() ?: "led ring")) publishLedState(value as Map)
    if (type == "media_player" && value instanceof Map && normalized == (settings.mediaPlayerEntityName?.toString()?.toLowerCase() ?: "media player")) publishMediaPlayerState(value as Map)
}

private void publishLedState(Map value) {
    boolean onState = value.state == true
    double brightness = Math.max(0.0d, Math.min(1.0d, (value.brightness ?: 0.0d) as double))
    List hs = rgbToHsv((value.red ?: 0.0d) as double, (value.green ?: 0.0d) as double, (value.blue ?: 0.0d) as double)
    sendEvent(name: "ledRingOn", value: onState ? "on" : "off")
    sendEvent(name: "ledBrightness", value: Math.round(brightness * 100.0d) as Integer)
    sendEvent(name: "hue", value: Math.round(hs[0] as double) as Integer)
    sendEvent(name: "saturation", value: Math.round(hs[1] as double) as Integer)
    String rgb = String.format("%02X%02X%02X", Math.round(((value.red ?: 0.0d) as double) * 255.0d) as Integer, Math.round(((value.green ?: 0.0d) as double) * 255.0d) as Integer, Math.round(((value.blue ?: 0.0d) as double) * 255.0d) as Integer)
    sendEvent(name: "RGB", value: rgb)
    sendEvent(name: "color", value: "#${rgb}")
}

private void publishMediaPlayerState(Map value) {
    long playerState = (value.state ?: 0L) as long
    String status = playerState == 2L ? "playing" : playerState == 3L ? "paused" : playerState == 4L ? "announcing" : playerState == 5L ? "stopped" : "idle"
    int level = Math.round(Math.max(0.0d, Math.min(1.0d, (value.volume ?: 0.0d) as double)) * 100.0d) as Integer
    sendEvent(name: "status", value: status)
    sendEvent(name: "level", value: level)
    sendEvent(name: "volume", value: level)
    sendEvent(name: "mute", value: value.muted == true ? "muted" : "unmuted")
}

private List rgbToHsv(double red, double green, double blue) {
    double maxValue = Math.max(red, Math.max(green, blue))
    double minValue = Math.min(red, Math.min(green, blue))
    double delta = maxValue - minValue
    double hueValue = 0.0d
    if (delta > 0.000001d) {
        if (maxValue == red) hueValue = 60.0d * (((green - blue) / delta) % 6.0d)
        else if (maxValue == green) hueValue = 60.0d * (((blue - red) / delta) + 2.0d)
        else hueValue = 60.0d * (((red - green) / delta) + 4.0d)
    }
    if (hueValue < 0.0d) hueValue += 360.0d
    double saturationValue = maxValue <= 0.000001d ? 0.0d : (delta / maxValue) * 100.0d
    return [hueValue / 3.6d, saturationValue]
}

private List hsvToRgb(double huePercent, double saturationPercent) {
    double h = ((huePercent % 100.0d) + 100.0d) % 100.0d * 3.6d
    double s = Math.max(0.0d, Math.min(100.0d, saturationPercent)) / 100.0d
    double c = s
    double x = c * (1.0d - Math.abs((h / 60.0d) % 2.0d - 1.0d))
    double m = 1.0d - c
    List rgb = h < 60.0d ? [c,x,0.0d] : h < 120.0d ? [x,c,0.0d] : h < 180.0d ? [0.0d,c,x] : h < 240.0d ? [0.0d,x,c] : h < 300.0d ? [x,0.0d,c] : [c,0.0d,x]
    return [((rgb[0] as double) + m), ((rgb[1] as double) + m), ((rgb[2] as double) + m)]
}

private Map findEntityByName(String name, String type = null) {
    String target = name?.toString()?.trim()?.toLowerCase() ?: ""
    if (!target) return null
    for (Map meta : ((state.esphomeEntities ?: [:]).values() as List)) {
        boolean match = target == meta.name?.toString()?.toLowerCase() || target == meta.objectId?.toString()?.toLowerCase()
        if (match && (!type || type == meta.type?.toString())) return meta
    }
    return null
}

private boolean isDangerousEntity(String name) {
    String n = name?.toString()?.toLowerCase() ?: ""
    return (n ==~ /.*(factory\s*reset|full\s*erase|flash|xmos\s*hardware\s*reset).*/)
}

private boolean setSwitchEntityState(Map meta, boolean onState) {
    if (!meta || meta.type != "switch") { reportError("ESPHome switch entity not found"); return false }
    byte[] payload = concatBytes(protoFixed32(1, meta.key as long), protoVarint(2, onState ? 1L : 0L))
    return sendApiFrame(33, payload)
}

private boolean setLightEntityState(Map meta, boolean onState) {
    if (!meta || meta.type != "light") { reportError("ESPHome light entity not found"); return false }
    byte[] payload = concatBytes(protoFixed32(1, meta.key as long), protoVarint(2, 1L), protoVarint(3, onState ? 1L : 0L))
    return sendApiFrame(32, payload)
}

private boolean setLightEntityValues(Map meta, boolean enabled, double brightness, double hueValue, double saturationValue) {
    if (!meta || meta.type != "light") { reportError("ESPHome light entity not found"); return false }
    List rgb = hsvToRgb(hueValue, saturationValue)
    long r = float32Bits(rgb[0] as double)
    long g = float32Bits(rgb[1] as double)
    long b = float32Bits(rgb[2] as double)
    double normalizedBrightness = ledBrightnessPercent(brightness) / 100.0d
    byte[] payload = concatBytes(protoFixed32(1, meta.key as long), protoVarint(2, 1L), protoVarint(3, enabled ? 1L : 0L), protoVarint(4, 1L), protoFixed32(5, float32Bits(normalizedBrightness)), protoVarint(6, 1L), protoFixed32(7, r), protoFixed32(8, g), protoFixed32(9, b), protoVarint(14, 1L), protoVarint(15, 0L), protoVarint(22, 1L), protoVarint(23, 35L))
    return sendApiFrame(32, payload)
}

private long discoveredMediaPlayerKey() {
    Map meta = findEntityByName(settings.mediaPlayerEntityName?.toString() ?: "Media Player", "media_player")
    if (meta?.key != null) return meta.key as long
    return mediaPlayerKey()
}

private boolean sendMediaPlayerCommand(int command, boolean announcement = false) {
    if (!state.apiReady) { reportError("ESPHome API is not connected"); return false }
    byte[] payload = concatBytes(protoFixed32(1, discoveredMediaPlayerKey()), protoVarint(2, 1L), protoVarint(3, command as long), protoVarint(8, 1L), protoVarint(9, announcement ? 1L : 0L))
    return sendApiFrame(65, payload)
}

private boolean sendMediaPlayerVolume(double volume) {
    if (!state.apiReady) { reportError("ESPHome API is not connected"); return false }
    double normalized = Math.max(0.0d, Math.min(100.0d, volume)) / 100.0d
    byte[] payload = concatBytes(protoFixed32(1, discoveredMediaPlayerKey()), protoVarint(4, 1L), protoFixed32(5, float32Bits(normalized)))
    return sendApiFrame(65, payload)
}

private boolean setMicrophoneMute(boolean muted) {
    Map meta = findEntityByName(settings.muteEntityName?.toString() ?: "Mute Microphones", "switch")
    if (!meta) { reportError("Mute Microphones switch was not discovered; refresh entities first"); return false }
    return setSwitchEntityState(meta, muted)
}

def on() { setMicrophoneMute(true) }
def off() { setMicrophoneMute(false) }

def setRadarTunerEnabled(Number enabled) {
    Map meta = findEntityByName("Radar Tuner WebUI", "switch")
    if (!meta) { reportError("Radar Tuner WebUI switch was not discovered; refresh entities first"); return }
    setSwitchEntityState(meta, enabled != null && (enabled as Number).intValue() != 0)
}

def setEntity(String entityName, String value) {
    Map meta = findEntityByName(entityName)
    if (!meta) { reportError("ESPHome entity not found: ${entityName}"); return }
    String v = value?.toString()?.trim() ?: ""
    if (meta.type == "switch") {
        String lower = v.toLowerCase()
        if (!(lower in ["on", "off", "true", "false", "1", "0"])) { reportError("Switch value must be on or off"); return }
        setSwitchEntityState(meta, lower in ["on", "true", "1"])
    } else if (meta.type == "number") {
        try { setNumberEntity(entityName, v as Double) } catch (ignored) { reportError("Number value is invalid") }
    } else if (meta.type == "select") {
        selectEntityOption(entityName, v)
    } else if (meta.type == "light") {
        String lower = v.toLowerCase()
        if (!(lower in ["on", "off", "true", "false", "1", "0"])) { reportError("Light value must be on or off"); return }
        setLightEntityState(meta, lower in ["on", "true", "1"])
    } else if (meta.type == "media_player") {
        String lower = v.toLowerCase()
        if (lower == "play") sendMediaPlayerCommand(0)
        else if (lower == "pause") sendMediaPlayerCommand(1)
        else if (lower == "stop") sendMediaPlayerCommand(2)
        else if (lower == "mute") sendMediaPlayerCommand(3)
        else if (lower == "unmute") sendMediaPlayerCommand(4)
        else if (v ==~ /^https?:\/\/.+/) playMediaUrl(v)
        else reportError("Media player value must be play, pause, stop, mute, unmute, or an HTTP(S) URL")
    } else reportError("${meta.type} entity does not support setEntity")
}

def setNumberEntity(String entityName, Number value) {
    Map meta = findEntityByName(entityName, "number")
    if (!meta) { reportError("ESPHome number entity not found: ${entityName}"); return }
    double number = value as double
    if (meta.min != null && number < (meta.min as double)) { reportError("Value is below this entity's minimum ${meta.min}"); return }
    if (meta.max != null && number > (meta.max as double)) { reportError("Value is above this entity's maximum ${meta.max}"); return }
    byte[] payload = concatBytes(protoFixed32(1, meta.key as long), protoFixed32(2, float32Bits(number)))
    sendApiFrame(51, payload)
}

def setTemperatureOffset(Number offsetC) { setNumberEntity("Offset Temperature", offsetC) }
def setHumidityOffset(Number offsetPercent) { setNumberEntity("Offset Humidity", offsetPercent) }

private String activeTemperatureScale() {
    String hubScale = "C"
    try { hubScale = getTemperatureScale()?.toString() ?: "C" } catch (ignored) { }
    return resolveTemperatureScale(settings.temperatureUnit?.toString() ?: "Hubitat default", hubScale)
}

def selectEntityOption(String entityName, String option) {
    Map meta = findEntityByName(entityName, "select")
    if (!meta) { reportError("ESPHome select entity not found: ${entityName}"); return }
    if ((meta.options ?: []).size() && !((meta.options ?: []).contains(option?.toString()))) { reportError("Option is not advertised for ${entityName}"); return }
    byte[] payload = concatBytes(protoFixed32(1, meta.key as long), protoString(2, option?.toString() ?: ""))
    sendApiFrame(54, payload)
}

def pressEntityButton(String entityName) {
    Map meta = findEntityByName(entityName, "button")
    if (!meta) { reportError("ESPHome button entity not found: ${entityName}"); return }
    if (isDangerousEntity(meta.name?.toString()) && settings.allowDestructiveCommands != true) {
        reportError("Blocked dangerous action '${meta.name}'. Enable the dangerous-command preference only if you intend to flash/erase/reset firmware.")
        return
    }
    sendApiFrame(62, protoFixed32(1, meta.key as long))
}

def callService(String serviceName) {
    String target = serviceName?.toString()?.trim()?.toLowerCase() ?: ""
    Map service = ((state.esphomeServices ?: [:]).values() as List).find { it.name?.toString()?.toLowerCase() == target }
    if (!service) { reportError("ESPHome action service was not advertised: ${serviceName}"); return }
    if ((service.args ?: []).size() > 0) { reportError("This driver only calls no-argument ESPHome services"); return }
    sendApiFrame(42, protoFixed32(1, service.key as long))
}

def setLedRing(String enabled, Number brightness) {
    Boolean onState = normalizeLedEnabled(enabled)
    if (onState == null) { reportError("Enabled must be on or off"); return }
    Map meta = findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light")
    if (!meta) { reportError("LED Ring light was not discovered; refresh entities first"); return }
    setLightEntityValues(meta, onState.booleanValue(), ledBrightnessPercent(brightness), currentLedHue(), currentLedSaturation())
}

def setLedBrightness(Number brightness) {
    Map meta = findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light")
    if (!meta) { reportError("LED Ring light was not discovered; refresh entities first"); return }
    Map current = (state.esphomeEntityStates ?: [:])[meta.key.toString()] as Map
    List hs = current ? rgbToHsv((current.red ?: 0.0d) as double, (current.green ?: 0.0d) as double, (current.blue ?: 0.0d) as double) : [0.0d, 100.0d]
    boolean enabled = current?.state == true
    setLightEntityValues(meta, enabled, brightness as double, hs[0] as double, hs[1] as double)
}

def setColor(Map color) {
    if (!color) { reportError("Color map is required"); return }
    Map meta = findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light")
    if (!meta) { reportError("LED Ring light was not discovered; refresh entities first"); return }
    double hueValue = color.hue != null ? color.hue as double : 0.0d
    double saturationValue = color.saturation != null ? color.saturation as double : 100.0d
    double brightness = color.level != null ? ledBrightnessPercent(color.level) : 100.0d
    setLightEntityValues(meta, true, brightness, hueValue, saturationValue)
}
def setHue(Number hueValue) {
    Map meta = findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light")
    if (!meta) { reportError("LED Ring light was not discovered; refresh entities first"); return }
    setLightEntityValues(meta, true, currentLedBrightness(), hueValue as double, currentLedSaturation())
}
def setSaturation(Number saturationValue) {
    Map meta = findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light")
    if (!meta) { reportError("LED Ring light was not discovered; refresh entities first"); return }
    setLightEntityValues(meta, true, currentLedBrightness(), currentLedHue(), saturationValue as double)
}
private double currentLedBrightness() { Map m=findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light"); Map v=m ? (state.esphomeEntityStates ?: [:])[m.key.toString()] as Map : null; return v ? ((v.brightness ?: 0.66d) as double)*100.0d : 66.0d }
private double currentLedHue() { Map m=findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light"); Map v=m ? (state.esphomeEntityStates ?: [:])[m.key.toString()] as Map : null; List hs=v ? rgbToHsv((v.red ?: 0.0d) as double,(v.green ?: 0.0d) as double,(v.blue ?: 0.0d) as double) : [0.0d,100.0d]; return hs[0] as double }
private double currentLedSaturation() { Map m=findEntityByName(settings.ledRingEntityName?.toString() ?: "LED Ring", "light"); Map v=m ? (state.esphomeEntityStates ?: [:])[m.key.toString()] as Map : null; List hs=v ? rgbToHsv((v.red ?: 0.0d) as double,(v.green ?: 0.0d) as double,(v.blue ?: 0.0d) as double) : [0.0d,100.0d]; return hs[1] as double }

def playMediaUrl(String url) { playAudioUrl(url) }
def playTrack(String url) { playMediaUrl(url) }
def setTrack(String url) { playMediaUrl(url) }
def resumeTrack(String url) { playMediaUrl(url) }
def restoreTrack(String url) { playMediaUrl(url) }
def play() { sendMediaPlayerCommand(0) }
def pause() { sendMediaPlayerCommand(1) }
def stop() { sendMediaPlayerCommand(2) }
def mute() { sendMediaPlayerCommand(3) }
def unmute() { sendMediaPlayerCommand(4) }
def volumeUp() { sendMediaPlayerCommand(6) }
def volumeDown() { sendMediaPlayerCommand(7) }
def setVolume(Number volume) { sendMediaPlayerVolume(volume as double) }
def setLevel(Number level) { sendMediaPlayerVolume(level as double) }
def playText(String text) { speak(text, 100, "") }
def nextTrack() { reportError("Satellite1 ESPHome API does not expose a next-track command for this media pipeline") }
def previousTrack() { reportError("Satellite1 ESPHome API does not expose a previous-track command for this media pipeline") }

def installEntityUpdate(String entityName) {
    if (settings.allowDestructiveCommands != true) { reportError("Firmware updates are disabled until Allow firmware reset/flash commands is enabled"); return }
    Map meta = findEntityByName(entityName, "update")
    if (!meta) { reportError("ESPHome update entity not found: ${entityName}"); return }
    sendApiFrame(118, concatBytes(protoFixed32(1, meta.key as long), protoVarint(2, 1L)))
}

private void handleVoiceAssistantRequest(Map fields) {
    boolean start = protoNumber(fields, 1, 0L) != 0L
    if (!start) {
        if (state.audioActive) {
            boolean hasAudio = ((state.audioBytes ?: 0) as Integer) > 0
            boolean deferred = deferVoiceCaptureEnd()
            recordCaptureEndSignal(deferred ? "voice-assistant-request-stop-deferred" : "voice-assistant-request-stop")
            if (!deferred) {
                if (hasAudio) finishAudioCapture()
                else abortNoSpeech("Voice capture stopped before speech")
            }
        }
        return
    }
    long guardUntil = (state.playbackGuardUntil ?: 0L) as long
    if (playbackGuardActive(now(), guardUntil)) {
        sendApiFrame(91, protoVarint(2, 1L))
        sendVoiceEvent(12, [:])
        sendVoiceEvent(2, [:])
        sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
        return
    }
    state.conversationId = protoText(fields, 2, "")
    state.audioChunks = []
    state.audioBytes = 0
    state.audioActive = true
    state.audioFinalizing = false
    state.captureEndRequested = false
    unschedule("minimumListenWindowWatchdog")
    state.audioCaptureMs = 0
    state.captureStartedAt = now()
    state.speechSeen = false
    state.silenceMs = 0
    state.lastVoiceAudioAt = 0L
    unschedule("voiceSilenceWatchdog")
    state.audioLastProgressAt = 0L
    state.voiceAudioFrames = 0
    state.voiceAudioDataBytes = 0
    state.voiceAudioData2Bytes = 0
    state.voiceAudioProgressAt = 0L
    sendEvent(name: "audioFrameCount", value: 0)
    sendEvent(name: "audioDataBytes", value: 0)
    sendEvent(name: "audioData2Bytes", value: 0)
    sendEvent(name: "audioTotalBytes", value: 0)
    sendEvent(name: "lastAudioFrameAt", value: "")
    resetVadTelemetry()
    state.captureSequence = ((state.captureSequence ?: 0) as Integer) + 1
    state.activeCaptureSequence = state.captureSequence
    state.captureActive = true
    state.captureStopReason = ""
    state.captureEndSignal = "listening"
    state.lateAudioFrames = 0
    state.lateAudioBytes = 0
    state.lateAudioProgressAt = 0L
    sendEvent(name: "captureSequence", value: state.captureSequence)
    sendEvent(name: "captureActive", value: "true")
    sendEvent(name: "captureStopReason", value: "")
    sendEvent(name: "captureEndSignal", value: "listening")
//    sendEvent(name: "lateAudioFrames", value: 0)
//    sendEvent(name: "lateAudioBytes", value: 0)
    String wake = protoText(fields, 5, "")
    sendEvent(name: "lastWakeWord", value: wake)
    sendEvent(name: "connectionStatus", value: "Listening")
    // Explicitly select API_AUDIO on this TCP connection (port 0), not the UDP sink.
    if (!sendApiFrame(91, protoVarint(1, 0L))) {
        abortNoSpeech("Could not subscribe to Voice PE audio stream")
        return
    }
    // ESPHome Voice PE firmware uses these events for its LED-ring phases.
    sendVoiceEvent(1, [:])  // VOICE_ASSISTANT_RUN_START
    sendVoiceEvent(11, [:]) // VOICE_ASSISTANT_STT_VAD_START: listening
    runIn(captureWallLimitSeconds(), "captureWallWatchdog")
    runIn(calculateNoSpeechWallTimeoutSeconds(settings.noSpeechTimeoutMs), "noSpeechWallWatchdog")
}

private void handleVoiceAssistantAudio(Map fields) {
    byte[] data = protoBytes(fields, 1)
    byte[] data2 = protoBytes(fields, 3)
    if (!state.audioActive || state.captureActive != true || state.audioFinalizing) {
        recordLateAudio(data.length + data2.length)
        return
    }
    state.voiceAudioFrames = ((state.voiceAudioFrames ?: 0) as Integer) + 1
    state.voiceAudioDataBytes = ((state.voiceAudioDataBytes ?: 0) as Integer) + data.length
    state.voiceAudioData2Bytes = ((state.voiceAudioData2Bytes ?: 0) as Integer) + data2.length
    long telemetryNow = now()
    long previousTelemetry = (state.voiceAudioProgressAt ?: 0L) as long
    if (previousTelemetry == 0L || telemetryNow - previousTelemetry >= 1000L) {
        sendEvent(name: "audioFrameCount", value: state.voiceAudioFrames)
        sendEvent(name: "audioDataBytes", value: state.voiceAudioDataBytes)
        sendEvent(name: "audioData2Bytes", value: state.voiceAudioData2Bytes)
        sendEvent(name: "audioTotalBytes", value: ((state.voiceAudioDataBytes ?: 0) as Integer) + ((state.voiceAudioData2Bytes ?: 0) as Integer))
        sendEvent(name: "lastAudioFrameAt", value: new Date(telemetryNow).format("yyyy-MM-dd'T'HH:mm:ss.SSSZ"))
        state.voiceAudioProgressAt = telemetryNow
    }
    String channel = settings.audioChannel?.toString() ?: "Auto"
    byte[] audio = selectVoiceAudioBytes(data, data2, channel)
    if (audio.length > 0) {
        int total = ((state.audioBytes ?: 0) as Integer) + audio.length
        int maxBytes = clamp(settings.maxAudioBytes, 1000000, 1024, 2000000)
        if (total > maxBytes) {
            reportError("Voice utterance reached ${maxBytes} bytes; submitting captured audio")
            finishAudioCapture()
            return
        }
        if (!(state.audioChunks instanceof List)) state.audioChunks = []
        state.audioChunks << bytesToHex(audio)
        state.audioBytes = total
        int sampleWidth = clamp(settings.sampleWidth, 2, 1, 4)
        if (sampleWidth != 2) {
            reportError("Voice PE VAD requires 16-bit PCM; configured width is ${sampleWidth}")
            abortNoSpeech("Unsupported PCM sample width")
            return
        }
        int sampleRate = clamp(settings.sampleRate, 16000, 8000, 96000)
        int sampleCount = (audio.length / sampleWidth) as Integer
        int chunkMs = (int)((sampleCount * 1000.0d) / sampleRate)
        if (chunkMs < 1) chunkMs = 1
        state.audioCaptureMs = ((state.audioCaptureMs ?: 0) as Integer) + chunkMs
        state.lastVoiceAudioAt = now()
        double meanSquare = pcmMeanSquare16(audio)
        state.vadMeanSquare = meanSquare
        int chunkRms = Math.round(Math.sqrt(Math.max(0.0d, meanSquare))) as Integer
        state.vadPeakRms = Math.max((state.vadPeakRms ?: 0) as Integer, chunkRms)
        int threshold = clamp(settings.vadThreshold, 500, 1, 10000)
        boolean firstSpeechDetected = false
        boolean aboveThreshold = meanSquare >= ((double)threshold * (double)threshold)
        if (state.speechSeen != true) {
            if (aboveThreshold) {
                int candidateMs = ((state.vadSpeechCandidateMs ?: 0) as Integer) + chunkMs
                if ((state.vadSpeechCandidateMs ?: 0) as Integer == 0) {
                    state.vadCandidateStartMs = Math.max(0, ((state.audioCaptureMs ?: 0) as Integer) - chunkMs)
                }
                state.vadSpeechCandidateMs = candidateMs
                state.vadCandidateSilenceMs = 0
                if (speechQualificationReached(candidateMs)) {
                    state.vadFirstSpeechMs = (state.vadCandidateStartMs ?: 0) as Integer
                    state.speechSeen = true
                    unschedule("noSpeechWallWatchdog")
                    state.vadSpeechCandidateMs = 0
                    state.vadCandidateSilenceMs = 0
                    state.vadCandidateStartMs = 0
                    state.silenceMs = 0
                    firstSpeechDetected = true
                }
            } else if (((state.vadSpeechCandidateMs ?: 0) as Integer) > 0) {
                int candidateSilenceMs = ((state.vadCandidateSilenceMs ?: 0) as Integer) + chunkMs
                if (candidateSilenceMs >= 100) {
                    state.vadSpeechCandidateMs = 0
                    state.vadCandidateSilenceMs = 0
                    state.vadCandidateStartMs = 0
                } else {
                    state.vadCandidateSilenceMs = candidateSilenceMs
                }
            }
        }
        if (state.speechSeen == true) {
            if (aboveThreshold) {
                state.silenceMs = 0
            } else {
                state.silenceMs = ((state.silenceMs ?: 0) as Integer) + chunkMs
            }
        }
        emitVadTelemetry(meanSquare, firstSpeechDetected)
        long currentTime = now()
        long lastProgress = (state.audioLastProgressAt ?: 0L) as long
        if (lastProgress == 0L || currentTime - lastProgress >= 1000L) {
            sendEvent(name: "lastAudioBytes", value: total)
            state.audioLastProgressAt = currentTime
        }
    }
    if (protoNumber(fields, 2, 0L) != 0L) {
        boolean deferred = deferVoiceCaptureEnd()
        recordCaptureEndSignal(deferred ? "voice-audio-end-deferred" : "voice-audio-end")
        if (deferred) return
        if ((state.audioBytes ?: 0) > 0) finishAudioCapture()
        else abortNoSpeech("Voice audio ended before speech")
        return
    }
    if (audio.length > 0 && state.speechSeen == true) scheduleVoiceSilenceWatchdog()
    if (state.speechSeen && (state.silenceMs ?: 0) >= configuredEndSilenceMs(settings.endSilenceMs)) {
        boolean deferred = deferVoiceCaptureEnd()
        recordCaptureEndSignal(deferred ? "vad-silence-deferred" : "vad-silence")
        if (deferred) return
        finishAudioCapture()
        return
    }
    if (!state.speechSeen && (state.audioCaptureMs ?: 0) >= configuredNoSpeechTimeoutMs(settings.noSpeechTimeoutMs)) {
        abortNoSpeech("No speech detected before timeout")
    }
}

private void recordCaptureEndSignal(String reason) {
    String current = state.captureEndSignal?.toString() ?: "listening"
    if (current in ["", "none", "listening"]) state.captureEndSignal = reason ?: "unknown"
    sendEvent(name: "captureEndSignal", value: state.captureEndSignal?.toString() ?: "unknown", isStateChange: true)
}

private boolean deferVoiceCaptureEnd() {
    long startedAt = (state.captureStartedAt ?: 0L) as long
    if (minimumListenWindowElapsed(startedAt, now(), settings.minimumListenWindowMs)) return false
    state.captureEndRequested = true
    if (state.speechSeen == true) scheduleVoiceSilenceWatchdog()
    else scheduleMinimumListenWindowWatchdog()
    return true
}

private void scheduleMinimumListenWindowWatchdog() {
    if (!state.audioActive || state.audioFinalizing || state.captureEndRequested != true) return
    long remaining = minimumListenWindowRemainingMs((state.captureStartedAt ?: 0L) as long, now(), settings.minimumListenWindowMs)
    if (remaining <= 0L) return
    int delaySeconds = Math.max(1, ((remaining + 999L) / 1000L) as Integer)
    runIn(delaySeconds, "minimumListenWindowWatchdog", [overwrite: true])
}

def minimumListenWindowWatchdog() {
    if (!state.audioActive || state.audioFinalizing || state.captureEndRequested != true) return
    long remaining = minimumListenWindowRemainingMs((state.captureStartedAt ?: 0L) as long, now(), settings.minimumListenWindowMs)
    if (remaining > 0L) {
        scheduleMinimumListenWindowWatchdog()
        return
    }
    if (state.speechSeen == true) {
        long silenceRemaining = voiceSilenceRemainingMs(true, true,
            (state.captureStartedAt ?: 0L) as long,
            (state.lastVoiceAudioAt ?: 0L) as long,
            now(), settings.endSilenceMs, settings.minimumListenWindowMs)
        if (silenceRemaining > 0L) scheduleVoiceSilenceWatchdog()
        else {
            recordCaptureEndSignal("minimum-window-watchdog")
            finishAudioCapture()
        }
    }
}

private void scheduleVoiceSilenceWatchdog() {
    if (!state.audioActive || state.audioFinalizing || state.speechSeen != true) return
    unschedule("voiceSilenceWatchdog")
    long remaining = voiceSilenceRemainingMs(true, true,
        (state.captureStartedAt ?: 0L) as long,
        (state.lastVoiceAudioAt ?: 0L) as long,
        now(), settings.endSilenceMs, settings.minimumListenWindowMs)
    if (remaining <= 0L) return
    int delaySeconds = Math.max(1, ((remaining + 999L) / 1000L) as Integer)
    runIn(delaySeconds, "voiceSilenceWatchdog")
}

def voiceSilenceWatchdog() {
    if (!state.audioActive || state.audioFinalizing || state.speechSeen != true) return
    long remaining = voiceSilenceRemainingMs(true, true,
        (state.captureStartedAt ?: 0L) as long,
        (state.lastVoiceAudioAt ?: 0L) as long,
        now(), settings.endSilenceMs, settings.minimumListenWindowMs)
    if (remaining == 0L) {
        state.silenceMs = Math.max((state.silenceMs ?: 0) as Integer, configuredEndSilenceMs(settings.endSilenceMs))
        recordCaptureEndSignal("voice-silence-watchdog")
        finishAudioCapture()
        return
    }
    if (remaining < 0L) return
    int delaySeconds = Math.max(1, ((remaining + 999L) / 1000L) as Integer)
    runIn(delaySeconds, "voiceSilenceWatchdog")
}

private void recordLateAudio(int byteCount) {
    if (byteCount <= 0) return
    state.lateAudioFrames = ((state.lateAudioFrames ?: 0) as Integer) + 1
    state.lateAudioBytes = ((state.lateAudioBytes ?: 0) as Integer) + byteCount
    long currentTime = now()
    long lastProgress = (state.lateAudioProgressAt ?: 0L) as long
    if (lastProgress == 0L || currentTime - lastProgress >= 1000L) {
//        sendEvent(name: "lateAudioFrames", value: state.lateAudioFrames)
//        sendEvent(name: "lateAudioBytes", value: state.lateAudioBytes)
        state.lateAudioProgressAt = currentTime
    }
}

private double pcmMeanSquare16(byte[] pcm) {
    if (pcm == null || pcm.length < 2) return 0.0d
    long sumSquares = 0L
    int samples = 0
    for (int i = 0; i + 1 < pcm.length; i += 2) {
        int sample = (pcm[i] & 0xff) | ((pcm[i + 1] & 0xff) << 8)
        if (sample >= 32768) sample -= 65536
        sumSquares += ((long)sample * (long)sample)
        samples++
    }
    return samples > 0 ? ((double)sumSquares / (double)samples) : 0.0d
}

/* Publish aggregate VAD diagnostics only; never publish PCM samples or audio hex. */
private void emitVadTelemetry(double meanSquare, boolean force = false) {
    long currentTime = now()
    long lastTelemetry = (state.vadTelemetryAt ?: 0L) as long
    if (!force && lastTelemetry > 0L && currentTime - lastTelemetry < 1000L) return
    int rms = Math.round(Math.sqrt(Math.max(0.0d, meanSquare))) as Integer
    rms = Math.max(0, Math.min(32768, rms))
    int threshold = clamp(settings.vadThreshold, 500, 1, 10000)
    sendEvent(name: "vadRms", value: rms)
    sendEvent(name: "vadPeakRms", value: (state.vadPeakRms ?: 0) as Integer)
    sendEvent(name: "vadSpeechSeen", value: state.speechSeen == true ? "true" : "false")
    sendEvent(name: "vadFirstSpeechMs", value: (state.vadFirstSpeechMs ?: 0) as Integer)
    sendEvent(name: "vadSilenceMs", value: (state.silenceMs ?: 0) as Integer)
    sendEvent(name: "vadCaptureMs", value: (state.audioCaptureMs ?: 0) as Integer)
    sendEvent(name: "vadThreshold", value: threshold)
    state.vadTelemetryAt = currentTime
}

private void resetVadTelemetry() {
    state.vadMeanSquare = 0.0d
    state.vadPeakRms = 0
    state.vadFirstSpeechMs = 0
    state.vadSpeechCandidateMs = 0
    state.vadCandidateSilenceMs = 0
    state.vadCandidateStartMs = 0
    state.vadTelemetryAt = 0L
    emitVadTelemetry(0.0d, true)
}

private boolean speechQualificationReached(int activeMs) {
    return activeMs >= 100
}

private int calculateNoSpeechWallTimeoutSeconds(Object timeoutValue) {
    int timeoutMs = configuredNoSpeechTimeoutMs(timeoutValue)
    return Math.max(1, ((timeoutMs + 999) / 1000) as Integer)
}

def noSpeechWallWatchdog() {
    if (!state.audioActive || state.audioFinalizing || state.speechSeen) return
    abortNoSpeech("No speech detected before wall-clock timeout")
}

private void abortNoSpeech(String reason) {
    unschedule("captureWallWatchdog")
    unschedule("noSpeechWallWatchdog")
    unschedule("voiceSilenceWatchdog")
    unschedule("minimumListenWindowWatchdog")
    recordCaptureEndSignal("no-speech-abort")
    emitVadTelemetry((state.vadMeanSquare ?: 0.0d) as double, true)
    state.audioActive = false
    state.audioFinalizing = false
    state.captureActive = false
    state.captureStartedAt = 0L
    state.captureEndRequested = false
    state.captureStopReason = reason ?: "aborted"
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    state.audioChunks = []
    state.audioBytes = 0
    sendEvent(name: "lastAudioBytes", value: 0)
    state.audioCaptureMs = 0
    state.speechSeen = false
    state.silenceMs = 0
    sendVoiceEvent(12, [:])
    sendVoiceEvent(2, [:])
    setVoiceAssistantSubscription(true)
    reportError(reason)
    sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
}

private void finishAudioCapture() {
    if (state.audioFinalizing) return
    unschedule("captureWallWatchdog")
    unschedule("noSpeechWallWatchdog")
    unschedule("voiceSilenceWatchdog")
    unschedule("minimumListenWindowWatchdog")
    emitVadTelemetry((state.vadMeanSquare ?: 0.0d) as double, true)
    state.audioFinalizing = true
    state.audioActive = false
    state.captureStartedAt = 0L
    state.captureEndRequested = false
    String audioHex = (state.audioChunks ?: []).join("")
    int audioBytes = (state.audioBytes ?: 0) as Integer
    state.captureActive = false
    state.captureStopReason = audioBytes > 0 ? "submitted-to-pipeline" : "ended-without-audio"
    if ((state.captureEndSignal?.toString() ?: "listening") in ["", "none", "listening"]) recordCaptureEndSignal("capture-finished")
    else sendEvent(name: "captureEndSignal", value: state.captureEndSignal.toString(), isStateChange: true)
    sendEvent(name: "audioFrameCount", value: (state.voiceAudioFrames ?: 0) as Integer)
    sendEvent(name: "audioDataBytes", value: (state.voiceAudioDataBytes ?: 0) as Integer)
    sendEvent(name: "audioData2Bytes", value: (state.voiceAudioData2Bytes ?: 0) as Integer)
    sendEvent(name: "audioTotalBytes", value: ((state.voiceAudioDataBytes ?: 0) as Integer) + ((state.voiceAudioData2Bytes ?: 0) as Integer))
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    sendEvent(name: "lastAudioBytes", value: audioBytes)
    state.audioChunks = []
    if (!audioHex || audioBytes <= 0) {
        reportError("Voice PE ended capture without audio")
        sendVoiceEvent(12, [:])
        sendVoiceEvent(2, [:])
        setVoiceAssistantSubscription(true)
        state.audioFinalizing = false
        sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
        return
    }
    // Keep the Voice PE assistant subscribed while the selected Hubitat STT and LLM services process the turn; this lets firmware continue its normal phase updates.
    sendVoiceEvent(12, [:]) // VOICE_ASSISTANT_STT_VAD_END
    if (settings.externalPipelineMode != true) {
        state.audioFinalizing = false
        state.sttPending = false
        String message = "External pipeline mode is disabled; captured audio was not handed off"
        sendEvent(name: "voicePipelineStatus", value: message)
        reportError(message)
        sendVoiceEvent(2, [:])
        setVoiceAssistantSubscription(true)
        sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
        return
    }
    int maxExternalBytes = clamp(settings.maxExternalAudioBytes, 500000, 1024, 1000000) as Integer
    if (audioBytes > maxExternalBytes) {
        state.audioFinalizing = false
        state.sttPending = false
        String message = "Captured PCM exceeds external event limit (${audioBytes} > ${maxExternalBytes})"
        sendEvent(name: "voicePipelineStatus", value: "Error: captured PCM exceeds event limit")
        reportError(message)
        sendVoiceEvent(2, [:])
        setVoiceAssistantSubscription(true)
        sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
        return
    }
    sendEvent(name: "capturedAudioRate", value: clamp(settings.sampleRate, 16000, 8000, 96000))
    sendEvent(name: "capturedAudioWidth", value: clamp(settings.sampleWidth, 2, 1, 4))
    sendEvent(name: "capturedAudioChannels", value: 1)
    sendEvent(name: "capturedAudioHex", value: audioHex, isStateChange: true, displayed: false)
    sendEvent(name: "voicePipelineStatus", value: "Captured audio ready", isStateChange: true)
    state.sttPending = true
    state.audioFinalizing = false
    sendEvent(name: "connectionStatus", value: "Awaiting external pipeline")
}

def clearCapturedAudio() {
    device.deleteCurrentState("capturedAudioHex")
}

def reportVoicePipelineStatus(String status) {
    String clean = status?.toString()?.replaceAll(/[\r\n]+/, " ")?.take(160) ?: "Unknown"
    sendEvent(name: "voicePipelineStatus", value: clean, isStateChange: true)
}

def sendTranscript(String transcript) {
    if (!state.apiReady) { reportError("Voice PE API is not connected"); return }
    String clean = transcript?.trim() ?: ""
    state.sttPending = false
    sendEvent(name: "lastError", value: "None")
    sendEvent(name: "lastTranscript", value: clean)
    sendEvent(name: "phraseSpoken", value: clean)
    sendEvent(name: "connectionStatus", value: "Awaiting response")
    state.awaitingResponse = true
    if (!sendVoiceEvent(4, [text: clean])) {
        state.awaitingResponse = false
        reportError("Could not deliver transcript to Voice PE")
        sendVoiceEvent(2, [:])
        setVoiceAssistantSubscription(true)
        return
    }
    runIn(600, "finishConversation", [overwrite: true])
}

def speak(String text, Number volume, String voice) {
    if (!text?.trim()) { reportError("Text is required"); return }
    String message = "Direct synthesis is disabled; use the selected TTS service and playAudioUrl"
    reportVoicePipelineStatus(message)
    if (debugLogging) log.warn message
}

def playAudioUrl(String url) {
    beginUrlPlayback(url, 30000)
}

def playAudioUrlTimed(String url, Number audioBytes, Number sampleRate) {
    int guardMs = calculatePlaybackGuardMs(
        clamp(audioBytes, 0, 0, 2000000),
        clamp(sampleRate, 22050, 8000, 96000), 2)
    beginUrlPlayback(url, guardMs)
}

private void beginUrlPlayback(String url, int guardMs) {
    if (!url || !(url ==~ /^https?:\/\/.+/)) { reportError("Playback URL must be an http(s) URL"); return }
    if (!state.apiReady) { reportError("Voice PE API is not connected"); return }
    int boundedGuardMs = Math.max(1000, Math.min(120000, guardMs))
    unschedule("finishVoicePlayback")
    state.playbackGuardUntil = now() + boundedGuardMs
    boolean wasAwaitingResponse = state.awaitingResponse == true
    if (wasAwaitingResponse) {
        state.awaitingResponse = false
        state.conversationId = ""
        unschedule("finishConversation")
    }
    // Use the media-player URL command for every response. The VA TTS_END
    // announcement path can report ANNOUNCING then IDLE without fetching the URL.
    sendMediaPlayerUrl(url, null)
    sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
    runIn(Math.max(1, ((boundedGuardMs + 999) / 1000) as Integer), "finishVoicePlayback", [overwrite: true])
}

def playFile(String url) { playAudioUrl(url) }

def stopPlayback() {
    if (!state.apiReady) { reportError("Voice PE API is not connected"); return }
    long key = mediaPlayerKey()
    byte[] payload = concatBytes(protoFixed32(1, key), protoVarint(2, 1), protoVarint(3, 2),
                                 protoVarint(8, 1), protoVarint(9, 1))
    sendApiFrame(65, payload)
    if (state.awaitingResponse || playbackGuardActive(now(), (state.playbackGuardUntil ?: 0L) as long)) {
        sendVoiceEvent(2, [:])
        state.awaitingResponse = false
        state.conversationId = ""
    }
    state.playbackGuardUntil = 0L
    unschedule("finishVoicePlayback")
    if (state.apiReady) setVoiceAssistantSubscription(true)
    sendEvent(name: "playbackStatus", value: "idle")
}

def finishVoicePlayback() {
    if (state.awaitingResponse) return
    if (state.audioActive) {
        unschedule("captureWallWatchdog")
        unschedule("noSpeechWallWatchdog")
        state.audioActive = false
        state.captureActive = false
        state.captureStopReason = "playback-finish"
        state.audioFinalizing = false
        state.audioChunks = []
        state.audioBytes = 0
        state.audioCaptureMs = 0
        state.speechSeen = false
        state.silenceMs = 0
        sendEvent(name: "lastAudioBytes", value: 0)
        sendEvent(name: "captureActive", value: "false")
        sendEvent(name: "captureStopReason", value: state.captureStopReason)
        sendVoiceEvent(12, [:])
    }
    if (state.apiReady) sendVoiceEvent(2, [:])
    state.playbackGuardUntil = 0L
    if (state.apiReady) setVoiceAssistantSubscription(true)
    sendEvent(name: "playbackStatus", value: "idle")
    sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
}

private void sendMediaPlayerUrl(String url, Object volume) {
    long key = mediaPlayerKey()
    byte[] payload = concatBytes(protoFixed32(1, key), protoVarint(2, 1), protoVarint(3, 0),
                                 protoVarint(6, 1), protoString(7, url), protoVarint(8, 1), protoVarint(9, 1))
    if (volume != null) payload = concatBytes(payload, protoVarint(4, 1), protoFixed32(5, float32Bits(clamp(volume, 100, 0, 100) / 100.0d)))
    if (sendApiFrame(65, payload)) {
        sendEvent(name: "lastAudioURL", value: url)
        sendEvent(name: "playbackStatus", value: "playing")
    }
}

private void sendMediaPlayerVolume(Object volume) {
    byte[] payload = concatBytes(protoFixed32(1, mediaPlayerKey()), protoVarint(4, 1),
                                 protoFixed32(5, float32Bits(clamp(volume, 100, 0, 100) / 100.0d)))
    sendApiFrame(65, payload)
}

private long mediaPlayerKey() {
    try {
        Map meta = findEntityByName(settings.mediaPlayerEntityName?.toString() ?: "Media Player", "media_player")
        if (meta?.key != null) return meta.key as long
        return (settings.mediaPlayerKey ?: 2232357057L) as long
    } catch (ignored) { return 2232357057L }
}

def finishConversation() {
    if (!state.awaitingResponse) return
    sendVoiceEvent(2, [:])
    state.awaitingResponse = false
    state.conversationId = ""
    setVoiceAssistantSubscription(true)
    sendEvent(name: "connectionStatus", value: state.apiReady ? "Ready" : "Error")
}

private boolean sendVoiceEvent(int eventType, Map values) {
    return sendApiFrame(92, buildVoiceEventPayload(eventType, values))
}

private byte[] buildVoiceEventPayload(int eventType, Map values) {
    byte[] payload = protoVarint(1, eventType)
    (values ?: [:]).each { key, value ->
        byte[] item = concatBytes(protoString(1, key.toString()), protoString(2, value == null ? "" : value.toString()))
        payload = concatBytes(payload, protoBytes(2, item))
    }
    return payload
}

private byte[] buildVoiceAssistantSubscriptionPayload(boolean active) {
    return concatBytes(protoVarint(1, active ? 1L : 0L), protoVarint(2, 4L))
}

private boolean setVoiceAssistantSubscription(boolean active) {
    return sendApiFrame(89, buildVoiceAssistantSubscriptionPayload(active))
}

private boolean rawConnected() {
    try { return interfaces.rawSocket.isConnected() } catch (ignored) { return false }
}

private boolean sendApiFrame(int messageType, byte[] payload) {
    try {
        byte[] frame = concatBytes([0] as byte[], encodeVarint(payload.length), encodeVarint(messageType), payload)
        interfaces.rawSocket.sendMessage(bytesToHex(frame))
        return true
    } catch (e) {
        reportError("ESPHome API send failed: ${e.message}")
        return false
    }
}

private byte[] protoVarint(int field, long value) {
    return concatBytes(encodeVarint(((long)field << 3) | 0L), encodeVarint(value))
}
def byte[] protoBytes(int field, byte[] value) {
    return concatBytes(encodeVarint(((long)field << 3) | 2L), encodeVarint(value.length), value)
}
private byte[] protoString(int field, String value) {
    return protoBytes(field, (value ?: "").getBytes("UTF-8"))
}
private byte[] protoFixed32(int field, long value) {
    ByteArrayOutputStream out = new ByteArrayOutputStream()
    out.write(encodeVarint(((long)field << 3) | 5L))
    for (int i = 0; i < 4; i++) out.write((int)((value >>> (8 * i)) & 0xffL))
    return out.toByteArray()
}
private byte[] encodeVarint(long input) {
    if (input < 0) throw new IOException("Negative protobuf varint")
    ByteArrayOutputStream out = new ByteArrayOutputStream()
    long value = input
    while ((value & ~0x7fL) != 0L) {
        out.write((int)((value & 0x7fL) | 0x80L))
        value >>>= 7
    }
    out.write((int)value)
    return out.toByteArray()
}
private byte[] concatBytes(byte[]... arrays) {
    int total = 0
    arrays.each { if (it != null) total += it.length }
    byte[] out = new byte[total]
    int offset = 0
    arrays.each { array ->
        if (array != null) {
            for (int i = 0; i < array.length; i++) out[offset++] = array[i]
        }
    }
    return out
}

// @@TESTABLE_PROTO_HELPERS_START
/* ESPHome protobuf framing/decoding helpers; kept side-effect-free for tests. */
def Map decodeApiFrames(byte[] data) {
    List frames = []
    int pos = 0
    while (pos < data.length) {
        if ((data[pos] & 0xff) != 0) throw new IOException("Invalid ESPHome frame preamble")
        Map length = readVarint(data, pos + 1)
        if (length.incomplete) break
        long payloadLength = length.value as long
        if (payloadLength < 0L || payloadLength > 65535L) throw new IOException("Invalid ESPHome frame length ${payloadLength}")
        Map messageType = readVarint(data, length.next as Integer)
        if (messageType.incomplete) break
        long endLong = (messageType.next as Integer) + payloadLength
        if (endLong > data.length) break
        frames << [type: messageType.value as long, payload: sliceBytes(data, messageType.next as Integer, endLong as Integer)]
        pos = endLong as Integer
    }
    return [frames: frames, remainder: pos < data.length ? sliceBytes(data, pos, data.length) : new byte[0]]
}

def Map readVarint(byte[] data, int start) {
    long value = 0L
    int shift = 0
    int pos = start
    for (int i = 0; i < 10; i++) {
        if (pos >= data.length) return [incomplete: true]
        int b = data[pos++] & 0xff
        value |= ((long)(b & 0x7f)) << shift
        if ((b & 0x80) == 0) return [value: value, next: pos, incomplete: false]
        shift += 7
    }
    throw new IOException("Malformed protobuf varint")
}

def byte[] sliceBytes(byte[] data, int start, int end) {
    if (start < 0 || end < start || end > data.length) throw new IOException("Invalid byte slice")
    byte[] out = new byte[end - start]
    for (int i = start; i < end; i++) out[i - start] = data[i]
    return out
}

def Map parseProto(byte[] payload) {
    Map fields = [:]
    int pos = 0
    while (pos < payload.length) {
        Map tag = readVarint(payload, pos)
        if (tag.incomplete) throw new IOException("Truncated protobuf tag")
        pos = tag.next as Integer
        int field = ((tag.value as long) >>> 3) as Integer
        int wire = ((tag.value as long) & 7L) as Integer
        if (field <= 0) throw new IOException("Invalid protobuf field number")
        Object value
        if (wire == 0) {
            Map decoded = readVarint(payload, pos)
            if (decoded.incomplete) throw new IOException("Truncated protobuf varint field")
            value = decoded.value
            pos = decoded.next as Integer
        } else if (wire == 1 || wire == 5) {
            int size = wire == 1 ? 8 : 4
            if (pos + size > payload.length) throw new IOException("Truncated fixed-width field")
            value = sliceBytes(payload, pos, pos + size)
            pos += size
        } else if (wire == 2) {
            Map length = readVarint(payload, pos)
            if (length.incomplete) throw new IOException("Truncated length-delimited field")
            int count = length.value as Integer
            pos = length.next as Integer
            if (count < 0 || count > 2000000 || pos + count > payload.length) throw new IOException("Invalid length-delimited field size")
            value = sliceBytes(payload, pos, pos + count)
            pos += count
        } else {
            throw new IOException("Unsupported protobuf wire type ${wire}")
        }
        if (!fields.containsKey(field)) fields[field] = []
        fields[field] << [wire: wire, value: value]
    }
    return fields
}

def Object protoValue(Map fields, int field, Object fallback = null) {
    def entries = fields[field]
    return (entries instanceof List && entries) ? entries[0].value : fallback
}

def long protoNumber(Map fields, int field, long fallback = 0L) {
    Object value = protoValue(fields, field, fallback)
    try { return value as long } catch (ignored) { return fallback }
}

def long protoFixed32Long(Map fields, int field, long fallback = 0L) {
    Object value = protoValue(fields, field, null)
    if (!(value instanceof byte[]) || value.length != 4) return fallback
    return ((long)(value[0] & 0xff)) |
           (((long)(value[1] & 0xff)) << 8) |
           (((long)(value[2] & 0xff)) << 16) |
           (((long)(value[3] & 0xff)) << 24)
}

def double protoFloat(Map fields, int field, double fallback = 0.0d) {
    Object value = protoValue(fields, field, null)
    if (!(value instanceof byte[]) || value.length != 4) return fallback
    long bits = ((long)(value[0] & 0xff)) |
                (((long)(value[1] & 0xff)) << 8) |
                (((long)(value[2] & 0xff)) << 16) |
                (((long)(value[3] & 0xff)) << 24)
    return (double)Float.intBitsToFloat((int)bits)
}

def long float32Bits(double input) {
    return ((long)Float.floatToIntBits((float)input)) & 0xffffffffL
}

def byte[] protoBytes(Map fields, int field) {
    Object value = protoValue(fields, field, null)
    return value instanceof byte[] ? value : new byte[0]
}

def String protoText(Map fields, int field, String fallback = "") {
    byte[] value = protoBytes(fields, field)
    return value.length > 0 ? new String(value, "UTF-8") : fallback
}

def List protoStringList(Map fields, int field) {
    List result = []
    def entries = fields[field]
    if (entries instanceof List) entries.each { entry ->
        if (entry.value instanceof byte[]) result << new String(entry.value as byte[], "UTF-8")
    }
    return result
}

def String entityTypeForMessage(long messageType) {
    return [12L:"binary_sensor", 13L:"cover", 14L:"fan", 15L:"light", 16L:"sensor", 17L:"switch", 18L:"text_sensor", 49L:"number", 52L:"select", 55L:"siren", 58L:"lock", 61L:"button", 63L:"media_player", 97L:"text", 100L:"date", 103L:"time", 107L:"event", 109L:"valve", 112L:"datetime", 116L:"update"][messageType]
}

def Map decodeEntityInfo(long messageType, Map fields) {
    String type = entityTypeForMessage(messageType)
    long key = protoFixed32Long(fields, 2, -1L)
    String name = protoText(fields, 3, "")
    if (!type || key < 0L || !name) return null
    Map meta = [key:key, type:type, name:name, objectId:protoText(fields, 1, ""), unit:"", deviceClass:"", options:[], effects:[], args:[]]
    if (type == "sensor" || type == "number") meta.unit = protoText(fields, type == "sensor" ? 6 : 11, "")
    if (type == "sensor") meta.deviceClass = protoText(fields, 9, "")
    if (type == "binary_sensor") meta.deviceClass = protoText(fields, 5, "")
    if (type == "switch") meta.deviceClass = protoText(fields, 9, "")
    if (type == "text_sensor" || type == "button" || type == "event" || type == "update") meta.deviceClass = protoText(fields, 8, "")
    if (type == "light") {
        meta.effects = protoStringList(fields, 11)
        meta.colorModes = (fields[12] instanceof List) ? fields[12].collect { it.value } : []
    }
    if (type == "number") {
        meta.min = protoFloat(fields, 6, 0.0d)
        meta.max = protoFloat(fields, 7, 0.0d)
        meta.step = protoFloat(fields, 8, 0.0d)
    }
    if (type == "select") meta.options = protoStringList(fields, 6)
    if (type == "event") meta.eventTypes = protoStringList(fields, 9)
    if (type == "media_player") meta.featureFlags = protoNumber(fields, 11, 0L)
    return meta
}

def Map decodeEntityState(long messageType, Map fields) {
    long key = protoFixed32Long(fields, 1, -1L)
    if (key < 0L) return null
    Object value
    if (messageType == 21L || messageType == 26L) value = protoNumber(fields, 2, 0L) != 0L
    else if (messageType == 25L || messageType == 50L) value = protoFloat(fields, 2, 0.0d)
    else if (messageType == 27L || messageType == 53L) value = protoText(fields, 2, "")
    else if (messageType == 24L) value = [state:(protoNumber(fields, 2, 0L) != 0L), brightness:protoFloat(fields, 3, 0.0d), red:protoFloat(fields, 4, 0.0d), green:protoFloat(fields, 5, 0.0d), blue:protoFloat(fields, 6, 0.0d), effect:protoText(fields, 9, "")]
    else if (messageType == 64L) value = [state:protoNumber(fields, 2, 0L), volume:protoFloat(fields, 3, 0.0d), muted:(protoNumber(fields, 4, 0L) != 0L)]
    else if (messageType == 117L) value = [inProgress:(protoNumber(fields, 3, 0L) != 0L), progress:protoFloat(fields, 5, 0.0d), currentVersion:protoText(fields, 6, ""), latestVersion:protoText(fields, 7, ""), title:protoText(fields, 8, "")]
    else if (messageType == 22L || messageType == 23L) value = [state:protoNumber(fields, 2, 0L)]
    else return null
    return [key:key, value:value]
}

def byte[] selectVoiceAudioBytes(byte[] data, byte[] data2, String channel) {
    if (channel == "Primary") return data ?: new byte[0]
    if (channel == "Secondary") return data2 ?: new byte[0]
    return data != null && data.length > 0 ? data : (data2 ?: new byte[0])
}

def double roundTemperatureValue(double value, int decimalPlaces = 1) {
    double factor = Math.pow(10.0d, decimalPlaces as double)
    return Math.round(value * factor) / factor
}

def String normalizeTemperatureScale(String value) {
    String normalized = value?.toString()?.trim()?.toUpperCase() ?: ""
    if (normalized.contains("F")) return "F"
    if (normalized.contains("C")) return "C"
    return "C"
}

def String resolveTemperatureScale(String preference, String hubScale) {
    String selected = preference?.toString()?.trim() ?: "Hubitat default"
    if (selected.equalsIgnoreCase("Celsius")) return "C"
    if (selected.equalsIgnoreCase("Fahrenheit")) return "F"
    return normalizeTemperatureScale(hubScale)
}

def double convertTemperatureValue(double value, String sourceScale, String targetScale) {
    String source = normalizeTemperatureScale(sourceScale)
    String target = normalizeTemperatureScale(targetScale)
    if (source == target) return value
    if (source == "C" && target == "F") return (value * 9.0d / 5.0d) + 32.0d
    return (value - 32.0d) * 5.0d / 9.0d
}

def String radarAttributeForName(String name, String type) {
    String normalized = name?.toString()?.toLowerCase()?.replaceAll(/[^a-z0-9]+/, " ")?.trim() ?: ""
    if (type == "binary_sensor") {
        if (normalized in ["presence", "room presence"] || normalized.contains("has target") || normalized.contains("presence target")) return "presence"
        if (normalized.contains("moving target")) return "motion"
        if (normalized.contains("still target")) return "radarStillTargetState"
    }
    if (type == "sensor") {
        if (normalized in ["radar targets total", "target count", "presence target count", "all target count"]) return "radarTargetCount"
        if (normalized in ["radar targets moving", "moving target count", "moving targets"]) return "radarMovingTargetCount"
        if (normalized in ["radar targets still", "still target count", "still targets"]) return "radarStillTargetCount"
        if (normalized == "moving distance") return "radarMovingDistance"
        if (normalized == "still distance") return "radarStillDistance"
        if (normalized == "moving energy") return "radarMovingEnergy"
        if (normalized == "still energy") return "radarStillEnergy"
        if (normalized == "detection distance") return "radarDetectionDistance"
        def targetMatch = normalized =~ /^target ([123]) (x|y|speed|angle|distance|resolution)$/
        if (targetMatch.matches()) return "radarTarget${targetMatch[0][1]}${targetMatch[0][2].capitalize()}"
        def zoneMatch = normalized =~ /^zone ([123]) (all|still|moving) target count$/
        if (zoneMatch.matches()) {
            String kind = zoneMatch[0][2] == "all" ? "All" : zoneMatch[0][2].capitalize()
            return "radarZone${zoneMatch[0][1]}${kind}TargetCount"
        }
    }
    if (type == "text_sensor") {
        if (normalized == "radar target") return "radarTargetState"
        if (normalized == "radar detected") return "radarModel"
        if (normalized == "radar firmware") return "radarFirmware"
        def directionMatch = normalized =~ /^target ([123]) direction$/
        if (directionMatch.matches()) return "radarTarget${directionMatch[0][1]}Direction"
    }
    if (type == "switch" && normalized == "radar tuner webui") return "radarTunerEnabled"
    return null
}

def Boolean normalizeLedEnabled(Object value) {
    String normalized = value?.toString()?.trim()?.toLowerCase() ?: ""
    if (normalized in ["on", "true", "1"]) return true
    if (normalized in ["off", "false", "0"]) return false
    return null
}

def double ledBrightnessPercent(Object value) {
    try { return Math.max(0.0d, Math.min(100.0d, (value as Number).doubleValue())) } catch (ignored) { return 0.0d }
}

def String radarPresenceValue(boolean present) { present ? "present" : "not present" }

def String radarPresenceFromTargetCount(Object count) {
    try { return (count as Number).doubleValue() > 0.0d ? "present" : "not present" } catch (ignored) { return "not present" }
}

def String radarMotionValue(Object count) {
    try { return (count as Number).doubleValue() > 0.0d ? "active" : "inactive" } catch (ignored) { return "inactive" }
}

def String radarTunerUrl(String host) {
    String cleaned = host?.toString()?.trim() ?: ""
    cleaned = cleaned.replaceFirst("(?i)^https?://", "").replaceAll('/+$', '')
    return cleaned ? "http://${cleaned}/" : ""
}

def int configuredEndSilenceMs(Object value) {
    int ms = 1500
    try { if (value != null) ms = value.toString().toInteger() } catch (ignored) { }
    return Math.max(200, Math.min(5000, ms))
}

def int configuredNoSpeechTimeoutMs(Object value) {
    int ms = 10000
    try { if (value != null) ms = value.toString().toInteger() } catch (ignored) { }
    return Math.max(1000, Math.min(30000, ms))
}

def int configuredMinimumListenWindowMs(Object value) {
    int ms = 15000
    try { if (value != null) ms = value.toString().toInteger() } catch (ignored) { }
    return Math.max(0, Math.min(30000, ms))
}

def boolean minimumListenWindowElapsed(long captureStartedAt, long currentAt, Object minimumWindowValue) {
    if (captureStartedAt <= 0L) return true
    if (currentAt < captureStartedAt) return false
    return currentAt - captureStartedAt >= configuredMinimumListenWindowMs(minimumWindowValue)
}

def long minimumListenWindowRemainingMs(long captureStartedAt, long currentAt, Object minimumWindowValue) {
    if (captureStartedAt <= 0L || currentAt < captureStartedAt) return 0L
    long deadline = captureStartedAt + configuredMinimumListenWindowMs(minimumWindowValue)
    return Math.max(0L, deadline - currentAt)
}

def long voiceSilenceRemainingMs(boolean audioActive, boolean speechSeen, long captureStartedAt, long lastAudioAt, long currentAt, Object endSilenceValue, Object minimumWindowValue) {
    if (!audioActive || !speechSeen || captureStartedAt <= 0L || lastAudioAt <= 0L || currentAt < lastAudioAt) return -1L
    long silenceDeadline = lastAudioAt + configuredEndSilenceMs(endSilenceValue)
    long minimumListenDeadline = captureStartedAt + configuredMinimumListenWindowMs(minimumWindowValue)
    return Math.max(0L, Math.max(silenceDeadline, minimumListenDeadline) - currentAt)
}

def boolean audioSilenceExpired(boolean audioActive, boolean speechSeen, long lastAudioAt, long currentAt, Object endSilenceValue) {
    if (!audioActive || !speechSeen || lastAudioAt <= 0L || currentAt < lastAudioAt) return false
    return (currentAt - lastAudioAt) >= configuredEndSilenceMs(endSilenceValue)
}

// @@TESTABLE_PROTO_HELPERS_END

private String bytesToHex(byte[] data) {
    char[] alphabet = "0123456789abcdef".toCharArray()
    char[] out = new char[data.length * 2]
    for (int i = 0; i < data.length; i++) {
        int b = data[i] & 0xff
        out[i * 2] = alphabet[b >>> 4]
        out[i * 2 + 1] = alphabet[b & 0x0f]
    }
    return new String(out)
}
private byte[] hexToBytes(String hex) {
    if (hex == null || (hex.length() % 2 != 0) || !(hex ==~ /(?i)[0-9a-f]*/)) throw new IOException("Invalid even-length hexadecimal data")
    byte[] out = new byte[hex.length() / 2]
    for (int i = 0; i < out.length; i++) out[i] = (byte)Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16)
    return out
}
private int clamp(Object value, int fallback, int min, int max) {
    int n
    try { n = value == null ? fallback : (value as Number).intValue() } catch (ignored) { n = fallback }
    return Math.max(min, Math.min(max, n))
}

// Limit wall time to the PCM duration represented by the byte cap. This keeps
// sparse or noisy audio from leaving the microphone open indefinitely.
private int captureWallLimitSeconds() {
    return calculateCaptureWallLimitSeconds(
        clamp(settings.maxAudioBytes, 1000000, 1024, 2000000),
        clamp(settings.sampleRate, 16000, 8000, 96000),
        clamp(settings.sampleWidth, 2, 1, 4))
}
private int calculateCaptureWallLimitSeconds(int maxBytes, int sampleRate, int sampleWidth) {
    long bytesPerSecond = Math.max(1L, (long)sampleRate * (long)sampleWidth)
    long seconds = ((long)maxBytes + bytesPerSecond - 1L) / bytesPerSecond
    return Math.max(5L, Math.min(120L, seconds)) as Integer
}
private String wallTimeoutAction(boolean speechSeen, int audioBytes) {
    return speechSeen && audioBytes > 0 ? "submit" : "abort"
}
private int calculatePlaybackGuardMs(int audioBytes, int sampleRate, int sampleWidth) {
    long bytesPerSecond = Math.max(1L, (long)sampleRate * (long)sampleWidth)
    long durationMs = ((long)Math.max(0, audioBytes) * 1000L + bytesPerSecond - 1L) / bytesPerSecond
    return Math.max(1000L, Math.min(120000L, durationMs + 1000L)) as Integer
}
private boolean playbackGuardActive(long nowMs, long guardUntilMs) {
    return guardUntilMs > nowMs
}

def captureWallWatchdog() {
    if (!state.audioActive || state.audioFinalizing) return
    recordCaptureEndSignal("capture-wall-watchdog")
    int bytes = (state.audioBytes ?: 0) as Integer
    String action = wallTimeoutAction(state.speechSeen as boolean, bytes)
    if (action == "submit") {
        reportError("Voice capture reached its ${captureWallLimitSeconds()} second wall-clock limit; submitting captured audio")
        finishAudioCapture()
    } else {
        abortNoSpeech("Voice capture timed out before speech")
    }
}

private void reportError(String message) {
    sendEvent(name: "lastError", value: message ?: "Unknown error")
    if (debugLogging) log.warn message
}
private void failConnection(String message) {
    state.apiReady = false
    state.helloSent = false
    state.deviceInfoRequested = false
    state.audioActive = false
    state.captureActive = false
    state.captureStopReason = "connection-failed"
    state.awaitingResponse = false
    unschedule("sendPing")
    unschedule("helloWatchdog")
    unschedule("deviceInfoWatchdog")
    unschedule("connectionWatchdog")
    unschedule("captureWallWatchdog")
    unschedule("noSpeechWallWatchdog")
    unschedule("voiceSilenceWatchdog")
    unschedule("minimumListenWindowWatchdog")
    unschedule("pingWatchdog")
    state.captureStartedAt = 0L
    state.captureEndRequested = false
    state.playbackGuardUntil = 0L
    sendEvent(name: "captureActive", value: "false")
    sendEvent(name: "captureStopReason", value: state.captureStopReason)
    reportError(message)
    sendEvent(name: "connectionStatus", value: "Error")
    sendEvent(name: "playbackStatus", value: "idle")
    scheduleReconnect()
}

/* Auto-reconnect with exponential backoff: 2s, 4s, 8s, 16s, 32s, then a 60s cap.
 * The attempt counter resets on a successful handshake; an explicit disconnect()
 * command suppresses auto-reconnect until connect() is called again. */
private void scheduleReconnect() {
    if (state.userDisconnected || state.reconnectPending) return
    state.reconnectPending = true
    int attempts = ((state.reconnectAttempts ?: 0) as Integer) + 1
    state.reconnectAttempts = attempts
    int delaySec = Math.min(60, (int) (2 * Math.pow(2, Math.min(attempts - 1, 5))))
    log.warn "Voice PE connection failed; reconnect attempt ${attempts} in ${delaySec}s"
    sendEvent(name: "connectionStatus", value: "Reconnecting in ${delaySec}s")
    runIn(delaySec, "reconnectNow")
}

def reconnectNow() {
    state.reconnectPending = false
    initialize()
}

/* A healthy link produces API traffic at least every ping interval (<=50s): the
 * driver pings and the device answers, and the device's own keepalive arrives when
 * idle. Silence while apiReady means a half-open socket or a gone device, which
 * TCP alone may never report -> treat it as a failed connection (auto-reconnects). */
def pingWatchdog() {
    // Disabled: the Voice PE sends no traffic while idle and does not answer driver pings, so silence-based death detection false-positived every ~2 minutes and churned the ESPHome link. Real failures arrive as socket errors and are handled by failConnection/scheduleReconnect.
}

def protocolSelfTest() {
    try {
        byte[] hello = concatBytes(protoString(1, "Hubitat Voice PE"), protoVarint(2, 1), protoVarint(3, 19))
        String helloHex = bytesToHex(concatBytes([0] as byte[], encodeVarint(hello.length), encodeVarint(1), hello))
        String subscribeHex = bytesToHex(concatBytes([0] as byte[], encodeVarint(4), encodeVarint(89), protoVarint(1, 1), protoVarint(2, 4)))
        String runStartEventHex = bytesToHex(buildVoiceEventPayload(1, [:]))
        String vadStartEventHex = bytesToHex(buildVoiceEventPayload(11, [:]))
        String vadEndEventHex = bytesToHex(buildVoiceEventPayload(12, [:]))
        String runEndEventHex = bytesToHex(buildVoiceEventPayload(2, [:]))
        String voiceSubscribePayloadHex = bytesToHex(buildVoiceAssistantSubscriptionPayload(true))
        String voiceUnsubscribePayloadHex = bytesToHex(buildVoiceAssistantSubscriptionPayload(false))
        int wallCaptureSeconds = calculateCaptureWallLimitSeconds(1000000, 16000, 2)
        int wallCaptureMinSeconds = calculateCaptureWallLimitSeconds(1, 16000, 2)
        int wallCaptureMaxSeconds = calculateCaptureWallLimitSeconds(100000000, 16000, 2)
        String wallActionWithSpeech = wallTimeoutAction(true, 512)
        String wallActionWithoutSpeech = wallTimeoutAction(false, 512)
        String wallActionWithoutAudio = wallTimeoutAction(true, 0)
        int noSpeechWall6000 = calculateNoSpeechWallTimeoutSeconds(6000)
        int noSpeechWall2500 = calculateNoSpeechWallTimeoutSeconds(2500)
        int noSpeechWallMinimum = calculateNoSpeechWallTimeoutSeconds(1)
        boolean shortTransientRejected = !speechQualificationReached(64)
        boolean minimumSpeechAccepted = speechQualificationReached(100)
        int playbackGuardMs = calculatePlaybackGuardMs(88200, 22050, 2)
        boolean playbackGuardBeforeExpiry = playbackGuardActive(999L, 1000L)
        boolean playbackGuardAtExpiry = playbackGuardActive(1000L, 1000L)
        boolean minimumWindowBefore = !minimumListenWindowElapsed(1000L, 15999L, 15000)
        boolean minimumWindowAt = minimumListenWindowElapsed(1000L, 16000L, 15000)
        long minimumWindowRemaining = minimumListenWindowRemainingMs(1000L, 2000L, 15000)

        Map parsed = parseProto(protoVarint(17, 125))
        byte[] silencePcm = new byte[512]
        byte[] speechPcm = new byte[512]
        for (int i = 0; i < speechPcm.length; i += 2) { speechPcm[i] = (byte)0xe8; speechPcm[i + 1] = (byte)0x03 }
        double silenceMeanSquare = pcmMeanSquare16(silencePcm)
        double speechMeanSquare = pcmMeanSquare16(speechPcm)
        boolean pass = helloHex == "0016010a104875626974617420566f69636520504510011813" &&
                       subscribeHex == "00045908011004" && protoNumber(parsed, 17, 0L) == 125L &&
                       runStartEventHex == "0801" && vadStartEventHex == "080b" && vadEndEventHex == "080c" &&
                       runEndEventHex == "0802" &&
                       voiceSubscribePayloadHex == "08011004" && voiceUnsubscribePayloadHex == "08001004" &&
                       wallCaptureSeconds == 32 && wallCaptureMinSeconds == 5 && wallCaptureMaxSeconds == 120 &&
                       wallActionWithSpeech == "submit" &&
                       wallActionWithoutSpeech == "abort" && wallActionWithoutAudio == "abort" &&
                       noSpeechWall6000 == 6 && noSpeechWall2500 == 3 && noSpeechWallMinimum == 1 &&
                       shortTransientRejected && minimumSpeechAccepted &&
                       playbackGuardMs == 3000 && playbackGuardBeforeExpiry && !playbackGuardAtExpiry &&
                       minimumWindowBefore && minimumWindowAt && minimumWindowRemaining == 14000L &&
                       float32Bits(1.0d) == 0x3f800000L && float32Bits(0.5d) == 0x3f000000L &&
                       silenceMeanSquare == 0.0d && speechMeanSquare >= 250000.0d
        sendEvent(name: "codecSelfTest", value: pass ? "PASS" : "FAIL")
        if (!pass) reportError("Protocol codec self-test failed")
        else sendEvent(name: "lastError", value: "None")
    } catch (e) {
        sendEvent(name: "codecSelfTest", value: "FAIL")
        reportError("Protocol codec self-test error: ${e.message}")
    }
}
