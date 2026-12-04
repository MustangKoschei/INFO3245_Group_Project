package com.example.info3245groupproject.backend

import com.example.info3245groupproject.backend.ExpenseCategory.*
import java.math.BigInteger

/**
 * Splits a budget across categories without ever losing or inventing a cent.
 *
 * It uses the "largest remainder" method: every category first gets its share rounded down,
 * then the few leftover cents go to the categories that were rounded down the most.
 * The result always adds up to exactly the budget, so a plan can never go over it.
 */
object BudgetAllocator {

    /** A sensible starting split (percent) for a trip of average length. */
    val defaultWeights: Map<ExpenseCategory, Long> = mapOf(
        ACCOMMODATION to 35L,
        FOOD to 25L,
        TRANSPORT to 15L,
        ACTIVITIES to 15L,
        OTHER to 10L,
    )

    /**
     * @param totalCents the budget to split
     * @param weights relative sizes; they don't need to add up to 100. Categories left out get 0.
     * @return an amount for every category, in [ExpenseCategory] order, adding up to [totalCents]
     */
    fun allocate(
        totalCents: Long,
        weights: Map<ExpenseCategory, Long> = defaultWeights,
    ): Map<ExpenseCategory, Long> {
        if (totalCents < 0) throw ValidationException("The budget can't be negative.")
        if (weights.values.any { it < 0 }) throw ValidationException("Category weights can't be negative.")

        val weightSum = weights.values.fold(BigInteger.ZERO) { sum, w -> sum + BigInteger.valueOf(w) }
        if (weightSum.signum() == 0) throw ValidationException("At least one category needs a weight above zero.")

        val total = BigInteger.valueOf(totalCents)
        val shares = ExpenseCategory.entries.map { category ->
            val scaled = total * BigInteger.valueOf(weights[category] ?: 0L)
            val (whole, remainder) = scaled.divideAndRemainder(weightSum)
            Share(category, whole.toLong(), remainder)
        }

        val leftover = totalCents - shares.sumOf { it.cents }
        val winners = shares
            .sortedWith(compareByDescending<Share> { it.remainder }.thenBy { it.category.ordinal })
            .take(leftover.toInt())
            .map { it.category }
            .toSet()

        return shares.associate { it.category to it.cents + if (it.category in winners) 1 else 0 }
    }

    private class Share(val category: ExpenseCategory, val cents: Long, val remainder: BigInteger)
}

/** Relative category sizes for a budget, plus one friendly sentence that explains them. */
data class SplitSuggestion(val weights: Map<ExpenseCategory, Long>, val tip: String)

/** A standard split that shifts a little with the length of the trip. Works offline. */
object SplitSuggester {
    private const val SHORT_TRIP_DAYS = 3
    private const val LONG_TRIP_DAYS = 10

    private val SHORT_TRIP = mapOf(ACCOMMODATION to 30L, FOOD to 25L, TRANSPORT to 20L, ACTIVITIES to 15L, OTHER to 10L)
    private val LONG_TRIP = mapOf(ACCOMMODATION to 40L, FOOD to 25L, TRANSPORT to 10L, ACTIVITIES to 10L, OTHER to 15L)

    fun forDays(days: Int): SplitSuggestion = when {
        days <= SHORT_TRIP_DAYS ->
            SplitSuggestion(SHORT_TRIP, "Short trips spend more on getting around, so transport gets a bigger slice.")
        days > LONG_TRIP_DAYS ->
            SplitSuggestion(LONG_TRIP, "On a long trip the bed and a cushion for surprises matter most.")
        else ->
            SplitSuggestion(BudgetAllocator.defaultWeights, "A balanced split for a trip of $days days.")
    }
}

enum class VarianceStatus { UNDER_BUDGET, ON_BUDGET, OVER_BUDGET }

/** Planned versus real spending for one category. */
data class CategorySummary(
    val category: ExpenseCategory,
    val estimatedCents: Long,
    val actualCents: Long,
) {
    /** Positive means overspent, negative means money left in this category. */
    val varianceCents: Long get() = actualCents - estimatedCents

    val status: VarianceStatus
        get() = when {
            varianceCents > 0 -> VarianceStatus.OVER_BUDGET
            varianceCents < 0 -> VarianceStatus.UNDER_BUDGET
            else -> VarianceStatus.ON_BUDGET
        }
}

/** The numbers the plan record screen shows. */
data class PlanSummary(
    val budgetCents: Long,
    val totalEstimatedCents: Long,
    val totalActualCents: Long,
    val categories: List<CategorySummary>,
) {
    /** Part of the budget that hasn't been assigned to any category yet. */
    val unallocatedCents: Long get() = budgetCents - totalEstimatedCents

    /** Budget left to spend. Negative once the whole trip is over budget. */
    val remainingCents: Long get() = budgetCents - totalActualCents

    val isOverBudget: Boolean get() = totalActualCents > budgetCents

    /** Share of the budget already spent, in whole percent (can pass 100). */
    val percentSpent: Int
        get() = when {
            budgetCents > 0 -> (totalActualCents * 100 / budgetCents).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            totalActualCents > 0 -> 100
            else -> 0
        }
}

object PlanCalculator {
    fun summarize(plan: TravelPlan): PlanSummary = PlanSummary(
        budgetCents = plan.budgetCents,
        totalEstimatedCents = plan.items.sumOf { it.estimatedCents },
        totalActualCents = plan.items.sumOf { it.actualCents },
        categories = plan.items.map { CategorySummary(it.category, it.estimatedCents, it.actualCents) },
    )
}
