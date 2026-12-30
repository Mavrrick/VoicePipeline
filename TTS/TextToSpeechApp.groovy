import org.apache.commons.codec.binary.Base64

/*
 * Text to Speech Integration
 * Manages one dedicated Wyoming Piper SpeechSynthesis child device, synchronizes
 * app/device configuration, and stores each generated FLAC utterance as a unique
 * file in Hubitat File Manager for local playback devices.
 */
definition(
    name: "Text to Speech Integration",
    namespace: "hubitat-evolution",
    author: "Hubitat Voice Project",
    description: "Manage a local SpeechSynthesis device backed by Wyoming Piper.",
    singleInstance: false
)

preferences {
    page(name: "mainPage")
    page(name: "configurationPage")
}

private Map configurationTypes() {
    return [
        engine: "enum", serverHost: "text", serverPort: "number", ttsVoice: "enum",
        language: "text", sampleRate: "number", sampleWidth: "number", channels: "number",
        connectTimeout: "number", responseTimeout: "number", maxAudioBytes: "number",
        flacBridgeUrl: "text", bridgeTimeout: "number", maxStoredFiles: "number"
    ]
}

private Map configurationDefaults() {
    return [engine: "wyoming_piper", serverHost: "192.168.86.98", serverPort: 10200,
        ttsVoice: "en_US-lessac-medium", language: "en", sampleRate: 22050,
        sampleWidth: 2, channels: 1, connectTimeout: 30000, responseTimeout: 120,
        maxAudioBytes: 5000000, flacBridgeUrl: "http://192.168.86.98:8097",
        bridgeTimeout: 180, maxStoredFiles: 20]
}

private String childDni() { "text-to-speech-${app.id}-wyoming-piper" }

private def managedDevice() { getChildDevice(childDni()) }

private void syncSettingsFromDriver() {
    def child = managedDevice()
    if (!child) return
    Map types = configurationTypes()
    Map defaults = configurationDefaults()
    types.each { key, type ->
        if (key in ["engine", "flacBridgeUrl", "bridgeTimeout", "maxStoredFiles"]) return
        Object actual = null
        try { actual = child.getSetting(key) } catch (ignored) { }
        if (actual != null && actual.toString() != "") {
            Object normalized = (type == "number") ? (actual as Integer) : actual.toString()
            Object current = settings[key]
            if (current == null || current.toString() != normalized.toString()) {
                app.updateSetting(key, [type: type, value: normalized])
                state.configSyncedFromDevice = true
            }
        } else if (settings[key] == null) {
            app.updateSetting(key, [type: type, value: defaults[key]])
        }
    }
}

def mainPage() {
    syncSettingsFromDriver()
    def child = managedDevice()
    dynamicPage(name: "mainPage", title: "Text to Speech Integration", install: true, uninstall: true) {
        section("Engine and configuration") {
            input name: "engine", type: "enum", title: "Text to Speech engine",
                options: [wyoming_piper: "Wyoming Piper"], defaultValue: "wyoming_piper", required: true
            href(page: "configurationPage", title: "Engine settings", description: "Connection, voice, audio, and storage options")
            if (state.configSyncedFromDevice) {
                paragraph "Driver settings changed outside this app. The app configuration has been refreshed from the managed device."
                state.configSyncedFromDevice = false
            }
        }
        section("Managed SpeechSynthesis device") {
            paragraph child ? "Device: ${child.displayName} (ID ${child.id}) — ${child.currentValue('connectionStatus') ?: 'not connected'}" : "The managed child device will be created when you save this app."
            input name: "applyNow", type: "button", title: "Apply settings and reconnect"
            input name: "refreshVoices", type: "button", title: "Reconnect and refresh Piper voice list"
            input name: "testSpeech", type: "button", title: "Speak a test phrase"
        }
        section("Local playback storage") {
            paragraph "Every utterance is stored as a unique FLAC file in Hubitat File Manager. Playback devices can read the audioUrl attribute on the managed child device or fetch the local URL directly. Files are named with this app instance, child device, and request ID."
            if (child?.currentValue("audioUrl")) paragraph "Latest audio URL: ${child.currentValue('audioUrl')}"
            if (child?.currentValue("audioFile")) paragraph "Latest file: ${child.currentValue('audioFile')} (${child.currentValue('audioBytes') ?: 0} bytes)"
            input name: "clearFiles", type: "button", title: "Delete this integration's stored audio files"
        }
    }
}

def configurationPage() {
    syncSettingsFromDriver()
    Map defaults = configurationDefaults()
    List voices = state.piperVoices instanceof List ? state.piperVoices as List : []
    Map voiceOptions = [:]
    voices.each { voice ->
        if (voice instanceof Map && voice.name) {
            voiceOptions[voice.name.toString()] = "${voice.name}${voice.description && voice.description.toString() != voice.name.toString() ? ' — ' + voice.description : ''}"
        }
    }
    String currentVoice = (settings.ttsVoice ?: defaults.ttsVoice).toString()
    if (!voiceOptions.containsKey(currentVoice)) voiceOptions[currentVoice] = currentVoice + (voices ? " (saved value)" : " (Piper list not loaded)")
    dynamicPage(name: "configurationPage", title: "Text to Speech Settings", install: false, uninstall: false) {
        section("Engine") {
            input name: "engine", type: "enum", title: "Text to Speech engine",
                options: [wyoming_piper: "Wyoming Piper"], defaultValue: defaults.engine, required: true
        }
        section("Wyoming Piper connection") {
            input name: "serverHost", type: "text", title: "Piper host/IP", defaultValue: defaults.serverHost, required: true
            input name: "serverPort", type: "number", title: "Piper TCP port", defaultValue: defaults.serverPort, range: "1..65535", required: true
            input name: "connectTimeout", type: "number", title: "Connection timeout (ms)", defaultValue: defaults.connectTimeout, range: "1000..300000", required: true
            input name: "responseTimeout", type: "number", title: "Synthesis response timeout (seconds)", defaultValue: defaults.responseTimeout, range: "5..600", required: true
        }
        section("Voice and audio") {
            input name: "ttsVoice", type: "enum", title: "Piper voice", options: voiceOptions, defaultValue: currentVoice, required: true
            input name: "language", type: "text", title: "Voice language", defaultValue: defaults.language, required: false
            input name: "sampleRate", type: "number", title: "Fallback PCM sample rate", defaultValue: defaults.sampleRate, range: "8000..96000", required: true
            input name: "sampleWidth", type: "number", title: "Fallback PCM sample width (bytes)", defaultValue: defaults.sampleWidth, range: "1..4", required: true
            input name: "channels", type: "number", title: "Fallback PCM channels", defaultValue: defaults.channels, range: "1..8", required: true
            input name: "maxAudioBytes", type: "number", title: "Maximum synthesized audio payload (bytes)", defaultValue: defaults.maxAudioBytes, range: "1024..10000000", required: true
        }
        section("FLAC encoding bridge") {
            input name: "flacBridgeUrl", type: "text", title: "FLAC encoder bridge URL", defaultValue: defaults.flacBridgeUrl, required: true
            input name: "bridgeTimeout", type: "number", title: "Encoder bridge timeout (seconds)", defaultValue: defaults.bridgeTimeout, range: "5..300", required: true
            paragraph "The existing voice bridge converts Wyoming PCM to FLAC. The integration downloads that FLAC and stores its own copy in Hubitat File Manager."
        }
        section("Local FLAC storage") {
            input name: "maxStoredFiles", type: "number", title: "FLAC files to retain for this integration", defaultValue: defaults.maxStoredFiles, range: "1..100", required: true
            paragraph "Generated files are FLAC and are available at http://<hub-ip>/local/<file-name>. Each app instance and each utterance has its own filename."
        }
        section("Navigation") { href(page: "mainPage", title: "Back to integration") }
    }
}

void installed() {
    state.configSyncedFromDevice = false
    ensureManagedDevice()
    applyConfiguration()
    managedDevice()?.initialize()
}

void updated() {
    ensureManagedDevice()
    applyConfiguration()
    managedDevice()?.initialize()
}

void initialize() {
    ensureManagedDevice()
}

private def ensureManagedDevice() {
    def child = managedDevice()
    if (!child) {
        child = addChildDevice("hubitat-evolution", "Wyoming Piper Text to Speech", childDni(),
            [name: "Text to Speech ${app.id}", label: "Text to Speech ${app.id}", isComponent: true])
    }
    if (!child) throw new IllegalStateException("Could not create the managed Wyoming Piper device")
    child.setLabel("Text to Speech ${app.id} — ${engineLabel()}")
    state.managedChildDni = childDni()
    return child
}

private String engineLabel() {
    String selected = settings.engine?.toString() ?: "wyoming_piper"
    return selected == "wyoming_piper" ? "Wyoming Piper" : selected
}

private void applyConfiguration() {
    def child = ensureManagedDevice()
    String selected = settings.engine?.toString() ?: "wyoming_piper"
    if (selected != "wyoming_piper") {
        state.integrationStatus = "Unsupported engine selection: ${selected}"
        log.warn state.integrationStatus
        return
    }
    Map types = configurationTypes()
    Map defaults = configurationDefaults()
    [serverHost: "text", serverPort: "number", ttsVoice: "text", language: "text",
     sampleRate: "number", sampleWidth: "number", channels: "number",
     connectTimeout: "number", responseTimeout: "number", maxAudioBytes: "number"].each { key, type ->
        Object value = settings[key] != null ? settings[key] : defaults[key]
        child.updateSetting(key, [type: type, value: value])
    }
    child.setLabel("Text to Speech ${app.id} — ${engineLabel()}")
    state.integrationStatus = "Applied ${engineLabel()} configuration"
}

void appButtonHandler(String buttonName) {
    if (buttonName == "applyNow") {
        applyConfiguration()
        managedDevice()?.initialize()
    } else if (buttonName == "refreshVoices") {
        applyConfiguration()
        managedDevice()?.initialize()
    } else if (buttonName == "testSpeech") {
        applyConfiguration()
        def child = managedDevice()
        child?.speak("Text to speech integration test.", 100, settings.ttsVoice?.toString())
    } else if (buttonName == "clearFiles") {
        int removed = deleteStoredFiles()
        state.integrationStatus = "Deleted ${removed} stored audio file(s)"
        log.info state.integrationStatus
    }
}

void textToSpeechVoices(String childDeviceNetworkId, List supportedVoices) {
    if (childDeviceNetworkId != childDni()) return
    state.piperVoices = supportedVoices instanceof List ? supportedVoices : []
    state.voiceEndpoint = "${settings.serverHost ?: configurationDefaults().serverHost}:${settings.serverPort ?: configurationDefaults().serverPort}"
    log.info "Loaded ${(state.piperVoices as List).size()} Piper voices from ${state.voiceEndpoint}"
}

void textToSpeechAudio(String childDeviceNetworkId, String audioHex, Number rate, Number width,
    Number channels, String requestId, String text) {
    if (childDeviceNetworkId != childDni()) {
        log.warn "Ignored audio callback from unowned device ${childDeviceNetworkId}"
        return
    }
    if (settings.engine?.toString() && settings.engine.toString() != "wyoming_piper") {
        log.warn "Ignored audio callback for inactive engine ${settings.engine}"
        return
    }
    if (!audioHex || audioHex.length() % 2 != 0 || !(audioHex ==~ /(?i)[0-9a-f]+/)) {
        state.integrationStatus = "Rejected invalid PCM from Wyoming device"
        log.warn state.integrationStatus
        return
    }
    int pcmBytes = audioHex.length() / 2
    if (pcmBytes > validInt(settings.maxAudioBytes, 5000000, 1024, 10000000)) {
        state.integrationStatus = "Rejected PCM exceeding maximum audio payload"
        log.warn state.integrationStatus
        return
    }
    int sampleRate = validInt(rate, settings.sampleRate ?: 22050, 8000, 96000)
    int sampleWidth = validInt(width, settings.sampleWidth ?: 2, 1, 4)
    int channelCount = validInt(channels, settings.channels ?: 1, 1, 8)
    if (pcmBytes % (sampleWidth * channelCount) != 0) {
        state.integrationStatus = "Rejected PCM with an incomplete sample frame"
        log.warn state.integrationStatus
        return
    }
    String requestToken = (requestId ?: "${now()}").replaceAll("[^A-Za-z0-9_-]", "_")
    String bridge = (settings.flacBridgeUrl ?: configurationDefaults().flacBridgeUrl).toString().replaceAll('/+$', '')
    Map payload = [audio_hex: audioHex, sample_rate: sampleRate, sample_width: sampleWidth, channels: channelCount]
    Map params = [uri: bridge + "/api/publish-audio", requestContentType: "application/json",
        contentType: "application/json", timeout: validInt(settings.bridgeTimeout, 180, 5, 300),
        body: groovy.json.JsonOutput.toJson(payload)]
    Map callbackData = [childDeviceNetworkId: childDeviceNetworkId, requestToken: requestToken,
        text: text ?: "", pcmBytes: pcmBytes, sampleRate: sampleRate,
        sampleWidth: sampleWidth, channels: channelCount]
    state.integrationStatus = "Sending PCM to FLAC encoder"
    try { asynchttpPost("flacEncoderResponse", params, callbackData) }
    catch (e) {
        state.integrationStatus = "FLAC encoder request failed: ${e.class.simpleName}: ${e.message}"
        log.error state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
    }
}

void flacEncoderResponse(resp, data) {
    if (data?.childDeviceNetworkId?.toString() != childDni()) return
    if (!httpSucceeded(resp)) {
        state.integrationStatus = "FLAC encoder returned HTTP ${responseStatus(resp)}"
        log.warn state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
        return
    }
    Map body = parseJsonResponse(resp)
    String flacUrl = body.url?.toString() ?: ""
    if (!(flacUrl.startsWith("http://") || flacUrl.startsWith("https://"))) {
        state.integrationStatus = "FLAC encoder returned an invalid download URL"
        log.warn state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
        return
    }
    Map downloadData = [:]
    downloadData.putAll(data as Map)
    downloadData.encoderBytes = body.audio_bytes
    downloadData.outputSampleRate = body.sample_rate
    downloadData.outputSampleWidth = body.sample_width
    downloadData.outputChannels = body.channels
    Map params = [uri: flacUrl, contentType: "application/octet-stream",
        timeout: validInt(settings.bridgeTimeout, 180, 5, 300)]
    state.integrationStatus = "Downloading encoded FLAC"
    try { asynchttpGet("flacDownloadResponse", params, downloadData) }
    catch (e) {
        state.integrationStatus = "FLAC download request failed: ${e.class.simpleName}: ${e.message}"
        log.error state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
    }
}

void flacDownloadResponse(resp, data) {
    if (data?.childDeviceNetworkId?.toString() != childDni()) return
    if (!httpSucceeded(resp)) {
        state.integrationStatus = "FLAC download returned HTTP ${responseStatus(resp)}"
        log.warn state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
        return
    }
    try {
        byte[] flacBytes = responseBytes(resp)
        if (!flacBytes || flacBytes.length < 4 || flacBytes[0] != (byte)0x66 ||
            flacBytes[1] != (byte)0x4c || flacBytes[2] != (byte)0x61 || flacBytes[3] != (byte)0x43) {
            throw new IOException("Encoder response is not a FLAC stream (missing fLaC signature)")
        }
        def child = managedDevice()
        String requestToken = data.requestToken?.toString() ?: "${now()}"
        String fileName = "tts_${app.id}_${child.id}_${requestToken}.flac"
        uploadHubFile(fileName, flacBytes)
        String hubIp = location?.hub?.localIP?.toString()
        if (!hubIp) throw new IllegalStateException("Hub local IP is unavailable")
        String url = "http://${hubIp}/local/${fileName}"
        Map flacInfo = flacStreamInfo(flacBytes)
        int sourceRate = validInt(data.sampleRate, 22050, 8000, 96000)
        int sourceWidth = validInt(data.sampleWidth, 2, 1, 4)
        int sourceChannels = validInt(data.channels, 1, 1, 8)
        int sampleRate = validInt(flacInfo.sampleRate, data.outputSampleRate ?: sourceRate, 8000, 96000)
        int sampleWidth = validInt(flacInfo.sampleWidth, data.outputSampleWidth ?: sourceWidth, 1, 4)
        int channelCount = validInt(flacInfo.channels, data.outputChannels ?: sourceChannels, 1, 8)
        int pcmBytes = validInt(data.pcmBytes, 0, 0, 10000000)
        double durationSeconds = flacInfo.totalSamples ?
            ((flacInfo.totalSamples as Number).doubleValue() / sampleRate) :
            (pcmBytes / (sourceRate * sourceWidth * sourceChannels as double))
        child.updatePlaybackInfo(fileName, url, requestToken, data.text?.toString() ?: "",
            flacBytes.length, durationSeconds, sampleRate, sampleWidth, channelCount, "FLAC")
        state.lastPlayback = [format: "FLAC", fileName: fileName, url: url,
            requestId: requestToken, text: data.text?.toString() ?: "", bytes: flacBytes.length,
            duration: durationSeconds, sampleRate: sampleRate, sampleWidth: sampleWidth,
            channels: channelCount, savedAt: now()]
        state.integrationStatus = "Stored FLAC ${fileName} (${flacBytes.length} bytes)"
        pruneStoredFiles()
        log.info state.integrationStatus
    } catch (e) {
        state.integrationStatus = "Could not store FLAC: ${e.class.simpleName}: ${e.message}"
        log.error state.integrationStatus
        try { managedDevice()?.recordStorageError(state.integrationStatus) } catch (ignored) { }
    }
}

private byte[] responseBytes(resp) {
    def body = resp?.data
    if (body instanceof byte[]) return body as byte[]
    if (body instanceof ByteArrayInputStream) return (body as ByteArrayInputStream).bytes
    String encoded = body?.toString() ?: ""
    if (!encoded) return null
    return Base64.decodeBase64(encoded)
}

private Map flacStreamInfo(byte[] bytes) {
    if (!bytes || bytes.length < 42 || bytes[0] != (byte)0x66 || bytes[1] != (byte)0x4c ||
        bytes[2] != (byte)0x61 || bytes[3] != (byte)0x43) return [:]
    int blockType = bytes[4] & 0x7f
    int blockLength = ((bytes[5] & 0xff) << 16) | ((bytes[6] & 0xff) << 8) | (bytes[7] & 0xff)
    if (blockType != 0 || blockLength < 34 || bytes.length < 8 + blockLength) return [:]
    long packed = 0L
    for (int i = 18; i < 26; i++) packed = (packed << 8) | (bytes[i] & 0xffL)
    int sampleRate = ((packed >>> 44) & 0xfffffL) as Integer
    int channels = (((packed >>> 41) & 0x7L) as Integer) + 1
    int bitsPerSample = (((packed >>> 36) & 0x1fL) as Integer) + 1
    long totalSamples = packed & 68719476735L
    if (sampleRate < 1 || bitsPerSample < 1) return [:]
    return [sampleRate: sampleRate, channels: channels, sampleWidth: ((bitsPerSample + 7) / 8) as Integer,
        totalSamples: totalSamples]
}

private boolean httpSucceeded(resp) {
    if (resp == null) return false
    try { if (resp.hasError()) return false } catch (ignored) { }
    int status = responseStatus(resp)
    return status >= 200 && status < 300
}

private int responseStatus(resp) {
    try { return (resp.status ?: resp.getStatus() ?: 0) as Integer }
    catch (ignored) { return 0 }
}

private Map parseJsonResponse(resp) {
    if (resp == null) return [:]
    try { if (resp.json instanceof Map) return resp.json as Map } catch (ignored) { }
    try { if (resp.data instanceof Map) return resp.data as Map } catch (ignored) { }
    String text = ""
    try { text = resp.data?.toString() ?: "" } catch (ignored) { }
    if (!text) return [:]
    try {
        Object parsed = new groovy.json.JsonSlurper().parseText(text)
        return parsed instanceof Map ? parsed as Map : [:]
    } catch (ignored) { return [:] }
}

private int validInt(Object value, Object fallback, int min, int max) {
    int n
    try { n = value == null ? (fallback as Integer) : (value as Number).intValue() }
    catch (ignored) { n = fallback as Integer }
    return Math.max(min, Math.min(max, n))
}

private String filePrefix() {
    def child = managedDevice()
    return "tts_${app.id}_${child?.id ?: 'none'}_"
}

private List integrationFiles() {
    String prefix = filePrefix()
    List files = []
    try {
        (getHubFiles() ?: []).each { entry ->
            if (entry?.type?.toString() == "file" && entry.name?.toString()?.startsWith(prefix)) files << entry
        }
    } catch (e) { log.warn "Could not enumerate Hubitat audio files: ${e.class.simpleName}" }
    return files
}

private void pruneStoredFiles() {
    int keep = validInt(settings.maxStoredFiles, 20, 1, 100)
    List files = integrationFiles().sort { a, b ->
        long da = 0L; long db = 0L
        try { da = a.date?.toString()?.toLong() ?: 0L } catch (ignored) { }
        try { db = b.date?.toString()?.toLong() ?: 0L } catch (ignored) { }
        da <=> db
    }
    while (files.size() > keep) {
        def oldest = files.remove(0)
        try { deleteHubFile(oldest.name.toString()) }
        catch (e) { log.warn "Could not remove expired audio file ${oldest.name}: ${e.class.simpleName}" }
    }
}

private int deleteStoredFiles() {
    int count = 0
    integrationFiles().each { entry ->
        try { deleteHubFile(entry.name.toString()); count++ }
        catch (e) { log.warn "Could not delete ${entry.name}: ${e.class.simpleName}" }
    }
    return count
}
