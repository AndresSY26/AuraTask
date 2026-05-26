package com.example.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.TaskEntity
import java.util.Calendar
import java.util.concurrent.TimeUnit

object TaskScheduler {

    fun scheduleTaskReminder(context: Context, task: TaskEntity) {
        if (task.isCompleted || task.dueDate <= 0L) {
            cancelTaskReminder(context, task.id)
            return
        }

        val baseTimeMs = calculateTaskDueTimeMs(task.dueDate, task.dueTime)
        val targetTimeMs = baseTimeMs - (task.reminderOffsetMinutes * 60 * 1000L)
        val delayMs = targetTimeMs - System.currentTimeMillis()

        try {
            // Only schedule if the due time is in the future
            if (delayMs > 0) {
                val workManager = WorkManager.getInstance(context)
                val workData = Data.Builder()
                    .putInt("task_id", task.id)
                    .putString("task_title", task.title)
                    .putString("task_desc", task.description)
                    .putInt("reminder_offset", task.reminderOffsetMinutes)
                    .build()

                val workRequest = OneTimeWorkRequestBuilder<TaskNotificationWorker>()
                    .setInputData(workData)
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .addTag("task_${task.id}")
                    .build()

                // We use Unique Work so rescheduling a task replaces the previous reminder
                workManager.enqueueUniqueWork(
                    "task_reminder_${task.id}",
                    ExistingWorkPolicy.REPLACE,
                    workRequest
                )
            } else {
                // The scheduled reminder time is in the past, but the task is not completed yet.
                // Trigger an immediate notification (delay = 0) so the user gets notified right away.
                val workManager = WorkManager.getInstance(context)
                val workData = Data.Builder()
                    .putInt("task_id", task.id)
                    .putString("task_title", task.title)
                    .putString("task_desc", task.description)
                    .putInt("reminder_offset", task.reminderOffsetMinutes)
                    .build()

                val workRequest = OneTimeWorkRequestBuilder<TaskNotificationWorker>()
                    .setInputData(workData)
                    .addTag("task_${task.id}")
                    .build()

                workManager.enqueueUniqueWork(
                    "task_reminder_${task.id}",
                    ExistingWorkPolicy.REPLACE,
                    workRequest
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("TaskScheduler", "Error scheduling WorkManager task reminder", e)
        }
    }

    fun cancelTaskReminder(context: Context, taskId: Int) {
        try {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork("task_reminder_$taskId")
            workManager.cancelAllWorkByTag("task_$taskId")
        } catch (e: Exception) {
            android.util.Log.e("TaskScheduler", "Error canceling WorkManager task reminder", e)
        }
    }

    private fun calculateTaskDueTimeMs(dueDate: Long, dueTime: String): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dueDate
        }
        if (dueTime.isNotBlank()) {
            val parts = dueTime.split(":")
            if (parts.size == 2) {
                val hours = parts[0].toIntOrNull() ?: 12
                val minutes = parts[1].toIntOrNull() ?: 0
                calendar.set(Calendar.HOUR_OF_DAY, hours)
                calendar.set(Calendar.MINUTE, minutes)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
        } else {
            // Default reminder at 9:00 AM on the due date
            calendar.set(Calendar.HOUR_OF_DAY, 9)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
}
