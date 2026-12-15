package com.example.appcalistenia.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appcalistenia.data.local.AppDatabase
import com.example.appcalistenia.data.repository.ParkRepository
import com.example.appcalistenia.model.Park
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).parkDao()
    private val repository = ParkRepository(dao)

    val currentUserEmail: String
        get() = FirebaseAuth.getInstance().currentUser?.email ?: "Usuario"

    val currentUserId: String?
        get() = FirebaseAuth.getInstance().currentUser?.uid

    val parks: StateFlow<List<Park>> = repository.parks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun canModify(park: Park): Boolean {
        val uid = currentUserId ?: return false
        return park.createdBy == uid
    }

    fun savePark(existingId: String?, name: String, city: String, description: String) {
        val uid = currentUserId ?: return
        if (name.isBlank() || city.isBlank()) return
        if (existingId != null) {
            val existing = parks.value.firstOrNull { it.id == existingId } ?: return
            if (existing.createdBy != uid) return
        }
        viewModelScope.launch {
            repository.savePark(existingId, name, city, description, uid)
        }
    }

    fun deletePark(parkId: String) {
        val park = parks.value.firstOrNull { it.id == parkId } ?: return
        if (!canModify(park)) return
        viewModelScope.launch {
            repository.deletePark(parkId)
        }
    }

    fun forceSync() {
        viewModelScope.launch {
            repository.syncPendingChanges()
        }
    }
}