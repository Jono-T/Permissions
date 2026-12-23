package com.example.shizuku

import android.content.Context
import android.os.Process
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Isolated privileged process launched by Shizuku via bindUserService.
 * Uses strict parameterized ProcessBuilder argument arrays (never raw shell string interpolation).
 */
@Keep
class ShellUserService : IShellService.Stub {

    @Suppress("unused")
    constructor() : super()

    @Suppress("unused")
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun destroy() {
        exitProcess(0)
    }

    override fun getProcessUid(): Int = Process.myUid()

    override fun execCommand(args: Array<String>?): String {
        if (args.isNullOrEmpty()) {
            return "EXIT:1\nERR:Empty command"
        }
        val executable = args[0]
        if (executable !in ALLOWED_EXECUTABLES) {
            return "EXIT:126\nERR:Executable not allowed: $executable"
        }

        return try {
            val process = ProcessBuilder(*args)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText()
            }
            val exitCode = process.waitFor()
            "EXIT:$exitCode\n$output"
        } catch (e: Exception) {
            "EXIT:1\nERR:${e.message ?: "Execution failed"}"
        }
    }

    companion object {
        private val ALLOWED_EXECUTABLES = setOf("pm", "appops", "cmd")
    }
}
