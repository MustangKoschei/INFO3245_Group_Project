package com.example.info3245groupproject

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.example.info3245groupproject.backend.ExpenseTransaction
import com.example.info3245groupproject.backend.Money
import java.time.Instant

/** One expense card for the history list on the Trip Detail screen. */
internal fun Context.expenseRow(transaction: ExpenseTransaction, currency: String): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL

        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(8)
        }

        setBackgroundResource(R.drawable.bg_card)

        setPadding(
            dp(14),
            dp(14),
            dp(14),
            dp(14)
        )
    }

    // Left column: expense note and category/date.
    val leftColumn = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL

        layoutParams = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f
        )
    }

    val note = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        text = transaction.note.ifBlank {
            transaction.category.label
        }

        textSize = 14f
        setTextColor(getColor(R.color.navy))
        setTypeface(null, Typeface.BOLD)
    }

    val date = EXPENSE_DATE.format(
        Instant.ofEpochMilli(transaction.createdAt)
    )

    val meta = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(3)
        }

        text = "${transaction.category.label} · $date"

        textSize = 11f
        setTextColor(getColor(R.color.gray))
    }

    leftColumn.addView(note)
    leftColumn.addView(meta)

    // Right column: expense amount.
    val amount = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = dp(12)
        }

        text = Money.format(
            transaction.amountCents,
            currency
        )

        textSize = 14f
        setTextColor(getColor(R.color.navy))
        setTypeface(null, Typeface.BOLD)
    }

    row.addView(leftColumn)
    row.addView(amount)

    return row
}
