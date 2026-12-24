package com.example.practice_recycularview

sealed interface ContactsUiState {
    data object Loading : ContactsUiState
    data class Success(val contacts: List<Contact>) : ContactsUiState
    data class Error(val message: String) : ContactsUiState
}