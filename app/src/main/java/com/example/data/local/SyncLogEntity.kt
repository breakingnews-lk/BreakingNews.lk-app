package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val trigger: String,
    val success: Boolean,
    val itemsFetched: Int,
    val newItemsAdded: Int,
    val sourceUsed: String,
    val message: String
)
