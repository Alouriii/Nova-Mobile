package com.yousefalouri.novamedia.data

import android.content.Context
import android.test.InstrumentationTestCase
import androidx.room.Room
import com.yousefalouri.novamedia.data.MIGRATION_2_3
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class NovaDatabaseInstrumentationTest : InstrumentationTestCase() {
    fun testV1DatabaseMigratesAndCustomDataSurvivesReopen() = runBlocking {
        val context = instrumentation.targetContext
        val name = "nova-migration-test.db"
        context.deleteDatabase(name)

        val oldDb = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        try {
            oldDb.execSQL(
                """CREATE TABLE media_state (
                    contentId TEXT NOT NULL PRIMARY KEY,
                    favorite INTEGER NOT NULL,
                    watched INTEGER NOT NULL,
                    positionMs INTEGER NOT NULL,
                    durationMs INTEGER NOT NULL,
                    mediaUri TEXT,
                    updatedAt INTEGER NOT NULL
                )""",
            )
            oldDb.execSQL(
                """CREATE TABLE sources (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    manifestUrl TEXT NOT NULL,
                    enabled INTEGER NOT NULL,
                    checkedAt INTEGER NOT NULL
                )""",
            )
            oldDb.version = 1
        } finally {
            oldDb.close()
        }

        val db = Room.databaseBuilder(context, NovaDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
        db.openHelper.writableDatabase
        assertEquals(3, db.openHelper.writableDatabase.version)
        db.mediaStateDao().put(MediaStateEntity("movie-1", favorite = true, positionMs = 45_000))
        db.customListDao().createList(CustomListEntity("list-1", "Watch Later"))
        db.customListDao().addItem(CustomListItemEntity(
            "list-1",
            "movie-1",
            title = "Movie One",
            year = 2024,
            kindName = "MOVIE",
        ))
        db.recentSearchDao().save(RecentSearchEntity("orbit"))
        db.sourceDao().put(SourceEntity("provider-1", "Metadata Provider", "https://provider.example/manifest.json"))
        db.close()

        val reopened = Room.databaseBuilder(context, NovaDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
        try {
            assertTrue(reopened.mediaStateDao().get("movie-1")?.favorite == true)
            assertEquals("Watch Later", reopened.customListDao().observeLists().first().single().name)
            assertEquals("movie-1", reopened.customListDao().observeItems("list-1").first().single().contentId)
            assertEquals("Movie One", reopened.customListDao().observeItems("list-1").first().single().title)
            assertEquals("orbit", reopened.recentSearchDao().observeRecent().first().single().query)
            assertEquals("UNKNOWN", reopened.sourceDao().get("provider-1")?.status)

            reopened.customListDao().deleteList("list-1")
            assertTrue(reopened.customListDao().observeItems("list-1").first().isEmpty())
        } finally {
            reopened.close()
            context.deleteDatabase(name)
        }
    }
}
