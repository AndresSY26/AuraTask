package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Subtask(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false
)

class TaskConverters {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val subtaskListType = Types.newParameterizedType(List::class.java, Subtask::class.java)
    private val subtaskAdapter = moshi.adapter<List<Subtask>>(subtaskListType)

    @TypeConverter
    fun fromSubtaskList(subtasks: List<Subtask>?): String {
        return subtaskAdapter.toJson(subtasks ?: emptyList())
    }

    @TypeConverter
    fun toSubtaskList(subtasksJson: String?): List<Subtask> {
        if (subtasksJson.isNullOrBlank()) return emptyList()
        return subtaskAdapter.fromJson(subtasksJson) ?: emptyList()
    }
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val category: String = "Personal", // e.g. Trabajo, Personal, Salud, Compras, Ideas
    val priority: String = "MEDIA",   // ALTA, MEDIA, BAJA
    val dueDate: Long = System.currentTimeMillis(), // stored as timestamp
    val dueTime: String = "",         // optional "HH:MM" e.g., "14:30"
    val isCompleted: Boolean = false,
    val reminderOffsetMinutes: Int = 0, // minutes before due date/time to send alert
    val subtasks: List<Subtask> = emptyList(),
    val isRecurring: Boolean = false,
    val recurrencePattern: String = "DAILY", // "DAILY", "WEEKLY", "MONTHLY"
    val createdAt: Long = System.currentTimeMillis()
)
