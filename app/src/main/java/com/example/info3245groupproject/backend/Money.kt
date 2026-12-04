package com.example.info3245groupproject.backend

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Helpers for turning what people type into whole minor units (cents) and back into text.
 * The UI should use these instead of doing its own money maths.
 */
object Money {
    /** "1234.56" or "1,234.56", never "12,5" (that comma would be ambiguous). */
    private val AMOUNT = Regex("""(\d{1,3}(,\d{3})+|\d+)(\.\d+)?""")

    fun currencyOf(code: String): Currency =
        try {
            Currency.getInstance(code.trim().uppercase())
        } catch (e: IllegalArgumentException) {
            throw ValidationException("“$code” is not a valid currency code.")
        }

    /** Number of decimals the currency uses: 2 for CAD/USD, 0 for JPY/VND. */
    fun fractionDigits(currency: String): Int = currencyOf(currency).defaultFractionDigits.coerceAtLeast(0)

    /** Parses user input like "12.50" into 1250 cents. */
    fun parseToCents(text: String, currency: String): Long {
        val clean = text.trim()
        if (!AMOUNT.matches(clean)) throw ValidationException("Enter an amount like 12.50.")

        val digits = fractionDigits(currency)
        val amount = BigDecimal(clean.replace(",", ""))
        if (amount.stripTrailingZeros().scale() > digits) {
            throw ValidationException("${currency.uppercase()} amounts can have at most $digits decimal places.")
        }
        return try {
            amount.movePointRight(digits).longValueExact()
        } catch (e: ArithmeticException) {
            throw ValidationException("That amount is too large.")
        }
    }

    /** Formats 123456 cents as "$1,234.56" using the given locale's conventions. */
    fun format(cents: Long, currency: String, locale: Locale = Locale.getDefault()): String {
        val digits = fractionDigits(currency)
        val formatter = NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = currencyOf(currency)
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return formatter.format(BigDecimal.valueOf(cents, digits))
    }
}

object CurrencyConverter {

    /**
     * Converts an amount in minor units (cents) between two currencies.
     * Currencies with no decimals (JPY, VND) are handled, and the result is rounded half-up to the target's minor unit.
     */
    fun convertCents(amountCents: Long, from: String, to: String, rates: ExchangeRates): Long {
        val rate = rates.rate(from, to)
        val amount = BigDecimal.valueOf(amountCents, Money.fractionDigits(from))
        val converted = amount.multiply(rate).setScale(Money.fractionDigits(to), RoundingMode.HALF_UP)
        return converted.unscaledValue().longValueExact()
    }
}
