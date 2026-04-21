package com.jhss9747.vibranthabits

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jhss9747.vibranthabits.data.AppSettings
import com.jhss9747.vibranthabits.data.HabitDao
import com.jhss9747.vibranthabits.data.Task
import com.jhss9747.vibranthabits.widget.HabitWidget
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.jhss9747.vibranthabits.data.UserStats
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import java.util.Date
import java.util.concurrent.TimeUnit

class HabitViewModel(private val dao: HabitDao, private val context: Context) : ViewModel() {

    val tasks: StateFlow<List<Task>> = dao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = dao.getSettings()
        .map { it ?: AppSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val userStats: StateFlow<UserStats> = dao.getUserStats()
        .map { 
            val stats = it ?: UserStats()
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            
            val lastDate = stats.lastCompletedDate ?: 0L
            // 어제까지 완료하지 않았다면 스트릭을 0으로 표시 (단, 오늘 이미 완료한 경우는 제외)
            if (lastDate != 0L && lastDate < today && TimeUnit.MILLISECONDS.toDays(today - lastDate) > 1) {
                stats.copy(currentStreak = 0)
            } else {
                stats
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserStats())

    private fun updateWidget() {
        viewModelScope.launch {
            HabitWidget().updateAll(context)
        }
    }

    private fun checkAndUpdateStreak() {
        viewModelScope.launch {
            val currentTasks = tasks.value
            val currentSettings = settings.value
            val stats = userStats.value
            
            val unfinishedImportant = currentTasks.count { it.isImportant && !it.isCompleted }
            val completedCount = currentTasks.count { it.isCompleted }
            // 총 할 일이 0개면 완료로 간주하지 않음
            val isDone = currentTasks.isNotEmpty() && unfinishedImportant == 0 && completedCount >= currentSettings.completionThreshold

            if (isDone) {
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val lastDate = stats.lastCompletedDate ?: 0L
                
                if (lastDate < today) {
                    val diff = today - lastDate
                    val days = TimeUnit.MILLISECONDS.toDays(diff)
                    
                    val newStreak = if (lastDate == 0L || days == 1L) {
                        stats.currentStreak + 1
                    } else if (days > 1L) {
                        1
                    } else {
                        stats.currentStreak // 이미 오늘 업데이트 됨
                    }
                    
                    if (newStreak != stats.currentStreak || lastDate != today) {
                        dao.updateStats(stats.copy(currentStreak = newStreak, lastCompletedDate = today))
                    }
                }
            } else {
                // 오늘 목표를 아직 달성하지 못했거나, 달성 상태에서 해제된 경우
                // 스트릭은 줄이지 않고 유지하되, 날짜만 체크 (오늘 완료를 취소한 경우 대비)
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                
                if (stats.lastCompletedDate == today) {
                    // 오늘 완료했다가 취소한 경우 스트릭 1 감소
                    dao.updateStats(stats.copy(
                        currentStreak = (stats.currentStreak - 1).coerceAtLeast(0),
                        lastCompletedDate = null // 어제 날짜로 돌리기엔 복잡하므로 null 처리하여 내일 다시 시작하게 함
                    ))
                }
            }
        }
    }

    fun addTask(title: String, isImportant: Boolean) {
        viewModelScope.launch {
            dao.insertTask(Task(title = title, isImportant = isImportant))
            updateWidget()
            checkAndUpdateStreak()
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            dao.updateTask(task.copy(isCompleted = !task.isCompleted))
            updateWidget()
            checkAndUpdateStreak()
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            dao.updateTask(task)
            updateWidget()
            checkAndUpdateStreak()
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            dao.deleteTaskById(taskId)
            updateWidget()
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            dao.updateSettings(newSettings)
            updateWidget()
        }
    }
}
