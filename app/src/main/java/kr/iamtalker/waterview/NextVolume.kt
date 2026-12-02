package kr.iamtalker.waterview

import android.content.Context
import android.net.Uri

/*
 * Where a comic inside a zip goes on to from its last page, for the two ways a whole series comes
 * as one file: a folder for each volume inside the zip, and a zip for each volume inside the zip.
 * Both look only at the archive's index, so finding the next volume reads no pages.
 */

/** The entry at [headerOffset], which is what tells one file in an archive from every other. */
private fun List<ArchiveEntry>.at(headerOffset: Long): ArchiveEntry? =
    firstOrNull { !it.isDirectory && it.location.headerOffset == headerOffset }

/**
 * The pages of the comic folder after the one holding the file at [headerOffset], in the order numbers
 * read in (2권 before 10권). Null when that file is at the top of the zip or no later folder beside its
 * own is a comic.
 */
internal fun nextComicFolder(entries: List<ArchiveEntry>, headerOffset: Long): List<ArchiveEntry>? {
    val folder = entries.at(headerOffset)?.path?.substringBeforeLast('/', "").orEmpty()
    if (folder.isEmpty()) return null
    val parent = folder.substringBeforeLast('/', "")
    val name = folder.substringAfterLast('/')
    val tree = ArchiveTree(entries)
    return tree.list(parent).first
        .filter { naturalCompare(it, name) > 0 }
        .sortedWith(::naturalCompare)
        .firstNotNullOfOrNull { tree.comicPages(if (parent.isEmpty()) it else "$parent/$it") }
}

/**
 * The zip after the one at [headerOffset], among the zips in the same folder of the archive that holds
 * both. Null when it is the last. A zip that cannot be read is passed over.
 */
internal fun nextZipEntry(entries: List<ArchiveEntry>, headerOffset: Long): ArchiveEntry? {
    val current = entries.at(headerOffset) ?: return null
    val parent = current.path.substringBeforeLast('/', "")
    return ArchiveTree(entries).list(parent).second
        .filter { it.readable && it.name.endsWith(".zip", ignoreCase = true) }
        .filter { naturalCompare(it.name, current.name) > 0 }
        .minWithOrNull { a, b -> naturalCompare(a.name, b.name) }
}

/** The index of the zip at [archive], or null when it cannot be read. Not for the main thread. */
internal fun archiveEntries(context: Context, archive: Uri): List<ArchiveEntry>? = runCatching {
    val afd = context.contentResolver.openAssetFileDescriptor(archive, "r") ?: return null
    val source = ZipSource.open(afd, context.cacheDir) ?: run {
        afd.close()
        return null
    }
    source.use { ZipReader.index(it).entries }
}.getOrNull()
