package com.example

import android.app.Application
import com.example.data.PackageInspectorRepository
import com.example.data.PreferencesRepository
import com.example.data.ScriptStorageRepository
import com.example.shizuku.ShizukuManager

class PermScopeApp : Application() {

    lateinit var shizukuManager: ShizukuManager
        private set

    lateinit var packageRepository: PackageInspectorRepository
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var scriptStorageRepository: ScriptStorageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        shizukuManager = ShizukuManager(this)
        packageRepository = PackageInspectorRepository(this, shizukuManager)
        preferencesRepository = PreferencesRepository(this)
        scriptStorageRepository = ScriptStorageRepository(this)
        shizukuManager.registerListeners()
    }
}
