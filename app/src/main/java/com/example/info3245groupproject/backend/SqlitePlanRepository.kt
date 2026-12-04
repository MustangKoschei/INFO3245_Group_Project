package com.example.info3245groupproject.backend

import android.database.Cursor
import android.database.sqlite.SQLiteOpenHelper

class SqlitePlanRepository(
    private val helper: SQLiteOpenHelper,
    private val clock: Clock = systemClock,
) : PlanRepository {

    override fun create(plan: NewPlan): TravelPlan {
        val db = helper.writableDatabase
        val now = clock()
        val planId = db.inTransaction {
            val id = db.insertRow(
                Sql.INSERT_PLAN,
                plan.userId, plan.destination, plan.days, plan.budgetCents, plan.currency,
                PlanStatus.ONGOING.name, now, now,
            )
            ExpenseCategory.entries.forEach { category ->
                db.insertRow(Sql.INSERT_ITEM, id, category.name, plan.estimates[category] ?: 0L)
            }
            id
        }
        return checkNotNull(findById(planId)) { "Plan $planId vanished right after it was saved." }
    }

    override fun findById(planId: Long): TravelPlan? {
        val db = helper.readableDatabase
        val header = db.queryRows(Sql.SELECT_PLAN, planId) { readHeader() }.firstOrNull() ?: return null
        val items = db.queryRows(Sql.SELECT_ITEMS_OF_PLAN, planId) { readItem() }
        return header.withItems(items)
    }

    override fun listByUser(userId: Long): List<TravelPlan> {
        val db = helper.readableDatabase
        val headers = db.queryRows(Sql.SELECT_PLANS_OF_USER, userId) { readHeader() }
        val itemsByPlan = db.queryRows(Sql.SELECT_ITEMS_OF_USER, userId) { readItem() }.groupBy { it.planId }
        return headers.map { it.withItems(itemsByPlan[it.id].orEmpty()) }
    }

    override fun recordExpense(
        planId: Long,
        category: ExpenseCategory,
        amountCents: Long,
        note: String,
        createdAt: Long,
    ): ExpenseTransaction {
        val db = helper.writableDatabase
        return db.inTransaction {
            val current = db.queryRows(Sql.SELECT_ACTUAL, planId, category.name) { long("actual_cents") }
                .firstOrNull() ?: throw NotFoundException("We couldn't find that trip category.")
            if (amountCents <= 0 || current > Long.MAX_VALUE - amountCents) {
                throw ValidationException("Enter a valid expense amount.")
            }
            val changed = db.changeRows(Sql.UPDATE_ACTUAL, current + amountCents, planId, category.name)
            if (changed == 0) throw NotFoundException("We couldn't find that trip category.")
            db.changeRows(Sql.TOUCH_PLAN, createdAt, planId)
            val id = db.insertRow(Sql.INSERT_EXPENSE, planId, category.name, amountCents, note, createdAt)
            ExpenseTransaction(id, planId, category, amountCents, note, createdAt)
        }
    }

    override fun listExpenses(planId: Long): List<ExpenseTransaction> =
        helper.readableDatabase.queryRows(Sql.SELECT_EXPENSES, planId) { readExpense() }

    override fun updateEstimate(planId: Long, category: ExpenseCategory, estimatedCents: Long): Boolean =
        updateItem(Sql.UPDATE_ESTIMATE, estimatedCents, planId, category)

    override fun updateActual(planId: Long, category: ExpenseCategory, actualCents: Long): Boolean =
        updateItem(Sql.UPDATE_ACTUAL, actualCents, planId, category)

    override fun updateBudget(planId: Long, budgetCents: Long, estimates: Map<ExpenseCategory, Long>): Boolean {
        val db = helper.writableDatabase
        return db.inTransaction {
            val found = db.changeRows(Sql.UPDATE_BUDGET, budgetCents, clock(), planId) > 0
            if (found) {
                estimates.forEach { (category, cents) ->
                    db.changeRows(Sql.UPDATE_ESTIMATE, cents, planId, category.name)
                }
            }
            found
        }
    }

    override fun updateStatus(planId: Long, status: PlanStatus): Boolean =
        helper.writableDatabase.changeRows(Sql.UPDATE_STATUS, status.name, clock(), planId) > 0

    override fun delete(planId: Long): Boolean =
        helper.writableDatabase.changeRows(Sql.DELETE_PLAN, planId) > 0

    /** Changes one item and stamps the plan as modified, as a single step. */
    private fun updateItem(sql: String, cents: Long, planId: Long, category: ExpenseCategory): Boolean {
        val db = helper.writableDatabase
        return db.inTransaction {
            val changed = db.changeRows(sql, cents, planId, category.name) > 0
            if (changed) db.changeRows(Sql.TOUCH_PLAN, clock(), planId)
            changed
        }
    }

    private class PlanHeader(
        val id: Long,
        val userId: Long,
        val destination: String,
        val days: Int,
        val budgetCents: Long,
        val currency: String,
        val status: PlanStatus,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun withItems(items: List<ExpenseItem>) = TravelPlan(
            id, userId, destination, days, budgetCents, currency, status, createdAt, updatedAt,
            items = items.sortedBy { it.category.ordinal },
        )
    }

    private fun Cursor.readHeader() = PlanHeader(
        id = long("id"),
        userId = long("user_id"),
        destination = string("destination"),
        days = int("days"),
        budgetCents = long("budget_cents"),
        currency = string("currency"),
        status = PlanStatus.valueOf(string("status")),
        createdAt = long("created_at"),
        updatedAt = long("updated_at"),
    )

    private fun Cursor.readItem() = ExpenseItem(
        id = long("id"),
        planId = long("plan_id"),
        category = ExpenseCategory.valueOf(string("category")),
        estimatedCents = long("estimated_cents"),
        actualCents = long("actual_cents"),
    )

    private fun Cursor.readExpense() = ExpenseTransaction(
        id = long("id"),
        planId = long("plan_id"),
        category = ExpenseCategory.valueOf(string("category")),
        amountCents = long("amount_cents"),
        note = string("note"),
        createdAt = long("created_at"),
    )
}
