package com.example.info3245groupproject.backend

/** A saved user including the password hash. Only the login code should ever see this. */
data class UserRecord(val id: Long, val username: String, val passwordHash: String, val salt: String)

/**
 * Storage contracts. The services only know these interfaces, so the database can be swapped
 * without touching any business rule.
 * Calls are blocking; the services run them off the main thread.
 */
interface UserRepository {
    /** @throws UsernameTakenException if the name is taken (ignoring case) */
    fun add(username: String, passwordHash: String, salt: String): UserRecord

    fun findByUsername(username: String): UserRecord?
}

interface PlanRepository {
    /** Saves the plan and one item per category in a single step. */
    fun create(plan: NewPlan): TravelPlan

    fun findById(planId: Long): TravelPlan?

    /** A user's trip history, newest first. */
    fun listByUser(userId: Long): List<TravelPlan>

    /** Inserts an individual transaction and updates its category total atomically. */
    fun recordExpense(
        planId: Long,
        category: ExpenseCategory,
        amountCents: Long,
        note: String,
        createdAt: Long,
    ): ExpenseTransaction

    /** Individual transactions for a trip, newest first. */
    fun listExpenses(planId: Long): List<ExpenseTransaction>

    /** The update functions return false when the plan (or category) doesn't exist. */
    fun updateEstimate(planId: Long, category: ExpenseCategory, estimatedCents: Long): Boolean

    fun updateActual(planId: Long, category: ExpenseCategory, actualCents: Long): Boolean

    /** Changes the budget and every category estimate together, so they never disagree. */
    fun updateBudget(planId: Long, budgetCents: Long, estimates: Map<ExpenseCategory, Long>): Boolean

    fun updateStatus(planId: Long, status: PlanStatus): Boolean

    fun delete(planId: Long): Boolean
}

interface RateRepository {
    /** Replaces the saved snapshot with a new one. */
    fun save(rates: ExchangeRates)

    /** The last saved snapshot, or null if rates were never downloaded. */
    fun load(): ExchangeRates?
}
