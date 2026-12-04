package com.example.info3245groupproject

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.TravelPlan

/** Opens the Trip Detail screen for [plan]. */
internal fun ComponentActivity.openTripDetail(plan: TravelPlan) {
    Log.d(
        TRIP_NAV_TAG,
        "Trip card clicked: " +
                "id=${plan.id}, destination=${plan.destination}"
    )

    val detailIntent = Intent(
        this,
        TripDetailActivity::class.java
    ).apply {
        putExtra(EXTRA_PLAN_ID, plan.id)
    }

    try {
        startActivity(detailIntent)

        Log.i(
            TRIP_NAV_TAG,
            "TripDetailActivity launch requested " +
                    "for planId=${plan.id}"
        )

    } catch (e: ActivityNotFoundException) {

        Log.e(
            TRIP_NAV_TAG,
            "TripDetailActivity not found. " +
                    "Check AndroidManifest.xml.",
            e
        )

        Toast.makeText(
            this,
            "Unable to open Trip Details. Check the Activity registration.",
            Toast.LENGTH_LONG
        ).show()
    }
}
