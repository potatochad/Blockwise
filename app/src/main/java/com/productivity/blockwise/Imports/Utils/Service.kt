package com.productivity.blockwise.Imports.Utils

import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import android.app.*
import android.os.*
import android.content.*
import android.content.Intent
import com.productivity.blockwise.Imports.UI_visible.*
import kotlin.reflect.KClass
import com.productivity.blockwise.Imports.Utils.Notification.*
import com.productivity.blockwise.Imports.UI_visible.Notification.*
import com.lazy.kotlin.App


//KCLAAS WITH
fun LazyIntent(service: KClass<out Service>) = Intent(App, service.java)                       
fun LazyIntent(ctx: Context, service: KClass<out Service>) = Intent(ctx, service.java)
fun start(service: KClass<out Service>) {
    Permission.ignoreOptimizations()
    App.startService(Intent(App, service.java))
}
fun startForeground(service: KClass<out Service>) {
    Permission.ignoreOptimizations()
    
    val intent = Intent(App, service.java)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        App.startForegroundService(intent)
    } else {
        App.startService(intent)
    }
}

//Used for assigning Notification to foreground service
fun Service.startForeground(id: Int, builder: NotificationBuilder) = startForeground(id, builder.build())
fun Service.startForeground(x: LazyNotification) = startForeground(x.id, x.builder)

fun stop(service: KClass<out Service>) {
    App.stopService(Intent(App, service.java))
}



//WITHOUT KCLASS
fun start(service: Class<out Service>) {
    Permission.ignoreOptimizations()
    App.startService(Intent(App, service))
}
fun startForeground(service: Class<out Service>) {
    Permission.ignoreOptimizations()

    val intent = Intent(App, service)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        App.startForegroundService(intent)
    } else {
        App.startService(intent)
    }
}
fun stop(service: Class<out Service>) {
    App.stopService(Intent(App, service))
}


fun SystemService(name: Str): Any? =
    App.getSystemService(name)
fun <T : Any> SystemService(type: KClass<T>): T? =
    App.getSystemService(type.java)











    

