package com.example.info3245groupproject.backend

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** The spending buckets a trip budget is split into. Declaration order is the display order. */
enum class ExpenseCategory(val label: String) {
    ACCOMMODATION("Accommodation"),
    FOOD("Food"),
    TRANSPORT("Transport"),
    ACTIVITIES("Activities"),
    OTHER("Other"),
}

/** The signed-in person. Never carries password data. */
data class User(val id: Long, val username: String)

/** Whether a trip is currently active or has been completed. */
enum class PlanStatus { ONGOING, FINISHED }

/**
 * One row of a plan: what we planned to spend in a category and what was really spent.
 * Amounts are whole minor units (cents for CAD/USD, yen for JPY) so no money is ever lost to rounding.
 */
data class ExpenseItem(
    val id: Long,
    val planId: Long,
    val category: ExpenseCategory,
    val estimatedCents: Long,
    val actualCents: Long,
)

/** One individual expense transaction recorded against a trip. */
data class ExpenseTransaction(
    val id: Long,
    val planId: Long,
    val category: ExpenseCategory,
    val amountCents: Long,
    val note: String,
    val createdAt: Long,
)

data class TravelPlan(
    val id: Long,
    val userId: Long,
    val destination: String,
    val days: Int,
    val budgetCents: Long,
    /** ISO 4217 code of the currency the budget is written in, e.g. "CAD". */
    val currency: String,
    val status: PlanStatus,
    val createdAt: Long,
    val updatedAt: Long,
    /** Always one item per category, in [ExpenseCategory] order. */
    val items: List<ExpenseItem>,
)

/** Everything needed to save a brand-new plan. */
data class NewPlan(
    val userId: Long,
    val destination: String,
    val days: Int,
    val budgetCents: Long,
    val currency: String,
    val estimates: Map<ExpenseCategory, Long>,
)

/**
 * A snapshot of exchange rates, all quoted as "units of this currency per 1 USD".
 * Keeping a single base means any pair can be worked out from one download, which also works offline.
 */
class ExchangeRates(
    val perUsd: Map<String, BigDecimal>,
    val fetchedAtMillis: Long,
) {
    val currencies: List<String> get() = perUsd.keys.sorted()

    /** How many [to] you get for one [from]. */
    fun rate(from: String, to: String): BigDecimal {
        val fromPerUsd = perUsd[from.uppercase()] ?: throw ValidationException("No exchange rate for $from.")
        val toPerUsd = perUsd[to.uppercase()] ?: throw ValidationException("No exchange rate for $to.")
        return toPerUsd.divide(fromPerUsd, RATE_PRECISION)
    }

    private companion object {
        val RATE_PRECISION = MathContext(20, RoundingMode.HALF_EVEN)
    }
}

/** Gives the current time in epoch milliseconds. */
typealias Clock = () -> Long

val systemClock: Clock = { System.currentTimeMillis() }

/**
 * Base class for every error the UI is expected to show.
 * The [message] is always safe and friendly enough to display as-is.
 */
open class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The user typed something we can't accept (empty destination, negative budget, ...). */
class ValidationException(message: String) : AppException(message)

/** Login or registration problems. */
open class AuthException(message: String) : AppException(message)

class UsernameTakenException : AuthException("That username is already taken.")

/** A plan (or other record) the caller asked for does not exist. */
class NotFoundException(message: String) : AppException(message)

/** No exchange rates online and none saved on the phone yet. */
class RatesUnavailableException(cause: Throwable? = null) :
    AppException("Exchange rates are unavailable right now. Check your connection and try again.", cause)
