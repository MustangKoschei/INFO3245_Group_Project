package com.example.info3245groupproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.container
import kotlinx.coroutines.Job

class TripsActivity : ComponentActivity() {

    private lateinit var tripList: LinearLayout
    private lateinit var emptyMessage: TextView

    private var refreshJob: Job? = null
    private var refreshGeneration = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_trips)

        tripList = findViewById(R.id.tripList)
        emptyMessage = findViewById(R.id.tvEmpty)

        findViewById<Button>(R.id.btnNewTrip).setOnClickListener {
            startActivity(Intent(this, NewTripActivity::class.java))
        }

        findViewById<Button>(R.id.btnConvert).setOnClickListener {
            startActivity(Intent(this, ConvertActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            signOut()
            openLogin()
        }
    }

    /**
     * Reload trips whenever this screen becomes visible.
     */
    override fun onResume() {
        super.onResume()
        refreshTrips()
    }

    /**
     * Receive a newly saved trip ID.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    /**
     * Load trips from SQLite and verify the newly saved trip.
     */
    private fun refreshTrips() {
        val userId = signedInUserId()

        if (userId == null) {
            openLogin()
            return
        }

        val generation = ++refreshGeneration

        val newlySavedPlanId = intent.getLongExtra(
            EXTRA_NEWLY_SAVED_PLAN_ID,
            -1L
        )

        refreshJob?.cancel()

        refreshJob = launchWithErrors {

            emptyMessage.visibility = View.GONE

            val plans = container.planService
                .listPlans(userId)
                .toMutableList()

            // Verify the newly saved trip if necessary.
            if (
                newlySavedPlanId > 0 &&
                plans.none { it.id == newlySavedPlanId }
            ) {
                val savedPlan =
                    container.planService.getPlan(newlySavedPlanId)

                if (savedPlan.userId != userId) {
                    throw IllegalStateException(
                        "Saved trip ${savedPlan.id} belongs to " +
                                "user ${savedPlan.userId}, but the active " +
                                "session is user $userId."
                    )
                }

                Log.w(
                    TRIP_NAV_TAG,
                    "Saved trip ${savedPlan.id} exists but was " +
                            "absent from listPlans(). Adding verified trip."
                )

                plans.add(0, savedPlan)
            }

            if (
                generation != refreshGeneration ||
                isFinishing ||
                isDestroyed
            ) {
                return@launchWithErrors
            }

            // Rebuild the trip list.
            tripList.removeAllViews()

            val uniquePlans = plans.distinctBy { it.id }

            uniquePlans.forEach { plan ->
                tripList.addView(tripRow(plan))
            }

            emptyMessage.visibility =
                if (uniquePlans.isEmpty()) View.VISIBLE
                else View.GONE

            Log.i(
                "TravelBudgetPlanner",
                "My Trips rendered ${uniquePlans.size} trip(s) " +
                        "for userId=$userId; " +
                        "newlySavedPlanId=$newlySavedPlanId"
            )
        }
    }

    override fun onDestroy() {
        refreshGeneration++
        refreshJob?.cancel()
        super.onDestroy()
    }
}
