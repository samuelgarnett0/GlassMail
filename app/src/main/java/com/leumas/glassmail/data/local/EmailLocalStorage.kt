package com.leumas.glassmail.data.local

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
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.KeyInfoChip
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import java.time.LocalDateTime
import java.time.ZoneOffset

@Entity(tableName = "cached_emails")
data class CachedEmailEntity(
    @PrimaryKey val id: String,
    val accountEmail: String,
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val preview: String,
    val body: String,
    val htmlBody: String?,
    val imageUrlsSerialized: String,
    val keyInsightsSerialized: String,
    val timestampEpochSec: Long,
    val isUnread: Boolean,
    val isStarred: Boolean,
    val isDirectPersonal: Boolean,
    val categoryName: String,
    val destinationName: String,
    val isDraft: Boolean
) {
    fun toDomain(): EmailMessage {
        val images = imageUrlsSerialized
            .split("||")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val chips = keyInsightsSerialized
            .split("||")
            .mapNotNull { entry ->
                val parts = entry.split("::")
                if (parts.size == 3) {
                    KeyInfoChip(label = parts[0], value = parts[1], type = parts[2])
                } else {
                    null
                }
            }

        return EmailMessage(
            id = id,
            accountEmail = accountEmail,
            senderName = senderName,
            senderEmail = senderEmail,
            subject = subject,
            preview = preview,
            body = body,
            htmlBody = htmlBody,
            imageUrls = images,
            keyInsights = chips,
            timestamp = LocalDateTime.ofEpochSecond(timestampEpochSec, 0, ZoneOffset.UTC),
            isUnread = isUnread,
            isStarred = isStarred,
            isDirectPersonal = isDirectPersonal,
            category = runCatching { MailCategory.valueOf(categoryName) }.getOrDefault(MailCategory.PRIMARY),
            destination = runCatching { MailDestination.valueOf(destinationName) }.getOrDefault(MailDestination.INBOX),
            isDraft = isDraft
        )
    }

    companion object {
        fun fromDomain(msg: EmailMessage): CachedEmailEntity {
            val serializedImgs = msg.imageUrls.joinToString("||")
            val serializedChips = msg.keyInsights.joinToString("||") { "${it.label}::${it.value}::${it.type}" }
            return CachedEmailEntity(
                id = msg.id,
                accountEmail = msg.accountEmail,
                senderName = msg.senderName,
                senderEmail = msg.senderEmail,
                subject = msg.subject,
                preview = msg.preview,
                body = msg.body,
                htmlBody = msg.htmlBody,
                imageUrlsSerialized = serializedImgs,
                keyInsightsSerialized = serializedChips,
                timestampEpochSec = msg.timestamp.toEpochSecond(ZoneOffset.UTC),
                isUnread = msg.isUnread,
                isStarred = msg.isStarred,
                isDirectPersonal = msg.isDirectPersonal,
                categoryName = msg.category.name,
                destinationName = msg.destination.name,
                isDraft = msg.isDraft
            )
        }
    }
}

@Dao
interface CachedEmailDao {
    @Query("SELECT * FROM cached_emails ORDER BY timestampEpochSec DESC")
    suspend fun getAll(): List<CachedEmailEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedEmailEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CachedEmailEntity)

    @Query("DELETE FROM cached_emails WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cached_emails WHERE accountEmail = :accountEmail")
    suspend fun deleteForAccount(accountEmail: String)
}

@Database(entities = [CachedEmailEntity::class], version = 1, exportSchema = false)
abstract class GlassMailDatabase : RoomDatabase() {
    abstract fun emailDao(): CachedEmailDao

    companion object {
        @Volatile
        private var INSTANCE: GlassMailDatabase? = null

        fun getInstance(context: Context): GlassMailDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlassMailDatabase::class.java,
                    "glassmail_cache.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
