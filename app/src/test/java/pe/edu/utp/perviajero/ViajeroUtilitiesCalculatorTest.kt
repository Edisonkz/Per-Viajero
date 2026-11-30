package pe.edu.utp.perviajero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.utp.perviajero.domain.ViajeroUtilitiesCalculator

class ViajeroUtilitiesCalculatorTest {

    @Test
    fun convertirDesdeSolesCalculatesUsdAndEur() {
        val conv = ViajeroUtilitiesCalculator.convertirDesdeSoles(100.0)
        assertEquals(26.6, conv.dolares, 0.01)
        assertEquals(24.6, conv.euros, 0.01)
    }

    @Test
    fun clasificarRiesgoSorocheClassifiesPeruvianAltitudes() {
        assertEquals("Bajo", ViajeroUtilitiesCalculator.clasificarRiesgoSoroche(154))
        assertEquals("Moderado", ViajeroUtilitiesCalculator.clasificarRiesgoSoroche(3399))
        assertEquals("Alto", ViajeroUtilitiesCalculator.clasificarRiesgoSoroche(3827))
        assertTrue(ViajeroUtilitiesCalculator.frasesQuechua().size >= 5)
    }
}
