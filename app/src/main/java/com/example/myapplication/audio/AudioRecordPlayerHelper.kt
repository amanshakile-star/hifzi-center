package com.example.myapplication.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class RecordingState {
    IDLE,
    RECORDING,
    PAUSED,
    STOPPED,
    ERROR
}

enum class PlaybackState {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

class AudioRecordPlayerHelper(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Player (Media3 ExoPlayer)
    private var player: ExoPlayer? = null

    // Recorder
    private var recorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null

    // Recording State Flow
    private val _recordingState = MutableStateFlow(RecordingState.IDLE)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _recordingErrorMessage = MutableStateFlow<String?>(null)
    val recordingErrorMessage: StateFlow<String?> = _recordingErrorMessage.asStateFlow()

    // Playback State Flow
    private val _playbackState = MutableStateFlow(PlaybackState.IDLE)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    private val _currentPlayingUri = MutableStateFlow<String?>(null)
    val currentPlayingUri: StateFlow<String?> = _currentPlayingUri.asStateFlow()

    private val _playbackErrorMessage = MutableStateFlow<String?>(null)
    val playbackErrorMessage: StateFlow<String?> = _playbackErrorMessage.asStateFlow()

    // Jobs for timers
    private var recordingTimerJob: Job? = null
    private var playbackTimerJob: Job? = null

    init {
        initPlayer()
    }

    private fun initPlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(context).build().apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        when (state) {
                            Player.STATE_BUFFERING -> {
                                _playbackState.value = PlaybackState.BUFFERING
                            }
                            Player.STATE_READY -> {
                                _playbackDurationMs.value = duration.coerceAtLeast(0L)
                                if (isPlaying) {
                                    _playbackState.value = PlaybackState.PLAYING
                                    startPlaybackTimer()
                                } else {
                                    _playbackState.value = PlaybackState.PAUSED
                                }
                            }
                            Player.STATE_ENDED -> {
                                _playbackState.value = PlaybackState.ENDED
                                _playbackPositionMs.value = _playbackDurationMs.value
                                stopPlaybackTimer()
                            }
                            Player.STATE_IDLE -> {
                                _playbackState.value = PlaybackState.IDLE
                                stopPlaybackTimer()
                            }
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) {
                            _playbackState.value = PlaybackState.PLAYING
                            startPlaybackTimer()
                        } else {
                            if (_playbackState.value != PlaybackState.ENDED && _playbackState.value != PlaybackState.IDLE) {
                                _playbackState.value = PlaybackState.PAUSED
                            }
                            stopPlaybackTimer()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _playbackState.value = PlaybackState.ERROR
                        _playbackErrorMessage.value = error.localizedMessage ?: "Playback error"
                        stopPlaybackTimer()
                    }
                })
            }
        }
    }

    // --- RECORDING METHODS ---

    fun startRecording(customOutputFile: File? = null): File? {
        try {
            stopPlayback()

            val outputFile = customOutputFile ?: File(
                context.cacheDir,
                "recitation_${System.currentTimeMillis()}.m4a"
            )
            currentRecordingFile = outputFile

            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            _recordingState.value = RecordingState.RECORDING
            _recordingDurationMs.value = 0L
            _recordingErrorMessage.value = null
            startRecordingTimer()

            return outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            _recordingState.value = RecordingState.ERROR
            _recordingErrorMessage.value = e.localizedMessage ?: "Failed to start recording"
            cleanupRecorder()
            return null
        }
    }

    fun pauseRecording() {
        if (_recordingState.value == RecordingState.RECORDING) {
            try {
                recorder?.pause()
                _recordingState.value = RecordingState.PAUSED
                stopRecordingTimer()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun resumeRecording() {
        if (_recordingState.value == RecordingState.PAUSED) {
            try {
                recorder?.resume()
                _recordingState.value = RecordingState.RECORDING
                startRecordingTimer()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stopRecording(): File? {
        if (_recordingState.value == RecordingState.RECORDING || _recordingState.value == RecordingState.PAUSED) {
            try {
                recorder?.stop()
                _recordingState.value = RecordingState.STOPPED
            } catch (e: Exception) {
                e.printStackTrace()
                _recordingState.value = RecordingState.ERROR
                _recordingErrorMessage.value = "Failed to stop recording cleanly"
            } finally {
                cleanupRecorder()
                stopRecordingTimer()
            }
        }
        return currentRecordingFile
    }

    fun cancelRecording() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            cleanupRecorder()
            stopRecordingTimer()
            currentRecordingFile?.delete()
            currentRecordingFile = null
            _recordingState.value = RecordingState.IDLE
            _recordingDurationMs.value = 0L
        }
    }

    private fun cleanupRecorder() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }

    private fun startRecordingTimer() {
        recordingTimerJob?.cancel()
        val startTime = System.currentTimeMillis() - _recordingDurationMs.value
        recordingTimerJob = scope.launch {
            while (isActive && _recordingState.value == RecordingState.RECORDING) {
                _recordingDurationMs.value = System.currentTimeMillis() - startTime
                delay(100L)
            }
        }
    }

    private fun stopRecordingTimer() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
    }

    // --- PLAYBACK METHODS ---

    fun playAudio(uriOrPath: String) {
        try {
            initPlayer()
            if (_recordingState.value == RecordingState.RECORDING) {
                stopRecording()
            }

            _currentPlayingUri.value = uriOrPath
            _playbackErrorMessage.value = null

            val mediaItem = if (uriOrPath.startsWith("http://") || uriOrPath.startsWith("https://") || uriOrPath.startsWith("content://")) {
                MediaItem.fromUri(Uri.parse(uriOrPath))
            } else {
                MediaItem.fromUri(Uri.fromFile(File(uriOrPath)))
            }

            player?.apply {
                setMediaItem(mediaItem)
                prepare()
                play()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _playbackState.value = PlaybackState.ERROR
            _playbackErrorMessage.value = e.localizedMessage ?: "Failed to play audio"
        }
    }

    fun pausePlayback() {
        player?.pause()
        _playbackState.value = PlaybackState.PAUSED
    }

    fun resumePlayback() {
        player?.play()
        _playbackState.value = PlaybackState.PLAYING
    }

    fun stopPlayback() {
        player?.stop()
        _playbackState.value = PlaybackState.IDLE
        _playbackPositionMs.value = 0L
        stopPlaybackTimer()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
        _playbackPositionMs.value = positionMs
    }

    private fun startPlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = scope.launch {
            while (isActive && player?.isPlaying == true) {
                _playbackPositionMs.value = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                delay(200L)
            }
        }
    }

    private fun stopPlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
    }

    // --- UTILS ---

    fun getAudioDurationMs(filePath: String): Long {
        return try {
            val retriever = MediaMetadataRetriever()
            if (filePath.startsWith("http://") || filePath.startsWith("https://")) {
                retriever.setDataSource(filePath, HashMap())
            } else {
                retriever.setDataSource(filePath)
            }
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            retriever.release()
            durationStr?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    fun release() {
        cancelRecording()
        stopPlaybackTimer()
        player?.release()
        player = null
    }
}
