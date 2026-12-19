package com.rote.app.ui.today

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rote.app.data.AppDatabase
import com.rote.app.data.Entry
import com.rote.app.data.EntryDao
import com.rote.app.data.SettingsStore
import com.rote.app.ui.theme.FontSizeLevel
import com.rote.app.ui.theme.ThemeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

data class EditorState(
    val date: LocalDate,
    val text: String,
    /** Bumped whenever [text] is replaced from storage (not by typing). */
    val revision: Int,
    val loaded: Boolean = false
)

class TodayViewModel(app: Application) : AndroidViewModel(app) {

    private val dao: EntryDao = AppDatabase.get(app).entryDao()
    private val settings = SettingsStore(app)

    /** Writes must survive leaving the screen, so they run on an app-lifetime scope. */
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _editor = MutableStateFlow(EditorState(LocalDate.now(), "", revision = 0, loaded = false))
    val editor: StateFlow<EditorState> = _editor.asStateFlow()

    var today by mutableStateOf(LocalDate.now())
        private set

    var datesWithContent by mutableStateOf<Set<String>>(emptySet())
        private set

    var theme by mutableStateOf<ThemeId?>(null)
        private set

    var fontSize by mutableStateOf<FontSizeLevel?>(null)
        private set

    private var dirty = false
    private var saveJob: Job? = null
    private var loadJob: Job? = null
    private var followingToday = true

    init {
        loadDate(LocalDate.now())

        viewModelScope.launch {
            val storedTheme = settings.themeFlow.first()
            val storedFontSize = settings.fontSizeFlow.first()
            theme = storedTheme
            fontSize = storedFontSize
        }
        viewModelScope.launch {
            dao.observeDatesWithContent().collect { dates ->
                datesWithContent = dates.toSet()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                checkRollover()
            }
        }
    }

    fun pickTheme(id: ThemeId) {
        if (theme == id) return
        theme = id // apply immediately; DataStore persists in the background
        viewModelScope.launch { settings.setTheme(id) }
    }

    /** Applies the chosen font size to the whole app (called only on 确定). */
    fun applyFontSize(level: FontSizeLevel) {
        if (fontSize == level) return
        fontSize = level
        viewModelScope.launch { settings.setFontSize(level) }
    }

    /** Called on every keystroke; persists 600 ms after typing pauses. */
    fun onContentChange(text: String) {
        if (text == _editor.value.text) return
        _editor.update { it.copy(text = text) }
        dirty = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            saveSnapshot()
        }
    }

    fun selectDate(date: LocalDate) {
        val now = LocalDate.now()
        today = now
        val current = _editor.value.date
        followingToday = (date == now)
        if (date == current) return
        flushNow()
        loadDate(date)
    }

    fun goToToday() = selectDate(LocalDate.now())

    /** Flush pending edits to disk right away (background, date switch, etc.). */
    fun flushNow() {
        saveSnapshot()
    }

    /** If we are on "today" and the calendar day changed, roll over to the new today. */
    fun checkRollover() {
        val now = LocalDate.now()
        if (now != today) today = now
        if (followingToday && _editor.value.date != now) {
            flushNow()
            loadDate(now)
        }
    }

    private fun loadDate(date: LocalDate) {
        loadJob?.cancel()
        dirty = false
        saveJob?.cancel()
        _editor.value = EditorState(
            date = date,
            text = "",
            revision = _editor.value.revision + 1,
            loaded = false
        )
        loadJob = viewModelScope.launch {
            val entry = dao.getByDate(date.toString())
            if (_editor.value.date == date && !dirty) {
                val text = entry?.content ?: ""
                _editor.update {
                    it.copy(
                        text = text,
                        revision = it.revision + 1,
                        loaded = true
                    )
                }
            }
        }
    }

    private fun saveSnapshot() {
        if (!dirty) return
        dirty = false
        saveJob?.cancel()
        saveJob = null
        val snapshot = _editor.value
        if (!snapshot.loaded && snapshot.text.isEmpty()) return
        val dateKey = snapshot.date.toString()
        val text = snapshot.text
        ioScope.launch { persist(dateKey, text) }
    }

    private suspend fun persist(dateKey: String, text: String) {
        if (text.isBlank()) {
            dao.deleteByDate(dateKey)
        } else {
            dao.upsert(Entry(dateKey, text, System.currentTimeMillis()))
        }
    }

    private companion object {
        const val AUTOSAVE_DELAY_MS = 600L
    }
}
