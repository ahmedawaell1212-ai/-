package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object ShareAndBitmapHelper {

    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
    }

    fun shareText(context: Context, title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة عبر...")
        context.startActivity(chooser)
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, caption: String = "") {
        try {
            val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val file = File(dir, "mulhim_creative_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة التصميم..."))
        } catch (e: Exception) {
            Log.e("ShareHelper", "Failed to share image", e)
            Toast.makeText(context, "تعذر مشاركة الصورة", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareAudioBytes(
        context: Context,
        bytes: ByteArray,
        mimeType: String,
        fileExt: String,
        caption: String = "",
    ) {
        try {
            val dir = File(context.cacheDir, "shared_audio").apply { mkdirs() }
            val safeExt = fileExt.trimStart('.').ifBlank { "mp3" }
            val file = File(dir, "mulhim_music_${System.currentTimeMillis()}.$safeExt")
            FileOutputStream(file).use { out -> out.write(bytes) }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "audio/$safeExt" }
                putExtra(Intent.EXTRA_STREAM, uri)
                if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة المقطع الموسيقي..."))
        } catch (e: Exception) {
            Log.e("ShareHelper", "Failed to share audio", e)
            Toast.makeText(context, "تعذر مشاركة الملف الصوتي", Toast.LENGTH_SHORT).show()
        }
    }

    fun readAudioReference(
        context: Context,
        uri: Uri,
        maxBytes: Int = 18 * 1024 * 1024,
    ): Pair<ByteArray, String>? {
        return try {
            val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("audio/") }
                ?: "audio/mpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        Toast.makeText(context, "حجم الملف الصوتي يتجاوز 18 ميجابايت", Toast.LENGTH_SHORT).show()
                        return null
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: return null
            bytes to mime
        } catch (e: Exception) {
            Log.e("ShareHelper", "Failed to read audio uri", e)
            null
        }
    }

    /**
     * Decodes a picked Uri safely and caps max dimension at 1280px to keep multimodal inline
     * payloads well under 20MB and responsive on mobile networks.
     */
    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (e: Exception) {
            Log.e("BitmapHelper", "Failed to decode image uri", e)
            null
        }
    }
}

class MusicTrackPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0)
    val positionMs: StateFlow<Int> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _loadedTrackId = MutableStateFlow<String?>(null)
    val loadedTrackId: StateFlow<String?> = _loadedTrackId.asStateFlow()

    fun loadAndPlay(trackId: String, bytes: ByteArray, fileExt: String, autoPlay: Boolean = true) {
        if (_loadedTrackId.value == trackId && mediaPlayer != null) {
            if (autoPlay && !_isPlaying.value) togglePlayPause()
            return
        }
        releasePlayerOnly()
        try {
            val dir = File(appContext.cacheDir, "shared_audio").apply { mkdirs() }
            val ext = fileExt.trimStart('.').ifBlank { "mp3" }
            val file = File(dir, "playback_${System.currentTimeMillis()}.$ext")
            FileOutputStream(file).use { it.write(bytes) }
            tempFile = file

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = _isLooping.value
                setOnCompletionListener {
                    if (!isLooping) {
                        _isPlaying.value = false
                        _positionMs.value = 0
                        stopProgressTicker()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("MusicTrackPlayer", "MediaPlayer error what=$what extra=$extra")
                    _isPlaying.value = false
                    stopProgressTicker()
                    true
                }
                prepare()
            }
            mediaPlayer = player
            _loadedTrackId.value = trackId
            _durationMs.value = player.duration.coerceAtLeast(0)
            _positionMs.value = 0
            if (autoPlay) {
                player.start()
                _isPlaying.value = true
                startProgressTicker()
            }
        } catch (e: Exception) {
            Log.e("MusicTrackPlayer", "Failed to load audio track", e)
            Toast.makeText(appContext, "تعذر تشغيل المقطع الصوتي على الجهاز", Toast.LENGTH_SHORT).show()
            releasePlayerOnly()
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
                _isPlaying.value = false
                stopProgressTicker()
            } else {
                player.start()
                _isPlaying.value = true
                startProgressTicker()
            }
        } catch (e: Exception) {
            Log.e("MusicTrackPlayer", "Playback toggle error", e)
        }
    }

    fun seekTo(targetMs: Int) {
        val player = mediaPlayer ?: return
        try {
            val clamped = targetMs.coerceIn(0, _durationMs.value)
            player.seekTo(clamped)
            _positionMs.value = clamped
        } catch (_: Exception) {
        }
    }

    fun toggleLoop() {
        val next = !_isLooping.value
        _isLooping.value = next
        mediaPlayer?.isLooping = next
    }

    fun stop() {
        stopProgressTicker()
        try {
            mediaPlayer?.pause()
            mediaPlayer?.seekTo(0)
        } catch (_: Exception) {
        }
        _isPlaying.value = false
        _positionMs.value = 0
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _positionMs.value = player.currentPosition.coerceAtLeast(0)
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayerOnly() {
        stopProgressTicker()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _isPlaying.value = false
        _positionMs.value = 0
        _durationMs.value = 0
        _loadedTrackId.value = null
        tempFile?.delete()
        tempFile = null
    }

    fun release() {
        releasePlayerOnly()
        scope.cancel()
    }
}

class ArabicVoicePlayer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val arResult = tts?.setLanguage(Locale("ar"))
                    isReady = arResult != TextToSpeech.LANG_MISSING_DATA &&
                        arResult != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!isReady) {
                        tts?.setLanguage(Locale.getDefault())
                        isReady = true
                    }
                    tts?.setOnUtteranceProgressListener(object :
                        android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.w("ArabicVoicePlayer", "TTS init failed", e)
        }
    }

    fun speak(text: String, rate: Float = 1.0f, pitch: Float = 1.0f) {
        val engine = tts ?: return
        if (!isReady) {
            Toast.makeText(appContext, "محرك الصوت ما زال قيد التهيئة", Toast.LENGTH_SHORT).show()
            return
        }
        val cleanText = text
            .replace(Regex("[#*_`~>•🎯💡🚀👥💰🔥✨📝👉📅📊⚡🧪✅⚠️✍️🎵]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)
        if (cleanText.isBlank()) return
        engine.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
        engine.setPitch(pitch.coerceIn(0.7f, 1.4f))
        _isSpeaking.value = true
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "mulhim_vo_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            _isSpeaking.value = false
        }
    }
}
