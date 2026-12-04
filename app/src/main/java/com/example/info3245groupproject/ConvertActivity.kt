package com.example.info3245groupproject

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.info3245groupproject.backend.AppException
import com.example.info3245groupproject.backend.Money
import com.example.info3245groupproject.backend.container
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.math.RoundingMode

class ConvertActivity : ComponentActivity() {

    private var conversion: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_convert)

        val euros = findViewById<EditText>(R.id.etEuros)
        euros.doAfterTextChanged { convert(euros.text.toString()) }

        // The rate provider asks apps to credit it with a link.
        findViewById<TextView>(R.id.tvAttribution).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.exchangerate-api.com")))
        }

        convert("") // shows the current rate before anything is typed
    }

    private fun convert(text: String) {
        conversion?.cancel()
        val result = findViewById<TextView>(R.id.tvCad)
        val rate = findViewById<TextView>(R.id.tvRate)
        conversion = lifecycleScope.launch {
            try {
                val cents = if (text.isBlank()) 0L else Money.parseToCents(text, FOREIGN_CURRENCY)
                val answer = container.currencyService.convert(cents, FOREIGN_CURRENCY, HOME_CURRENCY)

                result.text = if (text.isBlank()) "" else money(answer.convertedCents)
                val oneUnit = answer.rate.setScale(4, RoundingMode.HALF_UP).toPlainString()
                val updated = DateUtils.getRelativeTimeSpanString(
                    answer.ratesFetchedAtMillis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                )
                rate.text = "1 $FOREIGN_CURRENCY = $oneUnit $HOME_CURRENCY · Rates updated $updated" +
                    if (answer.isStale) " · Old rates, no connection" else ""
            } catch (e: AppException) {
                result.text = ""
                rate.text = e.message.orEmpty()
            }
        }
    }
}
