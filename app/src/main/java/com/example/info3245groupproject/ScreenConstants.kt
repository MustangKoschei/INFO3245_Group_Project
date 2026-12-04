package com.example.info3245groupproject

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Currency used for trip budgets and the user's home-currency totals. */
internal const val HOME_CURRENCY = "CAD"

/** Currency used for travel expenses and the currency converter input. */
internal const val FOREIGN_CURRENCY = "EUR"

internal const val EXTRA_PLAN_ID = "planId"
internal const val EXTRA_NEWLY_SAVED_PLAN_ID = "newlySavedPlanId"
internal const val EXTRA_DESTINATION = "destination"
internal const val EXTRA_DAYS = "days"
internal const val EXTRA_BUDGET_CENTS = "budgetCents"
internal const val EXTRA_AMOUNTS = "amounts"
internal const val EXTRA_TIP = "tip"
internal const val STATE_CATEGORY = "category"

/** Log tag for opening a trip from the My Trips list. */
internal const val TRIP_NAV_TAG = "TripNavigation"

internal val SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
internal val EXPENSE_DATE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())
