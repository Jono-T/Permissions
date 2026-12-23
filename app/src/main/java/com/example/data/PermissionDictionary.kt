package com.example.data

import com.example.model.AppOpMode
import java.util.Locale

object PermissionDictionary {

    data class PermissionMeta(
        val label: String,
        val description: String,
        val category: com.example.model.PermissionCategory,
        val mappedAppOp: String? = null,
        val osLockReason: String? = null,
    )

    private val exactMetadata: Map<String, PermissionMeta> = mapOf(
        "android.permission.FOREGROUND_SERVICE_CAMERA" to PermissionMeta(
            label = "Run foreground service with type 'camera'",
            description = "Allows keeping a camera-typed foreground service active while minimized.",
            category = com.example.model.PermissionCategory.CAMERA_MEDIA,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: Android blocks pm revoke. Restrict START_FOREGROUND or CAMERA via AppOps instead."
        ),
        "android.permission.FOREGROUND_SERVICE_MICROPHONE" to PermissionMeta(
            label = "Run foreground service with type 'microphone'",
            description = "Allows keeping a microphone-typed foreground service active.",
            category = com.example.model.PermissionCategory.AUDIO,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: Android blocks pm revoke. Restrict START_FOREGROUND or RECORD_AUDIO via AppOps instead."
        ),
        "android.permission.FOREGROUND_SERVICE_LOCATION" to PermissionMeta(
            label = "Run foreground service with type 'location'",
            description = "Allows continuous location tracking inside a foreground service.",
            category = com.example.model.PermissionCategory.LOCATION,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: Android blocks pm revoke. Control START_FOREGROUND or FINE_LOCATION via AppOps."
        ),
        "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" to PermissionMeta(
            label = "Run foreground service for media playback",
            description = "Allows audio or video playback to keep running in the foreground.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: control START_FOREGROUND or PLAY_AUDIO via AppOps."
        ),
        "android.permission.FOREGROUND_SERVICE_DATA_SYNC" to PermissionMeta(
            label = "Run foreground service for data sync",
            description = "Allows background uploads, downloads, and sync jobs as foreground tasks.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: control START_FOREGROUND or RUN_ANY_IN_BACKGROUND via AppOps."
        ),
        "android.permission.FOREGROUND_SERVICE" to PermissionMeta(
            label = "Run foreground service",
            description = "Allows persistent background tasks that display a notification.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "START_FOREGROUND",
            osLockReason = "Install-time permission: cannot be revoked via pm revoke. Use AppOps START_FOREGROUND or RUN_IN_BACKGROUND."
        ),
        "android.permission.POST_NOTIFICATIONS" to PermissionMeta(
            label = "Show notifications",
            description = "Allows posting alerts, banners, and ongoing status notifications.",
            category = com.example.model.PermissionCategory.NOTIFICATIONS,
            mappedAppOp = "POST_NOTIFICATION",
        ),
        "android.permission.MODIFY_AUDIO_SETTINGS" to PermissionMeta(
            label = "Change your audio settings",
            description = "Allows changing global volume, speakerphone routing, and audio effects.",
            category = com.example.model.PermissionCategory.AUDIO,
            mappedAppOp = "MODIFY_AUDIO_SETTINGS",
            osLockReason = "Normal install-time permission: Android rejects pm revoke. Check live AppOps for audio focus/routing controls."
        ),
        "android.permission.DETECT_SCREEN_CAPTURE" to PermissionMeta(
            label = "Detect screen captures of app windows",
            description = "Android 14+ API letting this app know when you take a screenshot of its window.",
            category = com.example.model.PermissionCategory.SENSORS_SCREEN,
            osLockReason = "Install-time permission introduced in Android 14 with no public pm revoke or standard AppOp toggle."
        ),
        "com.google.android.providers.gsf.permission.READ_GSERVICES" to PermissionMeta(
            label = "Read Google service configuration",
            description = "Allows reading Google Services Framework configuration flags and feature settings.",
            category = com.example.model.PermissionCategory.SYSTEM_OTHER,
            osLockReason = "Install-time normal permission with no AppOp binding. Cannot be revoked without modifying the APK or OS."
        ),
        "android.permission.NFC" to PermissionMeta(
            label = "Control Near Field Communication (NFC)",
            description = "Allows communicating with NFC tags, cards, and nearby devices.",
            category = com.example.model.PermissionCategory.CONNECTIVITY_NFC,
            mappedAppOp = "NFC",
            osLockReason = "Install-time normal permission. Toggle the NFC AppOp if exposed on your Android version."
        ),
        "android.permission.INTERNET" to PermissionMeta(
            label = "Full network access",
            description = "Allows opening sockets and transmitting data over Wi-Fi or mobile networks.",
            category = com.example.model.PermissionCategory.CONNECTIVITY_NFC,
            osLockReason = "Install-time permission enforced by Linux gid. Not revocable via pm revoke."
        ),
        "android.permission.ACCESS_NETWORK_STATE" to PermissionMeta(
            label = "View network connections",
            description = "Checks whether the device is connected to Wi-Fi, mobile data, or offline.",
            category = com.example.model.PermissionCategory.CONNECTIVITY_NFC,
            osLockReason = "Normal install-time permission without an AppOp switch."
        ),
        "android.permission.WAKE_LOCK" to PermissionMeta(
            label = "Prevent phone from sleeping",
            description = "Allows keeping the CPU or display awake during active tasks.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "WAKE_LOCK",
            osLockReason = "Install-time permission: restrict WAKE_LOCK via AppOps instead."
        ),
        "android.permission.VIBRATE" to PermissionMeta(
            label = "Control vibration",
            description = "Allows triggering haptics and vibration patterns.",
            category = com.example.model.PermissionCategory.AUDIO,
            mappedAppOp = "VIBRATE",
            osLockReason = "Install-time permission: restrict VIBRATE via AppOps instead."
        ),
        "android.permission.CAMERA" to PermissionMeta(
            label = "Take pictures and record video",
            description = "Direct access to device cameras.",
            category = com.example.model.PermissionCategory.CAMERA_MEDIA,
            mappedAppOp = "CAMERA",
        ),
        "android.permission.RECORD_AUDIO" to PermissionMeta(
            label = "Record audio",
            description = "Allows capturing audio from the microphone.",
            category = com.example.model.PermissionCategory.AUDIO,
            mappedAppOp = "RECORD_AUDIO",
        ),
        "android.permission.ACCESS_FINE_LOCATION" to PermissionMeta(
            label = "Precise location",
            description = "Access exact GPS and network-triangulated coordinates.",
            category = com.example.model.PermissionCategory.LOCATION,
            mappedAppOp = "FINE_LOCATION",
        ),
        "android.permission.ACCESS_COARSE_LOCATION" to PermissionMeta(
            label = "Approximate location",
            description = "Access rough neighborhood-level location.",
            category = com.example.model.PermissionCategory.LOCATION,
            mappedAppOp = "COARSE_LOCATION",
        ),
        "android.permission.ACCESS_BACKGROUND_LOCATION" to PermissionMeta(
            label = "Access location in the background",
            description = "Allows checking device location even when the app is not open.",
            category = com.example.model.PermissionCategory.LOCATION,
            mappedAppOp = "MONITOR_LOCATION",
        ),
        "android.permission.READ_CONTACTS" to PermissionMeta(
            label = "Read your contacts",
            description = "Allows reading names, phone numbers, and emails stored on device.",
            category = com.example.model.PermissionCategory.CONTACTS_PHONE,
            mappedAppOp = "READ_CONTACTS",
        ),
        "android.permission.WRITE_CONTACTS" to PermissionMeta(
            label = "Modify your contacts",
            description = "Allows adding, editing, or deleting contact entries.",
            category = com.example.model.PermissionCategory.CONTACTS_PHONE,
            mappedAppOp = "WRITE_CONTACTS",
        ),
        "android.permission.READ_MEDIA_IMAGES" to PermissionMeta(
            label = "Read photos and images",
            description = "Allows accessing shared photos stored on device.",
            category = com.example.model.PermissionCategory.STORAGE,
            mappedAppOp = "READ_MEDIA_IMAGES",
        ),
        "android.permission.READ_MEDIA_VIDEO" to PermissionMeta(
            label = "Read video files",
            description = "Allows accessing shared videos stored on device.",
            category = com.example.model.PermissionCategory.STORAGE,
            mappedAppOp = "READ_MEDIA_VIDEO",
        ),
        "android.permission.READ_MEDIA_AUDIO" to PermissionMeta(
            label = "Read music and audio files",
            description = "Allows accessing shared audio files stored on device.",
            category = com.example.model.PermissionCategory.STORAGE,
            mappedAppOp = "READ_MEDIA_AUDIO",
        ),
        "android.permission.SYSTEM_ALERT_WINDOW" to PermissionMeta(
            label = "Display over other apps",
            description = "Allows drawing floating overlays and bubbles above other screens.",
            category = com.example.model.PermissionCategory.SENSORS_SCREEN,
            mappedAppOp = "SYSTEM_ALERT_WINDOW",
            osLockReason = "Special access permission controlled via AppOp SYSTEM_ALERT_WINDOW."
        ),
        "android.permission.RECEIVE_BOOT_COMPLETED" to PermissionMeta(
            label = "Run at startup",
            description = "Allows starting services or scheduling work immediately after boot.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "RUN_IN_BACKGROUND",
            osLockReason = "Install-time permission: cannot be revoked directly. Restrict background execution via AppOps."
        ),
        "android.permission.SCHEDULE_EXACT_ALARM" to PermissionMeta(
            label = "Schedule exact alarms",
            description = "Allows waking the device at exact wall-clock timestamps.",
            category = com.example.model.PermissionCategory.FOREGROUND_BG,
            mappedAppOp = "SCHEDULE_EXACT_ALARM",
            osLockReason = "Special access permission controlled via AppOp SCHEDULE_EXACT_ALARM."
        ),
    )

    private val appOpDescriptions: Map<String, String> = mapOf(
        "CAMERA" to "Hardware camera capture access.",
        "RECORD_AUDIO" to "Microphone recording access.",
        "POST_NOTIFICATION" to "Displaying notifications in the shade and lock screen.",
        "START_FOREGROUND" to "Launching persistent foreground services (including typed camera/mic/media services).",
        "RUN_IN_BACKGROUND" to "Starting jobs or services when the app is not open.",
        "RUN_ANY_IN_BACKGROUND" to "Strict background execution cap for cached/idle states.",
        "MODIFY_AUDIO_SETTINGS" to "Changing system audio routing, speakerphone, or mixing parameters.",
        "TAKE_AUDIO_FOCUS" to "Interrupting or pausing other apps playing audio.",
        "PLAY_AUDIO" to "Outputting audio streams to speakers or headphones.",
        "RECORD_AUDIO_HOTWORD" to "Always-listening voice trigger microphone access.",
        "WAKE_LOCK" to "Keeping CPU or display awake.",
        "VIBRATE" to "Triggering haptic motor vibrations.",
        "NFC" to "Communicating via NFC hardware.",
        "READ_CLIPBOARD" to "Reading text or images copied to the system clipboard.",
        "WRITE_CLIPBOARD" to "Replacing contents of the system clipboard.",
        "SYSTEM_ALERT_WINDOW" to "Drawing floating overlays over other apps.",
        "WRITE_SETTINGS" to "Modifying system settings like brightness or ringtones.",
        "REQUEST_INSTALL_PACKAGES" to "Prompting the package installer for APKs.",
        "SCHEDULE_EXACT_ALARM" to "Setting precise wake-up alarms.",
        "PROJECT_MEDIA" to "Capturing or casting the screen contents.",
        "FINE_LOCATION" to "Precise GPS location reads.",
        "COARSE_LOCATION" to "Approximate cell/Wi-Fi location reads.",
        "READ_CONTACTS" to "Reading address book entries.",
        "WRITE_CONTACTS" to "Editing address book entries.",
        "TOAST_WINDOW" to "Showing floating toast pop-up banners.",
        "ACTIVATE_VPN" to "Creating an active VPN tunnel.",
        "GET_USAGE_STATS" to "Viewing which other apps you use and for how long.",
        "PICTURE_IN_PICTURE" to "Entering floating picture-in-picture video mode.",
        "MANAGE_EXTERNAL_STORAGE" to "Broad access to all files in shared storage.",
        "READ_MEDIA_IMAGES" to "Reading photo collections.",
        "READ_MEDIA_VIDEO" to "Reading video collections.",
        "READ_MEDIA_AUDIO" to "Reading audio collections.",
        "AUTO_REVOKE_PERMISSIONS_IF_UNUSED" to "Automatic permission reset after months of inactivity.",
    )

    fun resolvePermission(permissionName: String, systemLabel: String?): PermissionMeta {
        exactMetadata[permissionName]?.let { return it }

        val shortName = permissionName.substringAfterLast('.')
        return when {
            shortName == "DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" -> PermissionMeta(
                label = "Internal dynamic receiver guard",
                description = "Auto-generated AndroidX signature permission preventing other apps from spoofing non-exported broadcast receivers.",
                category = com.example.model.PermissionCategory.SYSTEM_OTHER,
                osLockReason = "Signature/install-time custom permission generated by AndroidX. Android locks it to the owning app at install time."
            )
            shortName == "C2D_MESSAGE" -> PermissionMeta(
                label = "C2D_MESSAGE (legacy push signature)",
                description = "App-specific signature permission scoping older Google/MicroG push message registration.",
                category = com.example.model.PermissionCategory.PUSH_MESSAGING,
                osLockReason = "App-defined signature/install-time permission. Android does not expose a pm revoke or AppOp toggle."
            )
            permissionName.contains("c2dm.permission.RECEIVE", ignoreCase = true) -> PermissionMeta(
                label = "Listen to C2DM / push messages",
                description = "Allows receiving cloud-to-device push broadcasts (such as GMS or MicroG/ReVanced push services).",
                category = com.example.model.PermissionCategory.PUSH_MESSAGING,
                osLockReason = "Custom install-time permission: cannot be revoked via pm revoke. Use AppOps notifications or battery restrictions to silence delivery."
            )
            shortName.startsWith("FOREGROUND_SERVICE_") -> {
                val typeName = shortName.removePrefix("FOREGROUND_SERVICE_").lowercase(Locale.ROOT).replace('_', ' ')
                PermissionMeta(
                    label = "Run foreground service ('$typeName')",
                    description = "Declares capability to start a '$typeName' typed foreground service.",
                    category = com.example.model.PermissionCategory.FOREGROUND_BG,
                    mappedAppOp = "START_FOREGROUND",
                    osLockReason = "Install-time permission: restrict START_FOREGROUND or RUN_ANY_IN_BACKGROUND via AppOps."
                )
            }
            else -> {
                val fallbackLabel = systemLabel?.takeIf { it.isNotBlank() && it != "?" && !it.startsWith(permissionName) }
                    ?: prettifyIdentifier(shortName)
                val guessedCategory = guessCategory(permissionName)
                PermissionMeta(
                    label = fallbackLabel,
                    description = "Declared permission identifier ($shortName). Inspect AppOps for any runtime restrictions available on this device.",
                    category = guessedCategory,
                    osLockReason = "Custom or install-time permission without a standard runtime toggle."
                )
            }
        }
    }

    fun describeAppOp(opName: String): String {
        return appOpDescriptions[opName] ?: "System operation '${prettifyIdentifier(opName)}' reported by appops."
    }

    fun guessCategory(name: String): com.example.model.PermissionCategory {
        val upper = name.uppercase(Locale.ROOT)
        return when {
            "NOTIF" in upper -> com.example.model.PermissionCategory.NOTIFICATIONS
            "CAMERA" in upper || "MEDIA" in upper -> com.example.model.PermissionCategory.CAMERA_MEDIA
            "FOREGROUND" in upper || "BACKGROUND" in upper || "BOOT" in upper || "WAKE" in upper || "ALARM" in upper ->
                com.example.model.PermissionCategory.FOREGROUND_BG
            "AUDIO" in upper || "MIC" in upper || "SOUND" in upper || "VIBRAT" in upper ->
                com.example.model.PermissionCategory.AUDIO
            "C2D" in upper || "PUSH" in upper || "FCM" in upper || "MESSAG" in upper ->
                com.example.model.PermissionCategory.PUSH_MESSAGING
            "NFC" in upper || "BLUETOOTH" in upper || "WIFI" in upper || "NETWORK" in upper || "INTERNET" in upper ->
                com.example.model.PermissionCategory.CONNECTIVITY_NFC
            "LOCATION" in upper || "GPS" in upper -> com.example.model.PermissionCategory.LOCATION
            "SCREEN" in upper || "SENSOR" in upper || "OVERLAY" in upper || "ALERT_WINDOW" in upper ->
                com.example.model.PermissionCategory.SENSORS_SCREEN
            "CONTACT" in upper || "PHONE" in upper || "CALL" in upper || "SMS" in upper ->
                com.example.model.PermissionCategory.CONTACTS_PHONE
            "STORAGE" in upper || "FILE" in upper || "DOCUMENT" in upper ->
                com.example.model.PermissionCategory.STORAGE
            else -> com.example.model.PermissionCategory.SYSTEM_OTHER
        }
    }

    fun prettifyIdentifier(raw: String): String {
        return raw.replace('_', ' ')
            .lowercase(Locale.ROOT)
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word in ACRONYMS) word.uppercase(Locale.ROOT)
                else word.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
            .ifBlank { raw }
    }

    private val ACRONYMS = setOf("nfc", "c2d", "c2dm", "sms", "vpn", "gps", "usb", "ble", "gsf", "fcm", "pip", "ui", "id")

    fun suggestToggleMode(current: AppOpMode): AppOpMode {
        return when (current) {
            AppOpMode.DEFAULT, AppOpMode.ALLOW, AppOpMode.FOREGROUND -> AppOpMode.IGNORE
            AppOpMode.IGNORE, AppOpMode.DENY -> AppOpMode.DEFAULT
        }
    }
}
