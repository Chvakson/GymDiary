package ru.arifhusnain.gymdiary.data.exporting

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import ru.arifhusnain.gymdiary.data.repository.WorkoutSpreadsheet
import java.io.File

object WorkoutExcelShare {
    fun writeAndShare(context: Context, spreadsheet: WorkoutSpreadsheet) {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, spreadsheet.fileName)
        file.writeText(spreadsheet.xml, Charsets.UTF_8)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.ms-excel"
            clipData = ClipData.newRawUri("", uri)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, spreadsheet.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Выгрузить в Excel"))
    }
}
