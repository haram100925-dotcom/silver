package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FamilyContactEntity::class, RemoteSupportLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SeniorAppDatabase : RoomDatabase() {
    abstract fun familyContactDao(): FamilyContactDao
    abstract fun remoteSupportLogDao(): RemoteSupportLogDao

    companion object {
        @Volatile
        private var INSTANCE: SeniorAppDatabase? = null

        fun getInstance(context: Context): SeniorAppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeniorAppDatabase::class.java,
                    "senior_helper_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
