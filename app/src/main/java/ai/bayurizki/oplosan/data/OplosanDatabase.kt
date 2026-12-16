package ai.bayurizki.oplosan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class, MessageEntity::class],
    version = 3,
    exportSchema = false
)
abstract class OplosanDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao

    companion object {
        fun create(context: Context): OplosanDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                OplosanDatabase::class.java,
                "oplosan_chat.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

        /** Adds the sessionType marker so existing chats stay CHAT and discussion sessions use DISKUSI. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE sessions ADD COLUMN sessionType TEXT NOT NULL DEFAULT '${SessionType.CHAT}'"
                )
            }
        }

        /** Adds the persisted Tongkrongan role label for Diskusi AI message headers. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN discussionRole TEXT")
            }
        }
    }
}
