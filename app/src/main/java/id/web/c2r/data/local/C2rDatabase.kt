package id.web.c2r.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        CommunityEntity::class,
        PostEntity::class,
        CommentEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        NotificationEntity::class,
        BlockedUserEntity::class
    ],
    version = 2, // v2: kolom API di UserProfileEntity/PostEntity; migrasi destruktif
    // menghapus cache lokal (termasuk data seed fiktif lama) — cache dibangun
    // ulang dari API. Aplikasi belum rilis, jadi ini aman.
    exportSchema = false
)
abstract class C2rDatabase : RoomDatabase() {
    abstract fun c2rDao(): C2rDao

    companion object {
        @Volatile
        private var INSTANCE: C2rDatabase? = null

        fun getInstance(context: Context): C2rDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    C2rDatabase::class.java,
                    "c2r_offline.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
