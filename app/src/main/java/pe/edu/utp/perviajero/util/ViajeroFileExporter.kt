package pe.edu.utp.perviajero.util

import android.content.Context
import pe.edu.utp.perviajero.data.model.GastoViaje
import pe.edu.utp.perviajero.data.model.NotaBitacora
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utilidad de persistencia en ficheros de texto (.csv / .txt) usando FileOutputStream,
 * OutputStreamWriter, FileInputStream y BufferedReader (Unidad 5 — Semanas 11 a 13).
 */
object ViajeroFileExporter {

    private const val EXPORTS_DIR = "Exports"

    fun exportarGastosCsv(
        context: Context,
        gastos: List<GastoViaje>,
        presupuestoMeta: Double
    ): File {
        val dir = File(context.filesDir, EXPORTS_DIR).apply { if (!exists()) mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "presupuesto_peruviajero_$stamp.csv")
        val content = buildGastosCsvContent(gastos, presupuestoMeta)

        FileOutputStream(file).use { fos ->
            OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
        return file
    }

    fun exportarDiarioTxt(
        context: Context,
        notas: List<NotaBitacora>
    ): File {
        val dir = File(context.filesDir, EXPORTS_DIR).apply { if (!exists()) mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "bitacora_viaje_$stamp.txt")
        val content = buildDiarioTxtContent(notas)

        FileOutputStream(file).use { fos ->
            OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
        return file
    }

    fun leerArchivoTexto(file: File): String {
        if (!file.exists()) return ""
        return FileInputStream(file).use { fis ->
            BufferedReader(InputStreamReader(fis, StandardCharsets.UTF_8)).use { reader ->
                reader.readText()
            }
        }
    }

    fun buildGastosCsvContent(gastos: List<GastoViaje>, presupuestoMeta: Double): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Fecha,Destino,Categoria,Descripcion,Monto_Soles,Notas")
        var total = 0.0
        for (g in gastos) {
            total += g.montoSoles
            sb.appendLine(
                "${g.id},\"${escapeCsv(g.fecha)}\",\"${escapeCsv(g.destinoNombre)}\"," +
                    "\"${escapeCsv(g.categoria)}\",\"${escapeCsv(g.descripcion)}\"," +
                    "${String.format(Locale.US, "%.2f", g.montoSoles)},\"${escapeCsv(g.notas)}\""
            )
        }
        val saldo = presupuestoMeta - total
        sb.appendLine()
        sb.appendLine("TOTAL_GASTADO,${String.format(Locale.US, "%.2f", total)}")
        sb.appendLine("PRESUPUESTO_META,${String.format(Locale.US, "%.2f", presupuestoMeta)}")
        sb.appendLine("SALDO_DISPONIBLE,${String.format(Locale.US, "%.2f", saldo)}")
        return sb.toString()
    }

    fun buildDiarioTxtContent(notas: List<NotaBitacora>): String {
        val sb = StringBuilder()
        sb.appendLine("==============================================")
        sb.appendLine("       PERÚVIAJERO — BITÁCORA DE VIAJE        ")
        sb.appendLine("==============================================")
        sb.appendLine()
        if (notas.isEmpty()) {
            sb.appendLine("No hay entradas registradas en la bitácora.")
        } else {
            notas.forEachIndexed { idx, n ->
                sb.appendLine("${idx + 1}. ${n.titulo} [${n.estadoAnimo}]")
                sb.appendLine("   Lugar: ${n.destinoNombre} (${n.region}) • Fecha: ${n.fechaCreacion}")
                sb.appendLine("   ${n.contenido}")
                sb.appendLine("----------------------------------------------")
            }
        }
        return sb.toString()
    }

    fun calcularNivelPasaporte(sellosDesbloqueados: Int): Pair<String, Int> {
        return when {
            sellosDesbloqueados >= 8 -> "Embajador del Perú" to 4
            sellosDesbloqueados >= 5 -> "Chasqui Experto" to 3
            sellosDesbloqueados >= 3 -> "Viajero Andino" to 2
            else -> "Explorador Novato" to 1
        }
    }

    private fun escapeCsv(text: String): String = text.replace("\"", "\"\"")
}
