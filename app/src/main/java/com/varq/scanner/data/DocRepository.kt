package com.varq.scanner.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.varq.scanner.ocr.TextReader
import com.varq.scanner.pdf.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * Keeps every document on the phone: page JPEGs in files/docs/<id>/ and one JSON index.
 * All changes go through here so the list on screen always matches what is on disk.
 */
class DocRepository(private val context: Context) {

    private val root = File(context.filesDir, "docs").apply { mkdirs() }
    private val indexFile = File(context.filesDir, "docs_index.json")
    private val lock = Mutex()
    private val state = MutableStateFlow(readIndex())
    val docs: StateFlow<List<Doc>> = state.asStateFlow()

    fun find(id: String): Doc? = state.value.firstOrNull { it.id == id }

    fun pageFile(doc: Doc, index: Int): File = File(File(root, doc.id), doc.pages[index])

    fun sizeOf(doc: Doc): Long = doc.pages.indices.sumOf { pageFile(doc, it).length() }

    // ---------- Create ----------

    suspend fun createFromUris(uris: List<Uri>, name: String, folder: String? = null): Doc = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        val pages = uris.map { uri ->
            val bitmap = Images.decode(context.contentResolver, uri)
            savePage(dir, bitmap)
        }
        val doc = Doc(id, name, folder, System.currentTimeMillis(), pages, List(pages.size) { null }, nameIsAuto = true)
        mutate { listOf(doc) + it }
        doc
    }

    suspend fun createFromBitmaps(bitmaps: List<Bitmap>, name: String, folder: String? = null, nameIsAuto: Boolean = false): Doc =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString()
            val dir = File(root, id).apply { mkdirs() }
            val pages = bitmaps.map { savePage(dir, it) }
            val doc = Doc(id, name, folder, System.currentTimeMillis(), pages, List(pages.size) { null }, nameIsAuto)
            mutate { listOf(doc) + it }
            doc
        }

    /** Copies the pages of several documents, in order, into one new document. */
    suspend fun merge(ids: List<String>, name: String): Doc = withContext(Dispatchers.IO) {
        val sources = ids.mapNotNull { find(it) }
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        val pages = mutableListOf<String>()
        val texts = mutableListOf<String?>()
        sources.forEach { doc ->
            doc.pages.indices.forEach { i ->
                val copy = "p_${UUID.randomUUID()}.jpg"
                pageFile(doc, i).copyTo(File(dir, copy))
                pages += copy
                texts += doc.pageText.getOrNull(i)
            }
        }
        val doc = Doc(id, name, sources.firstOrNull()?.folder, System.currentTimeMillis(), pages, texts, nameIsAuto = false)
        mutate { listOf(doc) + it }
        doc
    }

    /** Saves the chosen pages as a new document (split / pick pages). */
    suspend fun extractPages(docId: String, indices: List<Int>, name: String): Doc? = withContext(Dispatchers.IO) {
        val source = find(docId) ?: return@withContext null
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        val sorted = indices.sorted()
        val pages = sorted.map { i ->
            val copy = "p_${UUID.randomUUID()}.jpg"
            pageFile(source, i).copyTo(File(dir, copy))
            copy
        }
        val doc = Doc(id, name, source.folder, System.currentTimeMillis(), pages, sorted.map { source.pageText.getOrNull(it) }, false)
        mutate { listOf(doc) + it }
        doc
    }

    // ---------- Change ----------

    suspend fun addPages(docId: String, uris: List<Uri>) = withContext(Dispatchers.IO) {
        val doc = find(docId) ?: return@withContext
        val dir = File(root, doc.id)
        val added = uris.map { savePage(dir, Images.decode(context.contentResolver, it)) }
        update(docId) { it.copy(pages = it.pages + added, pageText = it.pageText + List(added.size) { null }) }
    }

    suspend fun replacePage(docId: String, index: Int, bitmap: Bitmap) = withContext(Dispatchers.IO) {
        val doc = find(docId) ?: return@withContext
        // A new file name, so image caches never show the old page.
        val old = pageFile(doc, index)
        val fresh = savePage(File(root, doc.id), bitmap)
        old.delete()
        // Signing does not change the words on the page, so the old text stays.
        update(docId) { d -> d.copy(pages = d.pages.toMutableList().also { it[index] = fresh }) }
    }

    suspend fun deletePages(docId: String, indices: Set<Int>) = withContext(Dispatchers.IO) {
        val doc = find(docId) ?: return@withContext
        if (indices.size >= doc.pageCount) {
            delete(listOf(docId))
            return@withContext
        }
        indices.forEach { pageFile(doc, it).delete() }
        update(docId) { d ->
            d.copy(
                pages = d.pages.filterIndexed { i, _ -> i !in indices },
                pageText = d.pageText.filterIndexed { i, _ -> i !in indices },
            )
        }
    }

    suspend fun movePage(docId: String, from: Int, to: Int) = update(docId) { d ->
        if (to !in d.pages.indices) return@update d
        val pages = d.pages.toMutableList()
        val texts = d.pageText.toMutableList()
        pages.add(to, pages.removeAt(from))
        texts.add(to, texts.removeAt(from))
        d.copy(pages = pages, pageText = texts)
    }

    suspend fun rename(docId: String, name: String) = update(docId) { it.copy(name = name.trim().ifEmpty { it.name }, nameIsAuto = false) }

    suspend fun moveToFolder(ids: Collection<String>, folder: String?) = mutate { list ->
        list.map { if (it.id in ids) it.copy(folder = folder) else it }
    }

    suspend fun delete(ids: Collection<String>) = withContext(Dispatchers.IO) {
        ids.forEach { File(root, it).deleteRecursively() }
        mutate { list -> list.filterNot { it.id in ids } }
    }

    // ---------- Text ----------

    /**
     * Reads the text of every page that has not been read yet. When the document still
     * has its automatic name, it is renamed from the first page ("Electricity Bill").
     */
    suspend fun readText(docId: String) = withContext(Dispatchers.Default) {
        val doc = find(docId) ?: return@withContext
        doc.pages.indices.forEach { i ->
            val current = find(docId) ?: return@withContext
            if (i >= current.pageCount || current.pageText[i] != null) return@forEach
            val text = runCatching { TextReader.read(Images.decodeFile(pageFile(current, i), 2000)).text }.getOrDefault("")
            update(docId) { d ->
                if (i >= d.pageCount) d else d.copy(pageText = d.pageText.toMutableList().also { it[i] = text })
            }
        }
        val done = find(docId) ?: return@withContext
        if (done.nameIsAuto) {
            val suggestion = done.pageText.firstOrNull()?.let { TextReader.suggestName(it) }
            if (suggestion != null) update(docId) { it.copy(name = suggestion) }
        }
    }

    fun search(query: String, insideText: Boolean): List<SearchHit> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        return state.value.mapNotNull { doc ->
            if (!insideText) {
                if (doc.name.contains(q, ignoreCase = true)) SearchHit(doc, 0, "", doc.name, "") else null
            } else {
                doc.pageText.withIndex().firstNotNullOfOrNull { (i, text) ->
                    val at = text?.indexOf(q, ignoreCase = true) ?: -1
                    if (at < 0) null else {
                        val flat = text!!.replace('\n', ' ')
                        SearchHit(
                            doc = doc,
                            pageIndex = i,
                            before = "…" + flat.substring((at - 40).coerceAtLeast(0), at),
                            match = flat.substring(at, at + q.length),
                            after = flat.substring(at + q.length, (at + q.length + 40).coerceAtMost(flat.length)) + "…",
                        )
                    }
                } ?: if (doc.name.contains(q, ignoreCase = true)) SearchHit(doc, 0, "", doc.name, "") else null
            }
        }
    }

    // ---------- Storage ----------

    private fun savePage(dir: File, bitmap: Bitmap): String {
        val name = "p_${UUID.randomUUID()}.jpg"
        Images.writeJpeg(Images.scaleDown(bitmap, Images.STORE_MAX_SIDE), File(dir, name))
        return name
    }

    private suspend fun update(docId: String, change: (Doc) -> Doc) = mutate { list ->
        list.map { if (it.id == docId) change(it) else it }
    }

    private suspend fun mutate(change: (List<Doc>) -> List<Doc>) = lock.withLock {
        val next = change(state.value)
        state.value = next
        withContext(Dispatchers.IO) { writeIndex(next) }
    }

    private fun readIndex(): List<Doc> = runCatching {
        if (!indexFile.exists()) return emptyList()
        val array = JSONArray(indexFile.readText())
        List(array.length()) { Doc.fromJson(array.getJSONObject(it)) }
            .filter { File(root, it.id).exists() }
            .sortedByDescending { it.createdAt }
    }.getOrDefault(emptyList())

    private fun writeIndex(list: List<Doc>) {
        val tmp = File(indexFile.path + ".tmp")
        tmp.writeText(JSONArray(list.map { it.toJson() }).toString())
        tmp.renameTo(indexFile)
    }
}
