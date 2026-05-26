package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity

class TaskNotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getInt("task_id", -1)
        val taskTitle = inputData.getString("task_title") ?: "Tarea pendiente"
        val taskDesc = inputData.getString("task_desc") ?: ""
        val reminderOffset = inputData.getInt("reminder_offset", 0)

        if (taskId == -1) {
            return Result.failure()
        }

        showNotification(taskId, taskTitle, taskDesc, reminderOffset)
        return Result.success()
    }

    private fun showNotification(taskId: Int, title: String, content: String, reminderOffset: Int) {
        val channelId = "task_reminders_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create channel for API 26+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Recordatorios de Tareas"
            val descriptionText = "Notificaciones para alertar sobre tareas que están por vencer"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap action to open MainActivity
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleText = when (reminderOffset) {
            0 -> "¡Es hora de tu tarea! ⏰"
            5 -> "¡Tarea vence en 5 minutos! ⏰"
            10 -> "¡Tarea vence en 10 minutos! ⏰"
            30 -> "¡Tarea vence en 30 minutos! ⏰"
            60 -> "¡Tarea vence en 1 hora! ⏰"
            120 -> "¡Tarea vence en 2 horas! ⏰"
            1440 -> "¡Tarea vence mañana! ⏰"
            else -> "¡Tu tarea vence pronto! ⏰"
        }

        // Notification builder using built-in system drawable to ensure it always builds
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title\n$content".trim()))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        notificationManager.notify(taskId, builder.build())
    }
}
