package pe.edu.utp.perviajero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.utp.perviajero.data.model.GastoViaje
import pe.edu.utp.perviajero.data.model.NotaBitacora
import pe.edu.utp.perviajero.util.ViajeroFileExporter

class ViajeroFileExporterTest {

    @Test
    fun buildGastosCsvCalculatesTotalAndBalance() {
        val gastos = listOf(
            GastoViaje(1L, "Cusco", "Entradas", "Machu Picchu", 200.0, "15/11/2026", "Circuito 2"),
            GastoViaje(2L, "Cusco", "Comida", "Almuerzo", 50.5, "15/11/2026", "")
        )
        val csv = ViajeroFileExporter.buildGastosCsvContent(gastos, 1000.0)
        assertTrue(csv.contains("TOTAL_GASTADO,250.50"))
        assertTrue(csv.contains("SALDO_DISPONIBLE,749.50"))
    }

    @Test
    fun buildDiarioTxtFormatsJournalEntries() {
        val notas = listOf(
            NotaBitacora(1L, "Amanecer", "Machu Picchu", "Cusco", "Hermosa vista", "Épico", "15/11/2026")
        )
        val txt = ViajeroFileExporter.buildDiarioTxtContent(notas)
        assertTrue(txt.contains("PERÚVIAJERO — BITÁCORA DE VIAJE"))
        assertTrue(txt.contains("1. Amanecer [Épico]"))
    }

    @Test
    fun calcularNivelPasaporteAssignsExpectedTiers() {
        assertEquals("Explorador Novato" to 1, ViajeroFileExporter.calcularNivelPasaporte(1))
        assertEquals("Viajero Andino" to 2, ViajeroFileExporter.calcularNivelPasaporte(3))
        assertEquals("Chasqui Experto" to 3, ViajeroFileExporter.calcularNivelPasaporte(6))
        assertEquals("Embajador del Perú" to 4, ViajeroFileExporter.calcularNivelPasaporte(9))
    }
}
