package pe.edu.utp.perviajero.domain

import pe.edu.utp.perviajero.data.model.CuponAgencia

/**
 * Regla de negocio pura (Clean Architecture / SRP) para validar y aplicar
 * cupones promocionales de SQLite sobre el monto de una reserva.
 */
object CuponDiscountCalculator {

    data class ResultadoCupon(
        val valido: Boolean,
        val mensaje: String,
        val codigoAplicado: String = "",
        val porcentaje: Int = 0,
        val montoDescuento: Double = 0.0,
        val totalFinal: Double = 0.0
    )

    private val DEPTOS_COSTA = setOf("lima", "ica", "piura", "tumbes", "lambayeque", "la libertad", "tacna", "moquegua", "callao")
    private val DEPTOS_SELVA = setOf("loreto", "amazonas", "san martin", "san martín", "ucayali", "madre de dios")

    fun validarYAplicar(
        cupon: CuponAgencia?,
        montoOriginal: Double,
        departamentoDestino: String
    ): ResultadoCupon {
        val seguro = montoOriginal.coerceAtLeast(0.0)
        if (cupon == null) {
            return ResultadoCupon(false, "Cupón no encontrado. Prueba CUSCO20, PERU15 o VERANO10.", totalFinal = seguro)
        }
        if (!cupon.activo) {
            return ResultadoCupon(false, "El cupón ${cupon.codigo} se encuentra pausado.", totalFinal = seguro)
        }
        if (!aplicaEnDepartamento(cupon.regionAplica, departamentoDestino)) {
            return ResultadoCupon(
                false,
                "El cupón ${cupon.codigo} aplica solo para ${cupon.regionAplica}.",
                totalFinal = seguro
            )
        }
        val pct = cupon.descuentoPorcentaje.coerceIn(1, 70)
        val descuento = (seguro * pct) / 100.0
        val totalFinal = (seguro - descuento).coerceAtLeast(0.0)
        return ResultadoCupon(
            valido = true,
            mensaje = "Cupón ${cupon.codigo} aplicado (-$pct%)",
            codigoAplicado = cupon.codigo,
            porcentaje = pct,
            montoDescuento = descuento,
            totalFinal = totalFinal
        )
    }

    fun aplicaEnDepartamento(regionCupon: String, departamentoDestino: String): Boolean {
        val r = regionCupon.trim().lowercase()
        val d = departamentoDestino.trim().lowercase()
        if (r.isEmpty() || r.contains("todo")) return true
        if (d.isEmpty()) return true
        if (r == d || d.contains(r) || r.contains(d)) return true
        return when {
            r.contains("costa") -> d in DEPTOS_COSTA
            r.contains("selva") -> d in DEPTOS_SELVA
            r.contains("sierra") -> d !in DEPTOS_COSTA && d !in DEPTOS_SELVA
            else -> false
        }
    }
}
