package com.example.info3245groupproject

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.info3245groupproject.backend.AppException
import com.example.info3245groupproject.backend.Money
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val SESSION_FILE = "session"
private const val KEY_USER_ID = "userId"

/** The signed-in user's id, or null when nobody is signed in. */
internal fun Context.signedInUserId(): Long? {
    val prefs = getSharedPreferences(SESSION_FILE, Context.MODE_PRIVATE)
    return if (prefs.contains(KEY_USER_ID)) prefs.getLong(KEY_USER_ID, 0L) else null
}

internal fun Context.signIn(userId: Long) {
    getSharedPreferences(SESSION_FILE, Context.MODE_PRIVATE)
        .edit()
        .putLong(KEY_USER_ID, userId)
        .apply()
}

internal fun Context.signOut() {
    getSharedPreferences(SESSION_FILE, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_USER_ID)
        .apply()
}

internal fun Context.openLogin() {
    val intent = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    startActivity(intent)
}

private fun Context.showMessage(message: String?) {
    Toast.makeText(this, message ?: "Something went wrong.", Toast.LENGTH_LONG).show()
}

/**
 * Runs a backend call without freezing the screen. Recoverable app errors are shown to the user;
 * unexpected errors are logged for diagnosis. [busyViews] are disabled while the call runs.
 */
internal fun ComponentActivity.launchWithErrors(
    vararg busyViews: View,
    block: suspend () -> Unit,
): Job {
    busyViews.forEach { it.isEnabled = false }
    return lifecycleScope.launch {
        try {
            block()
        } catch (e: AppException) {
            showMessage(e.message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(
                "TravelBudgetPlanner",
                "Unexpected error in ${this@launchWithErrors.javaClass.simpleName}",
                e,
            )
            showMessage(
                "Something went wrong. Please try again. If it continues, check Logcat for TravelBudgetPlanner."
            )
        } finally {
            busyViews.forEach { it.isEnabled = true }
        }
    }
}

internal fun money(cents: Long): String = Money.format(cents, HOME_CURRENCY)

internal fun daysText(days: Int): String = if (days == 1) "1 day" else "$days days"

/** Convert dp to pixels. */
internal fun Context.dp(value: Int): Int {
    return (
            value * resources.displayMetrics.density + 0.5f
            ).toInt()
}
