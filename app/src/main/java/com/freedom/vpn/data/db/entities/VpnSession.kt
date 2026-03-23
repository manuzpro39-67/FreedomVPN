package com.freedom.vpn.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_sessions")
data class VpnSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val serverName: String,
    val protocol: String,
    val startTime: Long,
    val endTime: Long = 0L,
    val durationSeconds: Long = 0L,
    val downloadBytes: Long = 0L,
    val uploadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val date: String
)
