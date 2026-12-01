package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "remote_support_logs")
data class RemoteSupportLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val connectionCode: String,
    val status: String,
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis()
)
