package hu.mostoha.mobile.kmp.huki.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Adds the elevation of map label peaks to the place history.
 */
object Migration2To3 : Migration(startVersion = 2, endVersion = 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE place_history ADD COLUMN elevation INTEGER")
    }
}
