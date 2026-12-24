package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ContactEntity::class,
        NoteEntity::class,
        NotificationEntity::class,
        CardCommentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NeuroDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun contactDao(): ContactDao
    abstract fun noteDao(): NoteDao
    abstract fun notificationDao(): NotificationDao
    abstract fun cardCommentDao(): CardCommentDao

    companion object {
        @Volatile
        private var INSTANCE: NeuroDatabase? = null

        fun getInstance(context: Context): NeuroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeuroDatabase::class.java,
                    "neuro_networks_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
