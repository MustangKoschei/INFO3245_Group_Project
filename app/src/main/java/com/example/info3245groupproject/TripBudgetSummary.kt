package com.example.info3245groupproject

import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.ExpenseCategory.ACCOMMODATION
import com.example.info3245groupproject.backend.ExpenseCategory.ACTIVITIES
import com.example.info3245groupproject.backend.ExpenseCategory.FOOD
import com.example.info3245groupproject.backend.ExpenseCategory.OTHER
import com.example.info3245groupproject.backend.ExpenseCategory.TRANSPORT
import com.example.info3245groupproject.backend.Money
import com.example.info3245groupproject.backend.PlanCalculator
import com.example.info3245groupproject.backend.TravelPlan
import com.example.info3245groupproject.backend.VarianceStatus

private val PILLS = mapOf(
    ACCOMMODATION to R.id.pillAccommodation,
    FOOD to R.id.pillFood,
    TRANSPORT to R.id.pillTransport,
    ACTIVITIES to R.id.pillActivities,
    OTHER to R.id.pillOther,
)

/** Shows the remaining budget and one "left / over" pill per category. */
internal fun ComponentActivity.showBudgetSummary(plan: TravelPlan) {
    val summary = PlanCalculator.summarize(plan)

    findViewById<TextView>(R.id.tvTripTitle).text =
        plan.destination

    findViewById<TextView>(R.id.tvTripCurrency).text =
        plan.currency

    // Remaining budget.
    val remaining = findViewById<TextView>(R.id.tvRemaining)

    remaining.text = Money.format(
        summary.remainingCents,
        plan.currency
    )

    remaining.setTextColor(
        getColor(
            if (summary.isOverBudget) {
                R.color.red_text
            } else {
                R.color.navy
            }
        )
    )

    // Update budget category indicators.
    summary.categories.forEach { categoryRow ->

        val over =
            categoryRow.status == VarianceStatus.OVER_BUDGET

        val pill = findViewById<TextView>(
            PILLS.getValue(categoryRow.category)
        )

        pill.text = when (categoryRow.status) {

            VarianceStatus.OVER_BUDGET ->
                "${Money.format(categoryRow.varianceCents, plan.currency)} over"

            VarianceStatus.UNDER_BUDGET ->
                "${Money.format(-categoryRow.varianceCents, plan.currency)} left"

            VarianceStatus.ON_BUDGET ->
                "On budget"
        }

        pill.setBackgroundResource(
            if (over) {
                R.drawable.bg_pill_red
            } else {
                R.drawable.bg_pill_green
            }
        )

        pill.setTextColor(
            getColor(
                if (over) {
                    R.color.red_text
                } else {
                    R.color.green_text
                }
            )
        )
    }
}
