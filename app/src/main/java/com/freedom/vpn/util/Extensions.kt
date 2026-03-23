package com.freedom.vpn.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.fragment.app.Fragment

fun Context.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Fragment.showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    requireContext().showToast(message, duration)
}

fun Context.getInstalledApps(): List<AppInfo> {
    val pm = packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
    } else {
        @Suppress("DEPRECATION")
        null
    }

    val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && flags != null) {
        pm.getInstalledApplications(flags)
    } else {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
    }

    return apps
        .filter { it.packageName != packageName }
        .filter {
            pm.getLaunchIntentForPackage(it.packageName) != null
        }
        .map { appInfo ->
            AppInfo(
                packageName = appInfo.packageName,
                name = pm.getApplicationLabel(appInfo).toString(),
                icon = pm.getApplicationIcon(appInfo)
            )
        }
        .sortedBy { it.name.lowercase() }
}

data class AppInfo(
    val packageName: String,
    val name: String,
    val icon: android.graphics.drawable.Drawable
)
