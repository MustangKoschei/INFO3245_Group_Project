package com.example.info3245groupproject.backend

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteOpenHelper
import java.math.BigDecimal

class SqliteUserRepository(
    private val helper: SQLiteOpenHelper,
    private val clock: Clock = systemClock,
) : UserRepository {

    override fun add(username: String, passwordHash: String, salt: String): UserRecord {
        val id = try {
            helper.writableDatabase.insertRow(Sql.INSERT_USER, username, passwordHash, salt, clock())
        } catch (e: SQLiteConstraintException) {
            throw UsernameTakenException()
        }
        return UserRecord(id, username, passwordHash, salt)
    }

    override fun findByUsername(username: String): UserRecord? =
        helper.readableDatabase
            .queryRows(Sql.SELECT_USER_BY_NAME, username) {
                UserRecord(long("id"), string("username"), string("password_hash"), string("salt"))
            }
            .firstOrNull()
}

/** Keeps the last downloaded rates on the phone so conversions still work offline. */
class SqliteRateRepository(private val helper: SQLiteOpenHelper) : RateRepository {

    override fun save(rates: ExchangeRates) {
        val db = helper.writableDatabase
        db.inTransaction {
            db.changeRows(Sql.DELETE_ALL_RATES)
            rates.perUsd.forEach { (currency, perUsd) ->
                db.insertRow(Sql.INSERT_RATE, currency, perUsd.toPlainString(), rates.fetchedAtMillis)
            }
        }
    }

    override fun load(): ExchangeRates? {
        val rows = helper.readableDatabase.queryRows(Sql.SELECT_RATES) {
            SavedRate(string("currency"), BigDecimal(string("per_usd")), long("fetched_at"))
        }
        if (rows.isEmpty()) return null
        return ExchangeRates(rows.associate { it.currency to it.perUsd }, rows.first().fetchedAt)
    }

    private class SavedRate(val currency: String, val perUsd: BigDecimal, val fetchedAt: Long)
}
