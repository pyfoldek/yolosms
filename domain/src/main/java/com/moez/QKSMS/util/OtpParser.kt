package dev.octoshrimpy.quik.util

/** Finds one-time codes in message text. Works offline, on plain text only. */
object OtpParser {

    private val keyword = Regex(
        "\\bкод|парол|подтвержд|\\bпин\\b|\\bcode\\b|passcode|password|\\botp\\b|\\bpin\\b|verif|2fa|одноразов|\\bкоду\\b",
        RegexOption.IGNORE_CASE
    )

    // 123456, 123-456, 123 456, G-123456, A1B2C3
    private val candidate = Regex(
        "(?<![\\p{L}\\d+*.,/:-])(?:[A-Z]{1,3}-)?(\\d{3}[- ]\\d{3}|\\d{4,8}|(?=[A-Z\\d]*\\d)(?=[A-Z\\d]*[A-Z])[A-Z\\d]{5,8})(?![\\p{L}\\d]|[.,:/-]\\d)"
    )

    private val moneyAfter = Regex("^\\s?(?:₽|\\$|€|руб|р\\.|rub|usd|eur|грн|тг|₸)", RegexOption.IGNORE_CASE)
    private val moneyBefore = Regex("[$€₽]\\s?$")

    fun hasKeyword(text: String): Boolean = keyword.containsMatchIn(text)

    fun find(text: String): String? {
        val keywords = keyword.findAll(text).map { it.range }.toList()
        if (keywords.isEmpty()) return null

        return candidate.findAll(text)
            .filter { match ->
                !moneyAfter.containsMatchIn(text.substring(match.range.last + 1)) &&
                        !moneyBefore.containsMatchIn(text.substring(0, match.range.first))
            }
            .minByOrNull { match ->
                keywords.minOf { range ->
                    when {
                        // a code normally follows the word, so prefer what comes after it
                        match.range.first > range.last -> match.range.first - range.last
                        else -> (range.first - match.range.last) * 2
                    }
                }
            }
            ?.groupValues?.get(1)
            ?.filter { it.isLetterOrDigit() }
    }

}
