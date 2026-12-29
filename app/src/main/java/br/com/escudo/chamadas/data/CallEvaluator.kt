package br.com.escudo.chamadas.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import java.util.Calendar

object CallEvaluator {

    /**
     * Evaluates whether an incoming call should be blocked or allowed according to EscudoConfig.
     */
    fun evaluate(
        rawNumber: String?,
        config: EscudoConfig,
        isContact: Boolean,
        isRestrictedOrPrivate: Boolean = false,
        recentCallCount: Int = 1,
        nowCalendar: Calendar = Calendar.getInstance()
    ): EvaluationResult {
        val trimmed = rawNumber?.trim().orEmpty()
        val lower = trimmed.lowercase()
        val isPrivate = isRestrictedOrPrivate ||
            trimmed.isEmpty() ||
            lower == "private" ||
            lower == "privado" ||
            lower == "unknown" ||
            lower == "desconhecido" ||
            lower == "restricted" ||
            lower == "restrito" ||
            lower == "-1" ||
            lower == "-2"

        val formatted = if (isPrivate) "Número privado" else formatDisplayNumber(trimmed)

        if (!config.protectionEnabled) {
            return EvaluationResult(false, "Proteção pausada", RuleCategory.ALLOWED, formatted)
        }

        if (isPrivate) {
            return if (config.blockPrivateNumbers) {
                EvaluationResult(
                    shouldBlock = true,
                    reason = "Número privado / oculto bloqueado",
                    category = RuleCategory.PRIVATE,
                    formattedNumber = formatted
                )
            } else {
                EvaluationResult(false, "Números privados permitidos", RuleCategory.ALLOWED, formatted)
            }
        }

        val digits = trimmed.filter { it.isDigit() }
        val isPlusInternational = trimmed.startsWith("+") && !trimmed.startsWith("+55")
        val is00International = digits.startsWith("00") && digits.length > 5 && !digits.startsWith("0055")

        // 1. Emergency numbers are NEVER blocked
        val emergencyCandidate = extractNationalWithoutCarrier(digits)
        if (digits in EscudoCatalog.emergencyNumbers || emergencyCandidate in EscudoCatalog.emergencyNumbers) {
            return EvaluationResult(false, "Número de emergência (sempre permitido)", RuleCategory.EMERGENCY, formatted)
        }

        // 2. Whitelist always wins
        if (matchesAnyRule(trimmed, digits, config.whitelist)) {
            return EvaluationResult(false, "Permitido pela Lista Branca", RuleCategory.WHITELIST, formatted)
        }

        // 3. Protect saved contacts always
        if (config.protectContactsAlways && isContact) {
            return EvaluationResult(false, "Contato salvo na agenda (protegido)", RuleCategory.CONTACT, formatted)
        }

        // 4. Repeated emergency call override
        if (config.allowRepeatedCalls && recentCallCount >= config.repeatedCallCount) {
            return EvaluationResult(
                false,
                "Chamada repetida ($recentCallCount× em ${config.repeatedCallWindowMinutes} min)",
                RuleCategory.REPEATED,
                formatted
            )
        }

        // 5. International numbers (+XX or 00XX where not Brazil +55)
        if (isPlusInternational || is00International) {
            val intlDigits = if (isPlusInternational) digits else digits.removePrefix("00")
            val matchedDdi = config.blockedDdis
                .map { it.filter(Char::isDigit) }
                .filter { it.isNotEmpty() }
                .sortedByDescending { it.length }
                .firstOrNull { intlDigits.startsWith(it) }

            if (matchedDdi != null) {
                val country = EscudoCatalog.commonCountries.firstOrNull { it.ddi == matchedDdi }
                val label = if (country != null) "DDI +$matchedDdi (${country.name})" else "DDI +$matchedDdi"
                return EvaluationResult(true, "$label bloqueado", RuleCategory.DDI, formatted)
            }

            if (config.blockAllInternational) {
                return EvaluationResult(
                    true,
                    "Chamada internacional bloqueada (fora do Brasil +55)",
                    RuleCategory.INTERNATIONAL,
                    formatted
                )
            }
        }

        // Normalize Brazilian national number for DDD/prefix rules
        val nationalDigits = normalizeBrazilNational(trimmed, digits)

        // 6. Special telemarketing presets
        if (config.block0303 && (nationalDigits.startsWith("0303") || digits.startsWith("0303") || digits.startsWith("550303"))) {
            return EvaluationResult(true, "Telemarketing 0303 bloqueado", RuleCategory.PREFIX, formatted)
        }
        if (config.block0800And4004) {
            val specialPrefixes = listOf("0800", "4004", "4003", "3003", "0300")
            val hit = specialPrefixes.firstOrNull { nationalDigits.startsWith(it) || digits.startsWith(it) }
            if (hit != null) {
                return EvaluationResult(true, "Prefixo comercial $hit bloqueado", RuleCategory.PREFIX, formatted)
            }
        }

        // 7. Custom prefix / exact / wildcard rules
        val matchedPrefix = findMatchedRule(trimmed, digits, nationalDigits, config.blockedPrefixes)
        if (matchedPrefix != null) {
            return EvaluationResult(true, "Regra personalizada: $matchedPrefix", RuleCategory.PREFIX, formatted)
        }

        // 8. Brazilian DDD blocking
        val ddd = extractBrazilDdd(trimmed, digits, nationalDigits)
        if (ddd != null && ddd in config.blockedDdds) {
            val info = EscudoCatalog.brazilDdds.firstOrNull { it.ddd == ddd }
            val detail = if (info != null) "DDD $ddd (${info.state})" else "DDD $ddd"
            return EvaluationResult(true, "$detail bloqueado", RuleCategory.DDD, formatted)
        }

        // 9. Very short numbers
        if (config.blockShortNumbers && digits.length in 1..config.shortNumberMaxDigits) {
            return EvaluationResult(
                true,
                "Número curto (${digits.length} dígitos)",
                RuleCategory.SHORT_NUMBER,
                formatted
            )
        }

        // 10. Block unknown numbers (not in contacts)
        if (config.blockUnknown && !isContact) {
            return EvaluationResult(
                true,
                "Número desconhecido (fora da agenda)",
                RuleCategory.UNKNOWN,
                formatted
            )
        }

        // 11. Quiet hours schedule (blocks unknown callers during schedule)
        if (config.scheduleEnabled && !isContact && isInsideSchedule(config, nowCalendar)) {
            val start = "%02d:%02d".format(config.scheduleStartHour, config.scheduleStartMinute)
            val end = "%02d:%02d".format(config.scheduleEndHour, config.scheduleEndMinute)
            return EvaluationResult(
                true,
                "Horário silencioso ($start–$end)",
                RuleCategory.SCHEDULE,
                formatted
            )
        }

        return EvaluationResult(false, "Nenhuma regra de bloqueio atingida", RuleCategory.ALLOWED, formatted)
    }

    fun isInsideSchedule(config: EscudoConfig, cal: Calendar = Calendar.getInstance()): Boolean {
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMinutes = config.scheduleStartHour * 60 + config.scheduleStartMinute
        val endMinutes = config.scheduleEndHour * 60 + config.scheduleEndMinute
        return if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            // Crosses midnight (e.g. 22:00 to 07:00)
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }

    fun isNumberInContacts(context: Context, rawNumber: String?): Boolean {
        if (rawNumber.isNullOrBlank()) return false
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return false

        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(rawNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeBrazilNational(raw: String, digits: String): String {
        if (raw.startsWith("+") && !raw.startsWith("+55")) return digits
        var d = digits
        if (d.startsWith("0055") && d.length >= 12) d = d.removePrefix("0055")
        else if (d.startsWith("55") && d.length >= 12) d = d.removePrefix("55")

        // Carrier selection code e.g. 02111988887777 or 0152133334444 (13-14 digits)
        if (d.startsWith("0") && !d.startsWith("0303") && !d.startsWith("0800") && !d.startsWith("0300")) {
            if (d.length == 13 || d.length == 14) {
                d = d.drop(3) // remove 0 + 2-digit carrier code
            } else if (d.length == 11 || d.length == 12) {
                d = d.drop(1) // remove leading 0 before DDD
            }
        }
        return d
    }

    private fun extractNationalWithoutCarrier(digits: String): String {
        return if (digits.startsWith("0") && digits.length in 4..6) digits else digits
    }

    fun extractBrazilDdd(raw: String, digits: String, national: String): String? {
        if (raw.startsWith("+") && !raw.startsWith("+55")) return null
        if (digits.startsWith("00") && !digits.startsWith("0055")) return null
        if (national.startsWith("0800") || national.startsWith("0300") || national.startsWith("0303")) return null
        if (national.length in 10..11) {
            val candidate = national.substring(0, 2)
            if (EscudoCatalog.brazilDdds.any { it.ddd == candidate }) return candidate
        }
        return null
    }

    private fun matchesAnyRule(raw: String, digits: String, rules: Set<String>): Boolean {
        val national = normalizeBrazilNational(raw, digits)
        return findMatchedRule(raw, digits, national, rules) != null
    }

    private fun findMatchedRule(raw: String, digits: String, national: String, rules: Set<String>): String? {
        val rawClean = raw.filter { it.isDigit() || it == '+' }
        val isExplicitIntl = (rawClean.startsWith("+") && !rawClean.startsWith("+55")) ||
            (digits.startsWith("00") && digits.length > 5 && !digits.startsWith("0055"))

        for (rule in rules) {
            val clean = rule.trim()
            if (clean.isEmpty()) continue
            val ruleStartsWithPlus = clean.startsWith("+")

            if (clean.contains('*') || clean.contains('?')) {
                val patternStr = clean.filter { it.isDigit() || it == '*' || it == '?' || it == '+' }
                    .replace("+", "\\+")
                    .replace("*", ".*")
                    .replace("?", ".")
                val pattern = Regex("^$patternStr$")
                val matched = if (ruleStartsWithPlus) {
                    pattern.matches(rawClean)
                } else {
                    pattern.matches(rawClean) || pattern.matches(digits) || pattern.matches(national)
                }
                if (matched) return clean
            } else {
                val rDigits = clean.filter { it.isDigit() }
                if (rDigits.isEmpty()) continue

                if (ruleStartsWithPlus && !clean.startsWith("+55")) {
                    // Explicit international rule (e.g. +1, +351): never match Brazilian national numbers like DDD 11
                    if (isExplicitIntl) {
                        val intlDigits = if (rawClean.startsWith("+")) digits else digits.removePrefix("00")
                        if (intlDigits.startsWith(rDigits)) return clean
                    }
                    continue
                }

                val rNational = normalizeBrazilNational(clean, rDigits)
                if (
                    digits == rDigits ||
                    national == rDigits ||
                    national == rNational ||
                    digits.startsWith(rDigits) ||
                    national.startsWith(rNational)
                ) {
                    return clean
                }
            }
        }
        return null
    }

    fun formatDisplayNumber(raw: String): String {
        val trimmed = raw.trim()
        val digits = trimmed.filter { it.isDigit() }
        if (trimmed.startsWith("+") && !trimmed.startsWith("+55")) return trimmed
        val nat = normalizeBrazilNational(trimmed, digits)
        return when {
            nat.startsWith("0303") && nat.length == 11 -> "0303 ${nat.substring(4, 7)}-${nat.substring(7)}"
            nat.startsWith("0800") && nat.length == 11 -> "0800 ${nat.substring(4, 7)} ${nat.substring(7)}"
            nat.length == 11 -> "(${nat.substring(0, 2)}) ${nat.substring(2, 7)}-${nat.substring(7)}"
            nat.length == 10 -> "(${nat.substring(0, 2)}) ${nat.substring(2, 6)}-${nat.substring(6)}"
            else -> trimmed.ifEmpty { digits }
        }
    }
}
