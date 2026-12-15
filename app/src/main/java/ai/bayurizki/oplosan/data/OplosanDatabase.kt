package ai.bayurizki.oplosan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, MessageEntity::class],
    version = 1,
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
            ).build()
    }
}
