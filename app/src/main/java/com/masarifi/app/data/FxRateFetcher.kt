package com.masarifi.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object FxRateFetcher {
    private const val CBE_URL =
        "https://raw.githubusercontent.com/AllRates-Today/central-bank-exchange-rates/main/data/cbe/latest.json"
    private const val FALLBACK_URL = "https://open.er-api.com/v6/latest/USD"

    /**
     * Returns map of currency code -> value in EGP (e.g. "USD" to 49.5), or empty map on failure.
     */
    suspend fun fetchRatesToEgp(): Map<String, Double> = withContext(Dispatchers.IO) {
        parseCbe(httpGet(CBE_URL)).ifEmpty { parseOpenErApi(httpGet(FALLBACK_URL)) }
    }

    private fun httpGet(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().readText() else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun parseCbe(jsonText: String?): Map<String, Double> {
        if (jsonText.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(jsonText)
            val ratesObj = root.optJSONObject("rates") ?: return emptyMap()
            val out = mutableMapOf("EGP" to 1.0)
            for (code in listOf("USD", "EUR", "SAR", "AED")) {
                val entry = ratesObj.opt(code)
                val egp = when (entry) {
                    is Number -> entry.toDouble()
                    is JSONObject -> entry.optDouble("sell", entry.optDouble("buy", entry.optDouble("rate", 0.0)))
                    else -> 0.0
                }
                if (egp > 0.0) out[code] = egp
            }
            if (out.size > 1) out else emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun parseOpenErApi(jsonText: String?): Map<String, Double> {
        if (jsonText.isNullOrBlank()) return emptyMap()
        return runCatching {
            val rates = JSONObject(jsonText).optJSONObject("rates") ?: return emptyMap()
            val egpPerUsd = rates.optDouble("EGP", 0.0)
            if (egpPerUsd <= 0.0) return emptyMap()
            val out = mutableMapOf("EGP" to 1.0, "USD" to egpPerUsd)
            for (code in listOf("EUR", "SAR", "AED")) {
                val perUsd = rates.optDouble(code, 0.0)
                if (perUsd > 0.0) out[code] = egpPerUsd / perUsd
            }
            out
        }.getOrDefault(emptyMap())
    }
}
