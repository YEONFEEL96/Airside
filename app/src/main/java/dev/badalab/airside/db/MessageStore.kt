package dev.badalab.airside.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val roomKey: String,
    val senderNick: String,
    val body: String,
    val ts: Long,
    val isMine: Boolean,
    val isSystem: Boolean,
    val kind: String,
    val imagePath: String?,
    val failed: Boolean,
    val senderAvatar: String? = null,
)

@Dao
interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE roomKey = :roomKey ORDER BY ts")
    suspend fun forRoom(roomKey: String): List<MessageEntity>

    @Query("SELECT MAX(ts) FROM messages WHERE roomKey = :roomKey")
    suspend fun latestTs(roomKey: String): Long?

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [MessageEntity::class], version = 2, exportSchema = false)
abstract class MessageDatabase : RoomDatabase() {
    abstract fun messages(): MessageDao

    companion object {
        @Volatile
        private var instance: MessageDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN senderAvatar TEXT")
            }
        }

        fun get(context: Context): MessageDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MessageDatabase::class.java,
                    "airside.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
