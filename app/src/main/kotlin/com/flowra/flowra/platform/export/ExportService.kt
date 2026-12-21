package com.flowra.flowra.platform.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.Task
import java.io.File

/**
 * Generates RFC 4180 CSV exports for expenses and tasks and writes them via SAF or MediaStore/external storage.
 */
object ExportService {

    fun safeFileLabel(label: String): String =
        label.replace(Regex("[^\\w\\s]"), "").replace(" ", "_")

    fun expensesFileName(monthLabel: String): String =
        "flowraa_expenses_${safeFileLabel(monthLabel)}.csv"

    fun tasksFileName(label: String): String =
        "flowraa_tasks_${safeFileLabel(label)}.csv"

    fun buildExpensesCsv(expenses: List<Expense>): String {
        val header = listOf("Date", "Amount", "Category", "Note", "Payment Method")
        val rows = buildList {
            add(header)
            expenses.forEach { e ->
                add(
                    listOf(
                        e.date,
                        e.amount.toString(),
                        e.category,
                        e.note ?: "",
                        e.paymentMethod ?: "",
                    ),
                )
            }
        }
        return toCsvString(rows)
    }

    fun buildTasksCsv(tasks: List<Task>): String {
        val header = listOf(
            "Date",
            "Title",
            "Subject",
            "Start Time",
            "End Time",
            "Priority",
            "Status",
            "Repeat",
            "Notes",
        )
        val rows = buildList {
            add(header)
            tasks.forEach { t ->
                add(
                    listOf(
                        t.date,
                        t.title,
                        t.subject ?: "",
                        t.startTime,
                        t.endTime,
                        t.priority,
                        t.status,
                        t.repeatType,
                        t.notes ?: "",
                    ),
                )
            }
        }
        return toCsvString(rows)
    }

    fun toCsvString(rows: List<List<String>>): String =
        rows.joinToString(separator = "\r\n") { row ->
            row.joinToString(separator = ",") { cell -> escapeCsvCell(cell) }
        }

    fun escapeCsvCell(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun writeCsvToUri(context: Context, uri: Uri, csvContent: String): Result<String> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(csvContent.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream for $uri")
        uri.toString()
    }

    fun saveCsvToDeviceStorage(
        context: Context,
        fileName: String,
        csvContent: String,
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Flowraa")
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(csvContent.toByteArray(Charsets.UTF_8))
                }
                return "Downloads/Flowraa/$fileName"
            }
        }

        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val exportDir = File(baseDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.writeText(csvContent, Charsets.UTF_8)
        return file.absolutePath
    }
}
