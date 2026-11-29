package com.varq.scanner

import android.app.Application
import com.varq.scanner.data.DocRepository
import com.varq.scanner.data.SettingsStore
import com.varq.scanner.pdf.Exporter

/** Holds the few app-wide objects. The app is small, so no DI framework is needed. */
class VarqApplication : Application() {
    lateinit var repository: DocRepository
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var exporter: Exporter
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DocRepository(this)
        settings = SettingsStore(this)
        exporter = Exporter(this, repository)
    }
}
