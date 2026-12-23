package com.quare.bibleplanner.core.installattribution.data.mapper

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import io.ktor.http.Parameters
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.parseQueryString

internal class InstallReferrerParser {
    fun parseOppref(referrer: String?): String? =
        parse(referrer) { parameters -> parameters.findValue(OPPREF_PARAMETER) }

    fun parseCampaign(referrer: String?): InstallCampaign? = parse(referrer) { parameters ->
        parameters.findValue(CAMPAIGN_PARAMETER)?.let { name ->
            InstallCampaign(
                source = parameters.findValue(SOURCE_PARAMETER),
                name = name,
            )
        }
    }

    private fun <T : Any> parse(
        referrer: String?,
        find: (Parameters) -> T?,
    ): T? {
        if (referrer.isNullOrBlank()) return null
        // Why: a Play link encoded twice hands the referrer back still encoded once (`oppref%3DXYZ%26...`).
        val query = if ('=' in referrer) referrer else referrer.decodeURLQueryComponent()
        return find(parseQueryString(query))
    }

    private fun Parameters.findValue(name: String): String? = get(name)
        ?.trim()
        ?.takeIf(String::isNotEmpty)

    private companion object {
        const val OPPREF_PARAMETER = "oppref"
        const val CAMPAIGN_PARAMETER = "utm_campaign"
        const val SOURCE_PARAMETER = "utm_source"
    }
}
