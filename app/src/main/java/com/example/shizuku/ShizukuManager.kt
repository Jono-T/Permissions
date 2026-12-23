package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Process
import com.example.BuildConfig
import com.example.model.AppOpMode
import com.example.model.ShellResult
import com.example.model.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class ShizukuManager(private val context: Context) {

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.Stopped)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var shellService: IShellService? = null

    private var isServiceBound = false
    private var listenersRegistered = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ShellUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shell_service")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null || !binder.pingBinder()) {
                _state.value = ShizukuState.Error("Shizuku service binder is inactive.")
                return
            }
            val service = IShellService.Stub.asInterface(binder)
            shellService = service
            isServiceBound = true
            try {
                val uid = service.processUid
                val serverVersion = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
                _state.value = ShizukuState.Connected(uid = uid, serverVersion = serverVersion)
            } catch (e: Exception) {
                _state.value = ShizukuState.Error(e.message ?: "Failed to query Shizuku UID.")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            isServiceBound = false
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        isServiceBound = false
        _state.value = ShizukuState.Stopped
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindShellService()
                } else {
                    _state.value = ShizukuState.PermissionRequired
                }
            }
        }

    fun registerListeners() {
        if (listenersRegistered) {
            refreshStatus()
            return
        }
        listenersRegistered = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        listenersRegistered = false
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
        unbindShellService()
    }

    fun isShizukuAppInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun refreshStatus() {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            shellService = null
            isServiceBound = false
            _state.value = if (isShizukuAppInstalled()) {
                ShizukuState.Stopped
            } else {
                ShizukuState.NotInstalled
            }
            return
        }

        val permissionGranted = runCatching {
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        if (!permissionGranted) {
            _state.value = ShizukuState.PermissionRequired
            return
        }

        if (_state.value is ShizukuState.Connecting) {
            return
        }

        if (shellService != null && isServiceBound) {
            val uid = runCatching { shellService?.processUid }.getOrNull()
            if (uid != null) {
                val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
                _state.value = ShizukuState.Connected(uid = uid, serverVersion = version)
                return
            }
        }

        bindShellService()
    }

    fun requestPermission() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            refreshStatus()
            return
        }
        runCatching {
            if (Shizuku.isPreV11()) {
                _state.value = ShizukuState.Error("Shizuku v11 or newer is required.")
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindShellService()
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                _state.value = ShizukuState.PermissionRequired
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            } else {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            }
        }.onFailure { error ->
            _state.value = ShizukuState.Error(error.message ?: "Unable to request Shizuku permission.")
        }
    }

    fun bindShellService() {
        _state.value = ShizukuState.Connecting
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure { error ->
            _state.value = ShizukuState.Error(error.message ?: "Failed to bind Shizuku UserService.")
        }
    }

    fun unbindShellService() {
        val wasConnecting = _state.value is ShizukuState.Connecting
        if (isServiceBound || shellService != null || wasConnecting) {
            runCatching {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
        }
        shellService = null
        isServiceBound = false
        if (wasConnecting) {
            _state.value = ShizukuState.Stopped
        }
    }

    suspend fun runCommand(args: List<String>): ShellResult = withContext(Dispatchers.IO) {
        val service = shellService
            ?: return@withContext ShellResult(
                exitCode = 127,
                output = "Shizuku is not connected. Open the Shizuku tab to connect."
            )

        return@withContext try {
            val raw = service.execCommand(args.toTypedArray()) ?: "EXIT:1\nNo output"
            val firstNewline = raw.indexOf('\n')
            if (raw.startsWith("EXIT:") && firstNewline > 5) {
                val code = raw.substring(5, firstNewline).trim().toIntOrNull() ?: 1
                val body = raw.substring(firstNewline + 1).trim()
                ShellResult(exitCode = code, output = body)
            } else {
                ShellResult(exitCode = 0, output = raw.trim())
            }
        } catch (e: Exception) {
            ShellResult(exitCode = 1, output = e.message ?: "Remote shell call failed.")
        }
    }

    suspend fun grantPermission(packageName: String, permission: String): ShellResult {
        if (!isValidPackageName(packageName) || !isValidPermissionName(permission)) {
            return ShellResult(2, "Invalid package or permission name.")
        }
        return runCommand(listOf("pm", "grant", "--user", currentUserId(), packageName, permission))
    }

    suspend fun revokePermission(packageName: String, permission: String): ShellResult {
        if (!isValidPackageName(packageName) || !isValidPermissionName(permission)) {
            return ShellResult(2, "Invalid package or permission name.")
        }
        return runCommand(listOf("pm", "revoke", "--user", currentUserId(), packageName, permission))
    }

    suspend fun getAppOpsRaw(packageName: String): ShellResult {
        if (!isValidPackageName(packageName)) {
            return ShellResult(2, "Invalid package name.")
        }
        return runCommand(listOf("appops", "get", "--user", currentUserId(), packageName))
    }

    suspend fun setAppOp(packageName: String, opName: String, mode: AppOpMode): ShellResult {
        if (!isValidPackageName(packageName) || !isValidOpName(opName)) {
            return ShellResult(2, "Invalid package or AppOp identifier.")
        }
        return runCommand(
            listOf("appops", "set", "--user", currentUserId(), packageName, opName, mode.cliValue)
        )
    }

    fun getCurrentUserId(): String = (Process.myUid() / 100_000).toString()

    private fun currentUserId(): String = getCurrentUserId()

    companion object {
        const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
        const val SHIZUKU_PLAY_URL = "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"
        const val SHIZUKU_GUIDE_URL = "https://shizuku.rikka.app/guide/setup/"
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 1042

        private val PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")
        private val PERMISSION_REGEX = Regex("^[a-zA-Z0-9._-]+$")
        private val OP_REGEX = Regex("^[A-Z0-9_]+$")

        fun isValidPackageName(value: String): Boolean = PACKAGE_REGEX.matches(value)
        fun isValidPermissionName(value: String): Boolean = PERMISSION_REGEX.matches(value)
        fun isValidOpName(value: String): Boolean = OP_REGEX.matches(value)
    }
}
