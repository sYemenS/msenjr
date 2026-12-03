package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ConversationEntity
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.data.model.MatchmakerReviewEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MatchmakerEntity::class,
        MarriageListingEntity::class,
        DirectInquiryEntity::class,
        MatchmakerReviewEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun matchmakerDao(): MatchmakerDao
    abstract fun marriageListingDao(): MarriageListingDao
    abstract fun directInquiryDao(): DirectInquiryDao
    abstract fun matchmakerReviewDao(): MatchmakerReviewDao
    abstract fun messagingDao(): MessagingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE matchmakers ADD COLUMN avatarUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `conversations` (
                        `id` TEXT NOT NULL,
                        `visitorUid` TEXT NOT NULL,
                        `visitorName` TEXT NOT NULL,
                        `visitorEmail` TEXT NOT NULL,
                        `matchmakerId` INTEGER NOT NULL,
                        `matchmakerUsername` TEXT NOT NULL,
                        `matchmakerName` TEXT NOT NULL,
                        `listingId` INTEGER,
                        `listingTitle` TEXT,
                        `lastMessage` TEXT NOT NULL,
                        `lastMessageAt` INTEGER NOT NULL,
                        `unreadByVisitor` INTEGER NOT NULL,
                        `unreadByMatchmaker` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversations_visitorUid` ON `conversations` (`visitorUid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversations_matchmakerId` ON `conversations` (`matchmakerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversations_matchmakerUsername` ON `conversations` (`matchmakerUsername`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` TEXT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `senderId` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `senderRole` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_conversationId` ON `chat_messages` (`conversationId`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN receiverId TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "arab_matchmakers.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Populate default matchmakers, listings, inquiries and reviews on database creation
                            scope.launch(Dispatchers.IO) {
                                INSTANCE?.let { database ->
                                    database.withTransaction {
                                        database.matchmakerDao().insertAll(SeedData.initialMatchmakers)
                                        database.marriageListingDao().insertAll(SeedData.initialListings)
                                        database.directInquiryDao().insertAll(SeedData.initialInquiries)
                                        database.matchmakerReviewDao().insertAll(SeedData.initialReviews)
                                    }
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
