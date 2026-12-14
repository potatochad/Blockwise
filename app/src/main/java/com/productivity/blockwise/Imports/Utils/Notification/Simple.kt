//‼️‼️‼️RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi

package com.productivity.blockwise.Imports.Utils.Notification

import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.UI_visible.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.app.*
import com.lazy.kotlin.App


typealias NotificationBuilder = NotificationCompat.Builder
fun NotificationBuilder() = NotificationBuilder(App, channelId).icon(myAppRes)
fun NotificationManager() = SystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

//!MUST HAVE ALWAYS CONSTANT (every UPDATE!!) UNIQUE ID
//ONLY HAVE ONE! and call it on every app start.
val channelId = "WindID"
fun NotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        SystemService(NotificationManager::class)?.createNotificationChannel(
            NotificationChannel(channelId, "Wind", NotificationManager.IMPORTANCE_LOW).apply {
                this.description = "A general purpose notification channel"
            }
        )
    }
}



fun NotificationBuilder.silentUpdates(x: Bool = yes) = apply { setOnlyAlertOnce(x) }
fun NotificationBuilder.title(x: Str) = apply { setContentTitle(x) }
fun NotificationBuilder.text(x: Str)  = apply { setContentText(x) }

//android weird, ignore the official naming
fun NotificationBuilder.image(x: Bitmap) = apply { setLargeIcon(x) }
fun NotificationBuilder.icon(x: Int) = apply { setSmallIcon(x) }

fun RemoteViews.text(id: Int, value: Any) = setTextViewText(id, toStr(value))
fun RemoteViews.image(id: Int, resId: Int) = setImageViewResource(id, resId)
fun RemoteViews.visible(id: Int, visible: Bool) = setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)
fun RemoteViews.click(id: Int, pendingIntent: PendingIntent) = setOnClickPendingIntent(id, pendingIntent)
fun RemoteViews.color(id: Int, color: Int) = setTextColor(id, color)



