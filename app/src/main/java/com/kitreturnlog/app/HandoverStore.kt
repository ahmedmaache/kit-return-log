package com.kitreturnlog.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.time.Instant

enum class ItemStatus(val label: String) {
    PENDING("Pending"),
    RETURNED("Returned"),
    DAMAGED("Damaged"),
    MISSING("Missing"),
}

data class GearItem(val name: String, val status: ItemStatus = ItemStatus.PENDING)

data class Handover(
    val id: String,
    val title: String,
    val notes: String,
    val createdAt: Long,
    val items: List<GearItem>,
)

class HandoverStore(context: Context) {
    private val directory = context.noBackupFilesDir
    private val path = File(directory, "handovers.json").toPath()
    private var lastReadRecords: List<Handover>? = null

    @Throws(IOException::class)
    fun load(): List<Handover> = synchronized(storageLock) {
        lastReadRecords = null
        val records = readRecords()
        lastReadRecords = records.map { it.copy(items = it.items.toList()) }
        records
    }

    fun save(records: List<Handover>): Boolean = synchronized(storageLock) {
        try {
            val currentRecords = readRecords()
            if (currentRecords != lastReadRecords) return@synchronized false
            val updatedRecords = records.map { it.copy(items = it.items.toList()) }
            if (updatedRecords == currentRecords) return@synchronized true

            val data = encode(updatedRecords).toByteArray(Charsets.UTF_8)
            val temporary = File.createTempFile("handovers-", ".tmp", directory)
            try {
                temporary.outputStream().use { output ->
                    output.write(data)
                    output.fd.sync()
                }
                Files.move(temporary.toPath(), path, ATOMIC_MOVE, REPLACE_EXISTING)
            } finally {
                temporary.delete()
            }
            lastReadRecords = updatedRecords
            true
        } catch (_: IOException) {
            false
        } catch (_: JSONException) {
            false
        }
    }

    private fun readRecords(): List<Handover> {
        val contents = try {
            String(Files.readAllBytes(path), Charsets.UTF_8)
        } catch (_: NoSuchFileException) {
            return emptyList()
        }

        return try {
            val document = JSONObject(contents)
            if (document.getInt("version") != FORMAT_VERSION) {
                throw IOException("Unsupported handover storage version.")
            }
            val records = document.getJSONArray("records")
            List(records.length()) { index ->
                val record = records.getJSONObject(index)
                val items = record.getJSONArray("items")
                Handover(
                    id = record.getString("id"),
                    title = record.getString("title"),
                    notes = record.getString("notes"),
                    createdAt = record.getLong("createdAt"),
                    items = List(items.length()) { itemIndex ->
                        val item = items.getJSONObject(itemIndex)
                        GearItem(item.getString("name"), ItemStatus.valueOf(item.getString("status")))
                    },
                )
            }
        } catch (error: JSONException) {
            throw IOException("Unable to read saved handovers.", error)
        } catch (error: IllegalArgumentException) {
            throw IOException("Unable to read saved handover item status.", error)
        }
    }

    private fun encode(records: List<Handover>): String {
        val serializedRecords = JSONArray()
        for (record in records) {
            val items = JSONArray()
            for (item in record.items) {
                items.put(JSONObject().put("name", item.name).put("status", item.status.name))
            }
            serializedRecords.put(
                JSONObject()
                    .put("id", record.id)
                    .put("title", record.title)
                    .put("notes", record.notes)
                    .put("createdAt", record.createdAt)
                    .put("items", items),
            )
        }
        return JSONObject().put("version", FORMAT_VERSION).put("records", serializedRecords).toString()
    }

    private companion object {
        const val FORMAT_VERSION = 1
        val storageLock = Any()
    }
}

fun exportCsv(record: Handover): String = buildString {
    val timestamp = Instant.ofEpochMilli(record.createdAt).toString()
    val title = spreadsheetText(record.title)
    val notes = spreadsheetText(record.notes)
    appendRow("Handover", "Created at (UTC)", "Notes", "Item", "Status")
    if (record.items.isEmpty()) appendRow(title, timestamp, notes, "", "")
    for (item in record.items) {
        appendRow(title, timestamp, notes, spreadsheetText(item.name), item.status.label)
    }
}

private fun spreadsheetText(value: String): String {
    val firstContent = value.firstOrNull { !it.isWhitespace() && it != '\uFEFF' }
    val startsWithLineControl = value.startsWith('\t') || value.startsWith('\r') || value.startsWith('\n')
    val startsWithFormula = firstContent != null && firstContent in "=+-@＝＋－＠"
    return if (startsWithLineControl || startsWithFormula) "'$value" else value
}

private fun StringBuilder.appendRow(vararg fields: String) {
    fields.joinTo(this, separator = ",", postfix = "\r\n") { value ->
        "\"${value.replace("\"", "\"\"")}\""
    }
}
