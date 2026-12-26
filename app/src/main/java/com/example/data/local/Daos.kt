package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE userId = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE userId = :uid")
    suspend fun deleteByUser(uid: String)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts WHERE userId = :uid ORDER BY contactScore DESC, cachedAtMs DESC")
    fun observeContacts(uid: String): Flow<List<ContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(contacts: List<ContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: ContactEntity)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM contacts WHERE userId = :uid")
    suspend fun clearForUser(uid: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE userId = :uid ORDER BY cachedAtMs DESC")
    fun observeNotes(uid: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notes WHERE userId = :uid")
    suspend fun clearForUser(uid: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :uid ORDER BY cachedAtMs DESC")
    fun observeNotifications(uid: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NotificationEntity>)

    @Query("UPDATE notifications SET read = 1 WHERE userId = :uid")
    suspend fun markAllRead(uid: String)

    @Query("DELETE FROM notifications WHERE userId = :uid")
    suspend fun clearForUser(uid: String)
}

@Dao
interface CardCommentDao {
    @Query("SELECT * FROM card_comments WHERE userId = :uid ORDER BY cachedAtMs DESC")
    fun observeComments(uid: String): Flow<List<CardCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CardCommentEntity>)

    @Query("DELETE FROM card_comments WHERE userId = :uid")
    suspend fun clearForUser(uid: String)
}
