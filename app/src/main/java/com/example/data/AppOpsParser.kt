package com.example.data

import com.example.model.AppOpEntry
import com.example.model.AppOpMode

object AppOpsParser {

    private val LINE_REGEX = Regex("^(?:(Uid mode):\\s+)?([A-Z0-9_]+):\\s+([a-zA-Z]+)(?:;\\s*(.*))?$")

    /**
     * Parses raw output of `appops get --user <userId> <package>` into structured AppOpEntry items.
     */
    fun parse(rawOutput: String): List<AppOpEntry> {
        if (rawOutput.isBlank() || rawOutput.contains("No operations.", ignoreCase = true)) {
            return emptyList()
        }

        val entries = mutableListOf<AppOpEntry>()
        rawOutput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { line ->
                val match = LINE_REGEX.matchEntire(line) ?: return@forEach
                val isUidMode = match.groupValues[1].isNotEmpty()
                val opName = match.groupValues[2]
                val rawMode = match.groupValues[3]
                val details = match.groupValues[4].trim()
                val mode = AppOpMode.fromRaw(rawMode)
                entries += AppOpEntry(
                    opName = opName,
                    mode = mode,
                    isUidMode = isUidMode,
                    details = details,
                    description = PermissionDictionary.describeAppOp(opName),
                    isModified = mode != AppOpMode.DEFAULT &&
                        mode != AppOpMode.ALLOW &&
                        mode != AppOpMode.FOREGROUND,
                )
            }

        return entries.sortedWith(
            compareByDescending<AppOpEntry> { it.isModified }
                .thenBy { it.isUidMode }
                .thenBy { it.opName }
        )
    }
}
