package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyContactDao {
    @Query("SELECT * FROM family_contacts ORDER BY isPrimaryHelp DESC, createdAt ASC")
    fun getAllContacts(): Flow<List<FamilyContactEntity>>

    @Query("SELECT * FROM family_contacts ORDER BY isPrimaryHelp DESC, createdAt ASC")
    suspend fun getAllContactsOnce(): List<FamilyContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: FamilyContactEntity)

    @Update
    suspend fun updateContact(contact: FamilyContactEntity)

    @Delete
    suspend fun deleteContact(contact: FamilyContactEntity)
}

@Dao
interface RemoteSupportLogDao {
    @Query("SELECT * FROM remote_support_logs ORDER BY timestamp DESC LIMIT 20")
    fun getRecentLogs(): Flow<List<RemoteSupportLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RemoteSupportLogEntity)

    @Query("DELETE FROM remote_support_logs")
    suspend fun clearAllLogs()
}
