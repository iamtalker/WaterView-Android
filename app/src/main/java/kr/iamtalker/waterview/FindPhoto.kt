package kr.iamtalker.waterview

import java.io.InputStream

/*
 * Finding a photo in a folder the reader has allowed, when the app that handed it over says only its
 * name and size. The folder allowed may be the one over the photo's own, as a series with a folder for
 * each volume asks, so the folders under it are looked in too.
 */

/** How many folders down from the one allowed a photo is looked for: series, volume. */
private const val MAX_DEPTH = 2

/** How many folders are listed before giving up, so that allowing a whole library does not stall. */
private const val MAX_FOLDERS = 300

/**
 * The id of the file called [name] and of [size] bytes in the folder [root] or under it, the nearest
 * first. Every volume may have its own 1.jpg, so one found under [root] counts only when [sameContent]
 * says it is the file asked for. [list] gives a folder's entries, or null when it cannot be read.
 */
internal fun findInFolders(
    root: String,
    name: String,
    size: Long,
    list: (String) -> List<ChildDoc>?,
    sameContent: (String) -> Boolean,
): String? {
    var level = listOf(root)
    var listed = 0
    for (depth in 0..MAX_DEPTH) {
        val below = mutableListOf<String>()
        for (folder in level) {
            if (listed++ >= MAX_FOLDERS) return null
            val children = list(folder) ?: continue
            val (folders, files) = children.partition { it.mime == MIME_DIR }
            files.firstOrNull {
                it.name == name && (size <= 0L || it.size <= 0L || it.size == size) &&
                    (depth == 0 || sameContent(it.docId))
            }?.let { return it.docId }
            folders.filterNot { it.name.startsWith(".") }
                .sortedWith { a, b -> naturalCompare(a.name, b.name) }
                .forEach { below += it.docId }
        }
        level = below
    }
    return null
}

/** Whether the two streams hold the same bytes. */
internal fun sameBytes(first: InputStream, second: InputStream): Boolean {
    val a = first.buffered()
    val b = second.buffered()
    while (true) {
        val next = a.read()
        if (next != b.read()) return false
        if (next < 0) return true
    }
}
