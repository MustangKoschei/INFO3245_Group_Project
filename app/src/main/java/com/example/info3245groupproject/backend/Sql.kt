package com.example.info3245groupproject.backend

/** Every SQL statement the app runs, in one place. All values are passed as `?` parameters. */
internal object Sql {

    // --- Schema -----------------------------------------------------------------------------

    const val CREATE_USERS = """
        CREATE TABLE users (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            username      TEXT    NOT NULL UNIQUE COLLATE NOCASE,
            password_hash TEXT    NOT NULL,
            salt          TEXT    NOT NULL,
            created_at    INTEGER NOT NULL
        )"""

    const val CREATE_PLANS = """
        CREATE TABLE travel_plans (
            id           INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id      INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
            destination  TEXT    NOT NULL,
            days         INTEGER NOT NULL CHECK (days > 0),
            budget_cents INTEGER NOT NULL CHECK (budget_cents > 0),
            currency     TEXT    NOT NULL,
            status       TEXT    NOT NULL CHECK (status IN ('ONGOING', 'FINISHED')),
            created_at   INTEGER NOT NULL,
            updated_at   INTEGER NOT NULL
        )"""

    const val CREATE_PLANS_INDEX =
        "CREATE INDEX idx_plans_user_created ON travel_plans (user_id, created_at DESC)"

    const val CREATE_ITEMS = """
        CREATE TABLE expense_items (
            id              INTEGER PRIMARY KEY AUTOINCREMENT,
            plan_id         INTEGER NOT NULL REFERENCES travel_plans(id) ON DELETE CASCADE,
            category        TEXT    NOT NULL,
            estimated_cents INTEGER NOT NULL DEFAULT 0 CHECK (estimated_cents >= 0),
            actual_cents    INTEGER NOT NULL DEFAULT 0 CHECK (actual_cents >= 0),
            UNIQUE (plan_id, category)
        )"""

    const val CREATE_EXPENSES = """
        CREATE TABLE expenses (
            id          INTEGER PRIMARY KEY AUTOINCREMENT,
            plan_id     INTEGER NOT NULL REFERENCES travel_plans(id) ON DELETE CASCADE,
            category    TEXT    NOT NULL,
            amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
            note        TEXT    NOT NULL DEFAULT '',
            created_at  INTEGER NOT NULL
        )"""

    const val CREATE_EXPENSES_INDEX =
        "CREATE INDEX idx_expenses_plan_created ON expenses (plan_id, created_at DESC, id DESC)"

    const val CREATE_RATES = """
        CREATE TABLE exchange_rates (
            currency   TEXT    PRIMARY KEY,
            per_usd    TEXT    NOT NULL,
            fetched_at INTEGER NOT NULL
        )"""

    val SCHEMA = listOf(
        CREATE_USERS, CREATE_PLANS, CREATE_PLANS_INDEX, CREATE_ITEMS,
        CREATE_EXPENSES, CREATE_EXPENSES_INDEX, CREATE_RATES,
    )

    // --- Users ------------------------------------------------------------------------------

    const val INSERT_USER =
        "INSERT INTO users (username, password_hash, salt, created_at) VALUES (?, ?, ?, ?)"

    const val SELECT_USER_BY_NAME =
        "SELECT id, username, password_hash, salt FROM users WHERE username = ?"

    // --- Plans ------------------------------------------------------------------------------

    const val INSERT_PLAN = """
        INSERT INTO travel_plans (user_id, destination, days, budget_cents, currency, status, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)"""

    private const val PLAN_COLUMNS =
        "id, user_id, destination, days, budget_cents, currency, status, created_at, updated_at"

    const val SELECT_PLAN = "SELECT $PLAN_COLUMNS FROM travel_plans WHERE id = ?"

    const val SELECT_PLANS_OF_USER =
        "SELECT $PLAN_COLUMNS FROM travel_plans WHERE user_id = ? ORDER BY created_at DESC, id DESC"

    const val UPDATE_BUDGET = "UPDATE travel_plans SET budget_cents = ?, updated_at = ? WHERE id = ?"
    const val UPDATE_STATUS = "UPDATE travel_plans SET status = ?, updated_at = ? WHERE id = ?"
    const val TOUCH_PLAN = "UPDATE travel_plans SET updated_at = ? WHERE id = ?"
    const val DELETE_PLAN = "DELETE FROM travel_plans WHERE id = ?"

    // --- Expense items ----------------------------------------------------------------------

    const val INSERT_ITEM =
        "INSERT INTO expense_items (plan_id, category, estimated_cents) VALUES (?, ?, ?)"

    private const val ITEM_COLUMNS = "id, plan_id, category, estimated_cents, actual_cents"

    const val SELECT_ITEMS_OF_PLAN = "SELECT $ITEM_COLUMNS FROM expense_items WHERE plan_id = ?"

    const val SELECT_ITEMS_OF_USER = """
        SELECT $ITEM_COLUMNS FROM expense_items
        WHERE plan_id IN (SELECT id FROM travel_plans WHERE user_id = ?)"""

    const val UPDATE_ESTIMATE =
        "UPDATE expense_items SET estimated_cents = ? WHERE plan_id = ? AND category = ?"

    const val UPDATE_ACTUAL =
        "UPDATE expense_items SET actual_cents = ? WHERE plan_id = ? AND category = ?"

    const val SELECT_ACTUAL =
        "SELECT actual_cents FROM expense_items WHERE plan_id = ? AND category = ?"

    const val INSERT_EXPENSE = """
        INSERT INTO expenses (plan_id, category, amount_cents, note, created_at)
        VALUES (?, ?, ?, ?, ?)"""

    const val SELECT_EXPENSES = """
        SELECT id, plan_id, category, amount_cents, note, created_at
        FROM expenses WHERE plan_id = ? ORDER BY created_at DESC, id DESC"""

    // --- Exchange rates ---------------------------------------------------------------------

    const val DELETE_ALL_RATES = "DELETE FROM exchange_rates"

    const val INSERT_RATE = "INSERT INTO exchange_rates (currency, per_usd, fetched_at) VALUES (?, ?, ?)"

    const val SELECT_RATES = "SELECT currency, per_usd, fetched_at FROM exchange_rates"
}
