package com.example.practice_recycularview

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

class ContactsViewModel(application: Application) : AndroidViewModel(application) {

    private val favoriteDao = AppDatabase.get(application).favoriteDao()
    private val _uiState = MutableStateFlow<ContactsUiState>(ContactsUiState.Loading)
    val uiState: StateFlow<ContactsUiState> = _uiState

    private val _favoriteCount = MutableStateFlow(0)
    val favoriteCount = _favoriteCount

    var isSorted = false

    private var allContacts: List<Contact> = emptyList()
    private var searchJob: Job? = null
    private var query = ""

    init {
        loadContacts()
    }

    fun loadContacts() {
        viewModelScope.launch {
            _uiState.value = ContactsUiState.Loading
            try {
                val users = ApiClient.api.getUsers()
                val starredIds = favoriteDao.getAllIds()
                val contacts = users.map {
                    Contact(
                        id = it.id,
                        name = it.name,
                        phone = it.phone,
                        email = "",
                        isFavorite = it.id in starredIds
                    )
                }
                allContacts = contacts
                _uiState.value = ContactsUiState.Success(filtered())
            } catch (e: HttpException) {
                _uiState.value = ContactsUiState.Error("Server answered${e.code()}")
            } catch (e: IOException) {
                _uiState.value = ContactsUiState.Error("No connection. Check your internet.")
            }
        }
    }

    fun loadFavouriteCount() {
        viewModelScope.launch {
            val count = favoriteDao.count()
            _favoriteCount.value = count
        }
    }

    fun search(newQuery: String) {
        query = newQuery
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (_uiState.value is ContactsUiState.Success) {
                _uiState.value = ContactsUiState.Success(filtered())
            }
        }
    }

    fun toggleFavorite(contact: Contact) {
        viewModelScope.launch {
            val starred = !contact.isFavorite
            if (starred) {
                favoriteDao.add(
                    FavoriteEntity(
                        contactId = contact.id,
                        starredAt = System.currentTimeMillis()
                    )
                )
            } else {
                favoriteDao.remove(
                    FavoriteEntity(
                        contactId = contact.id,
                        starredAt = System.currentTimeMillis()
                    )
                )
            }
            favoriteDao.count().let {
                _favoriteCount.value = it
            }
            allContacts = allContacts.map {
                if (it.id == contact.id) it.copy(isFavorite = starred)
                else it
            }
            _uiState.value = ContactsUiState.Success(filtered())
        }
    }

    fun sortByName() {
        val state = _uiState.value
        if (state is ContactsUiState.Success) {
            isSorted = !isSorted
            val updatedList = if (isSorted) {
                state.contacts.sortedBy { it.name.lowercase() }
            } else {
                allContacts
            }
            _uiState.value = ContactsUiState.Success(updatedList)
        }
    }

    private fun filtered(): List<Contact> =
        allContacts.filter { it.name.contains(query, ignoreCase = true) }
}