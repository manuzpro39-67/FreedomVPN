package com.freedom.vpn.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "traffic_records")
data class TrafficRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val downloadBytes: Long = 0L,
    val uploadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)
