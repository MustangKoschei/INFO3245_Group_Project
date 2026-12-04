package com.example.info3245groupproject

import android.app.AlertDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.info3245groupproject.backend.AppException
import com.example.info3245groupproject.backend.ExpenseCategory
import com.example.info3245groupproject.backend.ExpenseCategory.ACCOMMODATION
import com.example.info3245groupproject.backend.ExpenseCategory.ACTIVITIES
import com.example.info3245groupproject.backend.ExpenseCategory.FOOD
import com.example.info3245groupproject.backend.ExpenseCategory.OTHER
import com.example.info3245groupproject.backend.ExpenseCategory.TRANSPORT
import com.example.info3245groupproject.backend.Money
import com.example.info3245groupproject.backend.ValidationException
import com.example.info3245groupproject.backend.container
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class NewExpenseActivity : ComponentActivity() {

    private val chips = mapOf(
        ACCOMMODATION to R.id.chipStay,
        FOOD to R.id.chipFood,
        TRANSPORT to R.id.chipTransport,
        ACTIVITIES to R.id.chipActivities,
        OTHER to R.id.chipOther,
    )

    private var category = FOOD
    private var currency = FOREIGN_CURRENCY
    private var conversion: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_expense)

        val planId = intent.getLongExtra(EXTRA_PLAN_ID, -1L)
        val amount = findViewById<EditText>(R.id.etAmount)
        val note = findViewById<EditText>(R.id.etNote)
        val save = findViewById<Button>(R.id.btnSaveExpense)

        currency = savedInstanceState?.getString(STATE_CURRENCY) ?: FOREIGN_CURRENCY
        showCurrency()
        findViewById<TextView>(R.id.tvCurrency).setOnClickListener { chooseCurrency(amount) }
        chips.forEach { (chipCategory, viewId) ->
            findViewById<TextView>(viewId).setOnClickListener { select(chipCategory) }
        }
        select(savedInstanceState?.getString(STATE_CATEGORY)?.let { ExpenseCategory.valueOf(it) } ?: FOOD)

        // While typing, show what the amount is worth in the trip's currency.
        amount.doAfterTextChanged { showConversion(amount.text.toString()) }

        save.setOnClickListener {
            launchWithErrors(save) {
                val foreignCents = Money.parseToCents(amount.text.toString(), currency)
                val homeCents = container.currencyService.convert(foreignCents, currency, HOME_CURRENCY)
                container.planService.addExpense(planId, category, homeCents.convertedCents, note.text.toString())
                Toast.makeText(this@NewExpenseActivity, "Expense saved.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CATEGORY, category.name)
        outState.putString(STATE_CURRENCY, currency)
    }

    private fun showCurrency() {
        findViewById<TextView>(R.id.tvCurrency).text = "$currency ▾"
    }

    private fun chooseCurrency(amount: EditText) {
        AlertDialog.Builder(this)
            .setTitle("Currency")
            .setItems(EXPENSE_CURRENCIES.toTypedArray()) { _, index ->
                currency = EXPENSE_CURRENCIES[index]
                showCurrency()
                showConversion(amount.text.toString())
            }
            .show()
    }

    private fun select(chosen: ExpenseCategory) {
        category = chosen
        chips.forEach { (chipCategory, viewId) ->
            findViewById<TextView>(viewId).isSelected = chipCategory == chosen
        }
    }

    private fun showConversion(text: String) {
        conversion?.cancel()
        val label = findViewById<TextView>(R.id.tvConversion)
        if (text.isBlank()) {
            label.text = ""
            return
        }
        conversion = lifecycleScope.launch {
            label.text = try {
                val foreignCents = Money.parseToCents(text, currency)
                val result = container.currencyService.convert(foreignCents, currency, HOME_CURRENCY)
                "≈ ${money(result.convertedCents)}" + if (result.isStale) "  (old rates)" else ""
            } catch (e: ValidationException) {
                "" // still typing, e.g. "12."
            } catch (e: AppException) {
                e.message.orEmpty()
            }
        }
    }
}