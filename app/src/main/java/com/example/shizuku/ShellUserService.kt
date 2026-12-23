package com.example.shizuku

import android.content.Context
import android.os.Process
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Isolated privileged process launched by Shizuku via bindUserService.
 * Uses strict parameterized ProcessBuilder arrays, mirrored argument validation,
 * bounded stdout reads, and a hard timeout so commands cannot hang Binder threads.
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
        val validationError = validateCommandArgs(args)
        if (validationError != null) {
            return "EXIT:126\nERR:$validationError"
        }

        return try {
            val process = ProcessBuilder(*args)
                .redirectErrorStream(true)
                .start()

            val output = StringBuilder()
            val truncated = BooleanArray(1)
            val readerThread = Thread {
                runCatching {
                    BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                        val buf = CharArray(4096)
                        while (true) {
                            val read = reader.read(buf)
                            if (read == -1) break
                            val remaining = MAX_OUTPUT_CHARS - output.length
                            if (remaining > 0) {
                                output.append(buf, 0, minOf(read, remaining))
                            } else {
                                truncated[0] = true
                                // Keep draining briefly until process exits or buffer finishes
                                break
                            }
                        }
                    }
                }
            }.apply {
                isDaemon = true
                start()
            }

            val finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                readerThread.join(250)
                return "EXIT:124\nERR:Command timed out after ${TIMEOUT_SECONDS}s"
            }

            readerThread.join(1000)
            val exitCode = process.exitValue()
            val suffix = if (truncated[0]) "\n[output truncated at ${MAX_OUTPUT_CHARS} chars]" else ""
            "EXIT:$exitCode\n$output$suffix"
        } catch (e: Exception) {
            "EXIT:1\nERR:${e.message ?: "Execution failed"}"
        }
    }

    companion object {
        private val ALLOWED_EXECUTABLES = setOf("pm", "appops")
        private val ALLOWED_PM_SUBCOMMANDS = setOf("grant", "revoke")
        private val ALLOWED_APPOPS_SUBCOMMANDS = setOf("get", "set")
        private val ALLOWED_APPOP_MODES = setOf("default", "allow", "ignore", "deny", "foreground")

        private val USER_ID_REGEX = Regex("^[0-9]{1,6}$")
        private val PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")
        private val PERMISSION_REGEX = Regex("^[a-zA-Z0-9._-]+$")
        private val OP_REGEX = Regex("^[A-Z0-9_]+$")

        private const val MAX_OUTPUT_CHARS = 128 * 1024
        private const val TIMEOUT_SECONDS = 10L

        internal fun validateCommandArgs(args: Array<String>): String? {
            if (args.isEmpty()) return "Empty command"
            val executable = args[0]
            if (executable !in ALLOWED_EXECUTABLES) {
                return "Executable not allowed: $executable"
            }

            return when (executable) {
                "pm" -> {
                    // Expected: pm <grant|revoke> --user <id> <pkg> <perm>
                    if (args.size != 6) return "Invalid pm argument count"
                    if (args[1] !in ALLOWED_PM_SUBCOMMANDS) return "Disallowed pm subcommand"
                    if (args[2] != "--user" || !USER_ID_REGEX.matches(args[3])) return "Invalid user id"
                    if (!PACKAGE_REGEX.matches(args[4])) return "Invalid package name"
                    if (!PERMISSION_REGEX.matches(args[5])) return "Invalid permission name"
                    null
                }
                "appops" -> {
                    // Expected: appops get --user <id> <pkg> OR appops set --user <id> <pkg> <OP> <mode>
                    if (args.size < 5) return "Invalid appops argument count"
                    val sub = args[1]
                    if (sub !in ALLOWED_APPOPS_SUBCOMMANDS) return "Disallowed appops subcommand"
                    if (args[2] != "--user" || !USER_ID_REGEX.matches(args[3])) return "Invalid user id"
                    if (!PACKAGE_REGEX.matches(args[4])) return "Invalid package name"
                    when (sub) {
                        "get" -> if (args.size != 5) "Invalid appops get arguments" else null
                        "set" -> {
                            if (args.size != 7) return "Invalid appops set arguments"
                            if (!OP_REGEX.matches(args[5])) return "Invalid AppOp name"
                            if (args[6] !in ALLOWED_APPOP_MODES) return "Invalid AppOp mode"
                            null
                        }
                        else -> "Disallowed appops subcommand"
                    }
                }
                else -> "Executable not allowed: $executable"
            }
        }
    }
}
