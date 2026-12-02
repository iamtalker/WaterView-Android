package kr.iamtalker.waterview

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FindPhotoTest {

    private fun dir(id: String) = ChildDoc(id, id.substringAfterLast('/'), MIME_DIR, 0, 0)
    private fun file(id: String, size: Long = 10) = ChildDoc(id, id.substringAfterLast('/'), "image/jpeg", size, 0)

    private val series = mapOf(
        "s" to listOf(dir("s/vol10"), dir("s/vol2"), dir("s/.hidden")),
        "s/vol2" to listOf(file("s/vol2/1.jpg"), file("s/vol2/2.jpg", 20)),
        "s/vol10" to listOf(file("s/vol10/1.jpg"), dir("s/vol10/extra")),
        "s/vol10/extra" to listOf(file("s/vol10/extra/9.jpg"), dir("s/vol10/extra/deeper")),
        "s/vol10/extra/deeper" to listOf(file("s/vol10/extra/deeper/8.jpg")),
        "s/.hidden" to listOf(file("s/.hidden/7.jpg")),
    )

    private fun find(name: String, size: Long = 10, root: String = "s", same: (String) -> Boolean = { true }) =
        findInFolders(root, name, size, series::get, same)

    @Test
    fun aPhotoInAVolumeFolderIsFoundFromTheSeriesFolder() {
        assertThat(find("2.jpg", 20)).isEqualTo("s/vol2/2.jpg")
        assertThat(find("9.jpg")).isEqualTo("s/vol10/extra/9.jpg")
    }

    @Test
    fun ofFilesNamedAlikeTheOneWithTheSameContentIsTaken() {
        assertThat(find("1.jpg") { it == "s/vol10/1.jpg" }).isEqualTo("s/vol10/1.jpg")
        assertThat(find("1.jpg") { false }).isNull()
    }

    @Test
    fun aFileInTheAllowedFolderItselfNeedsNoReading() {
        assertThat(find("2.jpg", 20, root = "s/vol2") { error("read") }).isEqualTo("s/vol2/2.jpg")
    }

    @Test
    fun anotherSizeHiddenFoldersAndTooDeepAreNotFound() {
        assertThat(find("2.jpg", 21)).isNull()
        assertThat(find("7.jpg")).isNull()
        assertThat(find("8.jpg")).isNull()
    }

    @Test
    fun bytesAreComparedToTheEnd() {
        fun same(a: String, b: String) = sameBytes(a.byteInputStream(), b.byteInputStream())
        assertThat(same("abc", "abc")).isTrue()
        assertThat(same("abc", "abd")).isFalse()
        assertThat(same("abc", "abcd")).isFalse()
    }
}
