package pe.edu.utp.perviajero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.utp.perviajero.data.model.CuponAgencia
import pe.edu.utp.perviajero.domain.CuponDiscountCalculator

class CuponDiscountCalculatorTest {

    @Test
    fun appliesValidRegionalCouponCorrectly() {
        val cupon = CuponAgencia(1L, "CUSCO20", "20% Cusco", 20, "Cusco", true, "31/12/2026")
        val res = CuponDiscountCalculator.validarYAplicar(cupon, 300.0, "Cusco")
        assertTrue(res.valido)
        assertEquals(60.0, res.montoDescuento, 0.01)
        assertEquals(240.0, res.totalFinal, 0.01)
    }

    @Test
    fun rejectsPausedOrWrongRegionCoupon() {
        val paused = CuponAgencia(2L, "OLD10", "Pausado", 10, "Todo el Perú", false, "31/12/2026")
        assertFalse(CuponDiscountCalculator.validarYAplicar(paused, 200.0, "Lima").valido)

        val costaOnly = CuponAgencia(3L, "VERANO10", "Costa", 10, "Costa", true, "31/12/2026")
        assertTrue(CuponDiscountCalculator.validarYAplicar(costaOnly, 200.0, "Ica").valido)
        assertFalse(CuponDiscountCalculator.validarYAplicar(costaOnly, 200.0, "Cusco").valido)
    }
}
