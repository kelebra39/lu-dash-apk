package com.example.connectivity

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ApkShareHelper {
    private const val SHARED_APK_NAME = "LuAZ-969M-Dash.apk"

    suspend fun shareInstalledApk(context: Context): Result<Unit> = runCatching {
        val outFile = withContext(Dispatchers.IO) {
            val sourcePath = context.applicationInfo.publicSourceDir
                ?: context.applicationInfo.sourceDir
                ?: error("APK файл не найден")
            val sourceFile = File(sourcePath)
            require(sourceFile.exists()) { "Исходный APK недоступен" }

            val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
            val targetFile = File(shareDir, SHARED_APK_NAME)
            val needsCopy = !targetFile.exists() ||
                targetFile.length() != sourceFile.length() ||
                targetFile.lastModified() < sourceFile.lastModified()

            if (needsCopy) {
                sourceFile.inputStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
            }
            targetFile
        }

        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, outFile)

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "ЛуАЗ Панель — APK для установки")
            putExtra(
                Intent.EXTRA_TEXT,
                "Установочный APK-файл цифровой приборной панели ЛуАЗ-969М (Android 7.1.2+)."
            )
            clipData = ClipData.newUri(context.contentResolver, SHARED_APK_NAME, apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(sendIntent, "Отправить APK на другое устройство").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
