package com.example.info3245groupproject.backend

/** A trip whose details passed the checks: trimmed name, valid length and budget, upper-case currency code. */
internal data class TripDetails(
    val destination: String,
    val days: Int,
    val budgetCents: Long,
    val currency: String,
)

/** The input rules for trips, kept in one place so every screen gets the same answers. */
internal object PlanRules {
    const val MAX_DAYS = 365
    const val MAX_DESTINATION_LENGTH = 80
    const val MAX_BUDGET_CENTS = 100_000_000_000L

    fun checkTrip(destination: String, days: Int, budgetCents: Long, currency: String): TripDetails {
        val name = destination.trim()
        if (name.isEmpty()) throw ValidationException("Where are you going? Enter a destination.")
        if (name.length > MAX_DESTINATION_LENGTH) {
            throw ValidationException("Keep the destination under $MAX_DESTINATION_LENGTH characters.")
        }
        if (days !in 1..MAX_DAYS) throw ValidationException("A trip can last from 1 to $MAX_DAYS days.")
        if (budgetCents <= 0) throw ValidationException("Enter a budget greater than zero.")
        if (budgetCents > MAX_BUDGET_CENTS) throw ValidationException("That budget is too large.")
        return TripDetails(name, days, budgetCents, Money.currencyOf(currency).currencyCode)
    }

    /** Estimates may be below the budget (money not yet assigned) but never above it. */
    fun checkEstimates(estimates: Map<ExpenseCategory, Long>, budgetCents: Long, currency: String) {
        if (estimates.values.any { it < 0 }) throw ValidationException("Estimates can't be negative.")
        val total = estimates.values.fold(0L) { sum, value ->
            if (value > MAX_BUDGET_CENTS) throw ValidationException("That amount is too large.")
            sum + value
        }
        if (total > budgetCents) {
            throw ValidationException(
                "Your estimates add up to ${Money.format(total, currency)}, which is over your budget of ${Money.format(budgetCents, currency)}.",
            )
        }
    }

    fun checkAmount(cents: Long) {
        if (cents <= 0) throw ValidationException("Enter an amount greater than zero.")
        if (cents > MAX_BUDGET_CENTS) throw ValidationException("That amount is too large.")
    }
}
