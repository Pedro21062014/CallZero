package br.com.escudo.chamadas.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class EscudoPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<EscudoConfig> = _config.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<BlockedCallEntry>> = _history.asStateFlow()

    fun updateConfig(transform: (EscudoConfig) -> EscudoConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        saveConfig(updated)
    }

    fun getCurrentConfig(): EscudoConfig = loadConfig()

    fun addBlockedCall(entry: BlockedCallEntry) {
        val current = loadHistory().toMutableList()
        current.add(0, entry)
        val trimmed = current.take(MAX_HISTORY)
        _history.value = trimmed
        saveHistory(trimmed)
    }

    fun removeHistoryEntry(id: String) {
        val updated = _history.value.filterNot { it.id == id }
        _history.value = updated
        saveHistory(updated)
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun recordIncomingCallTimestamp(normalizedNumber: String, nowMs: Long = System.currentTimeMillis()): Int {
        if (normalizedNumber.isBlank()) return 1
        val raw = prefs.getString(KEY_RECENT_CALLS, "{}") ?: "{}"
        val json = try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
        val windowMs = getCurrentConfig().repeatedCallWindowMinutes.coerceAtLeast(1) * 60_000L
        val arr = json.optJSONArray(normalizedNumber) ?: JSONArray()
        val kept = JSONArray()
        for (i in 0 until arr.length()) {
            val ts = arr.optLong(i)
            if (nowMs - ts <= windowMs) kept.put(ts)
        }
        kept.put(nowMs)
        json.put(normalizedNumber, kept)

        // Clean stale keys if growing large
        if (json.length() > 80) {
            val keysToRemove = mutableListOf<String>()
            val it = json.keys()
            while (it.hasNext()) {
                val k = it.next()
                val kArr = json.optJSONArray(k)
                if (kArr == null || kArr.length() == 0) {
                    keysToRemove.add(k)
                } else if (nowMs - kArr.optLong(kArr.length() - 1) > windowMs) {
                    keysToRemove.add(k)
                }
            }
            keysToRemove.forEach { json.remove(it) }
        }
        prefs.edit().putString(KEY_RECENT_CALLS, json.toString()).apply()
        return kept.length()
    }

    fun exportConfigJson(): String = configToJson(_config.value).toString(2)

    fun importConfigJson(jsonText: String): Result<Unit> = runCatching {
        val obj = JSONObject(jsonText)
        val parsed = jsonToConfig(obj)
        _config.value = parsed
        saveConfig(parsed)
    }

    fun resetAll() {
        val fresh = EscudoConfig()
        _config.value = fresh
        _history.value = emptyList()
        prefs.edit().clear().apply()
        saveConfig(fresh)
    }

    private fun saveConfig(c: EscudoConfig) {
        prefs.edit().putString(KEY_CONFIG, configToJson(c).toString()).apply()
    }

    private fun loadConfig(): EscudoConfig {
        val raw = prefs.getString(KEY_CONFIG, null) ?: return EscudoConfig()
        return try {
            jsonToConfig(JSONObject(raw))
        } catch (_: Exception) {
            EscudoConfig()
        }
    }

    private fun saveHistory(list: List<BlockedCallEntry>) {
        val arr = JSONArray()
        for (item in list) {
            val o = JSONObject()
            o.put("id", item.id)
            o.put("number", item.number)
            o.put("reason", item.reason)
            o.put("category", item.category.name)
            o.put("action", item.action.name)
            o.put("timestamp", item.timestamp)
            o.put("isSimulated", item.isSimulated)
            arr.put(o)
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun loadHistory(): List<BlockedCallEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BlockedCallEntry(
                            id = o.optString("id"),
                            number = o.optString("number"),
                            reason = o.optString("reason"),
                            category = runCatching { RuleCategory.valueOf(o.optString("category")) }
                                .getOrDefault(RuleCategory.UNKNOWN),
                            action = runCatching { BlockAction.valueOf(o.optString("action")) }
                                .getOrDefault(BlockAction.REJECT),
                            timestamp = o.optLong("timestamp"),
                            isSimulated = o.optBoolean("isSimulated", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun configToJson(c: EscudoConfig): JSONObject = JSONObject().apply {
        put("protectionEnabled", c.protectionEnabled)
        put("blockUnknown", c.blockUnknown)
        put("blockPrivateNumbers", c.blockPrivateNumbers)
        put("blockAllInternational", c.blockAllInternational)
        put("block0303", c.block0303)
        put("block0800And4004", c.block0800And4004)
        put("blockShortNumbers", c.blockShortNumbers)
        put("shortNumberMaxDigits", c.shortNumberMaxDigits)
        put("protectContactsAlways", c.protectContactsAlways)
        put("allowRepeatedCalls", c.allowRepeatedCalls)
        put("repeatedCallCount", c.repeatedCallCount)
        put("repeatedCallWindowMinutes", c.repeatedCallWindowMinutes)
        put("blockAction", c.blockAction.name)
        put("skipSystemCallLog", c.skipSystemCallLog)
        put("skipSystemNotification", c.skipSystemNotification)
        put("showEscudoNotification", c.showEscudoNotification)
        put("scheduleEnabled", c.scheduleEnabled)
        put("scheduleStartHour", c.scheduleStartHour)
        put("scheduleStartMinute", c.scheduleStartMinute)
        put("scheduleEndHour", c.scheduleEndHour)
        put("scheduleEndMinute", c.scheduleEndMinute)
        put("themeMode", c.themeMode.name)
        put("hapticFeedbackEnabled", c.hapticFeedbackEnabled)
        put("blockedDdds", JSONArray(c.blockedDdds.sorted()))
        put("blockedDdis", JSONArray(c.blockedDdis.sorted()))
        put("blockedPrefixes", JSONArray(c.blockedPrefixes.sorted()))
        put("whitelist", JSONArray(c.whitelist.sorted()))
    }

    private fun jsonToConfig(o: JSONObject): EscudoConfig {
        fun readSet(key: String): Set<String> {
            val arr = o.optJSONArray(key) ?: return emptySet()
            return buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        return EscudoConfig(
            protectionEnabled = o.optBoolean("protectionEnabled", true),
            blockUnknown = o.optBoolean("blockUnknown", false),
            blockPrivateNumbers = o.optBoolean("blockPrivateNumbers", true),
            blockAllInternational = o.optBoolean("blockAllInternational", false),
            block0303 = o.optBoolean("block0303", true),
            block0800And4004 = o.optBoolean("block0800And4004", false),
            blockShortNumbers = o.optBoolean("blockShortNumbers", false),
            shortNumberMaxDigits = o.optInt("shortNumberMaxDigits", 5).coerceIn(3, 8),
            protectContactsAlways = o.optBoolean("protectContactsAlways", true),
            allowRepeatedCalls = o.optBoolean("allowRepeatedCalls", true),
            repeatedCallCount = o.optInt("repeatedCallCount", 2).coerceIn(2, 5),
            repeatedCallWindowMinutes = o.optInt("repeatedCallWindowMinutes", 3).coerceIn(1, 15),
            blockAction = runCatching { BlockAction.valueOf(o.optString("blockAction")) }
                .getOrDefault(BlockAction.REJECT),
            skipSystemCallLog = o.optBoolean("skipSystemCallLog", false),
            skipSystemNotification = o.optBoolean("skipSystemNotification", true),
            showEscudoNotification = o.optBoolean("showEscudoNotification", true),
            scheduleEnabled = o.optBoolean("scheduleEnabled", false),
            scheduleStartHour = o.optInt("scheduleStartHour", 22).coerceIn(0, 23),
            scheduleStartMinute = o.optInt("scheduleStartMinute", 0).coerceIn(0, 59),
            scheduleEndHour = o.optInt("scheduleEndHour", 7).coerceIn(0, 23),
            scheduleEndMinute = o.optInt("scheduleEndMinute", 0).coerceIn(0, 59),
            themeMode = runCatching { ThemeMode.valueOf(o.optString("themeMode")) }
                .getOrDefault(ThemeMode.SYSTEM),
            hapticFeedbackEnabled = o.optBoolean("hapticFeedbackEnabled", true),
            blockedDdds = readSet("blockedDdds"),
            blockedDdis = readSet("blockedDdis"),
            blockedPrefixes = readSet("blockedPrefixes"),
            whitelist = readSet("whitelist")
        )
    }

    companion object {
        private const val PREFS_NAME = "escudo_chamadas_prefs"
        private const val KEY_CONFIG = "config_json"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_RECENT_CALLS = "recent_calls_json"
        private const val MAX_HISTORY = 300
    }
}
