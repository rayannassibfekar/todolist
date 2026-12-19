package com.example.todolist.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val priority: String = "Medium",
    val completed: Boolean = false
) {
    companion object {
        val CATEGORIES = listOf("Studies", "Work", "Personal", "Other")
        val PRIORITIES = listOf("Low", "Medium", "High")

        fun getStarterTasksForUser(userId: Int): List<Task> = listOf(
            Task(
                userId = userId,
                title = "Welcome to My Tasks!",
                description = "Tap this task to view details, edit it, or mark it as completed.",
                category = "Personal",
                priority = "Medium",
                completed = false
            )
        )
    }
}
