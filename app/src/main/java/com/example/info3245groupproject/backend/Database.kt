package com.example.info3245groupproject.backend

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement

/**
 * Creates and opens the app's SQLite database.
 * Pass `name = null` to get a throw-away in-memory database.
 */
class TravelDbHelper(
    context: Context,
    name: String? = DATABASE_NAME,
) : SQLiteOpenHelper(context, name, null, VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // SQLite ignores foreign keys unless asked; this makes "delete a plan" also remove its items.
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        Sql.SCHEMA.forEach { statement -> db.execSQL(statement) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 2 adds individual expense transactions while preserving existing category totals.
        if (oldVersion < 2) {
            db.execSQL(Sql.CREATE_EXPENSES)
            db.execSQL(Sql.CREATE_EXPENSES_INDEX)
        }
    }

    companion object {
        const val DATABASE_NAME = "travel_budget.db"
        const val VERSION = 2
    }
}

/*
 * Small helpers so the repositories read like plain SQL instead of cursor plumbing.
 * Arguments may be Long, Int, String or null.
 */

/** Runs an INSERT and returns the new row id. */
internal fun SQLiteDatabase.insertRow(sql: String, vararg args: Any?): Long =
    compileStatement(sql).use { statement ->
        statement.bindAll(args)
        statement.executeInsert()
    }

/** Runs an UPDATE or DELETE and returns how many rows it changed. */
internal fun SQLiteDatabase.changeRows(sql: String, vararg args: Any?): Int =
    compileStatement(sql).use { statement ->
        statement.bindAll(args)
        statement.executeUpdateDelete()
    }

/** Runs a SELECT and maps every row with [readRow]. */
internal fun <T> SQLiteDatabase.queryRows(sql: String, vararg args: Any?, readRow: Cursor.() -> T): List<T> =
    rawQuery(sql, Array(args.size) { args[it].toString() }).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(cursor.readRow())
        }
    }

/** Everything in [block] is saved together, or not at all if it throws. */
internal inline fun <T> SQLiteDatabase.inTransaction(block: () -> T): T {
    beginTransaction()
    try {
        val result = block()
        setTransactionSuccessful()
        return result
    } finally {
        endTransaction()
    }
}

internal fun Cursor.long(column: String): Long = getLong(getColumnIndexOrThrow(column))

internal fun Cursor.int(column: String): Int = getInt(getColumnIndexOrThrow(column))

internal fun Cursor.string(column: String): String = getString(getColumnIndexOrThrow(column))

private fun SQLiteStatement.bindAll(args: Array<out Any?>) {
    args.forEachIndexed { position, value ->
        val index = position + 1
        when (value) {
            null -> bindNull(index)
            is Long -> bindLong(index, value)
            is Int -> bindLong(index, value.toLong())
            is String -> bindString(index, value)
            else -> throw IllegalArgumentException("Unsupported SQL argument: ${value::class.java.simpleName}")
        }
    }
}
