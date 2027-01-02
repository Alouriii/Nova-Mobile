package com.yousefalouri.novamedia.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sources ADD COLUMN description TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE sources ADD COLUMN version TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE sources ADD COLUMN status TEXT NOT NULL DEFAULT 'UNKNOWN'")
        db.execSQL("ALTER TABLE sources ADD COLUMN lastError TEXT")
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS custom_lists (
                listId TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS custom_list_items (
                listId TEXT NOT NULL,
                contentId TEXT NOT NULL,
                addedAt INTEGER NOT NULL,
                PRIMARY KEY(listId, contentId),
                FOREIGN KEY(listId) REFERENCES custom_lists(listId) ON DELETE CASCADE
            )""",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_list_items_listId ON custom_list_items(listId)")
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS recent_searches (
                query TEXT NOT NULL PRIMARY KEY,
                searchedAt INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS catalog_cache (
                cacheKey TEXT NOT NULL PRIMARY KEY,
                responseJson TEXT NOT NULL,
                fetchedAt INTEGER NOT NULL
            )""",
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE custom_list_items ADD COLUMN title TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE custom_list_items ADD COLUMN year INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE custom_list_items ADD COLUMN kindName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE custom_list_items ADD COLUMN posterUrl TEXT")
        db.execSQL("ALTER TABLE custom_list_items ADD COLUMN backdropUrl TEXT")
    }
}
