package com.mj.filemanager

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.security.MessageDigest

/**
 * SAF-backed storage operations. The app deliberately works only inside folders
 * explicitly granted by the user; it never assumes unrestricted filesystem access.
 */
object StorageRepository {
    enum class Sort { NAME, SIZE, MODIFIED, TYPE }
    data class StorageStats(val files: Int, val folders: Int, val bytes: Long)

    fun children(folder: DocumentFile, query: String = "", sort: Sort = Sort.NAME, ascending: Boolean = true): List<DocumentFile> {
        val items = runCatching { folder.listFiles().toList() }.getOrDefault(emptyList()).filter { query.isBlank() || (it.name ?: "").contains(query, true) }
        return sortItems(items, sort, ascending)
    }

    fun sortItems(items: List<DocumentFile>, sort: Sort, ascending: Boolean = true): List<DocumentFile> {
        val ordered = when (sort) {
            Sort.NAME -> items.sortedBy { it.name.orEmpty().lowercase() }
            Sort.SIZE -> items.sortedBy { it.length() }
            Sort.MODIFIED -> items.sortedBy { it.lastModified() }
            Sort.TYPE -> items.sortedWith(compareBy<DocumentFile> { if (it.isDirectory) "" else it.type.orEmpty() }.thenBy { it.name.orEmpty().lowercase() })
        }
        return (if (ascending) ordered else ordered.asReversed()).sortedBy { !it.isDirectory }
    }

    /** Search all descendants of a user-granted tree without escaping that tree. */
    fun searchRecursively(folder: DocumentFile, query: String, maxResults: Int = 500): List<DocumentFile> {
        if (query.isBlank()) return emptyList()
        val found = mutableListOf<DocumentFile>()
        val visited = mutableSetOf<String>()
        fun walk(dir: DocumentFile) {
            if (found.size >= maxResults || !visited.add(dir.uri.toString())) return
            val children = runCatching { dir.listFiles().toList() }.getOrDefault(emptyList())
            children.forEach { child ->
                if (found.size >= maxResults) return
                if ((child.name ?: "").contains(query, ignoreCase = true)) found += child
                if (child.isDirectory) walk(child)
            }
        }
        walk(folder)
        return found
    }

    fun createFolder(parent: DocumentFile, name: String): DocumentFile? =
        safeName(name)?.let { parent.findFile(it) ?: parent.createDirectory(it) }

    fun rename(item: DocumentFile, name: String): Boolean =
        safeName(name)?.let { item.renameTo(it) } ?: false

    fun delete(item: DocumentFile): Boolean = runCatching { item.delete() }.getOrDefault(false)

    fun stats(folder: DocumentFile): StorageStats {
        var files = 0
        var folders = 0
        var bytes = 0L
        fun walk(dir: DocumentFile) {
            dir.listFiles().forEach { child ->
                if (child.isDirectory) { folders++; walk(child) }
                else { files++; bytes += child.length().coerceAtLeast(0L) }
            }
        }
        walk(folder)
        return StorageStats(files, folders, bytes)
    }

    /** Copies files and directories recursively into a user-selected destination. */
    fun copy(context: Context, source: DocumentFile, destination: DocumentFile): DocumentFile? {
        val originalName = safeName(source.name ?: return null) ?: return null
        if (source.uri == destination.uri || (source.isDirectory && isWithinTree(destination, source))) return null
        val name = uniqueName(destination, originalName, source.isDirectory)
        return try {
            if (source.isDirectory) {
                val target = destination.createDirectory(name) ?: return null
                try {
                    val children = source.listFiles()
                    children.forEach { child ->
                        if (copy(context, child, target) == null) throw IllegalStateException("Copy failed: ${child.name}")
                    }
                    target
                } catch (error: Exception) {
                    target.delete()
                    throw error
                }
            } else {
                val mime = source.type ?: "application/octet-stream"
                val target = destination.createFile(mime, name) ?: return null
                try {
                    context.contentResolver.openInputStream(source.uri).use { input ->
                        requireNotNull(input) { "Cannot read source" }
                        context.contentResolver.openOutputStream(target.uri, "w").use { output ->
                            requireNotNull(output) { "Cannot write destination" }
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    target
                } catch (error: Exception) {
                    target.delete()
                    throw error
                }
            }
        } catch (error: Exception) {
            null
        }
    }

    /** Move is copy-then-delete so it works across different SAF providers. */
    fun move(context: Context, source: DocumentFile, destination: DocumentFile): Boolean {
        if (source.parentFile?.uri == destination.uri) return true
        val copied = copy(context, source, destination) ?: return false
        if (delete(source)) return true
        delete(copied)
        return false
    }

    fun duplicateGroups(context: Context, folder: DocumentFile): List<List<DocumentFile>> {
        val byHash = linkedMapOf<String, MutableList<DocumentFile>>()
        fun walk(dir: DocumentFile) {
            dir.listFiles().forEach { item ->
                if (item.isDirectory) walk(item)
                else if (item.length() > 0L) {
                    val hash = runCatching {
                        val digest = MessageDigest.getInstance("SHA-256")
                        context.contentResolver.openInputStream(item.uri).use { stream ->
                            requireNotNull(stream)
                            val buffer = ByteArray(64 * 1024)
                            while (true) { val count = stream.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
                        }
                        digest.digest().joinToString("") { "%02x".format(it) }
                    }.getOrNull()
                    if (hash != null) byHash.getOrPut(hash) { mutableListOf() }.add(item)
                }
            }
        }
        walk(folder)
        return byHash.values.filter { it.size > 1 }
    }

    fun isFavorite(context: Context, uri: Uri): Boolean =
        context.getSharedPreferences("media_favorites", Context.MODE_PRIVATE).getStringSet("uris", emptySet()).orEmpty().contains(uri.toString())

    fun setFavorite(context: Context, uri: Uri, favorite: Boolean) {
        val prefs = context.getSharedPreferences("media_favorites", Context.MODE_PRIVATE)
        val values = prefs.getStringSet("uris", emptySet()).orEmpty().toMutableSet()
        if (favorite) values.add(uri.toString()) else values.remove(uri.toString())
        prefs.edit().putStringSet("uris", values).apply()
    }

    /** Checks parent relationships using document URIs, not fragile URI string prefixes. */
    private fun isWithinTree(candidate: DocumentFile, ancestor: DocumentFile): Boolean {
        var cursor: DocumentFile? = candidate
        val visited = mutableSetOf<String>()
        while (cursor != null && visited.add(cursor.uri.toString())) {
            if (cursor.uri == ancestor.uri) return true
            cursor = cursor.parentFile
        }
        return false
    }

    private fun uniqueName(destination: DocumentFile, original: String, directory: Boolean): String {
        if (destination.findFile(original) == null) return original
        val dot = if (directory) -1 else original.lastIndexOf('.')
        val base = if (dot > 0) original.substring(0, dot) else original
        val extension = if (dot > 0) original.substring(dot) else ""
        for (index in 1..9999) {
            val candidate = "$base ($index)$extension"
            if (destination.findFile(candidate) == null) return candidate
        }
        return "$base ${System.currentTimeMillis()}$extension"
    }

    private fun safeName(value: String): String? {
        val name = value.trim()
        if (name.isEmpty() || name == "." || name == ".." || name.any { it == '/' || it.code == 0 }) return null
        return name
    }
}
