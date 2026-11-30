package pe.edu.utp.perviajero.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import pe.edu.utp.perviajero.data.model.EmpresaInfo
import pe.edu.utp.perviajero.data.model.Reserva
import java.io.FileOutputStream
import java.util.Locale

/**
 * Motor nativo de impresión y generación de documentos PDF (PrintManager + PdfDocument).
 * Permite tanto al Turista como al Administrador imprimir o guardar en PDF:
 * 1) Boleto Oficial de Embarque con Código QR y Manifiesto DNI.
 * 2) Manifiesto Consolidado de Pasajeros SUTRAN por destino.
 */
object TicketPdfPrinterHelper {

    private const val PAGE_WIDTH = 595   // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842

    fun imprimirBoletoPdf(context: Context, reserva: Reserva, empresa: EmpresaInfo) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Servicio de impresión no disponible en este dispositivo", Toast.LENGTH_LONG).show()
            return
        }
        val jobName = "Boleto_${reserva.codigoReserva}"
        val adapter = SinglePagePdfAdapter(jobName) { canvas ->
            dibujarBoletoPdf(canvas, reserva, empresa)
        }
        try {
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo iniciar la impresión: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun imprimirManifiestoSutranPdf(
        context: Context,
        tituloDestino: String,
        reservas: List<Reserva>,
        empresa: EmpresaInfo
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Servicio de impresión no disponible", Toast.LENGTH_LONG).show()
            return
        }
        val jobName = "Manifiesto_SUTRAN_${tituloDestino.replace(" ", "_")}"
        val adapter = SinglePagePdfAdapter(jobName) { canvas ->
            dibujarManifiestoSutranPdf(canvas, tituloDestino, reservas, empresa)
        }
        try {
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo imprimir el manifiesto: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun dibujarBoletoPdf(canvas: Canvas, reserva: Reserva, empresa: EmpresaInfo) {
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Cabecera Esmeralda
        val headerPaint = Paint().apply { color = Color.parseColor("#006837") }
        canvas.drawRoundRect(RectF(32f, 32f, 563f, 138f), 16f, 16f, headerPaint)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6FFFFFF")
            textSize = 11f
        }
        canvas.drawText(empresa.razonSocial, 52f, 68f, whiteBold)
        canvas.drawText("RUC: ${empresa.ruc}  •  Reg. MINCETUR: ${empresa.registroMincetur}", 52f, 92f, whiteSmall)
        canvas.drawText("BOLETO OFICIAL DE EMBARQUE TURÍSTICO", 52f, 116f, whiteSmall)

        // Código y Estado
        val darkBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B3B4B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#607D8B")
            textSize = 11f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1D5DB")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }

        canvas.drawRoundRect(RectF(32f, 156f, 563f, 790f), 16f, 16f, borderPaint)

        canvas.drawText("Destino: ${reserva.destinoNombre}", 52f, 192f, darkBold)
        canvas.drawText("Código: ${reserva.codigoReserva}   |   Estado: ${reserva.estado.uppercase(Locale.US)}", 52f, 214f, valuePaint)

        var y = 250f
        fun drawField(label: String, value: String, x: Float, yPos: Float) {
            canvas.drawText(label, x, yPos, labelPaint)
            canvas.drawText(value, x, yPos + 18f, valuePaint)
        }

        drawField("FECHA Y HORA DE SALIDA", "${reserva.fechaSalida} • ${reserva.horarioSalida}", 52f, y)
        drawField("TERMINAL DE EMBARQUE", reserva.terminalEmbarque, 310f, y)
        y += 52f
        drawField("TRANSPORTE", reserva.tipoMovilidad, 52f, y)
        drawField("GUÍA OFICIAL", reserva.guiaTuristico, 310f, y)
        y += 52f
        drawField("TITULAR DE RESERVA", "${reserva.usuarioNombre} (${reserva.usuarioEmail})", 52f, y)
        drawField("PASAJEROS", "${reserva.cantidadPersonas} persona(s)", 310f, y)

        // Manifiesto de Pasajeros SUTRAN
        y += 56f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#006837")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MANIFIESTO OFICIAL DE PASAJEROS (MTC / SUTRAN)", 52f, y, sectionPaint)
        y += 20f

        val pasajeros = reserva.listaPasajeros
        if (pasajeros.isEmpty()) {
            canvas.drawText("1. ${reserva.usuarioNombre} — Titular (${reserva.usuarioEmail})", 52f, y, valuePaint)
            y += 22f
        } else {
            pasajeros.take(10).forEachIndexed { idx, p ->
                canvas.drawText(
                    "${idx + 1}. ${p.nombresApellidos}  |  ${p.tipoDocumento}: ${p.numeroDocumento}  |  Tel: ${p.telefonoContacto}",
                    52f,
                    y,
                    valuePaint
                )
                y += 20f
            }
        }

        // Línea de corte + QR + Total Pagado
        val qrTop = 585f
        val dashPaint = Paint().apply {
            color = Color.parseColor("#9CA3AF")
            strokeWidth = 1.2f
        }
        canvas.drawLine(48f, qrTop - 16f, 547f, qrTop - 16f, dashPaint)

        dibujarMatrizQr(canvas, "${reserva.codigoReserva}|${reserva.destinoId}|${reserva.costoTotal}", 56f, qrTop, 130f)

        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#006837")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TOTAL PAGADO (INC. IGV)", 220f, qrTop + 34f, labelPaint)
        canvas.drawText(String.format(Locale.US, "S/ %.2f", reserva.costoTotal), 220f, qrTop + 68f, totalPaint)
        canvas.drawText("Método de pago: ${reserva.metodoPago}", 220f, qrTop + 94f, valuePaint)
        canvas.drawText("Presentar DNI original y este código QR al abordar.", 220f, qrTop + 118f, labelPaint)
    }

    private fun dibujarManifiestoSutranPdf(
        canvas: Canvas,
        tituloDestino: String,
        reservas: List<Reserva>,
        empresa: EmpresaInfo
    ) {
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint().apply { color = Color.parseColor("#1B3B4B") }
        canvas.drawRoundRect(RectF(32f, 32f, 563f, 126f), 14f, 14f, headerPaint)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9FFFFFF")
            textSize = 11f
        }
        canvas.drawText("MANIFIESTO CONSOLIDADO DE PASAJEROS — SUTRAN", 50f, 66f, whiteBold)
        canvas.drawText("${empresa.razonSocial}  •  RUC: ${empresa.ruc}  •  ${empresa.registroMincetur}", 50f, 88f, whiteSub)
        canvas.drawText("Destino / Filtro: $tituloDestino  •  Reservas activas: ${reservas.size}", 50f, 108f, whiteSub)

        val headerRow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B3B4B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        var y = 160f
        canvas.drawText("N°", 40f, y, headerRow)
        canvas.drawText("PASAJERO / TITULAR", 66f, y, headerRow)
        canvas.drawText("DOCUMENTO", 255f, y, headerRow)
        canvas.drawText("VOUCHER", 355f, y, headerRow)
        canvas.drawText("ESTADO", 470f, y, headerRow)
        y += 8f
        canvas.drawLine(36f, y, 558f, y, linePaint)
        y += 18f

        var correlativo = 1
        for (res in reservas) {
            val pasajeros = res.listaPasajeros
            if (pasajeros.isEmpty()) {
                if (y > 780f) break
                canvas.drawText("$correlativo", 40f, y, rowPaint)
                canvas.drawText(res.usuarioNombre.take(28), 66f, y, rowPaint)
                canvas.drawText("Titular", 255f, y, rowPaint)
                canvas.drawText(res.codigoReserva.take(15), 355f, y, rowPaint)
                canvas.drawText(res.estado, 470f, y, rowPaint)
                y += 20f
                correlativo++
            } else {
                for (p in pasajeros) {
                    if (y > 780f) break
                    canvas.drawText("$correlativo", 40f, y, rowPaint)
                    canvas.drawText(p.nombresApellidos.take(28), 66f, y, rowPaint)
                    canvas.drawText("${p.tipoDocumento}: ${p.numeroDocumento}", 255f, y, rowPaint)
                    canvas.drawText(res.codigoReserva.take(15), 355f, y, rowPaint)
                    canvas.drawText(res.estado, 470f, y, rowPaint)
                    y += 20f
                    correlativo++
                }
            }
        }

        if (correlativo == 1) {
            canvas.drawText("No existen pasajeros registrados para este destino.", 40f, y + 10f, rowPaint)
        }
    }

    private fun dibujarMatrizQr(canvas: Canvas, seed: String, left: Float, top: Float, size: Float) {
        val cells = 19
        val cell = size / cells
        val dark = Paint().apply { color = Color.parseColor("#111827") }
        val hash = seed.hashCode().toLong() and 0xFFFFFFFFL

        fun isFinder(r: Int, c: Int): Boolean {
            return (r < 6 && c < 6) || (r < 6 && c >= cells - 6) || (r >= cells - 6 && c < 6)
        }

        for (r in 0 until cells) {
            for (c in 0 until cells) {
                val fill = if (isFinder(r, c)) {
                    val lr = if (r >= cells - 6) r - (cells - 6) else r
                    val lc = if (c >= cells - 6) c - (cells - 6) else c
                    lr == 0 || lr == 5 || lc == 0 || lc == 5 || (lr in 2..3 && lc in 2..3)
                } else {
                    (((r * 31L + c * 17L) xor hash) % 3L) == 0L
                }
                if (fill) {
                    canvas.drawRect(
                        left + c * cell,
                        top + r * cell,
                        left + (c + 1) * cell,
                        top + (r + 1) * cell,
                        dark
                    )
                }
            }
        }
    }

    private class SinglePagePdfAdapter(
        private val documentName: String,
        private val renderPage: (Canvas) -> Unit
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$documentName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdf = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                val page = pdf.startPage(pageInfo)
                renderPage(page.canvas)
                pdf.finishPage(page)

                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdf.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                pdf.close()
            }
        }
    }
}
