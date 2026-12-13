package kr.iamtalker.waterview

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Which file of a zip was last read, so that opening the zip again goes straight back to it rather
 * than to the top of its list. Kept per archive: a zip inside a zip has a place of its own, and the
 * one around it remembers that inner zip, so opening the outer one follows the chain down to the page.
 *
 * A place is the file's position in the archive plus one, kept in [Marks], whose zero means none.
 */
internal object ZipPlaces {

    private val writer = Executors.newSingleThreadExecutor()

    /**
     * What an archive is remembered by, or null when it cannot be read. An archive inside another is
     * named by the checksum and size its holder lists for it, the outermost by what [Positions] reads
     * from a file, so neither depends on the way the file was reached. Not for the main thread.
     */
    private fun key(context: Context, archive: Uri): String? {
        ArchiveProvider.parse(archive)?.let { return "zip:${it.location.crc}-${it.location.size}" }
        return runCatching {
            val length = context.contentResolver.openAssetFileDescriptor(archive, "r")?.use { it.length } ?: -1
            Positions.keyFor(context.contentResolver, archive, length)?.let { "zip:$it" }
        }.getOrNull()
    }

    /** The place in [archive] of the file last read there, or null. Not for the main thread. */
    fun lastRead(context: Context, archive: Uri): Long? =
        key(context, archive)?.let { Marks.leftAt(context, it) }?.minus(1)

    /** For each archive around [page], outermost last, its key and the place to remember in it. */
    fun places(context: Context, page: Uri): List<Pair<String, Long>> =
        generateSequence(ArchiveProvider.parse(page)) { ArchiveProvider.parse(it.archive) }
            .mapNotNull { ref -> key(context, ref.archive)?.let { it to ref.location.headerOffset + 1 } }
            .toList()

    /** Remembers [page], a file in a zip, as the one last read. Does nothing for any other file. */
    fun save(context: Context, page: Uri) {
        if (!ArchiveProvider.isEntry(context, page)) return
        val app = context.applicationContext
        writer.execute {
            val places = places(app, page)
            // Written on the main thread, as every other change to Marks is
            Handler(Looper.getMainLooper()).post {
                places.forEach { (key, at) -> Marks.setLeftAt(app, key, at) }
            }
        }
    }
}
