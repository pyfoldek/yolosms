package dev.octoshrimpy.quik.util

import java.util.Locale

/** Drops tracking parameters from links and points out addresses that deserve a second look. */
object LinkCleaner {

    enum class Risk { PUNYCODE, IP_ADDRESS, CREDENTIALS, SHORTENER, INSECURE }

    private val exact = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "yclid", "ymclid", "ysclid", "msclkid", "twclid",
        "ttclid", "igshid", "igsh", "mc_cid", "mc_eid", "_openstat", "vero_id", "mkt_tok", "erid", "_hsenc",
        "_hsmi", "oly_anon_id", "oly_enc_id", "rb_clickid", "s_cid"
    )
    private val prefixes = listOf("utm_", "pk_", "mtm_", "hsa_", "at_custom", "at_medium", "at_campaign")

    private val shorteners = setOf(
        "bit.ly", "goo.gl", "t.co", "tinyurl.com", "clck.ru", "is.gd", "cutt.ly", "ow.ly", "vk.cc", "u.to",
        "rb.gy", "goo.su", "shorturl.at", "tiny.cc"
    )

    fun clean(url: String): String {
        val fragment = url.indexOf('#').let { if (it < 0) "" else url.substring(it) }
        val base = url.removeSuffix(fragment)
        val question = base.indexOf('?')
        if (question < 0) return url

        val params = base.substring(question + 1).split('&')
        val kept = params.filterNot { param ->
            val name = param.substringBefore('=').lowercase(Locale.ROOT)
            name in exact || prefixes.any(name::startsWith)
        }
        if (kept.size == params.size) return url
        return base.substring(0, question) + (if (kept.isEmpty()) "" else kept.joinToString("&", "?")) + fragment
    }

    fun risks(url: String): Set<Risk> {
        if (!url.startsWith("http", true)) return emptySet()
        val result = linkedSetOf<Risk>()
        val authority = url.substringAfter("://").takeWhile { it !in "/?#" }
        val host = authority.substringAfterLast('@').substringBefore(':').lowercase(Locale.ROOT)

        if ('@' in authority) result += Risk.CREDENTIALS
        if (host.split('.').any { it.startsWith("xn--") } || mixesAlphabets(host)) result += Risk.PUNYCODE
        if (Regex("\\d{1,3}(\\.\\d{1,3}){3}").matches(host) || authority.startsWith("[")) result += Risk.IP_ADDRESS
        if (host.removePrefix("www.") in shorteners) result += Risk.SHORTENER
        // autoLink adds http:// to bare domains, so this one is only a hint
        if (url.startsWith("http://", true) && result.isNotEmpty()) result += Risk.INSECURE
        return result
    }

    /** Latin and Cyrillic letters in one label is how look-alike domains are made. */
    private fun mixesAlphabets(host: String) = host.split('.').any { label ->
        label.any { it in 'a'..'z' } && label.any { it in '\u0400'..'\u04FF' }
    }

}
