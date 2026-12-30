package com.example.ai

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PostImageStyle(val label: String, val promptDirective: String) {
    BREAKING_GRAPHIC(
        label = "Breaking Graphic",
        promptDirective = "High-impact broadcast breaking news cover graphic with dramatic red (#E02204), crisp white, and deep black accents, cinematic lighting, dynamic diagonal glass panels, clean negative space in top-left corner for a logo badge, no embedded text, no letters, no words."
    ),
    PHOTOJOURNALISM(
        label = "Photojournalism",
        promptDirective = "Authentic high-resolution documentary news photography style, realistic natural lighting, dramatic editorial framing, shallow depth of field, subtle red and dark contrast atmosphere, Sri Lankan news context when relevant, no text, no watermarks."
    ),
    BROADCAST_THUMBNAIL(
        label = "Video Thumbnail",
        promptDirective = "Bold YouTube news thumbnail illustration, high contrast black background with vivid crimson red (#E02204) rim lighting, crisp studio composition, energetic breaking report mood, clean open top-left corner, zero text or letters."
    ),
    EDITORIAL_ART(
        label = "Editorial Art",
        promptDirective = "Modern minimalist editorial magazine illustration in bold crimson red (#E02204), pure white, and pitch black halftone accents, sharp geometric composition, iconic newsroom storytelling aesthetic, no text or typography."
    )
}

data class SavedAiCover(
    val filePath: String,
    val prompt: String,
    val styleLabel: String,
    val createdAtMillis: Long
)

class PostImageGenerator(private val context: Context) {

    private val imageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    private val coversDir: File
        get() = File(context.filesDir, "ai_covers").apply { if (!exists()) mkdirs() }

    suspend fun generatePostCover(
        headlineOrPrompt: String,
        style: PostImageStyle,
        stampOfficialLogo: Boolean
    ): Bitmap? {
        val fullPrompt = buildString {
            appendLine("Create a 16:9 widescreen visual cover image for a Sri Lankan breaking news post about:")
            appendLine(headlineOrPrompt.trim())
            appendLine()
            appendLine("Visual style: ${style.promptDirective}")
            appendLine("Strictly avoid any text, captions, headlines, watermarks, or gibberish letters inside the generated image.")
        }

        val response = imageModel.generateContent(fullPrompt)
        val rawBitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
            ?.image ?: return null

        return if (stampOfficialLogo) {
            withContext(Dispatchers.Default) {
                stampLogoWatermark(rawBitmap)
            }
        } else {
            rawBitmap
        }
    }

    private fun stampLogoWatermark(source: Bitmap): Bitmap {
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.breakingnews_logo)
            ?: return output

        val w = output.width.toFloat()
        val h = output.height.toFloat()

        // Bold crimson bottom accent rule matching BreakingNews.lk broadcast style
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE02204.toInt()
        }
        val stripeHeight = (h * 0.018f).coerceAtLeast(8f)
        canvas.drawRect(0f, h - stripeHeight, w, h, stripePaint)

        // Crisp white pill badge in top-left corner holding the real transparent logo
        val targetLogoWidth = (w * 0.25f).coerceIn(140f, 360f)
        val aspect = logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat()
        val targetLogoHeight = targetLogoWidth / aspect
        val padH = targetLogoWidth * 0.08f
        val padV = targetLogoHeight * 0.14f
        val margin = (w * 0.025f).coerceAtLeast(16f)

        val badgeRect = RectF(
            margin,
            margin,
            margin + targetLogoWidth + (padH * 2f),
            margin + targetLogoHeight + (padV * 2f)
        )
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xF5FFFFFF.toInt()
            setShadowLayer(10f, 0f, 4f, 0x66000000)
        }
        val cornerRadius = (badgeRect.height() * 0.16f).coerceAtLeast(8f)
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, badgePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE02204.toInt()
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.003f).coerceAtLeast(2f)
        }
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, borderPaint)

        val scaledLogo = Bitmap.createScaledBitmap(
            logo,
            targetLogoWidth.toInt().coerceAtLeast(1),
            targetLogoHeight.toInt().coerceAtLeast(1),
            true
        )
        canvas.drawBitmap(scaledLogo, margin + padH, margin + padV, Paint(Paint.FILTER_BITMAP_FLAG))

        return output
    }

    suspend fun saveToInternalHistory(
        bitmap: Bitmap,
        prompt: String,
        styleLabel: String
    ): SavedAiCover = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val file = File(coversDir, "bn_cover_$timestamp.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val metaFile = File(coversDir, "bn_cover_$timestamp.txt")
        metaFile.writeText("$styleLabel\n$prompt")
        SavedAiCover(
            filePath = file.absolutePath,
            prompt = prompt,
            styleLabel = styleLabel,
            createdAtMillis = timestamp
        )
    }

    suspend fun loadHistory(): List<SavedAiCover> = withContext(Dispatchers.IO) {
        val files = coversDir.listFiles { f -> f.extension == "png" && f.name != "share_latest.png" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

        files.take(24).map { png ->
            val base = png.nameWithoutExtension
            val metaFile = File(coversDir, "$base.txt")
            val lines = if (metaFile.exists()) metaFile.readLines() else emptyList()
            val styleLabel = lines.firstOrNull().orEmpty().ifBlank { "Breaking Graphic" }
            val prompt = lines.drop(1).joinToString(" ").ifBlank { "BreakingNews.lk AI Cover" }
            SavedAiCover(
                filePath = png.absolutePath,
                prompt = prompt,
                styleLabel = styleLabel,
                createdAtMillis = png.lastModified()
            )
        }
    }

    suspend fun saveToGallery(bitmap: Bitmap, filenamePrefix: String = "BreakingNewsLK"): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val filename = "${filenamePrefix}_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BreakingNews.lk")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create gallery entry."))

                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("Failed to encode image.")
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Could not open gallery output stream."))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                Result.success("Saved to Pictures/BreakingNews.lk")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun shareBitmap(bitmap: Bitmap, caption: String) = withContext(Dispatchers.IO) {
        val shareFile = File(coversDir, "share_latest.png")
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$caption\n\n— BreakingNews.lk | TRUTH MUST BE TOLD")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Share AI Post Cover").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
