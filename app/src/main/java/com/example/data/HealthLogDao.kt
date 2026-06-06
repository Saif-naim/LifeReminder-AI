package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthLogDao {
    @Query("SELECT * FROM health_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<HealthLog>>

    @Query("SELECT * FROM health_logs WHERE timestamp >= :sinceTimestamp ORDER BY timestamp DESC")
    fun getLogsSince(sinceTimestamp: Long): Flow<List<HealthLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HealthLog)

    @Delete
    suspend fun deleteLog(log: HealthLog)

    @Query("DELETE FROM health_logs WHERE type = :type AND timestamp >= :sinceTimestamp")
    suspend fun deleteLogsSince(type: String, sinceTimestamp: Long)
}
