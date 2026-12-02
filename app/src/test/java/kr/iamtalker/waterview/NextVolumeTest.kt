package kr.iamtalker.waterview

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Nothing here depends on the Android version, and the newest one needs a newer Java than the build does
@Config(sdk = [34])
class NextVolumeTest {

    /** Entries for [paths], each told apart by its place in the list, which stands for its offset. */
    private fun zipOf(vararg paths: String) = paths.mapIndexed { i, path ->
        ArchiveEntry(path, false, 0, EntryLocation(i.toLong(), 0, 1, 1, 0))
    }

    private fun List<ArchiveEntry>.offsetOf(path: String) = first { it.path == path }.location.headerOffset

    private val folders = zipOf(
        "1권/1.jpg", "1권/2.jpg",
        "10권/1.jpg", "10권/2.jpg",
        "2권/1.jpg", "2권/2.jpg",
        "1권.zip", "2권.zip", "10권.zip",
    )

    @Test
    fun theNextFolderGoesByNumber() {
        val next = nextComicFolder(folders, folders.offsetOf("1권/1.jpg"))
        assertThat(next!!.map { it.path }).containsExactly("2권/1.jpg", "2권/2.jpg").inOrder()
        assertThat(nextComicFolder(folders, folders.offsetOf("2권/1.jpg"))!!.first().path).isEqualTo("10권/1.jpg")
    }

    @Test
    fun theLastFolderAndTheTopOfAZipHaveNoNextFolder() {
        assertThat(nextComicFolder(folders, folders.offsetOf("10권/1.jpg"))).isNull()
        val flat = zipOf("1.jpg", "2.jpg")
        assertThat(nextComicFolder(flat, 0)).isNull()
    }

    @Test
    fun theNextZipGoesByNumber() {
        assertThat(nextZipEntry(folders, folders.offsetOf("1권.zip"))!!.path).isEqualTo("2권.zip")
        assertThat(nextZipEntry(folders, folders.offsetOf("2권.zip"))!!.path).isEqualTo("10권.zip")
        assertThat(nextZipEntry(folders, folders.offsetOf("10권.zip"))).isNull()
    }

    @Test
    fun onlyZipsInTheSameFolderCount() {
        val zips = zipOf("a/1.zip", "b/2.zip", "a/3.txt")
        assertThat(nextZipEntry(zips, 0)).isNull()
    }
}
