package com.freedom.vpn.data.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freedom.vpn.data.db.entities.TrafficRecord

@Dao
interface TrafficStatsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrafficRecord(record: TrafficRecord)

    @Query("SELECT * FROM traffic_records WHERE date = :date LIMIT 1")
    suspend fun getRecordByDate(date: String): TrafficRecord?

    @Query("SELECT * FROM traffic_records WHERE date = :date LIMIT 1")
    fun getRecordByDateLive(date: String): LiveData<TrafficRecord?>

    @Query("SELECT SUM(totalBytes) FROM traffic_records WHERE date = :date")
    suspend fun getTotalTrafficForDate(date: String): Long?

    @Query("SELECT SUM(totalBytes) FROM traffic_records WHERE date >= :startDate AND date <= :endDate")
    suspend fun getTotalTrafficForRange(startDate: String, endDate: String): Long?

    @Query("SELECT SUM(totalBytes) FROM traffic_records")
    suspend fun getTotalTrafficAllTime(): Long?

    @Query("SELECT * FROM traffic_records ORDER BY date DESC LIMIT :limit")
    fun getRecentRecords(limit: Int = 30): LiveData<List<TrafficRecord>>

    @Query("SELECT * FROM traffic_records WHERE date >= :startDate ORDER BY date ASC")
    fun getRecordsSince(startDate: String): LiveData<List<TrafficRecord>>

    @Query("UPDATE traffic_records SET downloadBytes = downloadBytes + :download, uploadBytes = uploadBytes + :upload, totalBytes = totalBytes + :total WHERE date = :date")
    suspend fun updateTrafficForDate(date: String, download: Long, upload: Long, total: Long)
}
