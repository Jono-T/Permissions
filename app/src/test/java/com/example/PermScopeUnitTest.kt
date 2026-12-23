package com.example

import com.example.data.AppOpsParser
import com.example.data.PermissionDictionary
import com.example.data.ScriptBuilder
import com.example.model.AppOpMode
import com.example.model.ScriptCommand
import com.example.shizuku.ShellUserService
import com.example.shizuku.ShizukuManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PermScopeUnitTest {

    @Test
    fun parseAppOpsHandlesUidModesAndForegroundNotModified() {
        val sample = """
            Uid mode: POST_NOTIFICATION: ignore; time=+10m ago
            CAMERA: foreground; time=+2d ago
            START_FOREGROUND: deny; rejectTime=+3m ago
            MODIFY_AUDIO_SETTINGS: default
        """.trimIndent()

        val parsed = AppOpsParser.parse(sample)
        assertEquals(4, parsed.size)

        val postNotif = parsed.first { it.opName == "POST_NOTIFICATION" }
        assertTrue(postNotif.isUidMode)
        assertEquals(AppOpMode.IGNORE, postNotif.mode)
        assertTrue(postNotif.isModified)

        val startFg = parsed.first { it.opName == "START_FOREGROUND" }
        assertEquals(AppOpMode.DENY, startFg.mode)
        assertTrue(startFg.isModified)

        val camera = parsed.first { it.opName == "CAMERA" }
        assertEquals(AppOpMode.FOREGROUND, camera.mode)
        assertFalse(camera.isModified)
    }

    @Test
    fun permissionDictionaryResolvesUserPromptExamples() {
        val fgCamera = PermissionDictionary.resolvePermission(
            "android.permission.FOREGROUND_SERVICE_CAMERA", null
        )
        assertEquals("START_FOREGROUND", fgCamera.mappedAppOp)
        assertNotNull(fgCamera.osLockReason)

        val dynReceiver = PermissionDictionary.resolvePermission(
            "app.morphe.android.youtube.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", "?"
        )
        assertTrue(dynReceiver.label.isNotBlank() && dynReceiver.label != "?")
        assertNotNull(dynReceiver.osLockReason)

        val c2dMsg = PermissionDictionary.resolvePermission(
            "app.morphe.android.youtube.permission.C2D_MESSAGE", null
        )
        assertTrue(c2dMsg.label.contains("C2D_MESSAGE"))

        val c2dmRecv = PermissionDictionary.resolvePermission(
            "app.revanced.android.c2dm.permission.RECEIVE", null
        )
        assertTrue(c2dmRecv.label.contains("C2DM", ignoreCase = true))

        val gservices = PermissionDictionary.resolvePermission(
            "com.google.android.providers.gsf.permission.READ_GSERVICES", null
        )
        assertNotNull(gservices.osLockReason)
    }

    @Test
    fun shizukuAndUserServiceValidatorsRejectUnsafeCalls() {
        assertTrue(ShizukuManager.isValidPackageName("app.morphe.android.youtube"))
        assertTrue(ShizukuManager.isValidPermissionName("android.permission.FOREGROUND_SERVICE_CAMERA"))
        assertTrue(ShizukuManager.isValidOpName("START_FOREGROUND"))

        assertFalse(ShizukuManager.isValidPackageName("com.foo; rm -rf /"))
        assertFalse(ShizukuManager.isValidPermissionName("perm$(id)"))
        assertFalse(ShizukuManager.isValidOpName("CAMERA && echo hi"))

        // Mirrored validation inside ShellUserService
        assertNull(
            ShellUserService.validateCommandArgs(
                arrayOf("pm", "revoke", "--user", "0", "app.morphe.android.youtube", "android.permission.POST_NOTIFICATIONS")
            )
        )
        assertNull(
            ShellUserService.validateCommandArgs(
                arrayOf("appops", "set", "--user", "10", "app.morphe.android.youtube", "START_FOREGROUND", "ignore")
            )
        )
        assertNull(
            ShellUserService.validateCommandArgs(
                arrayOf("appops", "get", "--user", "0", "app.morphe.android.youtube")
            )
        )
        assertNotNull(ShellUserService.validateCommandArgs(arrayOf("cmd", "package", "list")))
        assertNotNull(
            ShellUserService.validateCommandArgs(
                arrayOf("appops", "set", "--user", "0", "com.evil;id", "CAMERA", "ignore")
            )
        )
        assertNotNull(
            ShellUserService.validateCommandArgs(
                arrayOf("pm", "uninstall", "--user", "0", "com.example")
            )
        )
    }

    @Test
    fun scriptBuilderFormatsAdbPrefixRollbackAndUserFlag() {
        val commands = listOf(
            ScriptCommand(
                id = "1",
                packageName = "app.morphe.android.youtube",
                appLabel = "YouTube",
                label = "Revoke notifications",
                command = "pm revoke app.morphe.android.youtube android.permission.POST_NOTIFICATIONS",
                rollbackCommand = "pm grant app.morphe.android.youtube android.permission.POST_NOTIFICATIONS",
            )
        )
        val out = ScriptBuilder.formatScript(
            commands = commands,
            includeAdbPrefix = true,
            includeRollbackComments = true,
            includeUserFlag = true,
            userId = "10",
        )
        assertTrue(out.contains("adb shell pm revoke --user 10 app.morphe.android.youtube android.permission.POST_NOTIFICATIONS"))
        assertTrue(out.contains("# adb shell pm grant --user 10 app.morphe.android.youtube android.permission.POST_NOTIFICATIONS"))
    }
}
