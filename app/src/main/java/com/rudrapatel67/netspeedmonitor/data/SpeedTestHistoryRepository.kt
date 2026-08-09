package com.rudrapatel67.netspeedmonitor.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SpeedTestHistoryRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    private val _records = MutableStateFlow<List<SpeedTestRecord>>(loadRecords())
    val records: StateFlow<List<SpeedTestRecord>> = _records.asStateFlow()

    private fun loadRecords(): List<SpeedTestRecord> {
        val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<SpeedTestRecord>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addRecord(record: SpeedTestRecord) {
        val updated = (_records.value + record)
            .takeLast(MAX_RECORDS)
        persist(updated)
        _records.value = updated
    }

    fun clearAll() {
        persist(emptyList())
        _records.value = emptyList()
    }

    private fun persist(list: List<SpeedTestRecord>) {
        prefs.edit().putString(KEY_RECORDS, json.encodeToString(list)).apply()
    }

    companion object {
        private const val PREFS_NAME = "netspeed_history"
        private const val KEY_RECORDS = "speed_test_records"
        private const val MAX_RECORDS = 50

        @Volatile
        private var INSTANCE: SpeedTestHistoryRepository? = null

        fun getInstance(context: Context): SpeedTestHistoryRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SpeedTestHistoryRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
