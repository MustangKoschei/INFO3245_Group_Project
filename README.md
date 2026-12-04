# INFO3245_Group_Project
INFO 3245: Mobile Programming (S50) Group Project

Travel Budget Planner: plan a trip budget, split it across categories, record what you spend and convert currencies.

## Where things are

```text
app/src/main/java/com/example/info3245groupproject/
├── MainActivity.kt             Log in
├── RegisterActivity.kt         Create an account
├── TripsActivity.kt            My trips list
├── TripCard.kt                 One trip card in the list
├── TripNavigation.kt           Opens Trip Detail when a card is tapped
├── NewTripActivity.kt          Enter a trip and dates
├── BudgetSplitActivity.kt      Review and save the suggested budget
├── TripDetailActivity.kt       View a trip, budget totals and expense history
├── TripBudgetSummary.kt        Remaining budget and the per-category pills
├── ExpenseRow.kt               One expense card in the history list
├── NewExpenseActivity.kt       Record a trip expense
├── ConvertActivity.kt          Convert currencies
├── ScreenConstants.kt          Shared currencies, Intent keys and date formats
├── ScreenSupport.kt            Shared session, error and formatting helpers
└── backend/                    No UI code in here
    ├── TravelApp.kt            Application class, builds the services once
    ├── Models.kt               Trips, expenses, users, errors
    ├── Repositories.kt         Storage interfaces the services use
    ├── Money.kt                Money parsing/formatting and currency maths
    ├── BudgetCalculations.kt   Budget split, suggestions and plan totals
    ├── AuthService.kt          Password hashing, register and login
    ├── PlanService.kt          Plans and expenses  <- what the screens call
    ├── PlanRules.kt            Input rules for trips and amounts
    ├── CurrencyService.kt      Exchange-rate conversion (works offline)
    ├── Sql.kt                  Every SQL statement
    ├── Database.kt             SQLite helper and small query helpers
    ├── SqlitePlanRepository.kt Saves and loads plans and expenses
    ├── SqliteUserAndRateRepositories.kt  Saves users and exchange rates
    └── Network.kt              Exchange rates (open.er-api.com)
app/src/main/res/layout/        One XML layout per screen
```

Each Activity is in its own Kotlin file, and no Kotlin file is longer than about 150 lines. Shared UI support code lives in `ScreenSupport.kt` and shared Intent keys/currency settings live in `ScreenConstants.kt`.

A screen calls the backend like this:

```kotlin
val plans = container.planService.listPlans(userId)   // inside launchWithErrors { ... }
```

`launchWithErrors` (in `ScreenSupport.kt`) runs the call in the background and shows any problem as a message.

## Good to know

- Data is saved in SQLite on the phone. Exchange rates are saved too, so the converter still works offline.
- Trips are in `HOME_CURRENCY` (CAD) and expenses are typed in `FOREIGN_CURRENCY` (EUR). Both constants are in `ScreenConstants.kt`.
- Exchange rates come from open.er-api.com, which requires the "Rates By Exchange Rate API" link on the Convert screen.
- `minSdk` is 26 because the password hashing needs it.
