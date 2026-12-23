package com.example.model

import android.graphics.drawable.Drawable

sealed interface ShizukuState {
    data object NotInstalled : ShizukuState
    data object Stopped : ShizukuState
    data object PermissionRequired : ShizukuState
    data object Connecting : ShizukuState
    data class Connected(
        val uid: Int,
        val serverVersion: Int,
    ) : ShizukuState {
        val isRootMode: Boolean get() = uid == 0
        val modeLabel: String get() = if (isRootMode) "Root (UID 0)" else "ADB Shell (UID $uid)"
    }
    data class Error(val message: String) : ShizukuState
}

enum class PackageScope {
    LAUNCHABLE,
    ALL,
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class AppListFilter {
    ALL,
    USER,
    SYSTEM,
    MODIFIED,
}

enum class DetailTab {
    PERMISSIONS,
    APP_OPS,
    HIDDEN_CUSTOM,
}

enum class PermissionFilter {
    ALL,
    GRANTED,
    DENIED,
    CONTROLLABLE,
    OS_LOCKED,
}

enum class ProtectionKind(val label: String) {
    RUNTIME("Runtime"),
    INSTALL("Install"),
    SIGNATURE("Signature"),
    PRIVILEGED("Privileged"),
    CUSTOM("Custom"),
}

enum class PermissionCategory(val label: String) {
    NOTIFICATIONS("Notifications"),
    CAMERA_MEDIA("Camera & Media"),
    FOREGROUND_BG("Foreground & Background"),
    AUDIO("Audio"),
    PUSH_MESSAGING("Push & Messaging"),
    CONNECTIVITY_NFC("Connectivity & NFC"),
    LOCATION("Location"),
    SENSORS_SCREEN("Screen & Sensors"),
    CONTACTS_PHONE("Phone & Contacts"),
    STORAGE("Storage & Files"),
    SYSTEM_OTHER("System & Other"),
}

enum class ControlCapability {
    RUNTIME_TOGGLE,
    APPOP_OVERRIDE,
    OS_LOCKED,
}

enum class AppOpMode(val cliValue: String, val label: String) {
    DEFAULT("default", "Default"),
    ALLOW("allow", "Allow"),
    IGNORE("ignore", "Ignore"),
    DENY("deny", "Deny"),
    FOREGROUND("foreground", "Foreground");

    companion object {
        fun fromRaw(raw: String?): AppOpMode {
            val normalized = raw?.trim()?.lowercase() ?: return DEFAULT
            return entries.firstOrNull { it.cliValue == normalized } ?: when (normalized) {
                "errored" -> DENY
                else -> DEFAULT
            }
        }
    }
}

data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val uid: Int,
    val isSystemApp: Boolean,
    val isLaunchable: Boolean,
    val icon: Drawable?,
    val totalPermissions: Int,
    val grantedPermissions: Int,
    val runtimePermissions: Int,
    val hiddenPermissions: Int,
    val modifiedCount: Int,
)

data class AppPermissionItem(
    val name: String,
    val label: String,
    val description: String,
    val protectionKind: ProtectionKind,
    val category: PermissionCategory,
    val isGranted: Boolean,
    val isRuntime: Boolean,
    val mappedAppOp: String?,
    val liveAppOpMode: AppOpMode?,
    val controlCapability: ControlCapability,
    val osLockReason: String?,
    val isAppOpAvailableOnDevice: Boolean = false,
) {
    val isModifiedOrRestricted: Boolean
        get() = (isRuntime && !isGranted) ||
            (liveAppOpMode != null &&
                liveAppOpMode != AppOpMode.DEFAULT &&
                liveAppOpMode != AppOpMode.ALLOW &&
                liveAppOpMode != AppOpMode.FOREGROUND)
}

data class AppOpEntry(
    val opName: String,
    val mode: AppOpMode,
    val isUidMode: Boolean,
    val details: String,
    val description: String,
    val isModified: Boolean,
)

data class AppDetailData(
    val app: InstalledApp,
    val permissions: List<AppPermissionItem>,
    val appOps: List<AppOpEntry>,
    val appOpsLoaded: Boolean,
    val appOpsError: String? = null,
)

data class ScriptCommand(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val label: String,
    val command: String,
    val rollbackCommand: String?,
    val isCommentOnly: Boolean = false,
    val enabled: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class ShellResult(
    val exitCode: Int,
    val output: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
}
