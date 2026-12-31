package com.example.contactexplorer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.util.Locale

@Entity(
    tableName = "blocked_numbers",
    indices = [Index(value = ["normalizedNumber"], unique = true)]
)
data class BlockedNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val normalizedNumber: String,
    val label: String = "",
    val reason: String = "Blocked by user",
    val blockedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "call_notes",
    indices = [Index(value = ["phoneNumber"]), Index(value = ["contactId"])]
)
data class CallNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String? = null,
    val phoneNumber: String,
    val contactName: String = "",
    val noteText: String,
    val tag: String = "General",
    val createdAt: Long = System.currentTimeMillis(),
    val callDuration: Long = 0
)

@Entity(
    tableName = "call_recordings",
    indices = [Index(value = ["phoneNumber"]), Index(value = ["contactId"])]
)
data class CallRecording(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String? = null,
    val phoneNumber: String,
    val contactName: String = "",
    val filePath: String,
    val durationSeconds: Long = 0,
    val fileSizeBytes: Long = 0,
    val recordedAt: Long = System.currentTimeMillis(),
    val label: String = "",
    val audioSource: String = ""
) {
    val durationFormatted: String
        get() {
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

    val fileSizeFormatted: String
        get() {
            if (fileSizeBytes <= 0) return "0 B"
            val kb = fileSizeBytes / 1024.0
            val mb = kb / 1024.0
            return if (mb >= 1.0) {
                String.format(Locale.US, "%.1f MB", mb)
            } else if (kb >= 1.0) {
                String.format(Locale.US, "%.1f KB", kb)
            } else {
                "$fileSizeBytes B"
            }
        }
}

@Entity(
    tableName = "call_reminders",
    indices = [Index(value = ["phoneNumber"]), Index(value = ["reminderTimeMillis"])]
)
data class CallReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String? = null,
    val phoneNumber: String,
    val contactName: String = "",
    val reminderTimeMillis: Long,
    val note: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isOverdue: Boolean get() = !isCompleted && System.currentTimeMillis() > reminderTimeMillis
}

@Entity(tableName = "contact_groups")
data class ContactGroup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(tableName = "contact_group_memberships", primaryKeys = ["contactId", "groupId"])
data class ContactGroupMembership(val contactId: String, val groupId: Long)

@Entity(tableName = "favorite_contacts")
data class FavoriteContact(@PrimaryKey val contactId: String)

@Entity(tableName = "recent_contacts")
data class RecentContact(@PrimaryKey val contactId: String, val viewedAt: Long)

@Entity(tableName = "contact_tags")
data class ContactTag(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "contact_tag_assignments", primaryKeys = ["contactId", "tagId"])
data class ContactTagAssignment(val contactId: String, val tagId: Long)

@Entity(tableName = "deleted_contacts")
data class DeletedContact(
    @PrimaryKey val contactId: String,
    val lookupKey: String,
    val name: String,
    val phone: String,
    val email: String,
    val company: String,
    val address: String,
    val note: String,
    val lastModified: Long,
    val timesContacted: Int,
    val deletedAt: Long,
    val groupIds: String,
    val tagIds: String,
    val wasFavorite: Boolean,
    val vcard: String = "",
)

@Entity(tableName = "contact_events")
data class ContactEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String?,
    val contactName: String,
    val action: String,
    val details: String,
    val occurredAt: Long,
)

@Entity(tableName = "smart_group_rules")
data class SmartGroupRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val field: String,
    val value: String,
)

@Dao
interface ExplorerDao {
    @Query("SELECT * FROM contact_groups ORDER BY name COLLATE NOCASE")
    fun observeGroups(): Flow<List<ContactGroup>>

    @Query("SELECT * FROM contact_group_memberships")
    fun observeMemberships(): Flow<List<ContactGroupMembership>>

    @Query("SELECT contactId FROM favorite_contacts")
    fun observeFavorites(): Flow<List<String>>

    @Query("SELECT contactId FROM recent_contacts ORDER BY viewedAt DESC")
    fun observeRecentIds(): Flow<List<String>>

    @Query("SELECT * FROM contact_tags ORDER BY name COLLATE NOCASE")
    fun observeTags(): Flow<List<ContactTag>>

    @Query("SELECT * FROM contact_tag_assignments")
    fun observeTagAssignments(): Flow<List<ContactTagAssignment>>

    @Query("SELECT * FROM deleted_contacts ORDER BY deletedAt DESC")
    fun observeDeletedContacts(): Flow<List<DeletedContact>>

    @Query("SELECT * FROM contact_events ORDER BY occurredAt DESC LIMIT 500")
    fun observeEvents(): Flow<List<ContactEvent>>

    @Query("SELECT * FROM smart_group_rules ORDER BY name COLLATE NOCASE")
    fun observeSmartGroups(): Flow<List<SmartGroupRule>>

    @Insert
    suspend fun createGroup(group: ContactGroup): Long

    @Query("UPDATE contact_groups SET name = :name WHERE id = :groupId")
    suspend fun renameGroup(groupId: Long, name: String)

    @Query("DELETE FROM contact_groups WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setFavorite(favorite: FavoriteContact)

    @Query("DELETE FROM favorite_contacts WHERE contactId = :contactId")
    suspend fun removeFavorite(contactId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordRecent(recent: RecentContact)

    @Query("DELETE FROM recent_contacts WHERE contactId = :contactId")
    suspend fun removeRecent(contactId: String)

    @Query("DELETE FROM contact_group_memberships WHERE contactId = :contactId")
    suspend fun clearGroupsForContact(contactId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMembership(membership: ContactGroupMembership)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMemberships(memberships: List<ContactGroupMembership>)

    @Query("DELETE FROM contact_group_memberships WHERE groupId = :groupId")
    suspend fun clearGroupMemberships(groupId: Long)

    @Query("DELETE FROM favorite_contacts WHERE contactId = :contactId")
    suspend fun clearFavorite(contactId: String)

    @Query("DELETE FROM recent_contacts WHERE contactId = :contactId")
    suspend fun clearRecent(contactId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTag(tag: ContactTag): Long

    @Query("DELETE FROM contact_tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    @Query("DELETE FROM contact_tag_assignments WHERE tagId = :tagId")
    suspend fun clearTagAssignments(tagId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun assignTag(assignment: ContactTagAssignment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun assignTags(assignments: List<ContactTagAssignment>)

    @Query("DELETE FROM contact_tag_assignments WHERE contactId = :contactId")
    suspend fun clearTagsForContact(contactId: String)

    @Query("DELETE FROM contact_tag_assignments WHERE contactId IN (:contactIds)")
    suspend fun clearTagsForContacts(contactIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDeletedContact(contact: DeletedContact)

    @Query("DELETE FROM deleted_contacts WHERE contactId = :contactId")
    suspend fun removeDeletedContact(contactId: String)

    @Query("DELETE FROM deleted_contacts WHERE deletedAt < :cutoff")
    suspend fun purgeOldDeletedContacts(cutoff: Long)

    @Insert
    suspend fun addEvent(event: ContactEvent)

    @Query("DELETE FROM contact_events WHERE contactId = :contactId")
    suspend fun clearEventsForContact(contactId: String)

    @Insert
    suspend fun createSmartGroup(group: SmartGroupRule): Long

    @Query("DELETE FROM smart_group_rules WHERE id = :id")
    suspend fun deleteSmartGroup(id: Long)

    // --- Blocked Numbers & Spam Filter ---
    @Query("SELECT * FROM blocked_numbers ORDER BY blockedAt DESC")
    fun observeBlockedNumbers(): Flow<List<BlockedNumber>>

    @Query("SELECT * FROM blocked_numbers")
    suspend fun getBlockedNumbersSync(): List<BlockedNumber>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_numbers WHERE normalizedNumber = :normalizedNumber LIMIT 1)")
    fun observeIsBlocked(normalizedNumber: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_numbers WHERE normalizedNumber = :normalizedNumber LIMIT 1)")
    suspend fun isBlockedSync(normalizedNumber: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockNumber(blocked: BlockedNumber): Long

    @Query("DELETE FROM blocked_numbers WHERE normalizedNumber = :normalizedNumber")
    suspend fun unblockByNormalizedNumber(normalizedNumber: String)

    @Query("DELETE FROM blocked_numbers WHERE id = :id")
    suspend fun unblockById(id: Long)

    // --- In-Call & Post-Call Notes ---
    @Query("SELECT * FROM call_notes ORDER BY createdAt DESC")
    fun observeCallNotes(): Flow<List<CallNote>>

    @Query("SELECT * FROM call_notes WHERE phoneNumber = :phoneNumber ORDER BY createdAt DESC")
    fun observeNotesForNumber(phoneNumber: String): Flow<List<CallNote>>

    @Query("SELECT * FROM call_notes WHERE contactId = :contactId ORDER BY createdAt DESC")
    fun observeNotesForContact(contactId: String): Flow<List<CallNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCallNote(note: CallNote): Long

    @Query("DELETE FROM call_notes WHERE id = :id")
    suspend fun deleteCallNote(id: Long)

    // --- Call Recordings ---
    @Query("SELECT * FROM call_recordings ORDER BY recordedAt DESC")
    fun observeRecordings(): Flow<List<CallRecording>>

    @Query("SELECT * FROM call_recordings WHERE phoneNumber = :phoneNumber ORDER BY recordedAt DESC")
    fun observeRecordingsForNumber(phoneNumber: String): Flow<List<CallRecording>>

    @Query("SELECT * FROM call_recordings WHERE contactId = :contactId ORDER BY recordedAt DESC")
    fun observeRecordingsForContact(contactId: String): Flow<List<CallRecording>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecording(recording: CallRecording): Long

    @Query("UPDATE call_recordings SET label = :label WHERE id = :id")
    suspend fun updateRecordingLabel(id: Long, label: String)

    @Query("DELETE FROM call_recordings WHERE id = :id")
    suspend fun deleteRecording(id: Long)

    // --- Call Reminders & Follow-Ups ---
    @Query("SELECT * FROM call_reminders WHERE isCompleted = 0 ORDER BY reminderTimeMillis ASC")
    fun observePendingReminders(): Flow<List<CallReminder>>

    @Query("SELECT * FROM call_reminders ORDER BY reminderTimeMillis DESC")
    fun observeAllReminders(): Flow<List<CallReminder>>

    @Query("SELECT * FROM call_reminders WHERE phoneNumber = :phoneNumber ORDER BY reminderTimeMillis DESC")
    fun observeRemindersForNumber(phoneNumber: String): Flow<List<CallReminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReminder(reminder: CallReminder): Long

    @Query("UPDATE call_reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setReminderCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM call_reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)
}

@Database(
    entities = [
        ContactGroup::class, ContactGroupMembership::class, FavoriteContact::class, RecentContact::class,
        ContactTag::class, ContactTagAssignment::class, DeletedContact::class, ContactEvent::class, SmartGroupRule::class,
        BlockedNumber::class, CallNote::class, CallRecording::class, CallReminder::class
    ],
    version = 7,
    exportSchema = true,
)
abstract class ExplorerDatabase : RoomDatabase() {
    abstract fun explorerDao(): ExplorerDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS contact_tags (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS contact_tag_assignments (contactId TEXT NOT NULL, tagId INTEGER NOT NULL, PRIMARY KEY(contactId, tagId))")
                db.execSQL("CREATE TABLE IF NOT EXISTS deleted_contacts (contactId TEXT NOT NULL PRIMARY KEY, lookupKey TEXT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, email TEXT NOT NULL, company TEXT NOT NULL, address TEXT NOT NULL, note TEXT NOT NULL, lastModified INTEGER NOT NULL, timesContacted INTEGER NOT NULL, deletedAt INTEGER NOT NULL, groupIds TEXT NOT NULL, tagIds TEXT NOT NULL, wasFavorite INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS contact_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, contactId TEXT, contactName TEXT NOT NULL, action TEXT NOT NULL, details TEXT NOT NULL, occurredAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS smart_group_rules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, field TEXT NOT NULL, value TEXT NOT NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE deleted_contacts ADD COLUMN vcard TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blocked_numbers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `number` TEXT NOT NULL,
                        `normalizedNumber` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `blockedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_blocked_numbers_normalizedNumber` ON `blocked_numbers` (`normalizedNumber`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `call_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `contactId` TEXT,
                        `phoneNumber` TEXT NOT NULL,
                        `contactName` TEXT NOT NULL,
                        `noteText` TEXT NOT NULL,
                        `tag` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `callDuration` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_notes_phoneNumber` ON `call_notes` (`phoneNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_notes_contactId` ON `call_notes` (`contactId`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `call_recordings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `contactId` TEXT,
                        `phoneNumber` TEXT NOT NULL,
                        `contactName` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `recordedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_recordings_phoneNumber` ON `call_recordings` (`phoneNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_recordings_contactId` ON `call_recordings` (`contactId`)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `call_reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `contactId` TEXT,
                        `phoneNumber` TEXT NOT NULL,
                        `contactName` TEXT NOT NULL,
                        `reminderTimeMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_reminders_phoneNumber` ON `call_reminders` (`phoneNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_reminders_reminderTimeMillis` ON `call_reminders` (`reminderTimeMillis`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `call_recordings` ADD COLUMN `label` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `call_recordings` ADD COLUMN `audioSource` TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile private var instance: ExplorerDatabase? = null

        fun get(context: Context): ExplorerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ExplorerDatabase::class.java,
                "contact-explorer.db",
            ).addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
