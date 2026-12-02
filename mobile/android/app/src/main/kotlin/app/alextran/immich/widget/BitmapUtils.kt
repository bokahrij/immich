package app.alextran.immich.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import app.alextran.immich.widget.model.WidgetShape
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

fun loadScaledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
  val options = BitmapFactory.Options().apply {
    inJustDecodeBounds = true
  }
  BitmapFactory.decodeFile(file.absolutePath, options)

  options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
  options.inJustDecodeBounds = false

  return BitmapFactory.decodeFile(file.absolutePath, options)
}

fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
  val (height: Int, width: Int) = options.run { outHeight to outWidth }
  var inSampleSize = 1

  if (height > reqHeight || width > reqWidth) {
    val halfHeight: Int = height / 2
    val halfWidth: Int = width / 2

    while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
      inSampleSize *= 2
    }
  }

  return inSampleSize
}

fun centerCrop(source: Bitmap, aspectRatio: Float, maxSize: Int): Bitmap {
  val sourceRatio = source.width.toFloat() / source.height
  val (cropWidth, cropHeight) = if (sourceRatio > aspectRatio) {
    (source.height * aspectRatio).toInt() to source.height
  } else {
    source.width to (source.width / aspectRatio).toInt()
  }
  val scale = minOf(1f, maxSize.toFloat() / maxOf(cropWidth, cropHeight))
  val output = Bitmap.createBitmap(
    maxOf(1, (cropWidth * scale).toInt()),
    maxOf(1, (cropHeight * scale).toInt()),
    Bitmap.Config.ARGB_8888
  )
  val left = (source.width - cropWidth) / 2
  val top = (source.height - cropHeight) / 2
  Canvas(output).drawBitmap(
    source,
    Rect(left, top, left + cropWidth, top + cropHeight),
    Rect(0, 0, output.width, output.height),
    Paint(Paint.FILTER_BITMAP_FLAG)
  )
  return output
}

fun shapeAspectRatio(shape: WidgetShape, widgetAspectRatio: Float): Float = when (shape) {
  WidgetShape.CIRCLE, WidgetShape.STAR, WidgetShape.HEART -> 1f
  WidgetShape.ROUNDED, WidgetShape.OVAL -> widgetAspectRatio
}

fun applyShape(source: Bitmap, shape: WidgetShape, widgetAspectRatio: Float, maxSize: Int): Bitmap {
  val cropped = centerCrop(source, shapeAspectRatio(shape, widgetAspectRatio), maxSize)
  if (shape == WidgetShape.ROUNDED) {
    return cropped
  }

  val width = cropped.width.toFloat()
  val height = cropped.height.toFloat()
  val path = when (shape) {
    WidgetShape.CIRCLE, WidgetShape.OVAL -> Path().apply { addOval(RectF(0f, 0f, width, height), Path.Direction.CW) }
    WidgetShape.STAR -> starPath(width, height)
    WidgetShape.HEART -> heartPath(width, height)
    WidgetShape.ROUNDED -> Path()
  }

  val output = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(output)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  canvas.drawPath(path, paint)
  paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
  canvas.drawBitmap(cropped, 0f, 0f, paint)
  return output
}

private fun starPath(width: Float, height: Float): Path {
  val centerX = width / 2
  val centerY = height / 2 + height * 0.04f
  val outer = minOf(width, height) / 2
  val inner = outer * 0.5f
  return Path().apply {
    for (i in 0 until 10) {
      val radius = if (i % 2 == 0) outer else inner
      val angle = Math.toRadians((i * 36 - 90).toDouble())
      val x = centerX + (radius * cos(angle)).toFloat()
      val y = centerY + (radius * sin(angle)).toFloat()
      if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
  }
}

private fun heartPath(width: Float, height: Float): Path = Path().apply {
  moveTo(width / 2, height * 0.95f)
  cubicTo(width * -0.25f, height * 0.5f, width * 0.15f, height * -0.15f, width / 2, height * 0.22f)
  cubicTo(width * 0.85f, height * -0.15f, width * 1.25f, height * 0.5f, width / 2, height * 0.95f)
  close()
}
