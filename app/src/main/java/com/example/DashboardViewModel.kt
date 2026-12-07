package com.example

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class ErpConnectionState(val label: String) {
  CONNECTED("Connected"),
  SYNCING("Syncing..."),
  LOGIN_REQUIRED("Login Required")
}

data class ErpStatusUiState(
  val state: ErpConnectionState,
  val lastSyncedTime: String,
  val isMonitoringInBackground: Boolean
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
  private val storage = AttendanceStorage(application)

  private val _savedData = MutableStateFlow<SavedAttendanceData?>(storage.getSavedAttendance())
  val savedData: StateFlow<SavedAttendanceData?> = _savedData.asStateFlow()

  private val _recentChanges = MutableStateFlow<List<AttendanceActivityEvent>>(storage.getActivityEvents())
  val recentChanges: StateFlow<List<AttendanceActivityEvent>> = _recentChanges.asStateFlow()

  private val _targetAttendance = MutableStateFlow(storage.getTargetAttendance())
  val targetAttendance: StateFlow<Int> = _targetAttendance.asStateFlow()

  private val _studentProfile = MutableStateFlow(storage.getStudentProfile())
  val studentProfile: StateFlow<StudentProfile> = _studentProfile.asStateFlow()

  private val _studentName = MutableStateFlow(storage.getStudentName())
  val studentName: StateFlow<String> = _studentName.asStateFlow()

  private val _studentRoll = MutableStateFlow(storage.getStudentRoll())
  val studentRoll: StateFlow<String> = _studentRoll.asStateFlow()

  private val _avatarIndex = MutableStateFlow(storage.getAvatarIndex())
  val avatarIndex: StateFlow<Int> = _avatarIndex.asStateFlow()

  private val _isDarkMode = MutableStateFlow(storage.isDarkMode())
  val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

  private val _isSessionValid = MutableStateFlow(storage.isErpSessionValid())

  private val preferenceChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
    when (key) {
      AttendanceStorage.KEY_ATTENDANCE_JSON -> {
        _savedData.value = storage.getSavedAttendance()
        _recentChanges.value = storage.getActivityEvents()
      }
      AttendanceStorage.KEY_ACTIVITY_EVENTS -> {
        _recentChanges.value = storage.getActivityEvents()
      }
      AttendanceStorage.KEY_ERP_SESSION_VALID -> {
        _isSessionValid.value = storage.isErpSessionValid()
      }
      AttendanceStorage.KEY_STUDENT_PROFILE -> {
        val profile = storage.getStudentProfile()
        _studentProfile.value = profile
        _studentName.value = profile.name
        _studentRoll.value = profile.rollNumber
      }
    }
  }

  init {
    storage.registerPreferenceChangeListener(preferenceChangeListener)
  }

  val erpStatus: StateFlow<ErpStatusUiState> = combine(
    AttendanceForegroundService.isRunningFlow,
    AttendanceForegroundService.isSyncingFlow,
    _isSessionValid,
    _savedData
  ) { isServiceRunning, isSyncing, isSessionValid, data ->
    buildErpStatusUiState(
      isServiceRunning = isServiceRunning,
      isSyncing = isSyncing,
      isSessionValid = isSessionValid,
      lastSyncedMs = data?.lastSynced ?: 0L
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = buildErpStatusUiState(
      isServiceRunning = AttendanceForegroundService.isRunningFlow.value,
      isSyncing = AttendanceForegroundService.isSyncingFlow.value,
      isSessionValid = _isSessionValid.value,
      lastSyncedMs = _savedData.value?.lastSynced ?: 0L
    )
  )

  private fun buildErpStatusUiState(
    isServiceRunning: Boolean,
    isSyncing: Boolean,
    isSessionValid: Boolean,
    lastSyncedMs: Long
  ): ErpStatusUiState {
    val connectionState = when {
      isSyncing -> ErpConnectionState.SYNCING
      isServiceRunning && isSessionValid -> ErpConnectionState.CONNECTED
      else -> ErpConnectionState.LOGIN_REQUIRED
    }
    return ErpStatusUiState(
      state = connectionState,
      lastSyncedTime = storage.formatSyncTime(lastSyncedMs),
      isMonitoringInBackground = isServiceRunning && isSessionValid
    )
  }

  override fun onCleared() {
    storage.unregisterPreferenceChangeListener(preferenceChangeListener)
    super.onCleared()
  }

  fun refresh() {
    _savedData.value = storage.getSavedAttendance()
    _recentChanges.value = storage.getActivityEvents()
    _targetAttendance.value = storage.getTargetAttendance()
    val profile = storage.getStudentProfile()
    _studentProfile.value = profile
    _studentName.value = profile.name
    _studentRoll.value = profile.rollNumber
    _avatarIndex.value = storage.getAvatarIndex()
    _isDarkMode.value = storage.isDarkMode()
    _isSessionValid.value = storage.isErpSessionValid()
  }

  fun updateAvatar(avatar: Int) {
    storage.saveAvatarIndex(avatar)
    _avatarIndex.value = storage.getAvatarIndex()
  }

  fun toggleDarkMode(enabled: Boolean) {
    storage.saveDarkMode(enabled)
    _isDarkMode.value = enabled
  }

  fun updateTargetAttendance(target: Int) {
    val clamped = target.coerceIn(50, 95)
    storage.saveTargetAttendance(clamped)
    _targetAttendance.value = clamped
  }

  fun getLastSyncedFormatted(): String {
    val data = _savedData.value ?: return "Never synced"
    return storage.formatRelativeTime(data.lastSynced)
  }

  fun getThirtyDayTrend(): List<TrendDataPoint> {
    return storage.getThirtyDayTrend(_savedData.value)
  }

  val lowAttendanceCount: Int
    get() {
      val data = _savedData.value ?: return 0
      val target = _targetAttendance.value
      return data.subjects.count { it.percent < target }
    }
}
