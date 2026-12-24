package com.example.practice_recycularview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class ContactsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<ContactsUiState>(ContactsUiState.Loading)
    val uiState: StateFlow<ContactsUiState> = _uiState
    init {
        loadContacts()
    }
    fun loadContacts() {
        viewModelScope.launch {
            _uiState.value = ContactsUiState.Loading
            try {
                val users = ApiClient.api.getUsers()
                val contacts = users.map {
                    Contact(
                        id = it.id,
                        name = it.name,
                        phone = it.phone,
                        email = "") }
                _uiState.value = ContactsUiState.Success(contacts)
            } catch (e: HttpException) {
                _uiState.value = ContactsUiState.Error("Server answered${e.code()}")
            } catch (e: IOException) {
                _uiState.value = ContactsUiState.Error("No connection. Check your internet.")
            }
        }
    }
    fun toggleFavorite(contact: Contact) {
        val state = _uiState.value
        if (state is ContactsUiState.Success) {
            _uiState.value = ContactsUiState.Success(
                state.contacts.map {
                    if (it.id == contact.id) it.copy(isFavorite =
                        !it.isFavorite) else it
                }
            )
        }
    }
}