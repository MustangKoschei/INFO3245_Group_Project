package com.example.info3245groupproject

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.ExpenseTransaction
import com.example.info3245groupproject.backend.PlanStatus
import com.example.info3245groupproject.backend.TravelPlan
import com.example.info3245groupproject.backend.container

class TripDetailActivity : ComponentActivity() {

    private lateinit var expenseList: LinearLayout
    private lateinit var noExpenses: TextView

    private var plan: TravelPlan? = null

    private val planId: Long
        get() = intent.getLongExtra(EXTRA_PLAN_ID, -1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_trip_detail)

        expenseList = findViewById(R.id.expenseList)
        noExpenses = findViewById(R.id.tvNoExpenses)

        findViewById<Button>(R.id.btnAddExpense).setOnClickListener {
            startActivity(
                Intent(this, NewExpenseActivity::class.java)
                    .putExtra(EXTRA_PLAN_ID, planId)
            )
        }

        val finishOrReopen = findViewById<Button>(R.id.btnFinish)

        finishOrReopen.setOnClickListener {
            launchWithErrors(finishOrReopen) {
                val current = plan ?: return@launchWithErrors
                val plans = container.planService

                if (current.status == PlanStatus.FINISHED) {
                    plans.reopen(planId)
                } else {
                    plans.finish(planId)
                }

                refreshPlan()
            }
        }
    }

    /**
     * Reload trip information whenever this screen becomes visible.
     */
    override fun onResume() {
        super.onResume()

        launchWithErrors {
            refreshPlan()
        }
    }

    /**
     * Load the trip and its individual expense transactions.
     */
    private suspend fun refreshPlan() {
        val currentPlan = container.planService.getPlan(planId)
        val transactions = container.planService.listExpenses(planId)

        show(currentPlan, transactions)
    }

    /**
     * Display trip details and expense history.
     */
    private fun show(
        plan: TravelPlan,
        transactions: List<ExpenseTransaction>
    ) {
        this.plan = plan

        showBudgetSummary(plan)

        // Update trip status.
        val finished = plan.status == PlanStatus.FINISHED

        findViewById<Button>(R.id.btnAddExpense).isEnabled =
            !finished

        findViewById<Button>(R.id.btnFinish).text =
            if (finished) "Reopen trip" else "Finish trip"

        // Clear previous expense cards.
        expenseList.removeAllViews()

        noExpenses.visibility =
            if (transactions.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }

        // Create individual expense cards directly in Kotlin.
        transactions.forEach { transaction ->
            expenseList.addView(expenseRow(transaction, plan.currency))
        }
    }
}
