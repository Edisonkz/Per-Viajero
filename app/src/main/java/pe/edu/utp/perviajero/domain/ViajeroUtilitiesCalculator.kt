package pe.edu.utp.perviajero.domain

/**
 * Utilidades puras de dominio para el Viajero (Clean Architecture / SRP):
 * - Conversor de monedas (PEN <-> USD <-> EUR)
 * - Clasificador de altitud y riesgo de soroche en el Perú
 * - Guía de frases útiles en Quechua
 */
object ViajeroUtilitiesCalculator {

    const val TASA_PEN_A_USD = 0.266
    const val TASA_PEN_A_EUR = 0.246

    data class ConversionMoneda(
        val soles: Double,
        val dolares: Double,
        val euros: Double
    )

    data class InfoAltitudPeru(
        val ciudad: String,
        val altitudMetros: Int,
        val riesgoSoroche: String,
        val consejo: String
    )

    data class FraseQuechua(
        val quechua: String,
        val espanol: String,
        val pronunciacion: String
    )

    fun convertirDesdeSoles(montoPen: Double): ConversionMoneda {
        val seguro = montoPen.coerceAtLeast(0.0)
        return ConversionMoneda(
            soles = seguro,
            dolares = seguro * TASA_PEN_A_USD,
            euros = seguro * TASA_PEN_A_EUR
        )
    }

    fun estimarAltitudPorDepartamento(departamento: String): Int {
        return when (departamento.trim().lowercase()) {
            "puno" -> 3827
            "cusco" -> 3399
            "áncash", "ancash" -> 3052
            "ayacucho" -> 2761
            "cajamarca" -> 2750
            "arequipa" -> 2335
            "amazonas" -> 2334
            "ica" -> 406
            "lima" -> 154
            "loreto" -> 106
            "la libertad" -> 34
            "piura" -> 29
            else -> 1200
        }
    }

    fun clasificarRiesgoSoroche(altitudMetros: Int): String = when {
        altitudMetros >= 3500 -> "Alto"
        altitudMetros >= 2400 -> "Moderado"
        else -> "Bajo"
    }

    fun catalogoAltitudes(): List<InfoAltitudPeru> = listOf(
        InfoAltitudPeru("Puno / Lago Titicaca", 3827, clasificarRiesgoSoroche(3827), "Descansa el primer día, hidrátate bien y evita comidas pesadas."),
        InfoAltitudPeru("Cusco / Valle Sagrado", 3399, clasificarRiesgoSoroche(3399), "Aclimatarse 24h en Cusco o bajar al Valle Sagrado antes de caminar."),
        InfoAltitudPeru("Huaraz / Laguna 69", 3052, clasificarRiesgoSoroche(3052), "Toma mate de coca/muña y realiza caminatas progresivas."),
        InfoAltitudPeru("Arequipa / Colca", 2335, clasificarRiesgoSoroche(2335), "En Chivay (3,635 m) sube el riesgo; lleva abrigo nocturno.")
    )

    fun frasesQuechua(): List<FraseQuechua> = listOf(
        FraseQuechua("Allillanchu", "¿Cómo estás?", "A-yi-yán-chu"),
        FraseQuechua("Allillanmi", "Estoy bien", "A-yi-yán-mi"),
        FraseQuechua("Sulpayki", "Muchas gracias", "Sul-páy-ki"),
        FraseQuechua("Tupananchiskama", "Hasta pronto / Nos volvemos a ver", "Tu-pa-nan-chis-ká-ma"),
        FraseQuechua("Maypitaq...?", "¿Dónde queda...?", "May-pi-táj"),
        FraseQuechua("Hayk'ataq kay?", "¿Cuánto cuesta esto?", "Jáy-ka-taj kay")
    )
}
