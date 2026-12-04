package com.example.info3245groupproject

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.ExpenseCategory
import com.example.info3245groupproject.backend.Money
import com.example.info3245groupproject.backend.ValidationException
import com.example.info3245groupproject.backend.container
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class NewTripActivity : ComponentActivity() {

    /** Number of days between the chosen dates, 0 until the user picks them. */
    private var days = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_trip)
        days = savedInstanceState?.getInt(EXTRA_DAYS) ?: 0

        val destination = findViewById<EditText>(R.id.etDestination)
        val dates = findViewById<EditText>(R.id.etDates)
        val budget = findViewById<EditText>(R.id.etBudget)
        val next = findViewById<Button>(R.id.btnNext)

        dates.setOnClickListener { pickStartDate(dates) }

        next.setOnClickListener {
            launchWithErrors(next) {
                if (days == 0) throw ValidationException("Pick your travel dates.")
                val budgetCents = Money.parseToCents(budget.text.toString(), HOME_CURRENCY)
                val name = destination.text.toString()

                // Checks the trip too, so a mistake is shown here and not on the next screen.
                val split = container.planService.suggestSplit(name, days, budgetCents, HOME_CURRENCY)

                startActivity(
                    Intent(this@NewTripActivity, BudgetSplitActivity::class.java)
                        .putExtra(EXTRA_DESTINATION, name.trim())
                        .putExtra(EXTRA_DAYS, days)
                        .putExtra(EXTRA_BUDGET_CENTS, budgetCents)
                        .putExtra(EXTRA_AMOUNTS, ExpenseCategory.entries.map { split.amounts.getValue(it) }.toLongArray())
                        .putExtra(EXTRA_TIP, split.tip),
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(EXTRA_DAYS, days)
    }

    private fun pickStartDate(field: EditText) {
        val today = LocalDate.now()
        val picker = DatePickerDialog(
            this,
            { _, year, month, day -> pickEndDate(field, LocalDate.of(year, month + 1, day)) },
            today.year, today.monthValue - 1, today.dayOfMonth,
        )
        picker.setTitle("Start date")
        picker.show()
    }

    private fun pickEndDate(field: EditText, start: LocalDate) {
        val picker = DatePickerDialog(
            this,
            { _, year, month, day ->
                val end = LocalDate.of(year, month + 1, day)
                days = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
                field.setText("${start.format(SHORT_DATE)} – ${end.format(SHORT_DATE)}  (${daysText(days)})")
            },
            start.year, start.monthValue - 1, start.dayOfMonth,
        )
        picker.datePicker.minDate = start.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        picker.setTitle("End date")
        picker.show()
    }
}
