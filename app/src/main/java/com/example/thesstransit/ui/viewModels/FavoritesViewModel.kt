package com.example.thesstransit.ui.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.thesstransit.ui.data.RoutePreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val prefs = RoutePreferences(application)

    val favorites = prefs.favoriteRoutes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val favoriteGroups = prefs.favoriteGroups.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    fun toggleFavorite(routeId: String) {
        viewModelScope.launch {
            prefs.toggleFavorite(routeId)
        }
    }

    fun isFavorite(routeId: String, favoriteSet: Set<String>): Boolean {
        val normalized = normalizeRouteId(routeId)
        return favoriteSet.any { normalizeRouteId(it) == normalized }
    }

    fun toggleFavoriteGroup(groupId: String) {
        viewModelScope.launch {
            prefs.toggleFavoriteGroup(groupId)
        }
    }

    companion object {
        fun normalizeRouteId(id: String): String {
            return id.split("_").firstOrNull()?.ifEmpty { id } ?: id
        }
    }
}
