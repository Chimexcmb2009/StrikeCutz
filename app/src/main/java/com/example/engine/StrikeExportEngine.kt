package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.model.StrikeProject
import com.example.model.VideoCodecOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progressPercent: Int, val stageLabel: String) : ExportUiState
    data class Completed(
        val outputUri: Uri,
        val fileName: String,
        val sizeBytes: Long,
        val durationMs: Long,
    ) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}

@OptIn(UnstableApi::class)
class StrikeExportEngine(private val context: Context) {

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var tempExportFile: File? = null

    fun startExport(project: StrikeProject) {
        if (project.clips.isEmpty()) {
            _exportState.value = ExportUiState.Failed("Add at least one highlight clip first.")
            return
        }

        cancelExport()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = project.title
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(24)
            .ifBlank { "Highlight" }
        val fileName = "StrikeCut_${safeTitle}_$timestamp.mp4"
        val cacheOut = File(context.cacheDir, fileName)
        if (cacheOut.exists()) cacheOut.delete()
        tempExportFile = cacheOut

        _exportState.value = ExportUiState.Exporting(2, "Initializing Media3 GPU Pipeline...")

        val gameGain = if (project.audioMix.gameMuted) 0f else project.audioMix.gameVolume
        val editedClips = project.clips.mapIndexed { index, clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 300L))
                        .build(),
                )
                .build()

            val videoEffects = StrikeEffectsBuilder.buildExportClipVideoEffects(
                colorGrade = project.colorGrade,
                overlay = project.overlay,
                aspectRatio = project.aspectRatio,
                targetShortSide = project.exportConfig.resolution.shortDimension,
                speedPreset = clip.speedPreset,
                transitionIn = if (index == 0 && clip.transitionIn == com.example.model.TransitionStyle.NONE) {
                    clip.transitionIn
                } else {
                    clip.transitionIn
                },
            )

            val clipAudioProcessors = mutableListOf<AudioProcessor>()
            val effectiveClipGain = if (clip.isMuted) 0f else (gameGain * clip.volumeScale)
            clipAudioProcessors += GainAudioProcessor(
                gain = effectiveClipGain,
                bassPunch = project.audioMix.bassPunchEnabled,
                fadeInMs = if (index == 0) project.audioMix.fadeInMs else 0L,
            )

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(effectiveClipGain <= 0.001f)
                .setFrameRate(project.exportConfig.fps)
                .setEffects(Effects(clipAudioProcessors, videoEffects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedClips)

        val sequences = mutableListOf(videoSequence)
        val bgmUriStr = project.audioMix.bgmUriString
        if (!bgmUriStr.isNullOrBlank() && !project.audioMix.bgmMuted && project.audioMix.bgmVolume > 0.01f) {
            val bgmProcessor = GainAudioProcessor(
                gain = project.audioMix.bgmVolume,
                bassPunch = project.audioMix.bassPunchEnabled,
                fadeInMs = project.audioMix.fadeInMs,
            )
            val bgmItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(bgmUriStr)))
                .setEffects(Effects(listOf(bgmProcessor), emptyList()))
                .build()
            val bgmSequence = EditedMediaItemSequence.withAudioFrom(listOf(bgmItem))
                .buildUpon()
                .setIsLooping(project.audioMix.bgmLoop)
                .build()
            sequences += bgmSequence
        }

        val composition = Composition.Builder(sequences).build()

        val bitrateBps = project.exportConfig.bitrateMbps * 1_000_000
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(bitrateBps)
                    .build(),
            )
            .build()

        val mimeType = when (project.exportConfig.codec) {
            VideoCodecOption.H264 -> MimeTypes.VIDEO_H264
            VideoCodecOption.H265_HEVC -> MimeTypes.VIDEO_H265
        }

        val progressHolder = ProgressHolder()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(mimeType)
            .setEncoderFactory(encoderFactory)
            .addListener(
                object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        mainHandler.removeCallbacksAndMessages(null)
                        activeTransformer = null
                        val galleryUri = publishToMediaStore(cacheOut, fileName)
                        val finalUri = galleryUri ?: FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            cacheOut,
                        )
                        _exportState.value = ExportUiState.Completed(
                            outputUri = finalUri,
                            fileName = fileName,
                            sizeBytes = cacheOut.length(),
                            durationMs = exportResult.durationMs.coerceAtLeast(project.totalDurationMs),
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        mainHandler.removeCallbacksAndMessages(null)
                        activeTransformer = null
                        _exportState.value = ExportUiState.Failed(
                            exportException.localizedMessage ?: "Hardware encoder failed during export.",
                        )
                    }
                },
            )
            .build()

        activeTransformer = transformer
        transformer.start(composition, cacheOut.absolutePath)

        val pollTask = object : Runnable {
            override fun run() {
                val t = activeTransformer ?: return
                val state = t.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = progressHolder.progress.coerceIn(1, 99)
                    val stage = when {
                        pct < 35 -> "Decoding & Grading Frames..."
                        pct < 75 -> "Rendering FX, HUD & Audio Mix..."
                        else -> "Muxing ${project.exportConfig.resolution.label} Master MP4..."
                    }
                    _exportState.value = ExportUiState.Exporting(pct, stage)
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        mainHandler.postDelayed(pollTask, 250L)
    }

    fun cancelExport() {
        mainHandler.removeCallbacksAndMessages(null)
        activeTransformer?.cancel()
        activeTransformer = null
        if (_exportState.value is ExportUiState.Exporting) {
            _exportState.value = ExportUiState.Idle
        }
    }

    fun resetState() {
        _exportState.value = ExportUiState.Idle
    }

    fun shareVideo(uri: Uri, title: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title // Edited with StrikeCut")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Post Highlight to TikTok / YouTube / IG / FB")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun publishToMediaStore(sourceFile: File, fileName: String): Uri? {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/StrikeCut",
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            }
            uri
        }.getOrNull()
    }
}
