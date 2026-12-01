package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_contacts")
data class FamilyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val relationship: String,
    val phoneNumber: String,
    val isPrimaryHelp: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
