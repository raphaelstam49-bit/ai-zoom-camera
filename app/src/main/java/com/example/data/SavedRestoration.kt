package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_restorations")
data class SavedRestoration(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val sourceName: String,
    val zoomFactor: Float,
    val originalImgBase64: String?,
    val upscaledImgBase64: String,
    val aiAnalysis: String?,
    val resolutionInfo: String
)
