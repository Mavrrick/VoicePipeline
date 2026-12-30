/*
 * Speech to Text Engine — dedicated STT driver for Hubitat.
 *
 * Provides the SpeechRecognition capability (phraseSpoken attribute).
 * Engine-selected: currently Wyoming faster-whisper (TCP); structured for future engines.
 * All configuration options are exposed as driver preferences and can be
 * pushed/pulled by the companion "Speech to Text Integration" app.
 *
 * Wyoming protocol notes (faster-whisper wyoming server):
 *   - connect TCP, send {"type":"describe"}\n -> server replies {"type":"info",...}\n
 *   - STT request: {"type":"transcribe","data":{...}}\n then audio-start,
 *     audio-chunk (binary payload), audio-stop; server replies {"type":"transcript","text":...}\n
 *   - frames are JSON-header + optional newline-delimited binary payload; Hubitat
 *     byteInterface delivers raw TCP chunks as hex strings to parse().
 *
 * Like the proven Wyoming Voice Socket Bridge, each transcription request opens a
 * fresh connection (some Wyoming servers close idle sockets); the transcript is
 * submitted as soon as the server's info event arrives.
 */
definition(
    name: "Speech to Text Engine",
    namespace: "hubitat-evolution",
    author: "Mavrrick",
    description: "Dedicated speech-to-text engine driver (Wyoming faster-whisper). Emits phraseSpoken.",
    category: "Convenience",
    iconUrl: "",
    iconX2Url: ""
) {
    capability "SpeechRecognition"
    capability "Initialize"
    capability "Refresh"
    capability "HealthCheck"
    capability "Configuration"

    command "connect"
    command "disconnect"
    command "transcribeHex", [[name: "audioHex", type: "STRING", description: "Raw PCM audio as hex (format per sample-rate/width/channels settings)"]]
    command "sendEventJson", [[name: "jsonEvent", type: "STRING", description: "Advanced: send a raw Wyoming JSON frame"]]
    command "testConnection"
    command "reportSettings"

    attribute "phraseSpoken", "string"
    attribute "lastTranscript", "string"
    attribute "lastTranscriptAt", "string"
    attribute "transcriptCount", "number"
    attribute "transcriptEnvelope", "string"
    attribute "connectionStatus", "string"
    attribute "connectionError", "string"
    attribute "lastError", "string"
    attribute "lastEvent", "string"
    attribute "engineInfo", "string"
    attribute "effectiveSettings", "string"
    attribute "checkInterval", "number"
}

preferences {
    section("Engine") {
        input name: "sttEngine", type: "enum", title: "Speech-to-text engine",
            options: ["wyoming-faster-whisper"], defaultValue: "wyoming-faster-whisper",
            required: true, submitOnChange: true,
            description: "Select the STT backend. More engines can be added later."
    }
    section("Wyoming faster-whisper connection") {
        input name: "serverHost", type: "text", title: "Server host/IP", required: true
        input name: "serverPort", type: "number", title: "TCP port", defaultValue: 10300, range: "1..65535", required: true
        input name: "connectTimeoutMs", type: "number", title: "Connection timeout (ms)", defaultValue: 10000, range: "500..120000"
        input name: "responseTimeoutSec", type: "number", title: "Response timeout (seconds)", defaultValue: 60, range: "5..600"
        input name: "autoReconnect", type: "bool", title: "Auto-reconnect on failure", defaultValue: true
        input name: "reconnectDelaySec", type: "number", title: "Reconnect delay (seconds)", defaultValue: 15, range: "1..3600"
    }
    section("Audio format (must match the source)") {
        input name: "sampleRate", type: "number", title: "Sample rate (Hz)", defaultValue: 16000, range: "8000..48000"
        input name: "sampleWidth", type: "number", title: "Sample width (bytes)", defaultValue: 2, range: "1..4"
        input name: "channels", type: "number", title: "Channels", defaultValue: 1, range: "1..2"
        input name: "maxAudioBytes", type: "number", title: "Max audio payload (bytes)", defaultValue: 2000000, range: "1024..20000000"
    }
    section("Transcription options") {
        input name: "asrModel", type: "text", title: "ASR model name (optional)", description: "faster-whisper model, e.g. base.en, small.en. Empty = server default."
        input name: "language", type: "text", title: "Language", defaultValue: "en", description: "Language code sent to the server with each request."
        input name: "extraTranscribeData", type: "text", title: "Extra transcribe data (JSON)", description: 'Merged into the transcribe frame data, e.g. {"beam_size":5,"temperature":0}'
    }
    section("Diagnostics") {
        input name: "debugLogging", type: "bool", title: "Verbose debug logging", defaultValue: false
    }
}

def installed() { initialize() }
def updated() {
    // Debounce: the companion app pushes ~15 settings in a burst; each fires
    // updated(). Reconnect once, shortly after the burst settles.
    unschedule("initialize")
    runIn(2, "initialize")
}
def uninstalled() { disconnect() }

def initialize() {
    unschedule()
    state.rxBufferHex = ""
    state.pendingTranscription = null
    state.responseWait = false
    state.infoWait = false
    state.describePending = false
    state.describeTries = 0
    state.rxFrameCount = 0
    state.transcriptCount = 0
    sendEvent(name: "transcriptCount", value: 0)
    reportEffectiveSettings()
    connect()
}

def connect() {
    unschedule("connectionWatchdog")
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    state.responseWait = false
    state.infoWait = false
    state.describeTries = 0
    state.rxBufferHex = ""
    if (!settings.serverHost) {
        sendEvent(name: "connectionStatus", value: "Not configured")
        return
    }
    try {
        Map opts = [byteInterface: true, convertReceivedDataToString: false,
                    readDelay: 100, bufferSize: 65536, receiveBufferSize: 262144,
                    keepAlive: true]
        interfaces.rawSocket.connect(opts, settings.serverHost.toString(), (settings.serverPort ?: 10300) as Integer)
        sendEvent(name: "connectionStatus", value: "Connecting")
        sendEvent(name: "connectionError", value: "")
        state.describePending = true
        runIn(1, requestDescribe)
        int watchdogSec = Math.max(1, (((settings.connectTimeoutMs ?: 10000) as Integer) / 1000) as Integer)
        runIn(watchdogSec, connectionWatchdog)
    } catch (e) {
        fail("Connect failed: ${e.message}")
        scheduleReconnect()
    }
}

def disconnect() {
    unschedule()
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    state.responseWait = false
    state.infoWait = false
    state.describePending = false
    state.pendingTranscription = null
    state.rxBufferHex = ""
    sendEvent(name: "connectionStatus", value: "Disconnected")
}

def refresh() { connect() }
def configure() { initialize() }

def ping() {
    boolean connected = false
    try { connected = interfaces.rawSocket.isConnected() } catch (ignored) { }
    sendEvent(name: "connectionStatus", value: connected ? "Connected" : "Disconnected")
    if (!connected) connect()
}

def testConnection() {
    sendEvent(name: "connectionStatus", value: "Testing")
    connect()
    runIn(3, testConnectionReport)
}

def testConnectionReport() {
    boolean connected = false
    try { connected = interfaces.rawSocket.isConnected() } catch (ignored) { }
    sendEvent(name: "connectionStatus", value: connected ? "Ready" : "Failed")
    log.info "testConnection report: connected=${connected} status=${device.currentValue('connectionStatus')} info=${state.wyomingInfo ?: 'none'}"
}

def connectionWatchdog() {
    if (device.currentValue("connectionStatus") == "Connecting") {
        fail("Connection timed out")
        scheduleReconnect()
    }
}

private void scheduleReconnect() {
    if (settings.autoReconnect) {
        runIn(((settings.reconnectDelaySec ?: 15) as Integer), "connect")
    }
}

def socketStatus(String message) {
    unschedule("connectionWatchdog")
    if (message) {
        state.responseWait = false
        sendEvent(name: "connectionStatus", value: "Socket error")
        sendEvent(name: "connectionError", value: message)
        fail(message)
        scheduleReconnect()
        return
    }
    requestDescribe()
}

def requestDescribe() {
    if (!state.describePending) return
    boolean connected = false
    try { connected = interfaces.rawSocket.isConnected() } catch (ignored) { }
    if (!connected) {
        int tries = ((state.describeTries ?: 0) as Integer) + 1
        state.describeTries = tries
        if (tries < 20) runIn(1, requestDescribe)
        else { fail("Timed out waiting for TCP connection"); scheduleReconnect() }
        return
    }
    state.describePending = false
    state.infoWait = true
    unschedule("connectionWatchdog")
    sendEvent(name: "connectionStatus", value: "Connected")
    sendEvent(name: "connectionError", value: "")
    runIn((settings.responseTimeoutSec ?: 60) as Integer, infoWatchdog)
    sendFrame([type: "describe"])
}

def infoWatchdog() { if (state.infoWait) { fail("Timed out waiting for info event after describe"); scheduleReconnect() } }

/* Hubitat byteInterface delivers raw TCP chunks as hex strings. */
def parse(String message) {
    if (!message) return
    try {
        String incoming = message.toLowerCase()
        if (!(incoming ==~ /[0-9a-f]+/)) throw new IOException("Non-hex RawSocket message")
        String buffer = (state.rxBufferHex ?: "") + incoming
        int maxBytes = clamp(settings.maxAudioBytes, 2000000, 1024, 20000000) as Integer
        while (true) {
            int newlineHex = findHexNewline(buffer)
            if (newlineHex < 0) {
                if (buffer.length() > 262144) throw new IOException("Wyoming header exceeds limit")
                break
            }
            String headerText = fromHex(buffer.substring(0, newlineHex))
            Map header = new groovy.json.JsonSlurper().parseText(headerText) as Map
            int dataLength = safeLength(header.data_length)
            int payloadLength = safeLength(header.payload_length)
            if ((dataLength + payloadLength) > maxBytes) throw new IOException("Frame exceeds max payload")
            int frameHexLength = newlineHex + 2 + (2 * (dataLength + payloadLength))
            if (buffer.length() < frameHexLength) break

            int dataStart = newlineHex + 2
            int dataEnd = dataStart + (dataLength * 2)
            Map event = [:]
            if (header.data instanceof Map) event.putAll(header.data as Map)
            if (dataLength > 0) {
                Map frameData = new groovy.json.JsonSlurper().parseText(fromHex(buffer.substring(dataStart, dataEnd))) as Map
                event.putAll(frameData)
            }
            event.type = header.type?.toString()
            String payloadHex = buffer.substring(dataEnd, frameHexLength)
            state.rxFrameCount = ((state.rxFrameCount ?: 0) as Integer) + 1
            state.lastSocketActivity = now()
            handleEvent(event, payloadHex, maxBytes)
            buffer = buffer.substring(frameHexLength)
        }
        state.rxBufferHex = buffer
    } catch (e) {
        state.rxBufferHex = ""
        fail("Invalid Wyoming frame: ${e.message}")
        scheduleReconnect()
    }
}

private int findHexNewline(String hex) {
    for (int i = 0; i + 1 < hex.length(); i += 2) {
        if (hex.substring(i, i + 2) == "0a") return i
    }
    return -1
}

private void handleEvent(Map event, String payloadHex, int maxAudioBytes) {
    String type = event.type?.toString() ?: "unknown"
    sendEvent(name: "lastEvent", value: type)
    if (settings.debugLogging) log.debug "STT event: ${event}"

    if (type == "info") {
        state.wyomingInfo = event
        state.infoWait = false
        unschedule("infoWatchdog")
        sendEvent(name: "engineInfo", value: groovy.json.JsonOutput.toJson(event))
        sendEvent(name: "connectionStatus", value: "Ready")
        sendEvent(name: "lastError", value: "None")
        sendEvent(name: "connectionError", value: "None")
        if (state.pendingTranscription) submitPendingTranscription()
    } else if (type == "transcript") {
        state.responseWait = false
        unschedule("responseWatchdog")
        String text = event.text?.toString() ?: ""
        state.transcriptCount = ((state.transcriptCount ?: 0) as Integer) + 1
        String transcriptAt = new Date().format("yyyy-MM-dd HH:mm:ss")
        Map envelope = [count: state.transcriptCount, timestamp: transcriptAt, text: text]
        sendEvent(name: "transcriptCount", value: state.transcriptCount, isStateChange: true)
        sendEvent(name: "phraseSpoken", value: text, isStateChange: true)
        sendEvent(name: "lastTranscript", value: text, isStateChange: true)
        sendEvent(name: "lastTranscriptAt", value: transcriptAt, isStateChange: true)
        sendEvent(name: "transcriptEnvelope", value: groovy.json.JsonOutput.toJson(envelope), isStateChange: true)
        state.pendingTranscription = null
    } else if (type == "error") {
        fail("Wyoming service error: ${event.message ?: event}")
    } else {
        if (settings.debugLogging) log.debug "Ignored Wyoming event type '${type}' (STT-only driver)"
    }
}

private void submitPendingTranscription() {
    Map pending = state.pendingTranscription instanceof Map ? state.pendingTranscription as Map : null
    if (!pending) return
    state.pendingTranscription = null

    Map asr = [:]
    if (settings.asrModel) asr.name = settings.asrModel.toString()
    if (settings.language) asr.language = settings.language.toString()
    if (settings.extraTranscribeData) {
        try {
            Map extra = new groovy.json.JsonSlurper().parseText(settings.extraTranscribeData.toString()) as Map
            asr.putAll(extra)
        } catch (e) { log.warn "Invalid extraTranscribeData JSON: ${e.message}" }
    }

    if (!sendFrame([type: "transcribe", data: asr])) return
    Map fmt = [rate: (settings.sampleRate ?: 16000) as Integer,
               width: (settings.sampleWidth ?: 2) as Integer,
               channels: (settings.channels ?: 1) as Integer]
    if (!sendFrame([type: "audio-start", data: fmt])) return
    if (!sendBinaryFrame([type: "audio-chunk", data: fmt, payload_length: pending.audioBytes], pending.audioHex)) return
    if (!sendFrame([type: "audio-stop"])) return
    startResponseWatchdog()
}

def transcribeHex(String audioHex) {
    if (!audioHex || (audioHex.length() % 2 != 0) || !(audioHex ==~ /(?i)[0-9a-f]+/)) {
        fail("Audio must be nonempty, even-length hex PCM")
        return
    }
    int nbytes = audioHex.length() / 2
    int maxBytes = clamp(settings.maxAudioBytes, 2000000, 1024, 20000000) as Integer
    if (nbytes > maxBytes) { fail("Audio exceeds configured max payload (${nbytes} > ${maxBytes})"); return }
    if (state.pendingTranscription) { log.warn "An STT request is already pending; dropping this one"; return }

    state.pendingTranscription = [audioHex: audioHex, audioBytes: nbytes]
    // Fresh connection per request (proven pattern): transcript submits on the info event.
    connect()
}

def sendEventJson(String jsonEvent) {
    try { sendFrame(new groovy.json.JsonSlurper().parseText(jsonEvent) as Map) }
    catch (e) { fail("Invalid JSON event: ${e.message}") }
}

private boolean sendFrame(Map event) {
    try {
        interfaces.rawSocket.sendMessage(toHex(groovy.json.JsonOutput.toJson(event) + "\n"))
        return true
    } catch (e) { fail("Send failed: ${e.message}"); return false }
}

private boolean sendBinaryFrame(Map header, String payloadHex) {
    try {
        interfaces.rawSocket.sendMessage(toHex(groovy.json.JsonOutput.toJson(header) + "\n") + payloadHex)
        return true
    } catch (e) { fail("Binary send failed: ${e.message}"); return false }
}

private void startResponseWatchdog() {
    state.responseWait = true
    runIn((settings.responseTimeoutSec ?: 60) as Integer, "responseWatchdog")
}

def responseWatchdog() {
    if (state.responseWait) {
        fail("STT response timed out")
        scheduleReconnect()
    }
}

private int safeLength(Object value) {
    if (value == null) return 0
    long n = (value as Number).longValue()
    if (n < 0 || n > 20000000) throw new IOException("Invalid frame length ${n}")
    return (int) n
}

private int clamp(Object value, int fallback, int min, int max) {
    int n
    try { n = value == null ? fallback : (value as Number).intValue() } catch (ignored) { n = fallback }
    return Math.max(min, Math.min(max, n))
}

private String toHex(String text) { byte[] b = text.getBytes("UTF-8"); return toHex(b, 0, b.length) }

private String toHex(byte[] b, int off, int len) {
    StringBuilder sb = new StringBuilder(len * 2)
    for (int i = off; i < off + len; i++) sb.append(String.format("%02x", b[i] & 0xff))
    return sb.toString()
}

private byte[] fromHexBytes(String hex) {
    if (!hex || (hex.length() % 2 != 0) || !(hex ==~ /(?i)[0-9a-f]+/)) throw new IOException("Invalid hex")
    byte[] out = new byte[hex.length() / 2]
    for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16)
    return out
}

private String fromHex(String hex) { return new String(fromHexBytes(hex), "UTF-8") }

private void fail(String message) {
    state.responseWait = false
    state.infoWait = false
    state.describePending = false
    state.pendingTranscription = null
    unschedule("responseWatchdog")
    unschedule("infoWatchdog")
    sendEvent(name: "lastError", value: message ?: "Unknown error")
    sendEvent(name: "connectionStatus", value: "Error")
    log.warn message
}

/*
 * App-facing settings reflection. Hubitat's app->device command dispatch does not
 * propagate return values back to the calling app, so the driver publishes its
 * effective settings as the "effectiveSettings" attribute instead; the companion
 * app reads them with device.currentValue("effectiveSettings").
 */
def reportSettings() {
    reportEffectiveSettings()
}

private void reportEffectiveSettings() {
    try {
        Map effective = [:]
        ["sttEngine", "serverHost", "serverPort", "connectTimeoutMs", "responseTimeoutSec",
         "autoReconnect", "reconnectDelaySec", "sampleRate", "sampleWidth", "channels",
         "maxAudioBytes", "asrModel", "language", "extraTranscribeData", "debugLogging"].each { key ->
            effective[key] = settings."${key}"
        }
        sendEvent(name: "effectiveSettings", value: groovy.json.JsonOutput.toJson(effective), isStateChange: true)
        if (settings.debugLogging) log.debug "reportEffectiveSettings: published ${effective.size()} settings"
    } catch (e) {
        log.warn "Could not publish effective settings: ${e.message}"
    }
}
