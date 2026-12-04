package com.example.info3245groupproject.backend

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.io.IOException
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URI

data class HttpResult(val status: Int, val body: String) {
    val isSuccess: Boolean get() = status in 200..299
}

/** The one door to the internet. */
interface HttpClient {
    /** @throws java.io.IOException when the server can't be reached */
    fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResult
}

/** Plain `HttpURLConnection`, so the app needs no extra networking library. */
class UrlConnectionHttpClient(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 30_000,
) : HttpClient {

    override fun get(url: String, headers: Map<String, String>): HttpResult {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResult(status, text)
        } finally {
            connection.disconnect()
        }
    }
}

/** Where fresh exchange rates come from. */
interface ExchangeRateSource {
    /**
     * @return units of each currency per 1 USD
     * @throws IOException when the rates can't be downloaded or make no sense
     */
    fun fetchPerUsd(): Map<String, BigDecimal>
}

/**
 * Free, key-less rates from open.er-api.com (updated once a day).
 * Their terms ask apps to show a "Rates By Exchange Rate API" link to https://www.exchangerate-api.com
 */
class OpenErApi(
    private val client: HttpClient,
    private val baseUrl: String = "https://open.er-api.com",
) : ExchangeRateSource {

    override fun fetchPerUsd(): Map<String, BigDecimal> {
        val response = client.get("$baseUrl/v6/latest/USD")
        if (!response.isSuccess) throw IOException("Rate service answered HTTP ${response.status}.")
        return parse(response.body)
    }

    internal fun parse(body: String): Map<String, BigDecimal> {
        try {
            val root = JsonParser.parseString(body).asJsonObject
            if (root.get("result")?.asString != "success") {
                throw IOException("Rate service reported: ${root.get("error-type")?.asString ?: "unknown error"}.")
            }
            val rates = (root.get("rates")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: throw IOException("Rate service sent no rates."))
                .entrySet()
                .associate { (code, value) -> code.uppercase() to value.asBigDecimal }
                .filterValues { it.signum() > 0 }
            if ("USD" !in rates) throw IOException("Rate service sent no usable rates.")
            return rates
        } catch (e: JsonParseException) {
            throw IOException("Rate service sent unreadable data.", e)
        } catch (e: RuntimeException) {
            // Right JSON, wrong shape: an array where an object should be, a word where a number should be, ...
            throw IOException("Rate service sent unexpected data.", e)
        }
    }
}
