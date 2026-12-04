package com.example.info3245groupproject.backend

import java.io.IOException
import java.math.BigDecimal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Conversion(
    val convertedCents: Long,
    /** How many of the target currency one unit of the source buys. */
    val rate: BigDecimal,
    /** When the rates behind this answer were downloaded. */
    val ratesFetchedAtMillis: Long,
    /** True when we couldn't refresh and used older saved rates. Worth telling the user. */
    val isStale: Boolean,
)

/**
 * Currency conversion that keeps working offline: rates are downloaded at most once per [maxAgeMillis],
 * saved on the phone, and reused (with a warning flag) if the network is down.
 */
class CurrencyService(
    private val source: ExchangeRateSource,
    private val saved: RateRepository,
    private val clock: Clock = systemClock,
    private val maxAgeMillis: Long = TWELVE_HOURS_MILLIS,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun convert(amountCents: Long, from: String, to: String): Conversion = withContext(dispatcher) {
        val (rates, isStale) = currentRates()
        Conversion(
            convertedCents = CurrencyConverter.convertCents(amountCents, from, to, rates),
            rate = rates.rate(from, to),
            ratesFetchedAtMillis = rates.fetchedAtMillis,
            isStale = isStale,
        )
    }

    /** Currency codes the user can pick from, e.g. for a spinner. */
    suspend fun supportedCurrencies(): List<String> = withContext(dispatcher) { currentRates().first.currencies }

    /** Forces a download now (pull-to-refresh). Falls back to saved rates like everything else. */
    suspend fun refresh(): Boolean = withContext(dispatcher) { download() != null }

    // One lock for everything that can download, so two screens asking at once cause a single request.
    private val lock = Any()

    private fun currentRates(): Pair<ExchangeRates, Boolean> = synchronized(lock) {
        val cached = saved.load()
        if (cached != null && clock() - cached.fetchedAtMillis < maxAgeMillis) return cached to false

        val fresh = download()
        return when {
            fresh != null -> fresh to false
            cached != null -> cached to true
            else -> throw RatesUnavailableException()
        }
    }

    private fun download(): ExchangeRates? = synchronized(lock) {
        try {
            ExchangeRates(source.fetchPerUsd(), clock()).also(saved::save)
        } catch (e: IOException) {
            null
        }
    }

    private companion object {
        const val TWELVE_HOURS_MILLIS = 12L * 60 * 60 * 1000
    }
}
