package com.example.info3245groupproject.backend

import android.app.Application
import android.content.Context

/** Register this in the manifest with `android:name=".TravelApp"`. */
class TravelApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Shortcut for screens: `val plans = requireContext().container.planService`. */
val Context.container: AppContainer
    get() = (applicationContext as TravelApp).container

/**
 * Builds the app's services once and hands them to the screens.
 * Screens only ever talk to [authService], [planService] and [currencyService].
 */
class AppContainer(context: Context) {

    private val database = TravelDbHelper(context.applicationContext)

    val authService = AuthService(SqliteUserRepository(database), PasswordHasher())
    val planService = PlanService(SqlitePlanRepository(database))
    val currencyService = CurrencyService(OpenErApi(UrlConnectionHttpClient()), SqliteRateRepository(database))
}
