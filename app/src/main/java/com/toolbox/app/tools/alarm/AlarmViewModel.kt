package com.toolbox.app.tools.alarm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    init {
        viewModelScope.launch {
            UserPreferences.alarms(getApplication()).collect { _alarms.value = it }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            AlarmScheduler.rescheduleAll(getApplication(), UserPreferences.alarms(getApplication()).first())
        }
    }

    fun onAdd(
        hour: Int,
        minute: Int,
        label: String,
        repeatDays: Int,
        dateEpochDay: Long?,
        soundUri: String?,
    ) {
        mutate { addAlarm(it, hour, minute, label, repeatDays, dateEpochDay, soundUri) }
    }

    fun onUpdate(alarm: Alarm) = mutate { updateAlarm(it, alarm) }

    fun onToggle(id: Long) = mutate { toggleAlarm(it, id) }

    fun onDelete(id: Long) {
        AlarmScheduler.cancel(getApplication(), id)
        mutate { deleteAlarm(it, id) }
    }

    fun onSkipNext(id: Long) = mutate { skipNextAlarm(it, id) }

    private fun mutate(transform: (List<Alarm>) -> List<Alarm>) {
        viewModelScope.launch {
            val current = UserPreferences.alarms(getApplication()).first()
            val updated = transform(current)
            if (updated == current) return@launch
            _alarms.value = updated
            UserPreferences.setAlarms(getApplication(), updated)
            AlarmScheduler.rescheduleAll(getApplication(), updated)
        }
    }
}
