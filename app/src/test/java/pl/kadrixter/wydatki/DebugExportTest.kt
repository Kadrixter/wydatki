package pl.kadrixter.wydatki

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.kadrixter.wydatki.data.DebugExport

class DebugExportTest {
    @Test fun masksAccountNumber() {
        assertEquals(
            "Przelew z ** **** **** **** **** **** 1234",
            DebugExport.mask("Przelew z 12 1240 0000 1111 2222 3333 1234"),
        )
    }

    @Test fun keepsAmounts() {
        val s = "Płatność 1 234 567,89 zł w BIEDRONKA 1234"
        assertEquals(s, DebugExport.mask(s))
    }

    @Test fun masksPhone() {
        assertEquals("tel. *****6789", DebugExport.mask("tel. 123456789"))
    }
}
