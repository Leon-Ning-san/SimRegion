package dev.simregion.app.core.data

import java.util.Locale

/**
 * ITU-T E.212 MCC -> ISO 3166-1 alpha-2 table for unambiguous single-ISO physical SIM cards.
 * Multi-territory MCCs (such as 310 or 234) and international MCCs (901) are intentionally omitted
 * from strict resolution so SimRegion relies on the recorded per-subscription snapshot instead of guessing.
 */
object GlobalMccTable {
    private val STRICT_MCC_TO_ISO: Map<String, String> = mapOf(
        // East & Southeast Asia
        "460" to "cn",
        "461" to "cn",
        "454" to "hk",
        "455" to "mo",
        "466" to "tw",
        "440" to "jp",
        "441" to "jp",
        "450" to "kr",
        "525" to "sg",
        "502" to "my",
        "520" to "th",
        "452" to "vn",
        "510" to "id",
        "515" to "ph",
        "404" to "in",
        "405" to "in",
        // Oceania
        "505" to "au",
        "530" to "nz",
        // North & South America (310 excluded as multi-territory)
        "302" to "ca",
        "311" to "us",
        "312" to "us",
        "313" to "us",
        "314" to "us",
        "315" to "us",
        "316" to "us",
        "334" to "mx",
        "724" to "br",
        "722" to "ar",
        "730" to "cl",
        "732" to "co",
        // Europe (234/235 excluded as UK + Crown Dependencies)
        "262" to "de",
        "208" to "fr",
        "222" to "it",
        "214" to "es",
        "268" to "pt",
        "204" to "nl",
        "206" to "be",
        "228" to "ch",
        "232" to "at",
        "240" to "se",
        "242" to "no",
        "238" to "dk",
        "244" to "fi",
        "260" to "pl",
        "272" to "ie",
        "230" to "cz",
        "216" to "hu",
        "226" to "ro",
        "202" to "gr",
        "250" to "ru",
        "255" to "ua",
        "286" to "tr",
        // Middle East & Africa
        "424" to "ae",
        "420" to "sa",
        "425" to "il",
        "427" to "qa",
        "602" to "eg",
        "655" to "za",
        "621" to "ng",
        "639" to "ke"
    )

    @JvmStatic
    fun strictCountryIsoForOperator(operatorNumeric: String?): String? {
        if (operatorNumeric == null || !operatorNumeric.matches(Regex("[0-9]{5,6}"))) {
            return null
        }
        return STRICT_MCC_TO_ISO[operatorNumeric.substring(0, 3)]
    }

    @JvmStatic
    fun strictCountryIsoForMcc(mcc: String?): String? {
        if (mcc == null || !mcc.matches(Regex("[0-9]{3}"))) {
            return null
        }
        return STRICT_MCC_TO_ISO[mcc]
    }

    @JvmStatic
    fun normalizeIso(iso: String?): String? {
        val normalized = iso?.trim()?.lowercase(Locale.ROOT) ?: return null
        return if (normalized.matches(Regex("[a-z]{2}"))) normalized else null
    }

    @JvmStatic
    fun supportedMccCount(): Int = STRICT_MCC_TO_ISO.size
}
