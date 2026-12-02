package com.example.connectivity

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

data class MapAppEntry(
    val id: String,
    val label: String,
    val packageName: String? = null,
    val webUrl: String? = null,
    val isBuiltInDefault: Boolean = false
)

object MapAppHelper {

    fun defaultWebMaps(): List<MapAppEntry> = listOf(
        MapAppEntry(
            id = "web:osm",
            label = "OpenStreetMap",
            webUrl = "https://www.openstreetmap.org/",
            isBuiltInDefault = true
        ),
        MapAppEntry(
            id = "web:yandex",
            label = "Яндекс Карты (Web)",
            webUrl = "https://yandex.ru/maps/",
            isBuiltInDefault = true
        ),
        MapAppEntry(
            id = "web:google",
            label = "Google Maps (Web)",
            webUrl = "https://www.google.com/maps",
            isBuiltInDefault = true
        )
    )

    fun discoverInstalledNavApps(context: Context): List<MapAppEntry> {
        val pm = context.packageManager
        val result = linkedMapOf<String, MapAppEntry>()

        // 1. Query all apps capable of handling geo: URIs
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=55.7558,37.6173"))
        val resolved = queryActivitiesCompat(pm, geoIntent)
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            result[pkg] = MapAppEntry(
                id = "pkg:$pkg",
                label = label,
                packageName = pkg
            )
        }

        // 2. Also check well-known navigation apps directly in case geo: query didn't include them
        val knownNavPackages = listOf(
            "com.google.android.apps.maps" to "Google Карты",
            "ru.yandex.yandexmaps" to "Яндекс Карты",
            "ru.yandex.yandexnavi" to "Яндекс Навигатор",
            "ru.dublgis.dgismobile" to "2ГИС",
            "net.osmand" to "OsmAnd",
            "net.osmand.plus" to "OsmAnd+",
            "app.organicmaps" to "Organic Maps",
            "com.mapswithme.maps.pro" to "MAPS.ME",
            "com.waze" to "Waze",
            "com.huawei.maps.app" to "Petal Maps",
            "com.sygic.aura" to "Sygic GPS",
            "com.navitel" to "Навител"
        )
        for ((pkg, fallbackName) in knownNavPackages) {
            if (result.containsKey(pkg)) continue
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                val appLabel = runCatching {
                    val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getApplicationInfo(pkg, 0)
                    }
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(fallbackName)
                result[pkg] = MapAppEntry(
                    id = "pkg:$pkg",
                    label = appLabel,
                    packageName = pkg
                )
            }
        }

        return result.values.toList()
    }

    fun listAllLaunchableApps(context: Context): List<MapAppEntry> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return queryActivitiesCompat(pm, mainIntent)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                MapAppEntry(id = "pkg:$pkg", label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(
        context: Context,
        entry: MapAppEntry,
        lat: Double?,
        lon: Double?,
        splitAdjacent: Boolean = false
    ): Boolean {
        val pm = context.packageManager
        val extraFlags = if (splitAdjacent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_NEW_TASK
        } else {
            Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (!entry.packageName.isNullOrBlank()) {
            if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?z=15")).apply {
                    setPackage(entry.packageName)
                    addFlags(extraFlags)
                }
                if (geo.resolveActivity(pm) != null) {
                    return runCatching { context.startActivity(geo); true }.getOrDefault(false)
                }
            }
            val launch = pm.getLaunchIntentForPackage(entry.packageName)?.apply {
                addFlags(extraFlags)
            }
            if (launch != null) {
                return runCatching { context.startActivity(launch); true }.getOrDefault(false)
            }
        } else if (!entry.webUrl.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(entry.webUrl)).apply {
                addFlags(extraFlags)
            }
            return runCatching { context.startActivity(intent); true }.getOrDefault(false)
        }
        return false
    }

    fun buildCenteredWebUrl(baseUrl: String, lat: Double?, lon: Double?): String {
        if (lat == null || lon == null || (lat == 0.0 && lon == 0.0)) return baseUrl
        val lower = baseUrl.lowercase()
        return when {
            lower.contains("openstreetmap.org") ->
                "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=15/$lat/$lon"
            lower.contains("yandex.") ->
                "https://yandex.ru/maps/?ll=$lon%2C$lat&z=15&pt=$lon%2C$lat"
            lower.contains("google.com/maps") || lower.contains("maps.google") ->
                "https://www.google.com/maps/@$lat,$lon,15z"
            else -> baseUrl
        }
    }

    @Suppress("DEPRECATION")
    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
}
