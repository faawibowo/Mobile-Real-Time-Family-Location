package com.yourapp.nimons360.ui.families

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiClient
import com.yourapp.nimons360.data.local.AppDatabase
import com.yourapp.nimons360.data.local.PinnedFamily
import com.yourapp.nimons360.data.model.FamilyBasic
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.launch

class FamiliesViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application)
    private val apiService = ApiClient.getApiService(tokenManager)
    private val pinnedDao = AppDatabase.getDatabase(application).pinnedFamilyDao()

    val isLoading = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>(null)

    // Raw data
    private var allFamiliesRaw: List<FamilyBasic> = emptyList()
    private var myFamilyIdsRaw: Set<Int> = emptySet()
    private var pinnedIdsRaw: Set<Int> = emptySet()

    // Computed display lists (Fragment observe ini)
    val pinnedItems = MutableLiveData<List<FamilyDisplayItem>>(emptyList())
    val unpinnedItems = MutableLiveData<List<FamilyDisplayItem>>(emptyList())

    enum class Filter { ALL, MY_FAMILIES }
    private var currentFilter = Filter.ALL
    private var currentQuery = ""

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            try {
                // Load semua families
                val allResp = apiService.getAllFamilies()
                if (allResp.isSuccessful) {
                    allFamiliesRaw = allResp.body()?.data ?: emptyList()
                } else {
                    errorMessage.value = "Gagal memuat (${allResp.code()})"
                }

                // Load my families untuk filter
                val myResp = apiService.getMyFamilies()
                if (myResp.isSuccessful) {
                    myFamilyIdsRaw = myResp.body()?.data?.map { it.id }?.toSet() ?: emptySet()
                }

                // Load pinned dari Room
                refreshPinned()
                recompute()

            } catch (e: Exception) {
                errorMessage.value = "Koneksi gagal: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }

    fun togglePin(item: FamilyDisplayItem) {
        viewModelScope.launch {
            val family = item.family
            if (item.isPinned) {
                pinnedDao.unpinFamily(PinnedFamily(family.id, family.name, family.iconUrl))
            } else {
                pinnedDao.pinFamily(PinnedFamily(family.id, family.name, family.iconUrl))
            }
            refreshPinned()
            recompute()
        }
    }

    fun setFilter(filter: Filter) {
        currentFilter = filter
        recompute()
    }

    fun setSearchQuery(query: String) {
        currentQuery = query.trim().lowercase()
        recompute()
    }

    private suspend fun refreshPinned() {
        pinnedIdsRaw = pinnedDao.getAllPinnedFamilies().map { it.id }.toSet()
    }

    private fun recompute() {
        // Filter berdasarkan tab
        val pool = when (currentFilter) {
            Filter.ALL -> allFamiliesRaw
            Filter.MY_FAMILIES -> allFamiliesRaw.filter { it.id in myFamilyIdsRaw }
        }

        // Terapkan search
        val filtered = if (currentQuery.isEmpty()) pool
        else pool.filter { it.name.lowercase().contains(currentQuery) }

        // Split pinned / unpinned
        pinnedItems.value = filtered
            .filter { it.id in pinnedIdsRaw }
            .map { FamilyDisplayItem(it, isPinned = true) }

        unpinnedItems.value = filtered
            .filter { it.id !in pinnedIdsRaw }
            .map { FamilyDisplayItem(it, isPinned = false) }
    }
}