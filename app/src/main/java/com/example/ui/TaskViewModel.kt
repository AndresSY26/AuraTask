package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import com.example.data.Subtask
import com.example.worker.TaskScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class TaskViewModel(
    private val context: Context,
    private val repository: TaskRepository
) : ViewModel() {

    // Filter statuses: "TODAS", "PENDIENTES", "COMPLETADAS"
    val selectedStatusFilter = MutableStateFlow("TODAS")
    
    // Category filter: "TODAS" or specific e.g. "Personal", "Trabajo"
    val selectedCategoryFilter = MutableStateFlow("TODAS")
    
    // Sort parameter: "FECHA" (creation / due date), "PRIORIDAD"
    val selectedSortOrder = MutableStateFlow("FECHA")

    // Layout representation: true for card/tarjetas, false for list/listas
    val isCardLayout = MutableStateFlow(true)

    // Search query
    val searchQuery = MutableStateFlow("")

    // Task details being edited (if null, we're not editing)
    val editingTask = MutableStateFlow<TaskEntity?>(null)

    // Controlling Add Task Sheet/Dialog visibility
    val isAddTaskSheetOpen = MutableStateFlow(false)

    // Focus / Pomodoro Timer State
    val activeFocusTask = MutableStateFlow<TaskEntity?>(null)
    val focusTimeRemaining = MutableStateFlow(25 * 60) // 25 Min
    val focusIsRunning = MutableStateFlow(false)
    val focusIsWorkMode = MutableStateFlow(true) // true = WORK, false = BREAK
    val focusSessionCompletedCount = MutableStateFlow(0)

    // Time-based quick filters: "TODAS", "HOY", "VENCIDAS", "PROXIMOS_7", "SIN_FECHA"
    val selectedTimeFilter = MutableStateFlow("TODAS")

    // Clean collection of all tasks from repository
    val allTasksState = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    private val allTasks = allTasksState

    // Combine tasks with filter parameters to produce filtered list
    val filteredTasks: StateFlow<List<TaskEntity>> = combine(
        allTasks,
        selectedStatusFilter,
        selectedCategoryFilter,
        selectedSortOrder,
        searchQuery,
        selectedTimeFilter
    ) { array ->
        val tasks = array[0] as List<TaskEntity>
        val status = array[1] as String
        val category = array[2] as String
        val sortOrder = array[3] as String
        val query = array[4] as String
        val timeFilter = array[5] as String

        var list = tasks

        // 1. Search Query
        if (query.isNotEmpty()) {
            list = list.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true)
            }
        }

        // 2. Status Filter
        list = when (status) {
            "PENDIENTES" -> list.filter { !it.isCompleted }
            "COMPLETADAS" -> list.filter { it.isCompleted }
            else -> list
        }

        // 3. Category Filter
        if (category != "TODAS") {
            list = list.filter { it.category.equals(category, ignoreCase = true) }
        }

        // 4. Time Filter
        list = when (timeFilter) {
            "HOY" -> {
                list.filter { task ->
                    if (task.dueDate <= 0L) false
                    else {
                        val today = Calendar.getInstance()
                        val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                        today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                                today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
                    }
                }
            }
            "VENCIDAS" -> {
                list.filter { task ->
                    if (task.dueDate <= 0L || task.isCompleted) false
                    else {
                        val today = Calendar.getInstance()
                        val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                        check.before(today) && !(
                            today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                            today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)
                        )
                    }
                }
            }
            "PROXIMOS_7" -> {
                list.filter { task ->
                    if (task.dueDate <= 0L) false
                    else {
                        val today = Calendar.getInstance()
                        val check = Calendar.getInstance().apply { timeInMillis = task.dueDate }
                        val diffTime = task.dueDate - System.currentTimeMillis()
                        val sevenDaysMs = 7 * 24 * 60 * 60 * 1000L
                        (today.get(Calendar.YEAR) == check.get(Calendar.YEAR) &&
                                today.get(Calendar.DAY_OF_YEAR) == check.get(Calendar.DAY_OF_YEAR)) ||
                                (diffTime in 0L..sevenDaysMs)
                    }
                }
            }
            "SIN_FECHA" -> {
                list.filter { task ->
                    task.dueDate <= 0L
                }
            }
            else -> list
        }

        // 5. Sorting
        list = if (sortOrder == "PRIORIDAD") {
            list.sortedWith(compareBy<TaskEntity> { it.isCompleted }
                .thenBy {
                    // Sorting by ALTA -> MEDIA -> BAJA
                    when (it.priority) {
                        "ALTA" -> 0
                        "MEDIA" -> 1
                        "BAJA" -> 2
                        else -> 3
                    }
                }
                .thenByDescending { it.createdAt }
            )
        } else {
            // "FECHA" (sort by completion, then by due date or createdAt)
            list.sortedWith(compareBy<TaskEntity> { it.isCompleted }
                .thenBy { if (it.dueDate <= 0L) Long.MAX_VALUE else it.dueDate }
                .thenByDescending { it.createdAt }
            )
        }

        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Completion Stats (Total, Completed, Percentage)
    val taskStats: StateFlow<TaskStats> = allTasks.combine(selectedCategoryFilter) { tasks, category ->
        val filteredList = if (category == "TODAS") {
            tasks
        } else {
            tasks.filter { it.category.equals(category, ignoreCase = true) }
        }
        val total = filteredList.size
        val completed = filteredList.count { it.isCompleted }
        val percentage = if (total > 0) (completed.toFloat() / total * 100).toInt() else 0
        TaskStats(total, completed, percentage)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskStats(0, 0, 0)
    )

    // CRUD operations
    fun addTask(
        title: String,
        description: String,
        category: String,
        priority: String,
        dueDate: Long,
        dueTime: String,
        reminderOffsetMinutes: Int = 0,
        subtasks: List<Subtask> = emptyList(),
        isRecurring: Boolean = false,
        recurrencePattern: String = "DAILY"
    ) {
        viewModelScope.launch {
            val task = TaskEntity(
                title = title,
                description = description,
                category = category,
                priority = priority,
                dueDate = dueDate,
                dueTime = dueTime,
                isCompleted = false,
                reminderOffsetMinutes = reminderOffsetMinutes,
                subtasks = subtasks,
                isRecurring = isRecurring,
                recurrencePattern = recurrencePattern
            )
            val newId = repository.insert(task)
            TaskScheduler.scheduleTaskReminder(context, task.copy(id = newId.toInt()))
        }
    }

    fun toggleSubtask(task: TaskEntity, subtaskId: String) {
        viewModelScope.launch {
            val updatedSubtasks = task.subtasks.map { subtask ->
                if (subtask.id == subtaskId) {
                    subtask.copy(isCompleted = !subtask.isCompleted)
                } else {
                    subtask
                }
            }
            val updatedTask = task.copy(subtasks = updatedSubtasks)
            updateTask(updatedTask)
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.update(task)
            TaskScheduler.scheduleTaskReminder(context, task)
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val nextCompletion = !task.isCompleted
            if (task.isRecurring && nextCompletion) {
                // 1. Clone the current task as a completed, non-recurring instance
                val completedTime = maxOf(System.currentTimeMillis(), task.dueDate)
                val completedInstance = task.copy(
                    id = 0, // Auto-generated
                    isCompleted = true,
                    isRecurring = false,
                    dueDate = completedTime
                )
                repository.insert(completedInstance)

                // 2. Reschedule the original recurring task to the next period
                val nextDueDate = calculateNextDueDate(task.dueDate, task.recurrencePattern)
                val updatedOriginal = task.copy(
                    isCompleted = false,
                    dueDate = nextDueDate,
                    subtasks = task.subtasks.map { it.copy(isCompleted = false) }
                )
                repository.update(updatedOriginal)

                // 3. Schedule task reminder for the upcoming occurrence
                TaskScheduler.scheduleTaskReminder(context, updatedOriginal)
            } else {
                repository.updateCompletion(task.id, nextCompletion)
                if (nextCompletion) {
                    TaskScheduler.cancelTaskReminder(context, task.id)
                } else {
                    TaskScheduler.scheduleTaskReminder(context, task.copy(isCompleted = false))
                }
            }
        }
    }

    private fun calculateNextDueDate(currentDueDate: Long, pattern: String): Long {
        val cal = Calendar.getInstance()
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val baseTime = if (currentDueDate < todayStart) todayStart else currentDueDate
        cal.timeInMillis = baseTime

        when (pattern) {
            "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "MONTHLY" -> cal.add(Calendar.MONTH, 1)
            else -> cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private var timerJob: kotlinx.coroutines.Job? = null

    fun startFocusSession(task: TaskEntity) {
        timerJob?.cancel()
        activeFocusTask.value = task
        focusTimeRemaining.value = 25 * 60 // 25 Min
        focusIsRunning.value = true
        focusIsWorkMode.value = true
        startTimerCountdown()
    }

    fun resumeFocusSession() {
        focusIsRunning.value = true
        startTimerCountdown()
    }

    fun pauseFocusSession() {
        focusIsRunning.value = false
        timerJob?.cancel()
    }

    fun resetFocusSession() {
        focusIsRunning.value = false
        timerJob?.cancel()
        focusTimeRemaining.value = if (focusIsWorkMode.value) 25 * 60 else 5 * 60
    }

    fun stopFocusSession() {
        focusIsRunning.value = false
        timerJob?.cancel()
        activeFocusTask.value = null
    }

    fun switchFocusMode() {
        val nextWorkMode = !focusIsWorkMode.value
        focusIsWorkMode.value = nextWorkMode
        focusTimeRemaining.value = if (nextWorkMode) 25 * 60 else 5 * 60
        focusIsRunning.value = false
        timerJob?.cancel()
    }

    private fun startTimerCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (focusTimeRemaining.value > 0) {
                kotlinx.coroutines.delay(1000)
                focusTimeRemaining.value = focusTimeRemaining.value - 1
            }
            // Timer complete!
            focusIsRunning.value = false
            if (focusIsWorkMode.value) {
                focusSessionCompletedCount.value = focusSessionCompletedCount.value + 1
                focusIsWorkMode.value = false
                focusTimeRemaining.value = 5 * 60 // Break
            } else {
                focusIsWorkMode.value = true
                focusTimeRemaining.value = 25 * 60 // Work
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.delete(task)
            TaskScheduler.cancelTaskReminder(context, task.id)
        }
    }

    fun setEditingTask(task: TaskEntity?) {
        editingTask.value = task
    }

    fun setAddTaskSheetOpen(isOpen: Boolean) {
        isAddTaskSheetOpen.value = isOpen
    }

    fun quickAddTodayTask(title: String, category: String = "Personal", priority: String = "MEDIA") {
        if (title.isBlank()) return
        viewModelScope.launch {
            val task = TaskEntity(
                title = title,
                description = "",
                category = category,
                priority = priority,
                dueDate = System.currentTimeMillis(),
                dueTime = "",
                isCompleted = false
            )
            val newId = repository.insert(task)
            TaskScheduler.scheduleTaskReminder(context, task.copy(id = newId.toInt()))
        }
    }

    fun restoreBackup(backupData: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val tasks = com.example.utils.BackupManager.parseBackupString(backupData)
                if (tasks == null) {
                    onError("El archivo de copia de seguridad no se pudo desencriptar o tiene un formato incorrecto.")
                    return@launch
                }
                
                // Cancel existing reminders
                allTasksState.value.forEach { task ->
                    TaskScheduler.cancelTaskReminder(context, task.id)
                }
                
                // Clear the database and insert restoration tasks
                repository.deleteAll()
                repository.insertAll(tasks)
                
                // Re-schedule notifications for the new tasks
                tasks.forEach { task ->
                    if (!task.isCompleted && task.dueDate > 0L) {
                        try {
                            TaskScheduler.scheduleTaskReminder(context, task)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                onError("Error al restaurar la copia de seguridad: ${e.localizedMessage}")
            }
        }
    }
}

data class TaskStats(
    val total: Int,
    val completed: Int,
    val percentage: Int
)

class TaskViewModelFactory(
    private val context: Context,
    private val repository: TaskRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(context, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
