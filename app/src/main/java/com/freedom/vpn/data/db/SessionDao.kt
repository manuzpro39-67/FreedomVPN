package com.freedom.vpn.data.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.freedom.vpn.data.db.entities.VpnSession

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(session: VpnSession): Long

    @Update
    suspend fun updateSession(session: VpnSession)

    @Query("SELECT * FROM vpn_sessions ORDER BY startTime DESC")
    fun getAllSessions(): LiveData<List<VpnSession>>

    @Query("SELECT * FROM vpn_sessions WHERE date = :date ORDER BY startTime DESC")
    fun getSessionsByDate(date: String): LiveData<List<VpnSession>>

    @Query("SELECT * FROM vpn_sessions WHERE date >= :startDate ORDER BY startTime DESC")
    fun getSessionsSince(startDate: String): LiveData<List<VpnSession>>

    @Query("SELECT * FROM vpn_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): VpnSession?

    @Query("SELECT SUM(totalBytes) FROM vpn_sessions WHERE date = :date")
    suspend fun getTotalTrafficForDate(date: String): Long?

    @Query("SELECT COUNT(*) FROM vpn_sessions")
    fun getSessionCount(): LiveData<Int>
}
