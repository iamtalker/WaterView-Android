package kr.iamtalker.waterview

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The messages a book's page and the app pass each other for turning and tapping. */
class BookMessageTest {

    @Test
    fun tapIsReadAsFractionsOfTheScreen() {
        assertThat(parsePortMessage("tap 0.080 0.500")).isEqualTo(PortMessage.Tap(0.08f, 0.5f))
    }

    @Test
    fun tapOffTheScreenOrNotANumberIsDropped() {
        assertThat(parsePortMessage("tap 1.5 0.5")).isNull()
        assertThat(parsePortMessage("tap -0.1 0.5")).isNull()
        assertThat(parsePortMessage("tap x 0.5")).isNull()
        assertThat(parsePortMessage("tap 0.5")).isNull()
    }

    @Test
    fun turnsAreToldWithTheirDirection() {
        assertThat(PortCommand.turnBook(true)).isEqualTo("w>")
        assertThat(PortCommand.turnBook(false)).isEqualTo("w<")
    }
}
