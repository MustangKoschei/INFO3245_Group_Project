package com.example.info3245groupproject

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.Money
import com.example.info3245groupproject.backend.PlanStatus
import com.example.info3245groupproject.backend.TravelPlan

/**
 * Creates a trip card directly in Kotlin.
 * No item_trip.xml required.
 */
internal fun ComponentActivity.tripRow(plan: TravelPlan): View {

    val row = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL

        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(10)
        }

        setBackgroundResource(R.drawable.bg_card)

        setPadding(
            dp(16),
            dp(16),
            dp(16),
            dp(16)
        )

        isClickable = true
        isFocusable = true
    }

    // Destination and status row.
    val header = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL

        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // Destination.
    val destination = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f
        )

        text = plan.destination
        textSize = 15f

        setTextColor(getColor(R.color.navy))
        setTypeface(null, Typeface.BOLD)
    }

    // Trip status.
    val finished = plan.status == PlanStatus.FINISHED

    val status = TextView(this).apply {
        text = if (finished) "Finished" else "Ongoing"

        setBackgroundResource(
            if (finished) R.drawable.bg_pill_red
            else R.drawable.bg_pill_green
        )

        setTextColor(
            getColor(
                if (finished) R.color.red_text
                else R.color.green_text
            )
        )

        textSize = 11f
        setTypeface(null, Typeface.BOLD)

        setPadding(
            dp(10),
            dp(3),
            dp(10),
            dp(3)
        )
    }

    header.addView(destination)
    header.addView(status)

    // Trip duration and budget.
    val details = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(4)
        }

        text = "${daysText(plan.days)} · " +
                Money.format(plan.budgetCents, plan.currency)

        textSize = 12f
        setTextColor(getColor(R.color.gray))
    }

    row.addView(header)
    row.addView(details)

    // Open Trip Detail when the card is clicked.
    row.setOnClickListener { openTripDetail(plan) }

    return row
}
