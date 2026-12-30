/*
 * Wyoming Piper Text-to-Speech device.
 * Dedicated SpeechSynthesis provider; generated PCM is handed to its parent
 * integration for local Hubitat File Manager storage and playback URL publication.
 */
metadata {
    definition(name: "Wyoming Piper Text to Speech", namespace: "hubitat-evolution",
        author: "Hubitat Voice Project", description: "Piper Wyoming SpeechSynthesis device.") {
        capability "Initialize"
        capability "SpeechSynthesis"
        command "speak", [
            [name: "Text*", type: "STRING", description: "Text to synthesize"],
            [name: "Volume", type: "NUMBER", description: "Volume level (1 to 100)"],
            [name: "Piper voice model ID", type: "ENUM", description: "Choose an advertised Piper model ID", constraints: ["en_US-lessac-medium", "af_ZA-google-medium", "ar_JO-clartts-medium", "ar_JO-kareem-low", "ar_JO-kareem-medium", "bg_BG-dimitar-medium", "bn_BD-google-medium", "ca_ES-upc_ona-medium", "ca_ES-upc_ona-x_low", "ca_ES-upc_pau-x_low", "cs_CZ-jirka-low", "cs_CZ-jirka-medium", "cs_CZ-kasandra-medium", "cy_GB-bu_tts-medium", "cy_GB-gwryw_gogleddol-medium", "da_DK-talesyntese-medium", "de_DE-eva_k-x_low", "de_DE-karlsson-low", "de_DE-kerstin-low", "de_DE-kerstin-medium", "de_DE-mls-medium", "de_DE-pavoque-low", "de_DE-ramona-low", "de_DE-thorsten-high", "de_DE-thorsten-low", "de_DE-thorsten-medium", "de_DE-thorsten_emotional-medium", "el_GR-joy-medium", "el_GR-rapunzelina-low", "el_GR-rapunzelina-medium", "en_GB-alan-low", "en_GB-alan-medium", "en_GB-alba-medium", "en_GB-aru-medium", "en_GB-cori-high", "en_GB-cori-medium", "en_GB-jenny_dioco-medium", "en_GB-northern_english_male-medium", "en_GB-semaine-medium", "en_GB-southern_english_female-low", "en_GB-vctk-medium", "en_US-amy-low", "en_US-amy-medium", "en_US-arctic-medium", "en_US-bryce-medium", "en_US-danny-low", "en_US-hfc_female-medium", "en_US-hfc_male-medium", "en_US-hifi_tts_92-medium", "en_US-joe-medium", "en_US-john-medium", "en_US-kathleen-low", "en_US-kathleen-medium", "en_US-kristin-medium", "en_US-kusal-medium", "en_US-l2arctic-medium", "en_US-lessac-high", "en_US-lessac-low", "en_US-libritts-high", "en_US-libritts_r-medium", "en_US-ljspeech-high", "en_US-ljspeech-medium", "en_US-mike-medium", "en_US-norman-medium", "en_US-reza_ibrahim-medium", "en_US-ryan-high", "en_US-ryan-low", "en_US-ryan-medium", "en_US-sam-medium", "es_AR-daniela-high", "es_ES-carlfm-x_low", "es_ES-davefx-medium", "es_ES-mls_10246-low", "es_ES-mls_9972-low", "es_ES-sharvard-medium", "es_MX-ald-medium", "es_MX-ald-x_low", "es_MX-claude-high", "et_EE-news-medium", "eu_ES-antton-medium", "eu_ES-maider-medium", "fa_IR-amir-medium", "fa_IR-ganji-medium", "fa_IR-ganji_adabi-medium", "fa_IR-gyro-medium", "fa_IR-magnoliasis-medium", "fa_IR-reza_ibrahim-medium", "fi_FI-harri-low", "fi_FI-harri-medium", "fr_FR-gilles-low", "fr_FR-mls-medium", "fr_FR-mls_1840-low", "fr_FR-siwis-low", "fr_FR-siwis-medium", "fr_FR-tom-medium", "fr_FR-upmc-medium", "gu_IN-google-medium", "he_IL-saspeech-medium", "hi_IN-pratham-medium", "hi_IN-priyamvada-medium", "hi_IN-rohan-medium", "hu_HU-anna-medium", "hu_HU-berta-medium", "hu_HU-imre-medium", "hy_AM-gor-medium", "id_ID-news_tts-medium", "is_IS-bui-medium", "is_IS-salka-medium", "is_IS-steinn-medium", "is_IS-ugla-medium", "it_IT-paola-medium", "it_IT-riccardo-x_low", "it_IT-serena-high", "it_IT-serena-medium", "ka_GE-natia-medium", "kk_KZ-iseke-x_low", "kk_KZ-issai-high", "kk_KZ-raya-x_low", "kn_IN-google-medium", "ko_KR-kss-medium", "ku_TR-berfin_renas-medium", "lb_LU-marylux-medium", "lt_LT-ingute-medium", "lt_LT-reginute1-medium", "lv_LV-aivars-medium", "ml_IN-arjun-medium", "ml_IN-meera-medium", "mr_IN-google-medium", "ne_NP-chitwan-medium", "ne_NP-google-medium", "ne_NP-google-x_low", "nl_BE-flemishguy-medium", "nl_BE-nathalie-medium", "nl_BE-nathalie-x_low", "nl_BE-rdh-medium", "nl_BE-rdh-x_low", "nl_NL-alex-medium", "nl_NL-mls-medium", "nl_NL-mls_5809-low", "nl_NL-mls_7432-low", "nl_NL-pim-medium", "nl_NL-ronnie-medium", "no_NO-nvcc-medium", "no_NO-talesyntese-medium", "pl_PL-bass-high", "pl_PL-darkman-medium", "pl_PL-gosia-medium", "pl_PL-mc_speech-medium", "pl_PL-mls_6892-low", "pt_BR-cadu-medium", "pt_BR-edresson-low", "pt_BR-faber-medium", "pt_BR-jeff-medium", "pt_PT-tugão-medium", "ro_RO-mihai-medium", "ru_RU-denis-medium", "ru_RU-dmitri-medium", "ru_RU-irina-medium", "ru_RU-ruslan-medium", "si_LK-google-medium", "sk_SK-lili-medium", "sl_SI-artur-medium", "sq_AL-edon-medium", "sr_RS-serbski_institut-medium", "sv_SE-alma-medium", "sv_SE-lisa-medium", "sv_SE-nst-medium", "sw_CD-lanfrica-medium", "ta_IN-google-medium", "te_IN-maya-medium", "te_IN-padmavathi-medium", "te_IN-venkatesh-medium", "tr_TR-dfki-medium", "uk_UA-lada-medium", "uk_UA-lada-x_low", "uk_UA-mykyta-high", "uk_UA-oleksa-high", "uk_UA-tetiana-high", "uk_UA-ukrainian_tts-medium", "ur_PK-aegis_female-medium", "ur_PK-fasih-medium", "uz_UZ-cv30fd02-medium", "vi_VN-25hours_single-low", "vi_VN-vais1000-medium", "vi_VN-vivos-x_low", "zh_CN-chaowen-medium", "zh_CN-huayan-medium", "zh_CN-huayan-x_low", "zh_CN-xiao_ya-medium"]]
        ]
        command "connect"
        command "disconnect"
        command "recordStorageError", [[name: "message", type: "STRING"]]
        command "updatePlaybackInfo", [
            [name: "fileName", type: "STRING"], [name: "url", type: "STRING"],
            [name: "requestId", type: "STRING"], [name: "text", type: "STRING"],
            [name: "fileBytes", type: "NUMBER"], [name: "duration", type: "NUMBER"],
            [name: "sampleRate", type: "NUMBER"], [name: "sampleWidth", type: "NUMBER"],
            [name: "channels", type: "NUMBER"], [name: "format", type: "STRING"]
        ]
        attribute "connectionStatus", "string"
        attribute "speechStatus", "string"
        attribute "lastError", "string"
        attribute "lastSpeechText", "string"
        attribute "lastRequestId", "string"
        attribute "audioFile", "string"
        attribute "audioUrl", "string"
        attribute "audioFormat", "string"
        attribute "audioBytes", "number"
        attribute "audioDuration", "number"
        attribute "audioSampleRate", "number"
        attribute "audioSampleWidth", "number"
        attribute "audioChannels", "number"
    }
    preferences {
        input name: "serverHost", type: "text", title: "Wyoming Piper host/IP", required: true
        input name: "serverPort", type: "number", title: "Wyoming Piper TCP port", defaultValue: 10200, range: "1..65535", required: true
        input name: "ttsVoice", type: "text", title: "Piper voice name", defaultValue: "en_US-lessac-medium", required: true
        input name: "language", type: "text", title: "Voice language", defaultValue: "en", required: false
        input name: "sampleRate", type: "number", title: "Fallback PCM sample rate", defaultValue: 22050, required: true
        input name: "sampleWidth", type: "number", title: "Fallback PCM sample width (bytes)", defaultValue: 2, required: true
        input name: "channels", type: "number", title: "Fallback PCM channels", defaultValue: 1, required: true
        input name: "connectTimeout", type: "number", title: "Connection timeout (ms)", defaultValue: 30000, range: "1000..300000", required: true
        input name: "responseTimeout", type: "number", title: "Synthesis response timeout (seconds)", defaultValue: 120, range: "5..600", required: true
        input name: "maxAudioBytes", type: "number", title: "Maximum audio payload (bytes)", defaultValue: 5000000, range: "1024..10000000", required: true
    }
}

void installed() { initialize() }
void updated() { initialize() }
void initialize() {
    try { device.deleteCurrentState("availableVoices") } catch (ignored) { }
    openWyomingConnection()
}
void connect() { openWyomingConnection() }

private void openWyomingConnection() {
    unschedule()
    state.describePending = false
    state.infoWait = false
    state.responseWait = false
    state.rxBufferHex = ""
    state.receivedAudioHex = ""
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    if (!settings.serverHost || !settings.serverPort) {
        sendEvent(name: "connectionStatus", value: "Not configured")
        return
    }
    state.describePending = true
    state.describeTries = 0
    try {
        interfaces.rawSocket.connect([byteInterface: true, convertReceivedDataToString: false,
            readDelay: 100, bufferSize: 65536, receiveBufferSize: 262144, keepAlive: true],
            settings.serverHost.toString(), (settings.serverPort as Integer))
        sendEvent(name: "connectionStatus", value: "Connecting")
        runIn(1, "requestDescribe")
        runIn((bounded(settings.connectTimeout, 30000, 1000, 300000) / 1000) as Integer, "connectionWatchdog")
    } catch (e) { fail("Connect failed: ${e.message}") }
}

void disconnect() {
    unschedule()
    try { interfaces.rawSocket.disconnect() } catch (ignored) { }
    state.describePending = false
    state.infoWait = false
    state.responseWait = false
    state.pendingSynthesis = null
    state.rxBufferHex = ""
    sendEvent(name: "connectionStatus", value: "Disconnected")
}

void connectionWatchdog() {
    if (device.currentValue("connectionStatus") == "Connecting") fail("Connection timed out")
}

void socketStatus(String message) {
    unschedule("connectionWatchdog")
    if (message) { fail("Socket error: ${message}"); return }
    requestDescribe()
}

void requestDescribe() {
    if (!state.describePending) return
    boolean connected = false
    try { connected = interfaces.rawSocket.isConnected() } catch (ignored) { }
    if (!connected) {
        int tries = ((state.describeTries ?: 0) as Integer) + 1
        state.describeTries = tries
        if (tries < 20) runIn(1, "requestDescribe")
        else fail("Timed out waiting for Wyoming TCP connection")
        return
    }
    state.describePending = false
    state.infoWait = true
    unschedule("connectionWatchdog")
    sendEvent(name: "connectionStatus", value: "Connected")
    runIn(bounded(settings.responseTimeout, 120, 5, 600) as Integer, "infoWatchdog")
    sendFrame([type: "describe"])
}

void infoWatchdog() { if (state.infoWait) fail("Timed out waiting for Wyoming info") }

void parse(String message) {
    if (!message) return
    try {
        String incoming = message.toLowerCase()
        if (!(incoming ==~ /[0-9a-f]+/)) throw new IOException("Non-hex RawSocket message")
        String buffer = (state.rxBufferHex ?: "") + incoming
        int maxBytes = bounded(settings.maxAudioBytes, 5000000, 1024, 10000000) as Integer
        while (true) {
            int newlineHex = findHexNewline(buffer)
            if (newlineHex < 0) {
                if (buffer.length() > 131072) throw new IOException("Wyoming header exceeds 65536 bytes")
                break
            }
            Map header = new groovy.json.JsonSlurper().parseText(fromHex(buffer.substring(0, newlineHex))) as Map
            int dataLength = safeLength(header.data_length)
            int payloadLength = safeLength(header.payload_length)
            if ((dataLength + payloadLength) > maxBytes) throw new IOException("Frame exceeds max audio payload")
            long frameLengthLong = newlineHex + 2L + 2L * (dataLength + payloadLength)
            if (frameLengthLong > (2L * maxBytes + 131072L)) throw new IOException("Frame exceeds max payload")
            int frameLength = frameLengthLong as Integer
            if (buffer.length() < frameLength) break
            int dataStart = newlineHex + 2
            int dataEnd = dataStart + (dataLength * 2)
            Map event = [:]
            if (header.data instanceof Map) event.putAll(header.data as Map)
            if (dataLength > 0) event.putAll(new groovy.json.JsonSlurper().parseText(fromHex(buffer.substring(dataStart, dataEnd))) as Map)
            event.type = header.type?.toString()
            String payloadHex = buffer.substring(dataEnd, frameLength)
            handleEvent(event, payloadHex, maxBytes)
            buffer = buffer.substring(frameLength)
        }
        state.rxBufferHex = buffer
    } catch (e) {
        state.rxBufferHex = ""
        fail("Invalid Wyoming frame: ${e.message}")
    }
}

private void handleEvent(Map event, String payloadHex, int maxAudioBytes) {
    String type = event.type?.toString() ?: "unknown"
    if (type == "info") {
        state.infoWait = false
        unschedule("infoWatchdog")
        sendEvent(name: "connectionStatus", value: "Ready")
        sendEvent(name: "lastError", value: "")
        List voices = extractVoices(event)
        try { getParent()?.textToSpeechVoices(device.deviceNetworkId.toString(), voices) }
        catch (e) { log.warn "Could not return Piper voices to parent: ${e.class.simpleName}" }
        if (state.pendingSynthesis) submitPendingSynthesis()
    } else if (type == "audio-start") {
        state.receivedAudioHex = ""
        state.audioMeta = [rate: event.rate, width: event.width, channels: event.channels]
    } else if (type == "audio-chunk" && payloadHex) {
        String accumulated = (state.receivedAudioHex ?: "") + payloadHex
        if ((accumulated.length() / 2) > maxAudioBytes) {
            state.receivedAudioHex = ""
            fail("Synthesized audio exceeds configured maximum")
            return
        }
        state.receivedAudioHex = accumulated
    } else if (type == "audio-stop") {
        finishSynthesis()
    } else if (type == "error") {
        String detail = sanitizeLine(event.text ?: event.message, 180)
        String code = sanitizeLine(event.code, 60)
        String context = detail ?: "No text/message field; fields=${event.keySet().sort().join(',')}"
        fail("Wyoming service error: ${code ? code + ': ' : ''}${context}")
    }
}

private List extractVoices(Map event) {
    Map byName = [:]
    (event?.tts instanceof List ? event.tts : []).each { service ->
        if (service instanceof Map && service.voices instanceof List) {
            service.voices.each { voice ->
                if (voice instanceof Map && voice.name) {
                    String name = voice.name.toString()
                    byName[name] = [name: name, description: voice.description?.toString() ?: name,
                        languages: (voice.languages instanceof List ? voice.languages.collect { it.toString() } : [])]
                }
            }
        }
    }
    return byName.values().toList()
}

void speak(String text, Number volume = null, String voice = null) {
    if (!text?.trim()) { fail("Text is required"); return }
    if (state.pendingSynthesis || state.responseWait) {
        sendEvent(name: "lastError", value: "A Wyoming Piper synthesis is already pending")
        sendEvent(name: "speechStatus", value: "Busy; request was not accepted")
        return
    }
    int sequence = ((state.requestSequence ?: 0) as Integer) + 1
    state.requestSequence = sequence
    String requestId = "${now()}-${sequence}"
    state.pendingSynthesis = [text: text.trim(), volume: volume == null ? 100 : volume,
        voice: voice?.trim() ?: settings.ttsVoice?.toString(), requestId: requestId]
    sendEvent(name: "speechStatus", value: "Queued ${requestId}")
    // Piper commonly closes the connection after each single synthesis request.
    openWyomingConnection()
}

private void submitPendingSynthesis() {
    Map pending = state.pendingSynthesis instanceof Map ? state.pendingSynthesis as Map : null
    if (!pending || state.infoWait) return
    state.pendingSynthesis = null
    Map voiceData = [:]
    if (pending.voice) voiceData.name = pending.voice.toString()
    if (settings.language) voiceData.language = settings.language.toString()
    if (!sendFrame([type: "synthesize", data: [text: pending.text.toString(), voice: voiceData]])) return
    state.activeSynthesis = pending
    state.responseWait = true
    runIn(bounded(settings.responseTimeout, 120, 5, 600) as Integer, "responseWatchdog")
    sendEvent(name: "speechStatus", value: "Synthesizing ${pending.requestId}")
}

private void finishSynthesis() {
    Map active = state.activeSynthesis instanceof Map ? state.activeSynthesis as Map : null
    String audioHex = state.receivedAudioHex?.toString() ?: ""
    Map meta = state.audioMeta instanceof Map ? state.audioMeta as Map : [:]
    state.receivedAudioHex = ""
    state.activeSynthesis = null
    state.responseWait = false
    unschedule("responseWatchdog")
    if (!audioHex) { fail("Piper returned empty audio"); return }
    if (!active) { fail("Audio received without an active synthesis request"); return }
    int rate = bounded(meta.rate ?: settings.sampleRate, 22050, 8000, 96000) as Integer
    int width = bounded(meta.width ?: settings.sampleWidth, 2, 1, 4) as Integer
    int channels = bounded(meta.channels ?: settings.channels, 1, 1, 8) as Integer
    audioHex = applyVolume(audioHex, active.volume, width)
    try {
        getParent().textToSpeechAudio(device.deviceNetworkId.toString(), audioHex, rate, width, channels,
            active.requestId.toString(), active.text.toString())
        sendEvent(name: "lastSpeechText", value: active.text.toString())
        sendEvent(name: "lastRequestId", value: active.requestId.toString())
        sendEvent(name: "speechStatus", value: "Audio ready for local storage")
    } catch (e) { fail("Parent storage handoff failed: ${e.class.simpleName}") }
}

private String applyVolume(String hex, Object volume, int width) {
    int percent = bounded(volume, 100, 0, 100) as Integer
    if (percent == 100 || width != 2) return hex
    byte[] pcm = fromHexBytes(hex)
    for (int i = 0; i + 1 < pcm.length; i += 2) {
        int sample = ((pcm[i + 1] & 0xff) << 8) | (pcm[i] & 0xff)
        if (sample >= 32768) sample -= 65536
        int scaled = Math.max(-32768, Math.min(32767, (int)(sample * percent / 100.0d)))
        pcm[i] = (byte)(scaled & 0xff)
        pcm[i + 1] = (byte)((scaled >> 8) & 0xff)
    }
    return toHex(pcm)
}

void responseWatchdog() { if (state.responseWait) fail("Piper response timed out") }

private String sanitizeLine(Object value, int maxLength) {
    return value?.toString()?.replace("\r", " ")?.replace("\n", " ")?.take(maxLength) ?: ""
}

void recordStorageError(String message) {
    String safe = sanitizeLine(message, 180) ?: "Local storage error"
    sendEvent(name: "speechStatus", value: "Storage error: ${safe}")
}

void updatePlaybackInfo(String fileName, String url, String requestId, String text, Number fileBytes,
    Number duration, Number sampleRate, Number sampleWidth, Number channels, String format) {
    sendEvent(name: "audioFile", value: fileName ?: "")
    sendEvent(name: "audioUrl", value: url ?: "")
    sendEvent(name: "audioFormat", value: format?.toUpperCase() ?: "UNKNOWN")
    sendEvent(name: "lastRequestId", value: requestId ?: "")
    sendEvent(name: "lastSpeechText", value: text ?: "")
    sendEvent(name: "audioBytes", value: fileBytes ?: 0)
    sendEvent(name: "audioDuration", value: duration ?: 0)
    sendEvent(name: "audioSampleRate", value: sampleRate ?: 0)
    sendEvent(name: "audioSampleWidth", value: sampleWidth ?: 0)
    sendEvent(name: "audioChannels", value: channels ?: 0)
    sendEvent(name: "speechStatus", value: "Stored locally: ${fileName ?: 'file'}")
}

private boolean sendFrame(Map event) {
    try {
        interfaces.rawSocket.sendMessage(toHex(groovy.json.JsonOutput.toJson(event) + "\n"))
        return true
    } catch (e) { fail("Wyoming send failed: ${e.message}"); return false }
}

private void fail(String message) {
    state.pendingSynthesis = null
    state.activeSynthesis = null
    state.responseWait = false
    state.infoWait = false
    state.describePending = false
    unschedule("connectionWatchdog")
    unschedule("infoWatchdog")
    unschedule("responseWatchdog")
    sendEvent(name: "lastError", value: message ?: "Unknown error")
    sendEvent(name: "connectionStatus", value: "Error")
    sendEvent(name: "speechStatus", value: "Error")
    log.warn message
}

private int findHexNewline(String hex) {
    for (int i = 0; i + 1 < hex.length(); i += 2) if (hex.substring(i, i + 2) == "0a") return i
    return -1
}
private int safeLength(Object value) {
    if (value == null) return 0
    long n = (value as Number).longValue()
    if (n < 0 || n > 10000000) throw new IOException("Invalid frame length ${n}")
    return (int)n
}
private int bounded(Object value, int fallback, int min, int max) {
    int n
    try { n = value == null ? fallback : (value as Number).intValue() } catch (ignored) { n = fallback }
    return Math.max(min, Math.min(max, n))
}
private String toHex(String text) { byte[] bytes = text.getBytes("UTF-8"); return toHex(bytes) }
private String toHex(byte[] bytes) {
    StringBuilder out = new StringBuilder(bytes.length * 2)
    for (int i = 0; i < bytes.length; i++) out.append(String.format("%02x", bytes[i] & 0xff))
    return out.toString()
}
private byte[] fromHexBytes(String hex) {
    if (!hex || hex.length() % 2 != 0 || !(hex ==~ /(?i)[0-9a-f]+/)) throw new IOException("Invalid hex payload")
    byte[] bytes = new byte[hex.length() / 2]
    for (int i = 0; i < bytes.length; i++) bytes[i] = (byte)Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16)
    return bytes
}
private String fromHex(String hex) { return new String(fromHexBytes(hex), "UTF-8") }
