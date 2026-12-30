import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.UUID
metadata {
 definition(name: "OpenAI MCP LLM Client", namespace: "Mavrrick", author: "Mavrrick") {
  capability "Actuator"
  capability "Sensor"
  attribute "status", "string"
  attribute "response", "string"
  attribute "lastError", "string"
  attribute "toolCatalog", "string"
  attribute "contextUsed", "string"
  command "askQuestion", [[name: "question", type: "STRING", description: "Prompt sent to the configured LLM"]]
  command "refreshTools"
  command "testLLM"
  command "cancelRequest"
 }
 preferences {
  section("LLM service") {
   input name: "llmApiMode", type: "enum", title: "LLM API mode", options: [openai: "OpenAI-compatible Chat Completions", ollama: "Ollama native chat API (applies context window)"], defaultValue: "openai", required: true
   input name: "llmBaseUrl", type: "text", title: "LLM service base URL", description: "OpenAI mode: http://host:11434/v1; Ollama native mode: http://host:11434", required: true
   input name: "llmModel", type: "text", title: "Model name", required: true
   input name: "contextWindow", type: "number", title: "LLM context window (tokens; applied in Ollama native mode)", description: "512–32768. Larger windows use more memory; verify effective Ollama context with /api/ps.", defaultValue: 4096, range: "512..32768", required: true
   input name: "keepAliveMinutes", type: "number", title: "Keep Ollama model loaded after response (minutes; -1 = forever)", description: "1–1440 minutes, -1 forever, 0 unload immediately. Applies in Ollama native mode.", defaultValue: 10, range: "-1..1440", required: true
   input name: "llmApiKey", type: "password", title: "API key (optional for Ollama)", required: false
   input name: "systemPrompt", type: "text", title: "System prompt", defaultValue: "You are a helpful assistant. Use available tools when needed.", required: false
  }
  section("MCP tools") {
   input name: "enableMcpTools", type: "bool", title: "Allow the model to call MCP tools", defaultValue: false, required: true
   input name: "mcpUrl", type: "text", title: "MCP Streamable HTTP endpoint", description: "Use a different host or relay; same-hub loopback is not supported.", required: false
   input name: "mcpBearerToken", type: "password", title: "MCP bearer token (optional)", required: false
   input name: "allowedToolNames", type: "text", title: "Allowed MCP tool names", description: "Comma-separated exact names. Blank exposes no tools; * exposes all listed tools.", required: false
   input name: "maxToolCalls", type: "number", title: "Maximum tool calls per prompt", defaultValue: 4, range: "1..12", required: true
   input name: "requestTimeout", type: "number", title: "HTTP timeout (seconds)", defaultValue: 60, range: "5..180", required: true
   input name: "debugLog", type: "bool", title: "Debug logging (never logs tokens or full payloads)", defaultValue: false, required: false
  }
 }
}
void installed() { initialize() }
void updated() { initialize() }
void initialize() { sendEvent(name: "status", value: "Ready", displayed: false); if (device.currentValue("toolCatalog") == null) sendEvent(name: "toolCatalog", value: "[]", displayed: false) }
void askQuestion(String question) {
 String prompt = question == null ? "" : question.trim()
 if (!prompt) { setFailure("Prompt is empty"); return }
 if (state.turn != null) { sendEvent(name: "lastError", value: "A request is already in progress", displayed: true); return }
 if (!validLlmConfig()) return
 state.turn = [id: UUID.randomUUID().toString(), mode: "ask", messages: [[role: "system", content: systemPrompt?.trim() ?: "You are a helpful assistant."], [role: "user", content: prompt]], tools: [], modelNameMap: [:], toolCallsMade: 0, startedAt: now()]
 sendEvent(name: "lastError", value: "", displayed: false); sendEvent(name: "response", value: "", displayed: false); sendEvent(name: "contextUsed", value: "Not reported", displayed: false); sendEvent(name: "status", value: "Starting", displayed: false)
 if (enableMcpTools == true) {
  if (!mcpUrl?.trim()) { setFailure("MCP tools are enabled but no MCP URL is configured"); return }
  state.turn.mcpUrl = mcpUrl.trim(); state.turn.sessionId = null; state.turn.rawTools = []
  sendMcp("initialize", [jsonrpc: "2.0", id: nextRpcId(), method: "initialize", params: [protocolVersion: "2025-03-26", capabilities: [:], clientInfo: [name: "Hubitat OpenAI MCP Client", version: "0.1.0"]]])
 } else requestLlm()
}
void refreshTools() {
 if (state.turn != null) { sendEvent(name: "lastError", value: "A request is already in progress", displayed: true); return }
 if (enableMcpTools != true || !mcpUrl?.trim()) { setFailure("Enable MCP tools and configure an MCP URL first"); return }
 state.turn = [id: UUID.randomUUID().toString(), mode: "catalog", tools: [], rawTools: [], modelNameMap: [:], toolCallsMade: 0, startedAt: now(), mcpUrl: mcpUrl.trim(), sessionId: null]
 sendEvent(name: "lastError", value: "", displayed: false); sendEvent(name: "status", value: "Loading MCP tools", displayed: false)
 sendMcp("initialize", [jsonrpc: "2.0", id: nextRpcId(), method: "initialize", params: [protocolVersion: "2025-03-26", capabilities: [:], clientInfo: [name: "Hubitat OpenAI MCP Client", version: "0.1.0"]]])
}
void testLLM() { askQuestion("Reply with exactly: OK") }
void cancelRequest() { if (state.turn != null) { state.remove("turn"); sendEvent(name: "status", value: "Cancelled", displayed: false); sendEvent(name: "lastError", value: "", displayed: false) } }
private boolean validLlmConfig() {
 if (!llmBaseUrl?.trim() || !llmModel?.trim()) { setFailure("Configure the LLM base URL and model first"); return false }
 if (!(llmBaseUrl.trim().startsWith("http://") || llmBaseUrl.trim().startsWith("https://"))) { setFailure("LLM base URL must start with http:// or https://"); return false }
 return true
}
private boolean ollamaNativeMode() { return llmApiMode?.toString() == "ollama" }
private int contextWindowValue() { try { return Math.max(512, Math.min(32768, (contextWindow ?: 4096) as Integer)) } catch (ignored) { return 4096 } }
private Object keepAliveValue() {
 int minutes = 10
 try { if (keepAliveMinutes != null && keepAliveMinutes.toString().trim()) minutes = keepAliveMinutes as Integer } catch (ignored) { minutes = 10 }
 if (minutes < 0) return -1
 if (minutes == 0) return "0"
 return "${Math.min(minutes, 1440)}m"
}
private String contextUsageText(Map body) {
 Long promptTokens = null; Long generatedTokens = null; Long totalTokens = null
 if (ollamaNativeMode()) {
  promptTokens = tokenCount(body?.prompt_eval_count)
  generatedTokens = tokenCount(body?.eval_count)
 } else {
  Map usage = body?.usage instanceof Map ? body.usage : [:]
  promptTokens = tokenCount(usage.prompt_tokens)
  generatedTokens = tokenCount(usage.completion_tokens)
  totalTokens = tokenCount(usage.total_tokens)
 }
 if (totalTokens == null && (promptTokens != null || generatedTokens != null)) totalTokens = (promptTokens ?: 0L) + (generatedTokens ?: 0L)
 if (totalTokens == null) return "Not reported"
 if (promptTokens != null || generatedTokens != null) return "${totalTokens} tokens (prompt ${promptTokens ?: 0L} + generated ${generatedTokens ?: 0L})"
 return "${totalTokens} tokens"
}
private Long tokenCount(def value) { try { return value == null ? null : Math.max(0L, value as Long) } catch (ignored) { return null } }
private long nextRpcId() { if (state.turn.rpcId == null) state.turn.rpcId = 0L; state.turn.rpcId = (state.turn.rpcId as Long) + 1L; return state.turn.rpcId as Long }
private boolean currentTurn(Map data) { return state.turn != null && data != null && state.turn.id == data.turnId }
private void sendMcp(String kind, Map payload, Map extra = [:]) {
 if (state.turn == null) return
 Map headers = [Accept: "application/json, text/event-stream", "Content-Type": "application/json"]
 if (mcpBearerToken?.trim()) headers.Authorization = "Bearer ${mcpBearerToken.trim()}"
 if (state.turn.sessionId) headers["Mcp-Session-Id"] = state.turn.sessionId.toString()
 Map params = [uri: state.turn.mcpUrl, requestContentType: "application/json", contentType: "application/json, text/event-stream", headers: headers, body: JsonOutput.toJson(payload), timeout: requestTimeoutValue()]
 Map callbackData = [turnId: state.turn.id, kind: kind] + extra; logDebug("MCP request ${kind}")
 try { asynchttpPost("onMcpResponse", params, callbackData) } catch (Exception e) { setFailure("Unable to start MCP request: ${safeMessage(e)}") }
}
void onMcpResponse(resp, Map data) {
 if (!currentTurn(data)) return
 int statusCode = responseStatus(resp); String kind = data.kind?.toString()
 if (statusCode < 200 || statusCode >= 300) { setFailure("MCP ${kind} returned HTTP ${statusCode}"); return }
 String session = responseHeader(resp, "Mcp-Session-Id"); if (session) state.turn.sessionId = session
 if (kind == "initialized") { requestToolsPage(null); return }
 Map body = parseJsonResponse(resp, kind != "initialize")
 if (body == null && kind != "initialized") {
  if (kind == "initialize") { String contentType = responseHeader(resp, "Content-Type") ?: "unknown"; setFailure("MCP initialize returned an unreadable JSON-RPC response (HTTP ${statusCode}, content-type=${contentType}; ${responseSummary(resp)})") }
  else setFailure("MCP ${kind} returned an unreadable JSON-RPC response")
  return
 }
 if (body?.error != null) { setFailure("MCP ${kind} error: ${truncateText(body.error.message ?: JsonOutput.toJson(body.error), 300)}"); return }
 if (kind == "initialize") {
  if (!(body.result instanceof Map)) { String contentType = responseHeader(resp, "Content-Type") ?: "unknown"; setFailure("MCP initialize response did not contain a result (HTTP ${statusCode}, content-type=${contentType}; ${responseSummary(resp)})"); return }
  sendMcp("initialized", [jsonrpc: "2.0", method: "notifications/initialized"])
 } else if (kind == "toolsList") {
  List pageTools = body?.result?.tools instanceof List ? body.result.tools : []; state.turn.rawTools.addAll(pageTools.findAll { it instanceof Map && it.name })
  String cursor = body?.result?.nextCursor?.toString()
  if (cursor && state.turn.rawTools.size() < 100) sendMcp("toolsList", [jsonrpc: "2.0", id: nextRpcId(), method: "tools/list", params: [cursor: cursor]])
  else prepareTools()
 } else if (kind == "toolCall") handleToolResult(body, data)
 else setFailure("Unexpected MCP response stage")
}
private void requestToolsPage(String cursor) { if (state.turn == null) return; Map params = [:]; if (cursor) params.cursor = cursor; sendMcp("toolsList", [jsonrpc: "2.0", id: nextRpcId(), method: "tools/list", params: params]) }
private void prepareTools() {
 if (state.turn == null) return
 Set allow = allowedToolSet(); List exposed = []; Map nameMap = [:]; Set used = [] as Set
 state.turn.rawTools.each { Map item ->
  String original = item.name.toString(); if (!allow.contains("*") && !allow.contains(original)) return
  String modelName = original.replaceAll("[^A-Za-z0-9_-]", "_"); if (modelName.length() > 64) modelName = modelName.substring(0, 64)
  if (!modelName || used.contains(modelName)) return
  used.add(modelName); nameMap[modelName] = original
  Map schema = item.inputSchema instanceof Map ? item.inputSchema : [type: "object", properties: [:]]
  exposed << [type: "function", function: [name: modelName, description: truncateText(item.description?.toString() ?: "MCP tool ${original}", 1000), parameters: schema]]
 }
 state.turn.tools = exposed; state.turn.modelNameMap = nameMap
 String catalog = state.turn.rawTools.collect { it.name.toString() }.join(","); sendEvent(name: "toolCatalog", value: truncateText(catalog, 4000), displayed: false)
 if (state.turn.mode == "catalog") { finishTurn("MCP tools loaded: ${state.turn.rawTools.size()}"); return }
 requestLlm()
}
private Set allowedToolSet() { String raw = allowedToolNames?.toString() ?: ""; return raw.split(/[\r\n,]+/).collect { it.trim() }.findAll { it } as Set }
private void requestLlm() {
 if (state.turn == null) return
 sendEvent(name: "status", value: "Waiting for LLM", displayed: false)
 String base = llmBaseUrl.trim().replaceAll('/+$', ""); boolean nativeOllama = ollamaNativeMode()
 if (nativeOllama && base.endsWith("/v1")) base = base.substring(0, base.length() - 3)
 Map headers = ["Content-Type": "application/json"]; if (llmApiKey?.trim()) headers.Authorization = "Bearer ${llmApiKey.trim()}"
 Map body; String endpoint
 if (nativeOllama) { endpoint = "${base}/api/chat"; body = [model: llmModel.trim(), messages: state.turn.messages, stream: false, keep_alive: keepAliveValue(), options: [num_ctx: contextWindowValue(), temperature: 0.2]] }
 else { endpoint = "${base}/chat/completions"; body = [model: llmModel.trim(), messages: state.turn.messages, stream: false, temperature: 0.2] }
 if (state.turn.tools && !state.turn.tools.isEmpty()) { body.tools = state.turn.tools; if (!nativeOllama) body.tool_choice = "auto" }
 Map params = [uri: endpoint, requestContentType: "application/json", contentType: "application/json", headers: headers, body: JsonOutput.toJson(body), timeout: requestTimeoutValue()]
 try { asynchttpPost("onLlmResponse", params, [turnId: state.turn.id]) } catch (Exception e) { setFailure("Unable to start LLM request: ${safeMessage(e)}") }
}
void onLlmResponse(resp, Map data) {
 if (!currentTurn(data)) return
 int code = responseStatus(resp); if (code < 200 || code >= 300) { setFailure("LLM returned HTTP ${code}"); return }
 Map body = parseJsonResponse(resp, true); Map message
 if (ollamaNativeMode()) { if (!(body?.message instanceof Map)) { setFailure("Ollama response did not contain message"); return }; message = body.message }
 else { if (!(body?.choices instanceof List) || !body.choices || !(body.choices[0]?.message instanceof Map)) { setFailure("LLM response did not contain choices[0].message"); return }; message = body.choices[0].message }
 sendEvent(name: "contextUsed", value: contextUsageText(body), displayed: false)
 List calls = message.tool_calls instanceof List ? message.tool_calls : []
 if (!calls && message.content != null) {
  Map emulatedCall = parseJsonToolCall(message.content.toString())
  if (emulatedCall != null) {
   if (ollamaNativeMode()) calls = [[type: "function", function: [index: 0, name: emulatedCall.name, arguments: emulatedCall.arguments]]]
   else calls = [[id: "local-${now()}", type: "function", function: [name: emulatedCall.name, arguments: JsonOutput.toJson(emulatedCall.arguments)]]]
   message = new LinkedHashMap(message); message.content = null; message.tool_calls = calls
  }
 }
 if (!calls) { finishTurn(message.content == null ? "" : message.content.toString()); return }
 if (state.turn.tools == null || state.turn.tools.isEmpty()) { setFailure("LLM requested tools when none were enabled"); return }
 int limit = maxToolCallValue(); if ((state.turn.toolCallsMade as Integer) + calls.size() > limit) { setFailure("Tool-call limit (${limit}) reached; no additional tools were run"); return }
 state.turn.messages << message; state.turn.pendingCalls = calls; state.turn.toolIndex = 0
 sendEvent(name: "status", value: "Running MCP tool", displayed: false); runNextTool()
}
private void runNextTool() {
 if (state.turn == null) return
 List calls = state.turn.pendingCalls ?: []; int index = state.turn.toolIndex as Integer
 if (index >= calls.size()) { state.turn.remove("pendingCalls"); state.turn.remove("toolIndex"); requestLlm(); return }
 Map call = calls[index] instanceof Map ? calls[index] : [:]; Map fn = call.function instanceof Map ? call.function : [:]
 String modelName = fn.name?.toString(); String original = state.turn.modelNameMap[modelName]?.toString()
 if (!original) { setFailure("LLM requested an unknown MCP tool"); return }
 Map arguments = [:]
 try { def parsed = fn.arguments instanceof Map ? fn.arguments : new JsonSlurper().parseText(fn.arguments?.toString() ?: "{}"); if (!(parsed instanceof Map)) throw new IllegalArgumentException("Tool arguments must be a JSON object"); arguments = parsed as Map }
 catch (Exception e) { setFailure("Invalid arguments for MCP tool ${original}: ${safeMessage(e)}"); return }
 state.turn.toolCallsMade = (state.turn.toolCallsMade as Integer) + 1
 sendMcp("toolCall", [jsonrpc: "2.0", id: nextRpcId(), method: "tools/call", params: [name: original, arguments: arguments]], [toolCallId: call.id?.toString(), toolName: original])
}
private Map parseJsonToolCall(String content) {
 String text = content?.trim() ?: ""
 if (text.startsWith("```") && text.endsWith("```")) { int firstLine = text.indexOf((char)10); if (firstLine >= 0) text = text.substring(firstLine + 1, text.length() - 3).trim() }
 try { def parsed = new JsonSlurper().parseText(text); if (!(parsed instanceof Map) || !parsed.name) return null; String name = parsed.name.toString(); if (!(state.turn?.modelNameMap instanceof Map) || !state.turn.modelNameMap.containsKey(name)) return null; def rawArgs = parsed.arguments; def args = rawArgs instanceof Map ? rawArgs : new JsonSlurper().parseText(rawArgs?.toString() ?: "{}"); if (!(args instanceof Map)) return null; return [name: name, arguments: args] }
 catch (Exception ignored) { return null }
}
private void handleToolResult(Map body, Map data) {
 if (state.turn == null) return
 def result = body?.result; String text
 if (result instanceof Map && result.content instanceof List) {
  List parts = result.content.collect { item -> if (item instanceof Map && item.type == "text") return item.text?.toString() ?: ""; if (item instanceof Map && item.type) return "[${item.type} content omitted]"; return item == null ? "" : JsonOutput.toJson(item) }
  text = parts.join("\n"); if (result.isError == true) text = "MCP tool returned error: ${text}"
 } else text = result == null ? JsonOutput.toJson(body) : JsonOutput.toJson(result)
 text = truncateText(text, 12000)
 if (ollamaNativeMode()) state.turn.messages << [role: "tool", tool_name: data.toolName ?: "", content: text]
 else state.turn.messages << [role: "tool", tool_call_id: data.toolCallId ?: "", content: text]
 state.turn.toolIndex = (state.turn.toolIndex as Integer) + 1; runNextTool()
}
private String responseSummary(resp) {
 def raw = null; try { raw = resp?.data } catch (ignored) { }
 Map parsed = raw instanceof Map ? raw as Map : (raw instanceof String ? decodeJsonMap(raw.trim()) : null)
 if (parsed instanceof Map) { String keys = parsed.keySet().collect { it.toString() }.sort().join(","); String resultType = parsed.result instanceof Map ? "object" : (parsed.result instanceof Collection ? "array" : (parsed.result == null ? "absent" : "scalar")); return "body keys=${keys ?: 'none'}, result=${resultType}, errorPresent=${parsed.error != null}" }
 if (raw instanceof String) {
  String text = raw.trim(); if (!text) return "empty response body"
  try { def parsedRoot = new JsonSlurper().parseText(text); if (parsedRoot instanceof Collection) return "JSON array (${parsedRoot.size()} items)"; if (parsedRoot instanceof String) return "JSON string (${parsedRoot.length()} chars, preview=${safeResponsePreview(parsedRoot)})"; if (parsedRoot == null) return "JSON null" } catch (ignored) { }
  String first = text.substring(0, 1); String lower = text.toLowerCase()
  return "non-object text (${text.length()} chars, first=${first}, html=${lower.startsWith('<!doctype') || lower.startsWith('<html')}, sse=${text.contains('data:')}, preview=${safeResponsePreview(text)})"
 }
 if (raw instanceof Collection) return "array response (${raw.size()} items)"
 return raw == null ? "empty response body" : "unrecognized response body"
}
private String safeResponsePreview(String input) {
 String text = input ?: ""
 text = text.replaceAll('(?i)(Bearer\\s+)[^\\s,;"<>]+', '$1[redacted]')
 text = text.replaceAll('(?i)(eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+)', '[jwt redacted]')
 text = text.replaceAll('(?i)(token|api[_-]?key|access[_-]?token|secret|password|authorization)(\\s*[:=]\\s*)[^\\s,;}]+', '$1$2[redacted]')
 text = text.replaceAll('\\s+', ' ').trim()
 return text.length() > 160 ? text.substring(0, 160) : text
}
private Map decodeJsonMap(String text) {
 List candidates = []; if (text != null) candidates << text.trim()
 try { def outer = new JsonSlurper().parseText(text ?: ""); if (outer instanceof Map) return outer as Map; if (outer instanceof String) candidates << outer.trim(); if (outer instanceof Collection && outer.size() == 1 && outer[0] instanceof Map) return outer[0] as Map } catch (ignored) { }
 for (String candidate : candidates) {
  try { def parsed = new JsonSlurper().parseText(candidate); if (parsed instanceof Map) return parsed as Map; if (parsed instanceof Collection && parsed.size() == 1 && parsed[0] instanceof Map) return parsed[0] as Map } catch (ignored) { }
  try { String compact = candidate.replaceAll("\\s+", ""); if (compact.length() >= 8 && compact.matches("[A-Za-z0-9+/=_-]+")) { byte[] decodedBytes = compact.decodeBase64(); String decodedText = new String(decodedBytes, "UTF-8"); def decoded = new JsonSlurper().parseText(decodedText); if (decoded instanceof Map) return decoded as Map; if (decoded instanceof Collection && decoded.size() == 1 && decoded[0] instanceof Map) return decoded[0] as Map } } catch (ignored) { }
 }
 return null
}
private Map parseJsonResponse(resp, boolean required) {
 def value = null; try { value = resp?.data } catch (ignored) { }
 if (value instanceof Map) return value as Map
 if (value instanceof String && value.trim()) { String text = value.trim(); List lines = text.readLines().findAll { it.trim().startsWith("data:") }; if (!lines.isEmpty()) { List dataLines = lines.collect { it.substring(it.indexOf(":") + 1).trim() }.findAll { it && it != "[DONE]" }; if (!dataLines.isEmpty()) text = dataLines.last() }; Map decoded = decodeJsonMap(text); if (decoded != null) return decoded }
 try { def parsed = resp?.json; if (parsed instanceof Map) return parsed as Map } catch (ignored) { }
 return required ? null : [:]
}
private int responseStatus(resp) { try { return (resp?.status ?: 0) as Integer } catch (ignored) { return 0 } }
private String responseHeader(resp, String sought) {
 Map headers = null; try { headers = resp?.getHeaders() as Map } catch (ignored) { }
 if (!(headers instanceof Map)) { try { headers = resp?.headers as Map } catch (ignored) { } }
 if (!(headers instanceof Map)) return null
 def value = headers.find { k, v -> k?.toString()?.equalsIgnoreCase(sought) }?.value
 if (value instanceof Collection) value = value ? value[0] : null
 String text = value?.toString()?.trim()
 if (text) text = text.replaceFirst("(?i)^${java.util.regex.Pattern.quote(sought)}\\s*:\\s*", "").trim()
 return text ?: null
}
private int requestTimeoutValue() { try { return Math.max(5, Math.min(180, (requestTimeout ?: 60) as Integer)) } catch (ignored) { return 60 } }
private int maxToolCallValue() { try { return Math.max(1, Math.min(12, (maxToolCalls ?: 4) as Integer)) } catch (ignored) { return 4 } }
private void finishTurn(String text) { String answer = truncateText(text ?: "", 6000); sendEvent(name: "response", value: answer, displayed: true); sendEvent(name: "status", value: "Ready", displayed: false); sendEvent(name: "lastError", value: "", displayed: false); state.remove("turn") }
private void setFailure(String message) { String error = truncateText(message ?: "Unknown error", 500); if (debugLog == true) log.warn error; sendEvent(name: "lastError", value: error, displayed: true); sendEvent(name: "status", value: "Error", displayed: false); state.remove("turn") }
private String safeMessage(Exception e) { String text = e?.message ?: "request error"; return truncateText(text.replaceAll('(?i)(bearer\\s+)\\S+', '$1[redacted]'), 200) }
private String truncateText(String text, int limit) { String value = text == null ? "" : text; return value.length() > limit ? value.substring(0, limit) + "…" : value }
private void logDebug(String message) { if (debugLog == true) log.debug message }
