package com.manme.logging

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.util.Log
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AuthLogProvider: Content provider for authentication logging
 * - Manages authentication events
 * - Provides secure access to logs
 * - Supports querying and filtering
 */
class AuthLogProvider : ContentProvider() {

    companion object {
        private const val TAG = "AuthLogProvider"
        const val AUTHORITY = "com.manme.authlogs"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/logs")
    }

    private lateinit var database: AuthLogDatabase

    override fun onCreate(): Boolean {
        context?.let {
            database = Room.databaseBuilder(it, AuthLogDatabase::class.java, "auth_logs.db")
                .build()
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor? {
        Log.d(TAG, "Querying authentication logs")
        // TODO: Implement query logic
        return null
    }

    override fun getType(uri: Uri): String? = "vnd.android.cursor.dir/vnd.manme.authlogs"

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        Log.d(TAG, "Inserting authentication log")
        // TODO: Implement insert logic
        return null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?
    ): Int = 0
}

/**
 * Authentication log entity
 */
@Entity(tableName = "auth_logs")
data class AuthLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "action") val action: String,
    @ColumnInfo(name = "success") val success: Boolean,
    @ColumnInfo(name = "details") val details: String = "",
    @ColumnInfo(name = "device_id") val deviceId: String = "",
    @ColumnInfo(name = "ip_address") val ipAddress: String = ""
)

/**
 * DAO for authentication logs
 */
@Dao
interface AuthLogDao {
    @Insert
    suspend fun insert(log: AuthLogEntry): Long

    @Query("SELECT * FROM auth_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogs(limit: Int = 100): List<AuthLogEntry>

    @Query("SELECT * FROM auth_logs WHERE user_id = :userId ORDER BY timestamp DESC")
    suspend fun getLogsForUser(userId: String): List<AuthLogEntry>

    @Query("SELECT * FROM auth_logs WHERE timestamp BETWEEN :startTime AND :endTime")
    suspend fun getLogsByTimeRange(startTime: Long, endTime: Long): List<AuthLogEntry>

    @Delete
    suspend fun delete(log: AuthLogEntry)

    @Query("DELETE FROM auth_logs WHERE timestamp < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long)
}

/**
 * Database for authentication logs
 */
@Database(entities = [AuthLogEntry::class], version = 1, exportSchema = false)
abstract class AuthLogDatabase : RoomDatabase() {
    abstract fun authLogDao(): AuthLogDao
}

/**
 * Repository for managing authentication logs
 */
class AuthLogRepository(private val authLogDao: AuthLogDao) {

    companion object {
        private const val TAG = "AuthLogRepository"
    }

    suspend fun logAuthentication(
        userId: String,
        action: String,
        success: Boolean,
        details: String = ""
    ) = withContext(Dispatchers.IO) {
        val logEntry = AuthLogEntry(
            userId = userId,
            action = action,
            success = success,
            details = details,
            deviceId = android.os.Build.DEVICE,
            ipAddress = getDeviceIpAddress()
        )
        authLogDao.insert(logEntry)
        Log.d(TAG, "Logged authentication: $action for $userId - Success: $success")
    }

    suspend fun getRecentLogs(limit: Int = 100) = authLogDao.getRecentLogs(limit)

    suspend fun getLogsForUser(userId: String) = authLogDao.getLogsForUser(userId)

    suspend fun getLogsByTimeRange(startTime: Long, endTime: Long) =
        authLogDao.getLogsByTimeRange(startTime, endTime)

    suspend fun cleanupOldLogs(daysToKeep: Int = 30) {
        val cutoffTime = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)
        authLogDao.deleteOlderThan(cutoffTime)
        Log.d(TAG, "Cleaned up logs older than $daysToKeep days")
    }

    private fun getDeviceIpAddress(): String {
        return try {
            val hostname = java.net.InetAddress.getLocalHost()
            hostname.hostAddress ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting device IP address", e)
            ""
        }
    }
}
