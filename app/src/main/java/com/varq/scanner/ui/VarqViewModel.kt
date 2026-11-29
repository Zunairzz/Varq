package com.varq.scanner.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.varq.scanner.R
import com.varq.scanner.VarqApplication
import com.varq.scanner.data.Doc
import com.varq.scanner.data.SizePreset
import com.varq.scanner.data.ThemeMode
import com.varq.scanner.pdf.ExportFormat
import com.varq.scanner.pdf.ExportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One ViewModel for the whole app: it is small and every screen works on the same documents. */
class VarqViewModel(app: Application) : AndroidViewModel(app) {

    private val varq = app as VarqApplication
    val repo = varq.repository
    private val settingsStore = varq.settings
    private val exporter = varq.exporter

    val docs = repo.docs
    val settings = settingsStore.settings

    /** Documents waiting on the Merge screen, in order. */
    private val _mergeQueue = MutableStateFlow<List<String>>(emptyList())
    val mergeQueue = _mergeQueue.asStateFlow()

    /** Front and back images from the ID card scan, waiting on the ID card screen. */
    private val _idCardUris = MutableStateFlow<List<Uri>>(emptyList())
    val idCardUris = _idCardUris.asStateFlow()
    fun setIdCardUris(uris: List<Uri>) {
        _idCardUris.value = uris
    }

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private fun today(): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())

    private fun work(block: suspend () -> Unit) = viewModelScope.launch {
        _busy.value = true
        try { block() } finally { _busy.value = false }
    }

    // ---------- Create ----------

    fun saveScan(uris: List<Uri>, folder: String?, onSaved: (Doc) -> Unit) = work {
        val name = getApplication<Application>().getString(R.string.scan_default_name, today())
        val doc = repo.createFromUris(uris, name, folder)
        onSaved(doc)
        viewModelScope.launch { repo.readText(doc.id) }
    }

    fun savePhotos(uris: List<Uri>, onSaved: (Doc) -> Unit) = work {
        val name = getApplication<Application>().getString(R.string.photos_default_name, today())
        val doc = repo.createFromUris(uris, name)
        onSaved(doc)
        viewModelScope.launch { repo.readText(doc.id) }
    }

    fun saveIdCard(page: Bitmap, onSaved: (Doc) -> Unit) = work {
        val name = getApplication<Application>().getString(R.string.id_default_name, today())
        val doc = repo.createFromBitmaps(listOf(page), name, folder = "ID documents")
        onSaved(doc)
    }

    fun addPages(docId: String, uris: List<Uri>) = work {
        repo.addPages(docId, uris)
        repo.readText(docId)
    }

    // ---------- Change ----------

    fun rename(docId: String, name: String) = viewModelScope.launch { repo.rename(docId, name) }
    fun moveToFolder(ids: Collection<String>, folder: String?) = viewModelScope.launch { repo.moveToFolder(ids, folder) }
    fun delete(ids: Collection<String>) = viewModelScope.launch { repo.delete(ids) }
    fun deletePages(docId: String, pages: Set<Int>) = viewModelScope.launch { repo.deletePages(docId, pages) }
    fun movePage(docId: String, from: Int, to: Int) = viewModelScope.launch { repo.movePage(docId, from, to) }
    fun replacePage(docId: String, index: Int, bitmap: Bitmap, onDone: () -> Unit) = work {
        repo.replacePage(docId, index, bitmap)
        onDone()
    }

    fun extractPages(docId: String, pages: List<Int>, onSaved: (Doc) -> Unit) = work {
        val source = repo.find(docId) ?: return@work
        repo.extractPages(docId, pages, "${source.name} (${pages.size})")?.let(onSaved)
    }

    fun readText(docId: String) = viewModelScope.launch { repo.readText(docId) }

    // ---------- Merge ----------

    fun queueForMerge(ids: List<String>) {
        _mergeQueue.value = (_mergeQueue.value + ids).distinct()
    }

    fun setMergeQueue(ids: List<String>) {
        _mergeQueue.value = ids
    }

    fun merge(onSaved: (Doc) -> Unit) = work {
        val ids = _mergeQueue.value
        if (ids.size < 2) return@work
        val doc = repo.merge(ids, getApplication<Application>().getString(R.string.merged_name))
        _mergeQueue.value = emptyList()
        onSaved(doc)
    }

    // ---------- Export ----------

    suspend fun export(doc: Doc, preset: SizePreset, format: ExportFormat, name: String): ExportResult =
        exporter.export(doc, preset, format, name)

    fun shareIntent(result: ExportResult) = exporter.shareIntent(result)

    suspend fun saveToDownloads(result: ExportResult) = exporter.saveToDownloads(result)

    // ---------- Settings ----------

    fun finishOnboarding() = settingsStore.finishOnboarding()
    fun setTheme(mode: ThemeMode) = settingsStore.setTheme(mode)
    fun setDefaultSize(size: SizePreset) = settingsStore.setDefaultSize(size)
    fun addFolder(name: String) = settingsStore.addFolder(name)
}
