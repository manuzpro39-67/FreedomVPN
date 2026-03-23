package com.freedom.vpn.data.repository

import androidx.lifecycle.LiveData
import com.freedom.vpn.data.db.SessionDao
import com.freedom.vpn.data.db.TrafficStatsDao
import com.freedom.vpn.data.db.entities.TrafficRecord
import com.freedom.vpn.data.db.entities.VpnSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TrafficRepository(
    private val trafficDao: TrafficStatsDao,
    private val sessionDao: SessionDao
) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayDate(): String = dateFormat.format(Date())

    fun weekAgoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -7)
        return dateFormat.format(cal.time)
    }

    suspend fun addTraffic(downloadBytes: Long, uploadBytes: Long) {
        val today = todayDate()
        val existing = trafficDao.getRecordByDate(today)
        if (existing != null) {
            trafficDao.updateTrafficForDate(today, downloadBytes, uploadBytes, downloadBytes + uploadBytes)
        } else {
            trafficDao.insertTrafficRecord(
                TrafficRecord(
                    date = today,
                    downloadBytes = downloadBytes,
                    uploadBytes = uploadBytes,
                    totalBytes = downloadBytes + uploadBytes
                )
            )
        }
    }

    suspend fun getTodayTraffic(): Long {
        return trafficDao.getTotalTrafficForDate(todayDate()) ?: 0L
    }

    suspend fun getWeekTraffic(): Long {
        return trafficDao.getTotalTrafficForRange(weekAgoDate(), todayDate()) ?: 0L
    }

    suspend fun getAllTimeTraffic(): Long {
        return trafficDao.getTotalTrafficAllTime() ?: 0L
    }

    fun getRecentRecords(limit: Int = 30): LiveData<List<TrafficRecord>> {
        return trafficDao.getRecentRecords(limit)
    }

    fun getRecordsForWeek(): LiveData<List<TrafficRecord>> {
        return trafficDao.getRecordsSince(weekAgoDate())
    }

    fun getTodayTrafficLive(): LiveData<TrafficRecord?> {
        return trafficDao.getRecordByDateLive(todayDate())
    }

    suspend fun startSession(serverName: String, protocol: String): Long {
        val session = VpnSession(
            serverName = serverName,
            protocol = protocol,
            startTime = System.currentTimeMillis(),
            date = todayDate()
        )
        return sessionDao.insertSession(session)
    }

    suspend fun endSession(
        sessionId: Long,
        downloadBytes: Long,
        uploadBytes: Long
    ) {
        val session = sessionDao.getSessionById(sessionId) ?: return
        val endTime = System.currentTimeMillis()
        val durationSeconds = (endTime - session.startTime) / 1000
        sessionDao.updateSession(
            session.copy(
                endTime = endTime,
                durationSeconds = durationSeconds,
                downloadBytes = downloadBytes,
                uploadBytes = uploadBytes,
                totalBytes = downloadBytes + uploadBytes
            )
        )
    }

    fun getAllSessions(): LiveData<List<VpnSession>> {
        return sessionDao.getAllSessions()
    }

    fun getSessionsSinceWeek(): LiveData<List<VpnSession>> {
        return sessionDao.getSessionsSince(weekAgoDate())
    }
}
