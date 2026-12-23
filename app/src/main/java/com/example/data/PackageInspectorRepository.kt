package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.example.model.AppDetailData
import com.example.model.AppOpEntry
import com.example.model.AppOpMode
import com.example.model.AppPermissionItem
import com.example.model.ControlCapability
import com.example.model.InstalledApp
import com.example.model.PackageScope
import com.example.model.ProtectionKind
import com.example.model.ShizukuState
import com.example.shizuku.ShizukuManager
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PackageInspectorRepository(
    private val context: Context,
    private val shizukuManager: ShizukuManager,
) {
    private val pm: PackageManager = context.packageManager
    private val protectionCache = ConcurrentHashMap<String, ProtectionKind>()
    private val labelCache = ConcurrentHashMap<String, String>()

    suspend fun loadApps(
        scope: PackageScope,
        modifiedCountByPackage: Map<String, Int> = emptyMap(),
    ): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launchablePackages = queryLaunchablePackages()
        val packages: List<PackageInfo> = getInstalledPackagesCompat(
            flags = PackageManager.GET_PERMISSIONS
        )

        val result = packages.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            val isLaunchable = pkgInfo.packageName in launchablePackages
            if (scope == PackageScope.LAUNCHABLE && !isLaunchable) {
                return@mapNotNull null
            }

            val requested = pkgInfo.requestedPermissions ?: emptyArray()
            val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)
            var grantedCount = 0
            var runtimeCount = 0
            var hiddenCount = 0

            requested.forEachIndexed { index, permName ->
                val isGranted = index < flags.size &&
                    (flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                if (isGranted) grantedCount++

                val protection = getProtectionKind(permName)
                if (protection == ProtectionKind.RUNTIME) {
                    runtimeCount++
                } else {
                    hiddenCount++
                }
            }

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkgInfo.packageName)
            val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

            InstalledApp(
                packageName = pkgInfo.packageName,
                label = label,
                versionName = pkgInfo.versionName ?: "—",
                versionCode = versionCode,
                targetSdk = appInfo.targetSdkVersion,
                uid = appInfo.uid,
                isSystemApp = isSystem,
                isLaunchable = isLaunchable,
                icon = icon,
                totalPermissions = requested.size,
                grantedPermissions = grantedCount,
                runtimePermissions = runtimeCount,
                hiddenPermissions = hiddenCount,
                modifiedCount = modifiedCountByPackage[pkgInfo.packageName] ?: 0,
            )
        }

        result.sortedWith(
            compareByDescending<InstalledApp> { it.modifiedCount > 0 }
                .thenBy { it.label.lowercase() }
        )
    }

    suspend fun loadAppDetail(packageName: String): AppDetailData? = withContext(Dispatchers.IO) {
        val pkgInfo = runCatching {
            getPackageInfoCompat(packageName, PackageManager.GET_PERMISSIONS)
        }.getOrNull() ?: return@withContext null

        val appInfo = pkgInfo.applicationInfo ?: return@withContext null
        val launchablePackages = queryLaunchablePackages()

        // Fetch live AppOps if Shizuku is connected
        val isShizukuConnected = shizukuManager.state.value is ShizukuState.Connected
        var appOpsLoaded = false
        var appOpsError: String? = null
        val liveOps: List<AppOpEntry> = if (isShizukuConnected) {
            val result = shizukuManager.getAppOpsRaw(packageName)
            if (result.isSuccess) {
                appOpsLoaded = true
                AppOpsParser.parse(result.output)
            } else {
                appOpsError = result.output.ifBlank { "Unable to read AppOps output." }
                emptyList()
            }
        } else {
            emptyList()
        }

        val liveOpMap = buildMap {
            liveOps.forEach { entry ->
                val existing = get(entry.opName)
                if (existing == null || entry.isUidMode) {
                    put(entry.opName, entry)
                }
            }
        }
        val requested = pkgInfo.requestedPermissions ?: emptyArray()
        val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)

        var grantedCount = 0
        var runtimeCount = 0
        var hiddenCount = 0

        val permissionItems = requested.mapIndexed { index, permName ->
            val isGranted = index < flags.size &&
                (flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            if (isGranted) grantedCount++

            val protectionKind = getProtectionKind(permName)
            val isRuntime = protectionKind == ProtectionKind.RUNTIME
            if (isRuntime) runtimeCount++ else hiddenCount++

            val systemLabel = getSystemPermissionLabel(permName)
            val meta = PermissionDictionary.resolvePermission(permName, systemLabel)
            val mappedOp = meta.mappedAppOp
            val liveOpEntry = mappedOp?.let { liveOpMap[it] }
            val liveOpMode: AppOpMode? = liveOpEntry?.mode

            val controlCapability = when {
                isRuntime -> ControlCapability.RUNTIME_TOGGLE
                mappedOp != null -> ControlCapability.APPOP_OVERRIDE
                else -> ControlCapability.OS_LOCKED
            }

            AppPermissionItem(
                name = permName,
                label = meta.label,
                description = meta.description,
                protectionKind = protectionKind,
                category = meta.category,
                isGranted = isGranted,
                isRuntime = isRuntime,
                mappedAppOp = mappedOp,
                liveAppOpMode = liveOpMode,
                controlCapability = controlCapability,
                osLockReason = meta.osLockReason,
                isAppOpAvailableOnDevice = liveOpEntry != null,
            )
        }.sortedWith(
            compareByDescending<AppPermissionItem> { it.isModifiedOrRestricted }
                .thenBy {
                    when (it.controlCapability) {
                        ControlCapability.RUNTIME_TOGGLE -> 0
                        ControlCapability.APPOP_OVERRIDE -> 1
                        ControlCapability.OS_LOCKED -> 2
                    }
                }
                .thenByDescending { it.isGranted }
                .thenBy { it.label.lowercase() }
        )

        val modifiedOpsCount = liveOps.count { it.isModified }
        val revokedRuntimeCount = permissionItems.count { it.isRuntime && !it.isGranted }
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

        val app = InstalledApp(
            packageName = pkgInfo.packageName,
            label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgInfo.packageName),
            versionName = pkgInfo.versionName ?: "—",
            versionCode = versionCode,
            targetSdk = appInfo.targetSdkVersion,
            uid = appInfo.uid,
            isSystemApp = isSystem,
            isLaunchable = pkgInfo.packageName in launchablePackages,
            icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull(),
            totalPermissions = requested.size,
            grantedPermissions = grantedCount,
            runtimePermissions = runtimeCount,
            hiddenPermissions = hiddenCount,
            modifiedCount = modifiedOpsCount + revokedRuntimeCount,
        )

        AppDetailData(
            app = app,
            permissions = permissionItems,
            appOps = liveOps,
            appOpsLoaded = appOpsLoaded,
            appOpsError = appOpsError,
        )
    }

    private fun queryLaunchablePackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolveInfos.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun getInstalledPackagesCompat(flags: Int): List<PackageInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags)
        }
    }

    private fun getPackageInfoCompat(packageName: String, flags: Int): PackageInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, flags)
        }
    }

    private fun getProtectionKind(permissionName: String): ProtectionKind {
        protectionCache[permissionName]?.let { return it }
        val resolved = try {
            val info = pm.getPermissionInfo(permissionName, 0)
            val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.protection
            } else {
                @Suppress("DEPRECATION")
                info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.protectionFlags
            } else {
                @Suppress("DEPRECATION")
                info.protectionLevel and PermissionInfo.PROTECTION_MASK_FLAGS
            }
            when {
                base == PermissionInfo.PROTECTION_DANGEROUS -> ProtectionKind.RUNTIME
                (flags and PermissionInfo.PROTECTION_FLAG_PRIVILEGED) != 0 -> ProtectionKind.PRIVILEGED
                base == PermissionInfo.PROTECTION_SIGNATURE -> ProtectionKind.SIGNATURE
                base == PermissionInfo.PROTECTION_NORMAL -> ProtectionKind.INSTALL
                else -> ProtectionKind.CUSTOM
            }
        } catch (_: Exception) {
            if (permissionName.startsWith("android.permission.")) ProtectionKind.INSTALL
            else ProtectionKind.CUSTOM
        }
        protectionCache[permissionName] = resolved
        return resolved
    }

    private fun getSystemPermissionLabel(permissionName: String): String? {
        labelCache[permissionName]?.let { cached ->
            return cached.ifEmpty { null }
        }
        val resolved = try {
            val info = pm.getPermissionInfo(permissionName, 0)
            info.loadLabel(pm)?.toString()
        } catch (_: Exception) {
            null
        }
        labelCache[permissionName] = resolved.orEmpty()
        return resolved
    }
}
