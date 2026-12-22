package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * Compresses user-picked photos (from zero-permission Android Photo Picker) into compact
 * JPEG Base64 thumbnails suitable for cross-device Firestore storage, Public View, PDFs,
 * and bahslc.edu.bd web sync without requiring broad storage permissions or Cloud Storage.
 */
object PhotoBase64Helper {
  const val MAX_BASE64_LENGTH = 36_000
  private val BASE64_REGEX = Regex("^[A-Za-z0-9+/=\\r\\n]+$")

  fun isValidBase64Image(raw: String): Boolean {
    val clean = raw.trim()
    return clean.isNotEmpty() && clean.length <= MAX_BASE64_LENGTH && BASE64_REGEX.matches(clean)
  }

  fun encodeFromUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 160,
    jpegQuality: Int = 62,
  ): Result<String> = runCatching {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Unable to open selected image")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image format" }

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= maxDimension &&
      bounds.outHeight / (sampleSize * 2) >= maxDimension
    ) {
      sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
      ?: error("Unable to decode image")

    // Center-crop square then scale to maxDimension
    val side = minOf(decoded.width, decoded.height)
    val x = (decoded.width - side) / 2
    val y = (decoded.height - side) / 2
    val square = Bitmap.createBitmap(decoded, x, y, side, side)
    val scaled = if (side > maxDimension) {
      Bitmap.createScaledBitmap(square, maxDimension, maxDimension, true)
    } else {
      square
    }

    var quality = jpegQuality
    var encoded = ""
    while (quality >= 30) {
      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
      encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
      if (encoded.length <= MAX_BASE64_LENGTH) break
      quality -= 10
    }
    require(encoded.isNotEmpty() && encoded.length <= MAX_BASE64_LENGTH) {
      "Image too large after compression"
    }
    if (scaled !== square && scaled !== decoded) scaled.recycle()
    if (square !== decoded) square.recycle()
    decoded.recycle()
    encoded
  }

  fun decodeBitmap(raw: String): Bitmap? {
    val clean = raw.trim()
    if (!isValidBase64Image(clean)) return null
    return runCatching {
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }
}
