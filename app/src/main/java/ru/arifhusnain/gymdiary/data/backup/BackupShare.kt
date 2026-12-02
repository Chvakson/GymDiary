package ru.arifhusnain.gymdiary.data.backup

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object BackupShare {
    fun writeAndShare(
        context: Context,
        json: String,
        filePrefix: String,
        chooserTitle: String,
    ) {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val stamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val fileName = "$filePrefix-$stamp.json"
        val file = File(dir, fileName)
        file.writeText(json, Charsets.UTF_8)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            clipData = ClipData.newRawUri("", uri)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    fun readUri(context: Context, uri: Uri): String {
        context.contentResolver.openInputStream(uri)?.use { input ->
            return input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Не удалось прочитать файл")
    }
}
