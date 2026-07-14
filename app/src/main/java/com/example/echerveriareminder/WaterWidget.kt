package com.example.echerveriareminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Matrix
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat


private const val ACTION_WATER_NOW = "com.example.echerveriareminder.ACTION_WATER_NOW"

class WaterWidget : AppWidgetProvider() {

    companion object {
        // Call this after changing settings (e.g. the watering interval) so the
        // widget reflects the change immediately instead of waiting for the next update.
        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, WaterWidget::class.java)
            val ids = appWidgetManager.getAppWidgetIds(thisWidget)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, WaterWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)

            val lastWatered = WateringPrefs.getLastWatered(context).takeIf { it != 0L }
                ?: System.currentTimeMillis().also {
                    WateringPrefs.saveLastWatered(context, it)
                }

            val now = System.currentTimeMillis()

            val intervalDays = WateringPrefs.getIntervalDays(context)
            val maxInterval = intervalDays * 24 * 60 * 60 * 1000L
            val elapsed = (now - lastWatered).coerceAtLeast(0L).coerceAtMost(maxInterval)

            val progressPercent = 100 - (elapsed.toDouble() / maxInterval * 100).toInt()
            val drawableLevel = (progressPercent * 100).coerceIn(0, 10_000)

            val percentBitmap = renderTextBitmap(context, "$progressPercent%")
            views.setImageViewBitmap(R.id.water_percent_image, percentBitmap)

            val progressBitmap = renderCircularProgress(context, progressPercent)
            views.setImageViewBitmap(R.id.progress_circle_image, progressBitmap)

            views.setInt(R.id.progress_circle_image, "setImageLevel", drawableLevel)

            appWidgetManager.updateAppWidget(widgetId, views)

            val intent = Intent(context, WaterWidget::class.java).apply {
                action = ACTION_WATER_NOW
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (progressPercent <= 5) {
                createNotificationChannel(context)
                val builder = NotificationCompat.Builder(context, "water_channel")
                    .setSmallIcon(R.drawable.plant)  // Replace with your icon
                    .setContentTitle("Water me 🌿")
                    .setContentText("Your Echeveria is really thirsty.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)

                if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    with(NotificationManagerCompat.from(context)) {
                        notify(1, builder.build())
                    }
                }
            }

            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(widgetId, views)
            scheduleNextUpdate(context)

            Log.d("WaterWidget", "lastWatered: $lastWatered")
            Log.d("WaterWidget", "now: $now")
            Log.d("WaterWidget", "elapsed: $elapsed")
            Log.d("WaterWidget", "progressPercent: $progressPercent")
            Log.d("WaterWidget", "drawableLevel: $drawableLevel")
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_WATER_NOW) {
            val now = System.currentTimeMillis()
            val lastTap = WateringPrefs.getLastTapTime(context)
            val tapCount = WateringPrefs.getTapCount(context)

            if (now - lastTap <= 1000) { // 1 second window for taps
                val newCount = tapCount + 1
                WateringPrefs.saveTapCount(context, newCount)
                WateringPrefs.saveLastTapTime(context, now)

                if (newCount >= 3) {  // triple tap detected
                    WateringPrefs.saveLastWatered(context, now)
                    WateringPrefs.saveTapCount(context, 0) // reset count
                }
            } else {
                // Too much time passed, reset count
                WateringPrefs.saveTapCount(context, 1)
                WateringPrefs.saveLastTapTime(context, now)
            }

            // Update widget no matter what
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, WaterWidget::class.java)
            val ids = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, ids)
        }
    }


    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "water_channel",
                "Water Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders to water your Echeveria"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }


    private fun scheduleNextUpdate(context: Context) {
        val intent = Intent(context, WaterWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, WaterWidget::class.java)))
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(AlarmManager::class.java)

        val intervalMillis = 60L * 60L * 1000L

        alarmManager.set(
            android.app.AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + intervalMillis,
            pendingIntent
        )
    }

    fun renderTextBitmap(context: Context, text: String): Bitmap {
        val fontSize = 40f
        val width = 240
        val height = 64

        val paint = Paint().apply {
            isAntiAlias = true
            textSize = fontSize
            color = Color.WHITE
            textAlign = Paint.Align.RIGHT
            typeface = ResourcesCompat.getFont(context, R.font.nothing_font)
        }

        val baseline = -paint.ascent()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawText(text, width / 2f, baseline, paint)

        return bitmap
    }

    fun renderCircularProgress(context: Context, percent: Int): Bitmap {
        val size = 256
        val stroke = 16f

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val rect = RectF(
            stroke / 2,
            stroke / 2,
            size - stroke / 2,
            size - stroke / 2
        )

        // Background ring
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawOval(rect, bgPaint)

        // Main progress arc
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }

        val sweepAngle = 360f * (percent / 100f)
        val startAngle = -90f

        canvas.drawArc(rect, startAngle, sweepAngle, false, fgPaint)

        return bitmap
    }

}