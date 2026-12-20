package com.xzonebd.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.xzonebd.app.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AccountStore(app)
    private val settings = SettingsStore(app)

    private val _accounts = MutableStateFlow(store.load())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _theme = MutableStateFlow(settings.themeMode)
    val themeMode: StateFlow<Int> = _theme.asStateFlow()

    fun get(id: String) = _accounts.value.firstOrNull { it.id == id }

    fun upsert(a: Account) {
        _accounts.update { list ->
            if (list.any { it.id == a.id }) list.map { if (it.id == a.id) a else it } else list + a
        }
        store.save(_accounts.value)
    }

    fun setStatus(id: String, status: Status) {
        get(id)?.let { upsert(it.copy(status = status)) }
    }

    fun delete(id: String) {
        _accounts.update { list -> list.filterNot { it.id == id } }
        store.save(_accounts.value)
    }

    fun clearAll() {
        _accounts.value = emptyList()
        store.save(emptyList())
    }

    fun setTheme(mode: Int) {
        settings.themeMode = mode
        _theme.value = mode
    }
}
