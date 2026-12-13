package kr.iamtalker.waterview

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ZipPlacesTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun entry(path: String, offset: Long) =
        ArchiveEntry(path, false, 0, EntryLocation(offset, 0, 10, 10, offset + 7))

    @Test
    fun aPageRemembersItsPlaceInEveryZipAroundIt() {
        val file = File(context.cacheDir, "a.zip").apply { writeText("outer zip") }
        val outer = Uri.fromFile(file)
        val inner = ArchiveProvider.uriFor(context, outer, entry("2권.zip", 0))
        val page = ArchiveProvider.uriFor(context, inner, entry("1장/3.jpg", 500))

        val places = ZipPlaces.places(context, page)
        assertThat(places.map { it.second }).containsExactly(501L, 1L).inOrder()
        assertThat(remembered(places[0], inner)).isEqualTo(500L)
        // The first file of a zip is at nought, and is remembered like any other
        assertThat(remembered(places[1], outer)).isEqualTo(0L)
    }

    /**
     * Stores one place and reads it back through its archive. On an emptied store: Robolectric on
     * Windows cannot rename AtomicFile's new copy over an old one, which Android does.
     */
    private fun remembered(place: Pair<String, Long>, archive: Uri): Long? {
        File(context.noBackupFilesDir, "marks").delete()
        Marks.setLeftAt(context, place.first, place.second)
        return ZipPlaces.lastRead(context, archive)
    }

    @Test
    fun aZipNotReadBeforeHasNoPlace() {
        val file = File(context.cacheDir, "b.zip").apply { writeText("never read") }
        assertThat(ZipPlaces.lastRead(context, Uri.fromFile(file))).isNull()
    }

    @Test
    fun theFileAtAPlaceIsFoundInItsFolder() {
        val tree = ArchiveTree(listOf(entry("1권/1.jpg", 0), entry("2권/1.jpg", 40)))
        assertThat(tree.fileAt(40)!!.path).isEqualTo("2권/1.jpg")
        assertThat(tree.fileAt(41)).isNull()
    }
}
