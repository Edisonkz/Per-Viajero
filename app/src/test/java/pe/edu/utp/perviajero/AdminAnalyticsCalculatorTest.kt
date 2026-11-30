package pe.edu.utp.perviajero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.utp.perviajero.data.model.Reserva
import pe.edu.utp.perviajero.domain.AdminAnalyticsCalculator

class AdminAnalyticsCalculatorTest {

    private val sample = listOf(
        Reserva("PV-1", "1", "Machu Picchu", "", "20/11/2026", "Terminal", "06:00", 2, emptyList(), "Van", "Solo", "Guía", 400.0, "Tarjeta", "OP1", "Confirmada", "Kevin", "k@pe"),
        Reserva("PV-2", "2", "Cañón del Colca", "", "21/11/2026", "Terminal", "07:00", 1, emptyList(), "Van", "Solo", "Guía", 100.0, "Yape", "OP2", "En Ruta", "Ana", "a@pe"),
        Reserva("PV-3", "2", "Cañón del Colca", "", "22/11/2026", "Terminal", "07:00", 1, emptyList(), "Van", "Solo", "Guía", 250.0, "Yape", "OP3", "Cancelada", "Luis", "l@pe")
    )

    @Test
    fun ingresosPorDestinoExcludesCanceledAndSortsDescending() {
        val metrics = AdminAnalyticsCalculator.ingresosPorDestino(sample)
        assertEquals(2, metrics.size)
        assertEquals("Machu Picchu", metrics[0].destinoNombre)
        assertEquals(80, metrics[0].porcentajeDelTotal)
        assertEquals(20, metrics[1].porcentajeDelTotal)
    }

    @Test
    fun conteoPorEstadoAndCsvReportMatchExpectedCounts() {
        val counts = AdminAnalyticsCalculator.conteoPorEstado(sample)
        assertEquals(1, counts["Confirmada"])
        assertEquals(1, counts["En Ruta"])
        assertEquals(1, counts["Cancelada"])

        val csv = AdminAnalyticsCalculator.buildReporteGerencialCsv(sample)
        assertTrue(csv.contains("INGRESOS_ACTIVOS_SOLES,500.00"))
    }
}
