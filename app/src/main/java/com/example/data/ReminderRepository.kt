package com.example.data

import kotlinx.coroutines.flow.Flow

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val healthLogDao: HealthLogDao
) {
    val allReminders: Flow<List<Reminder>> = reminderDao.getAllReminders()
    val allLogs: Flow<List<HealthLog>> = healthLogDao.getAllLogs()

    fun getLogsSince(sinceTimestamp: Long): Flow<List<HealthLog>> {
        return healthLogDao.getLogsSince(sinceTimestamp)
    }

    suspend fun insertReminder(reminder: Reminder) {
        reminderDao.insertReminder(reminder)
    }

    suspend fun updateReminder(reminder: Reminder) {
        reminderDao.updateReminder(reminder)
    }

    suspend fun deleteReminder(reminder: Reminder) {
        reminderDao.deleteReminder(reminder)
    }

    suspend fun deleteReminderById(id: Int) {
        reminderDao.deleteReminderById(id)
    }

    suspend fun insertLog(log: HealthLog) {
        healthLogDao.insertLog(log)
    }

    suspend fun deleteLog(log: HealthLog) {
        healthLogDao.deleteLog(log)
    }

    suspend fun deleteLogsSince(type: String, sinceTimestamp: Long) {
        healthLogDao.deleteLogsSince(type, sinceTimestamp)
    }
}
