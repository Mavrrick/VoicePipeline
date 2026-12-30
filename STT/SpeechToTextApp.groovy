/*
 * Speech to Text Integration — companion app for the "Speech to Text Engine" driver.
 *
 * The app creates and manages one dedicated STT engine child device automatically.
 * The app's own configuration is the source of truth:
 *   - On every install/save the app reads the child's reflected settings
 *     (effectiveSettings attribute), logs anything that differs from the app config,
 *     then pushes the app's values down to the child and reconnects it.
 *   - Engine selection is a registry pattern: extend engineOptions() and the
 *     engine-specific inputs below to support future engines.
 */
definition(
    name: "Speech to Text Integration",
    namespace: "hubitat-evolution",
    author: "Mavrrick",
    description: "Manages a Speech to Text Engine child device: engine selection, configuration, and testing.",
    category: "Convenience",
    iconUrl: "",
    iconX2Url: ""
)

preferences {
    page(name: "mainPage")
    page(name: "enginePage")
    page(name: "statusPage")
}

def mainPage() {
    dynamicPage(name: "mainPage", title: "Speech to Text Integration", install: true, uninstall: true) {
        section("Engine") {
            input name: "sttEngine", type: "enum", title: "Speech-to-text engine",
                options: engineOptions(), defaultValue: defaultEngine(),
                required: true, submitOnChange: true
            paragraph engineDescription()
        }
        section("Configuration") {
            href page: "enginePage", title: "Engine configuration", description: "Host, port, audio format, transcription options"
            href page: "statusPage", title: "Status", description: "Live connection and transcript state"
        }
        section("Testing") {
            input name: "runTestTone", type: "button", title: "Send test tone",
                description: "Sends 1 second of 440 Hz tone to the managed device to verify the STT round trip."
            input name: "debugLogging", type: "bool", title: "Verbose app logging", defaultValue: false
        }
        section("App") {
            label title: "App name", required: false
        }
    }
}

def enginePage() {
    dynamicPage(name: "enginePage", title: "Engine configuration", install: false, uninstall: false) {
        section("Engine: ${sttEngine ?: defaultEngine()}") {
            if ((sttEngine ?: defaultEngine()) == "wyoming-faster-whisper") {
                paragraph childConfigSummary()
                input name: "serverHost", type: "text", title: "Server host/IP", required: true
                input name: "serverPort", type: "number", title: "TCP port", defaultValue: 10300, range: "1..65535", required: true
                input name: "connectTimeoutMs", type: "number", title: "Connection timeout (ms)", defaultValue: 10000, range: "500..120000"
                input name: "responseTimeoutSec", type: "number", title: "Response timeout (seconds)", defaultValue: 60, range: "5..600"
                input name: "autoReconnect", type: "bool", title: "Auto-reconnect on failure", defaultValue: true
                input name: "reconnectDelaySec", type: "number", title: "Reconnect delay (seconds)", defaultValue: 15, range: "1..3600"
                input name: "sampleRate", type: "number", title: "Sample rate (Hz)", defaultValue: 16000, range: "8000..48000"
                input name: "sampleWidth", type: "number", title: "Sample width (bytes)", defaultValue: 2, range: "1..4"
                input name: "channels", type: "number", title: "Channels", defaultValue: 1, range: "1..2"
                input name: "maxAudioBytes", type: "number", title: "Max audio payload (bytes)", defaultValue: 2000000, range: "1024..20000000"
                input name: "asrModel", type: "text", title: "ASR model name (optional)", description: "faster-whisper model, e.g. base.en, small.en. Empty = server default."
                input name: "language", type: "text", title: "Language", defaultValue: "en"
                input name: "extraTranscribeData", type: "text", title: "Extra transcribe data (JSON)", description: 'Merged into the transcribe frame, e.g. {"beam_size":5,"temperature":0}'
            } else {
                paragraph "Configuration for engine '${sttEngine}' is not yet implemented. Extend enginePage(), intendedSettings(), and settingTypeForKey() for the new engine."
            }
        }
    }
}

def statusPage() {
    dynamicPage(name: "statusPage", title: "Status", install: false, uninstall: false) {
        List devs = managedDevices()
        if (!devs) {
            section("No device") { paragraph "The managed STT device has not been created yet. Save the app to create it." }
        }
        devs.each { dev ->
            section("${dev.label} (${dev.deviceNetworkId})") {
                paragraph "Connection: ${safeAttr(dev, 'connectionStatus')}"
                paragraph "Last error: ${safeAttr(dev, 'lastError')}"
                paragraph "Last event: ${safeAttr(dev, 'lastEvent')}"
                paragraph "Phrase spoken: ${safeAttr(dev, 'phraseSpoken')}"
                paragraph "Last transcript: ${safeAttr(dev, 'lastTranscript')}"
                paragraph "Transcripts received: ${safeAttr(dev, 'transcriptCount')}"
                paragraph "Engine info: ${truncate(safeAttr(dev, 'engineInfo'), 300)}"
            }
        }
    }
}

def installed() { initialize() }
def updated() { initialize() }
def uninstalled() {
    managedDevices().each { dev ->
        try { dev.disconnect() } catch (ignored) { }
    }
}

def initialize() {
    unschedule()
    ensureManagedDevice()
    syncConfigToChild()
}

/* ---------- Engine registry ---------- */

private List<String> engineOptions() {
    // Extend as new engines are added to the driver.
    return ["wyoming-faster-whisper"]
}

private String defaultEngine() {
    return engineOptions()[0]
}

private String engineDescription() {
    switch (sttEngine ?: defaultEngine()) {
        case "wyoming-faster-whisper":
            return "Wyoming protocol TCP client for faster-whisper STT servers (default port 10300)."
        default:
            return "Engine '${sttEngine}' — not yet implemented in this app."
    }
}

/* ---------- Managed child device ---------- */

private String autoChildDni() {
    return "stt-engine-${app.id}"
}

private List managedDevices() {
    def auto = getChildDevice(autoChildDni())
    return auto ? [auto] : []
}

private void ensureManagedDevice() {
    if (getChildDevice(autoChildDni())) return
    try {
        addChildDevice("hubitat-evolution", "Speech to Text Engine", autoChildDni(),
            [name: "STT Engine (managed)", label: "STT Engine (managed)", isComponent: true, completedSetup: true])
        if (debugLogging) log.debug "Auto-created managed STT device: ${autoChildDni()}"
    } catch (e) {
        log.error "Could not auto-create STT device: ${e.message}"
    }
}

/* ---------- Configuration sync ---------- */

/*
 * Reads the child's current settings, logs anything that differs from the app's
 * intended configuration, then pushes the app's values down to the child.
 * The app config is the source of truth: device-page edits are overwritten on
 * the next app save.
 */
private void syncConfigToChild() {
    Map intended = intendedSettings()
    managedDevices().each { dev ->
        List<String> changed = describeChanges(intended, readChildSettings(dev))
        if (changed) {
            log.info "Config changes for ${dev.label} (${dev.deviceNetworkId}): ${changed.join('; ')}"
        } else if (debugLogging) {
            log.debug "Child ${dev.deviceNetworkId} already matches app config"
        }
        pushConfigToDevices(intended)
        // device.updateSetting() does not fire the driver's updated() lifecycle,
        // so explicitly ask the driver to re-publish its settings and reconnect.
        try { dev.reportSettings() } catch (e) { log.warn "Could not ask ${dev.deviceNetworkId} to re-publish settings: ${e.message}" }
        try { dev.connect() } catch (e) {
            try { dev.refresh() } catch (e2) { log.warn "Could not signal ${dev.deviceNetworkId} to reconnect: ${e2.message}" }
        }
    }
}

private Map readChildSettings(device) {
    // Hubitat's app->device command dispatch does not propagate return values,
    // so the driver publishes its settings as the "effectiveSettings" attribute;
    // the app reads them here via currentValue().
    try {
        String json = device.currentValue("effectiveSettings")
        if (!json) return [:]
        return new groovy.json.JsonSlurper().parseText(json) as Map
    } catch (e) {
        log.warn "Could not read reflected settings from ${device.deviceNetworkId}: ${e.message}"
        return [:]
    }
}

private List<String> describeChanges(Map intended, Map live) {
    List<String> changes = []
    intended.each { key, intendedVal ->
        if (!live.containsKey(key) || !valuesMatch(intendedVal, live[key])) {
            changes << "${key}: child='${live[key]}' -> app='${intendedVal}'"
        }
    }
    return changes
}

private Map intendedSettings() {
    Map m = [:]
    m.sttEngine = (sttEngine ?: defaultEngine()).toString()
    if (m.sttEngine == "wyoming-faster-whisper") {
        m.serverHost = serverHost?.toString()?.trim() ?: ""
        m.serverPort = (serverPort ?: 10300) as Integer
        m.connectTimeoutMs = (connectTimeoutMs ?: 10000) as Integer
        m.responseTimeoutSec = (responseTimeoutSec ?: 60) as Integer
        m.autoReconnect = (autoReconnect != null ? autoReconnect : true) as boolean
        m.reconnectDelaySec = (reconnectDelaySec ?: 15) as Integer
        m.sampleRate = (sampleRate ?: 16000) as Integer
        m.sampleWidth = (sampleWidth ?: 2) as Integer
        m.channels = (channels ?: 1) as Integer
        m.maxAudioBytes = (maxAudioBytes ?: 2000000) as Integer
        m.asrModel = asrModel?.toString()?.trim() ?: ""
        m.language = language?.toString()?.trim() ?: "en"
        m.extraTranscribeData = extraTranscribeData?.toString()?.trim() ?: ""
    }
    m.debugLogging = (debugLogging != null ? debugLogging : false) as boolean
    return m
}

private void pushConfigToDevices(Map intended) {
    managedDevices().each { dev ->
        try {
            intended.each { key, value ->
                updateDeviceSetting(dev, key.toString(), settingTypeForKey(key.toString()), value)
            }
            if (debugLogging) log.debug "Pushed ${intended.size()} settings to ${dev.deviceNetworkId}"
        } catch (e) {
            log.error "Failed to push config to ${dev.deviceNetworkId}: ${e.message}"
        }
    }
}

private String settingTypeForKey(String key) {
    switch (key) {
        case "sttEngine": return "enum"
        case "serverPort":
        case "connectTimeoutMs":
        case "responseTimeoutSec":
        case "reconnectDelaySec":
        case "sampleRate":
        case "sampleWidth":
        case "channels":
        case "maxAudioBytes": return "number"
        case "autoReconnect":
        case "debugLogging": return "bool"
        default: return "text"
    }
}

private void updateDeviceSetting(device, String name, String type, Object value) {
    try {
        device.updateSetting(name, [type: type, value: value])
    } catch (e) {
        log.warn "Could not update setting '${name}' on ${device.deviceNetworkId}: ${e.message}"
    }
}

private boolean valuesMatch(Object a, Object b) {
    // Treat null and "" as equivalent: unset text settings reflect as JSON null,
    // while the app intends an empty string — they are the same value here.
    String sa = a == null ? "" : a.toString().trim()
    String sb = b == null ? "" : b.toString().trim()
    return sa == sb
}

/* Renders the child device's current live settings for the engine page. */
private String childConfigSummary() {
    List devs = managedDevices()
    if (!devs) return "Managed device: not created yet (save the app to create it)."
    def dev = devs[0]
    Map live = readChildSettings(dev)
    if (!live) return "Managed device: ${dev.label} — no settings reported yet (the driver reports on install and on every device-page save)."
    List keys = ["sttEngine", "serverHost", "serverPort", "sampleRate", "sampleWidth", "channels",
                 "language", "asrModel", "connectTimeoutMs", "responseTimeoutSec", "autoReconnect",
                 "reconnectDelaySec", "maxAudioBytes", "extraTranscribeData", "debugLogging"]
    List parts = keys.collect { k -> live.containsKey(k) ? "${k}='${live[k]}'" : "${k}=(unset)" }
    return "Child device ${dev.label} currently has: ${parts.join(', ')}"
}

/* ---------- Test tone ---------- */

/* Hubitat routes button-type inputs through appButtonHandler(name). */
def appButtonHandler(String buttonName) {
    switch (buttonName) {
        case "runTestTone": runTestTone(); break
        default: log.warn "Unknown button '${buttonName}'"
    }
}

def runTestTone() {
    List devs = managedDevices()
    if (!devs) { log.warn "runTestTone: no managed device"; return }
    int rate = (sampleRate ?: 16000) as Integer
    int width = (sampleWidth ?: 2) as Integer
    int chans = (channels ?: 1) as Integer
    if (width != 2 || chans != 1) {
        log.warn "runTestTone: only generates 16-bit mono; device is configured width=${width} channels=${chans}. Sending anyway."
    }
    int samples = rate  // 1 second
    StringBuilder hex = new StringBuilder(samples * 4 + 16)
    for (int i = 0; i < samples; i++) {
        double v = Math.sin(2.0 * Math.PI * 440.0 * i / rate)
        int s16 = (int) Math.round(v * 32000)
        if (s16 < -32768) s16 = -32768
        if (s16 > 32767) s16 = 32767
        int u16 = s16 & 0xffff
        hex.append(String.format("%02x", u16 & 0xff))          // little-endian low byte
        hex.append(String.format("%02x", (u16 >> 8) & 0xff))   // high byte
    }
    String audioHex = hex.toString()
    log.info "runTestTone: sending ${audioHex.length() / 2} bytes of 440 Hz tone to ${devs.size()} device(s)"
    devs.each { dev ->
        try { dev.transcribeHex(audioHex) } catch (e) { log.error "runTestTone failed on ${dev.deviceNetworkId}: ${e.message}" }
    }
    runIn(((responseTimeoutSec ?: 60) as Integer) + 5, "testToneReport")
}

def testToneReport() {
    managedDevices().each { dev ->
        log.info "testToneReport: ${dev.label} (${dev.deviceNetworkId}) connectionStatus=${safeAttr(dev, 'connectionStatus')} transcriptCount=${safeAttr(dev, 'transcriptCount')} phraseSpoken='${safeAttr(dev, 'phraseSpoken')}' lastError=${safeAttr(dev, 'lastError')}"
    }
}

/* ---------- Helpers ---------- */

private String safeAttr(device, String name) {
    try {
        def val = device.currentValue(name)
        return val != null ? val.toString() : "(none)"
    } catch (e) {
        return "(error)"
    }
}

private String truncate(String s, int maxLen) {
    if (s == null) return ""
    return s.length() > maxLen ? "${s.take(maxLen)}…" : s
}
