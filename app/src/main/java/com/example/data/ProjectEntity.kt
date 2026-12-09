package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "strike_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val platformName: String,
    val clipCount: Int,
    val totalDurationMs: Long,
    val updatedAtMs: Long,
    val payloadJson: String,
)
