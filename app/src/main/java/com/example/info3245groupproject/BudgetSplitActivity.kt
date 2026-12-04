package com.example.info3245groupproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.ExpenseCategory
import com.example.info3245groupproject.backend.ExpenseCategory.ACCOMMODATION
import com.example.info3245groupproject.backend.ExpenseCategory.ACTIVITIES
import com.example.info3245groupproject.backend.ExpenseCategory.FOOD
import com.example.info3245groupproject.backend.ExpenseCategory.OTHER
import com.example.info3245groupproject.backend.ExpenseCategory.TRANSPORT
import com.example.info3245groupproject.backend.container

class BudgetSplitActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_split)

        val destination = intent.getStringExtra(EXTRA_DESTINATION).orEmpty()
        val days = intent.getIntExtra(EXTRA_DAYS, 1)
        val budgetCents = intent.getLongExtra(EXTRA_BUDGET_CENTS, 0L)
        val amountList = intent.getLongArrayExtra(EXTRA_AMOUNTS)?.toList().orEmpty()
        val amounts = ExpenseCategory.entries.zip(amountList).toMap()

        val rows = mapOf(
            ACCOMMODATION to R.id.tvAccommodation,
            FOOD to R.id.tvFood,
            TRANSPORT to R.id.tvTransport,
            ACTIVITIES to R.id.tvActivities,
            OTHER to R.id.tvOther,
        )
        rows.forEach { (category, viewId) ->
            findViewById<TextView>(viewId).text = money(amounts[category] ?: 0L)
        }
        findViewById<TextView>(R.id.tvTotal).text = money(budgetCents)
        findViewById<TextView>(R.id.tvTip).text = intent.getStringExtra(EXTRA_TIP).orEmpty()

        val save = findViewById<Button>(R.id.btnSavePlan)
        save.setOnClickListener {
            launchWithErrors(save) {
                val userId = signedInUserId()
                if (userId == null) {
                    openLogin()
                    return@launchWithErrors
                }
                val createdPlan = container.planService.createPlan(
                    userId, destination, days, budgetCents, HOME_CURRENCY, amounts,
                )

                // Read the saved row back for the same signed-in user before navigating away.
                // This catches an insert/query or user-session mismatch at the point it happens.
                val savedPlans = container.planService.listPlans(userId)
                if (savedPlans.none { it.id == createdPlan.id }) {
                    Log.e(
                        "TravelBudgetPlanner",
                        "Trip insert returned id=${createdPlan.id}, but listPlans(userId=$userId) did not return it.",
                    )
                    throw IllegalStateException("The trip was created but could not be loaded into My Trips. Please check Logcat for TravelBudgetPlanner.")
                }

                Log.i(
                    "TravelBudgetPlanner",
                    "Verified saved trip id=${createdPlan.id}, destination=${createdPlan.destination}, userId=$userId; listCount=${savedPlans.size}",
                )
                Toast.makeText(this@BudgetSplitActivity, "${createdPlan.destination} saved to My trips.", Toast.LENGTH_SHORT).show()

                // Start a fresh TripsActivity/task so no stale screen instance can keep showing an old list.
                val tripsIntent = Intent(this@BudgetSplitActivity, TripsActivity::class.java).apply {
                    putExtra(EXTRA_NEWLY_SAVED_PLAN_ID, createdPlan.id)
                    // Return to the existing My Trips screen and clear New Trip/Budget Split
                    // from above it. Avoid creating a separate task for the same app flow.
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(tripsIntent)
                finish()
            }
        }
    }
}
