package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String, // "Work", "Personal", "Shopping", "Ideas"
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
