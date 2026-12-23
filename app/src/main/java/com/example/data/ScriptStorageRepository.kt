package com.example.data

import android.content.Context
import com.example.model.ScriptCommand
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ScriptStorageRepository(private val context: Context) {

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    suspend fun loadCommands(): List<ScriptCommand> = withContext(Dispatchers.IO) {
        val target = file
        if (!target.exists()) return@withContext emptyList()
        runCatching {
            val raw = target.readText(Charsets.UTF_8)
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val pkg = obj.optString("packageName")
                    val cmd = obj.optString("command")
                    if (id.isBlank() || pkg.isBlank() || cmd.isBlank()) continue
                    add(
                        ScriptCommand(
                            id = id,
                            packageName = pkg,
                            appLabel = obj.optString("appLabel", pkg),
                            label = obj.optString("label", cmd),
                            command = cmd,
                            rollbackCommand = obj.optString("rollbackCommand").ifBlank { null },
                            isCommentOnly = obj.optBoolean("isCommentOnly", false),
                            enabled = obj.optBoolean("enabled", true),
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCommands(commands: List<ScriptCommand>) = withContext(Dispatchers.IO) {
        runCatching {
            val array = JSONArray()
            commands.forEach { cmd ->
                array.put(
                    JSONObject().apply {
                        put("id", cmd.id)
                        put("packageName", cmd.packageName)
                        put("appLabel", cmd.appLabel)
                        put("label", cmd.label)
                        put("command", cmd.command)
                        put("rollbackCommand", cmd.rollbackCommand.orEmpty())
                        put("isCommentOnly", cmd.isCommentOnly)
                        put("enabled", cmd.enabled)
                        put("timestampMs", cmd.timestampMs)
                    }
                )
            }
            val tempFile = File(context.filesDir, "$FILE_NAME.tmp")
            tempFile.writeText(array.toString(), Charsets.UTF_8)
            if (!tempFile.renameTo(file)) {
                file.writeText(array.toString(), Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "staged_scripts.json"
    }
}
