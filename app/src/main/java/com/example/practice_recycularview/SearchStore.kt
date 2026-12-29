package com.example.practice_recycularview

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

class SearchStore(private val context: Context) {
    private val lastSearchKey = stringPreferencesKey("last_search")
    private val openCountKey = intPreferencesKey("open_count")
    val lastSearch: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[lastSearchKey] ?: ""
    }

    val openCount: Flow<Int> = context.dataStore.data.map{ prefs ->
        prefs[openCountKey] ?: 0
    }
    suspend fun save(text: String) {
        context.dataStore.edit { prefs ->
            prefs[lastSearchKey] = text
            Log.d("Store", "saving $text ")
        }
    }

    suspend fun countSave(text: Int){
        context.dataStore.edit{ prefs ->
            prefs[openCountKey] = text
        }
    }

}