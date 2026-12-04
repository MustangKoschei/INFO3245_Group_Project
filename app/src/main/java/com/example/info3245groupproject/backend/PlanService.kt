package com.example.info3245groupproject.backend

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A proposed split of the budget, ready to show to the user before they accept it. */
data class AllocationSuggestion(
    val amounts: Map<ExpenseCategory, Long>,
    val tip: String,
)

/**
 * Everything the plan screens need: suggest a split, save a plan, record spending,
 * change the budget, finish or reopen a trip. Every call runs off the main thread
 * and reports problems as an [AppException] with a message fit for the user.
 */
class PlanService(
    private val plans: PlanRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun suggestSplit(destination: String, days: Int, budgetCents: Long, currency: String): AllocationSuggestion =
        withContext(dispatcher) {
            val trip = PlanRules.checkTrip(destination, days, budgetCents, currency)
            val split = SplitSuggester.forDays(trip.days)
            AllocationSuggestion(
                amounts = BudgetAllocator.allocate(trip.budgetCents, split.weights),
                tip = split.tip,
            )
        }

    suspend fun createPlan(
        userId: Long,
        destination: String,
        days: Int,
        budgetCents: Long,
        currency: String,
        estimates: Map<ExpenseCategory, Long>,
    ): TravelPlan = withContext(dispatcher) {
        val trip = PlanRules.checkTrip(destination, days, budgetCents, currency)
        PlanRules.checkEstimates(estimates, trip.budgetCents, trip.currency)
        plans.create(
            NewPlan(
                userId = userId,
                destination = trip.destination,
                days = trip.days,
                budgetCents = trip.budgetCents,
                currency = trip.currency,
                estimates = ExpenseCategory.entries.associateWith { estimates[it] ?: 0L },
            ),
        )
    }

    suspend fun getPlan(planId: Long): TravelPlan = withContext(dispatcher) { load(planId) }

    /** The user's trip history, newest first. */
    suspend fun listPlans(userId: Long): List<TravelPlan> = withContext(dispatcher) { plans.listByUser(userId) }

    suspend fun setEstimate(planId: Long, category: ExpenseCategory, estimatedCents: Long): TravelPlan =
        withContext(dispatcher) {
            val plan = loadOngoing(planId)
            val estimates = plan.items.associate { it.category to it.estimatedCents } + (category to estimatedCents)
            PlanRules.checkEstimates(estimates, plan.budgetCents, plan.currency)
            plans.updateEstimate(planId, category, estimatedCents)
            load(planId)
        }

    /** Records one individual transaction and updates its category total atomically. */
    suspend fun addExpense(
        planId: Long,
        category: ExpenseCategory,
        amountCents: Long,
        note: String = "",
    ): TravelPlan = withContext(dispatcher) {
        PlanRules.checkAmount(amountCents)
        val plan = loadOngoing(planId)
        val current = plan.items.first { it.category == category }.actualCents
        val updated = current + amountCents
        if (updated > PlanRules.MAX_BUDGET_CENTS) throw ValidationException("That amount is too large.")
        val cleanNote = note.trim()
        if (cleanNote.length > 120) throw ValidationException("Keep the note to 120 characters or fewer.")
        plans.recordExpense(planId, category, amountCents, cleanNote, systemClock())
        load(planId)
    }

    /** Individual expense transactions for the selected trip, newest first. */
    suspend fun listExpenses(planId: Long): List<ExpenseTransaction> = withContext(dispatcher) {
        load(planId) // Verify that the trip still exists before returning its transactions.
        plans.listExpenses(planId)
    }

    /** Replaces the recorded spending of a category, for fixing a typo. Zero is allowed. */
    suspend fun setActual(planId: Long, category: ExpenseCategory, actualCents: Long): TravelPlan =
        withContext(dispatcher) {
            if (actualCents != 0L) PlanRules.checkAmount(actualCents)
            loadOngoing(planId)
            plans.updateActual(planId, category, actualCents)
            load(planId)
        }

    /** Sets a new total budget and rescales every category estimate to match, keeping their proportions. */
    suspend fun changeBudget(planId: Long, newBudgetCents: Long): TravelPlan = withContext(dispatcher) {
        if (newBudgetCents <= 0) throw ValidationException("Enter a budget greater than zero.")
        if (newBudgetCents > PlanRules.MAX_BUDGET_CENTS) throw ValidationException("That budget is too large.")
        val plan = loadOngoing(planId)

        val currentShape = plan.items.associate { it.category to it.estimatedCents }
        val weights = if (currentShape.values.any { it > 0 }) currentShape else BudgetAllocator.defaultWeights
        plans.updateBudget(planId, newBudgetCents, BudgetAllocator.allocate(newBudgetCents, weights))
        load(planId)
    }

    suspend fun finish(planId: Long): TravelPlan = setStatus(planId, PlanStatus.FINISHED)

    suspend fun reopen(planId: Long): TravelPlan = setStatus(planId, PlanStatus.ONGOING)

    suspend fun delete(planId: Long) = withContext(dispatcher) {
        if (!plans.delete(planId)) throw NotFoundException(PLAN_NOT_FOUND)
    }

    private suspend fun setStatus(planId: Long, status: PlanStatus): TravelPlan = withContext(dispatcher) {
        load(planId)
        plans.updateStatus(planId, status)
        load(planId)
    }

    private fun load(planId: Long): TravelPlan = plans.findById(planId) ?: throw NotFoundException(PLAN_NOT_FOUND)

    private fun loadOngoing(planId: Long): TravelPlan {
        val plan = load(planId)
        if (plan.status == PlanStatus.FINISHED) {
            throw ValidationException("This trip is finished. Reopen it to make changes.")
        }
        return plan
    }

    private companion object {
        const val PLAN_NOT_FOUND = "We couldn't find that trip."
    }
}
