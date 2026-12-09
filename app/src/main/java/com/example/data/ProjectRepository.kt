package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.model.ExportedVideoRecord
import com.example.model.StrikeProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val appContext: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allProjects: Flow<List<StrikeProject>> =
        projectDao.observeAllProjects().map { entities ->
            entities.mapNotNull { entity ->
                runCatching {
                    json.decodeFromString<StrikeProject>(entity.payloadJson)
                }.getOrNull()
            }
        }

    suspend fun getProject(id: String): StrikeProject? = withContext(Dispatchers.IO) {
        projectDao.getProjectById(id)?.let { entity ->
            runCatching { json.decodeFromString<StrikeProject>(entity.payloadJson) }.getOrNull()
        }
    }

    suspend fun saveProject(project: StrikeProject) = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val entity = ProjectEntity(
            id = updated.id,
            title = updated.title,
            platformName = updated.exportConfig.targetPlatform.name,
            clipCount = updated.clips.size,
            totalDurationMs = updated.totalDurationMs,
            updatedAtMs = updated.updatedAtMs,
            payloadJson = json.encodeToString(updated),
        )
        projectDao.upsertProject(entity)
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProjectById(id)
    }

    suspend fun loadRecentExports(): List<ExportedVideoRecord> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ExportedVideoRecord>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("StrikeCut_%")
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            appContext.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = Uri.withAppendedPath(collection, id.toString())
                    results += ExportedVideoRecord(
                        uriString = uri.toString(),
                        displayName = cursor.getString(nameCol) ?: "StrikeCut Export",
                        sizeBytes = cursor.getLong(sizeCol),
                        durationMs = cursor.getLong(durCol),
                        dateAddedSec = cursor.getLong(dateCol),
                    )
                }
            }
        }
        results
    }
}
