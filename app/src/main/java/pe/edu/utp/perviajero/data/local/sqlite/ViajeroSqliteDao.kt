package pe.edu.utp.perviajero.data.local.sqlite

import android.content.ContentValues
import android.content.Context
import pe.edu.utp.perviajero.data.model.ContactoEmergencia
import pe.edu.utp.perviajero.data.model.CuponAgencia
import pe.edu.utp.perviajero.data.model.GastoViaje
import pe.edu.utp.perviajero.data.model.GuiaOficial
import pe.edu.utp.perviajero.data.model.ItemEquipaje
import pe.edu.utp.perviajero.data.model.NotaBitacora
import pe.edu.utp.perviajero.data.model.SelloPasaporte
import pe.edu.utp.perviajero.data.model.SqliteResumenDiagnostico
import pe.edu.utp.perviajero.data.model.TerminalEmbarque

/**
 * DAO centralizado sobre SQLiteDatabase (PeruViajeroDbHelper).
 * Todas las consultas usan parámetros preparados (?) y cierre seguro de cursores (.use).
 */
class ViajeroSqliteDao(
    private val context: Context,
    private val dbHelper: PeruViajeroDbHelper
) {

    // ======================== 1. GASTOS DE VIAJE ========================

    fun listarGastos(categoriaFiltro: String = "Todas"): List<GastoViaje> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<GastoViaje>()
        val selection = if (categoriaFiltro.equals("Todas", ignoreCase = true)) null else "${PeruViajeroDbHelper.COL_CATEGORIA} = ?"
        val args = if (selection != null) arrayOf(categoriaFiltro) else null

        db.query(
            PeruViajeroDbHelper.TABLE_GASTOS,
            null,
            selection,
            args,
            null,
            null,
            "${PeruViajeroDbHelper.COL_ID} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    GastoViaje(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        destinoNombre = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESTINO)),
                        categoria = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CATEGORIA)),
                        descripcion = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESCRIPCION)),
                        montoSoles = c.getDouble(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_MONTO)),
                        fecha = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_FECHA)),
                        notas = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOTAS))
                    )
                )
            }
        }
        return result
    }

    fun insertarGasto(gasto: GastoViaje): Long {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_DESTINO, gasto.destinoNombre)
            put(PeruViajeroDbHelper.COL_CATEGORIA, gasto.categoria)
            put(PeruViajeroDbHelper.COL_DESCRIPCION, gasto.descripcion)
            put(PeruViajeroDbHelper.COL_MONTO, gasto.montoSoles.coerceAtLeast(0.0))
            put(PeruViajeroDbHelper.COL_FECHA, gasto.fecha)
            put(PeruViajeroDbHelper.COL_NOTAS, gasto.notas)
        }
        return dbHelper.writableDatabase.insert(PeruViajeroDbHelper.TABLE_GASTOS, null, cv)
    }

    fun actualizarGasto(gasto: GastoViaje): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_DESTINO, gasto.destinoNombre)
            put(PeruViajeroDbHelper.COL_CATEGORIA, gasto.categoria)
            put(PeruViajeroDbHelper.COL_DESCRIPCION, gasto.descripcion)
            put(PeruViajeroDbHelper.COL_MONTO, gasto.montoSoles.coerceAtLeast(0.0))
            put(PeruViajeroDbHelper.COL_FECHA, gasto.fecha)
            put(PeruViajeroDbHelper.COL_NOTAS, gasto.notas)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_GASTOS,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(gasto.id.toString())
        )
    }

    fun eliminarGasto(id: Long): Int {
        return dbHelper.writableDatabase.delete(
            PeruViajeroDbHelper.TABLE_GASTOS,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun obtenerTotalesPorCategoria(): Map<String, Double> {
        val db = dbHelper.readableDatabase
        val map = linkedMapOf<String, Double>()
        db.rawQuery(
            "SELECT ${PeruViajeroDbHelper.COL_CATEGORIA}, SUM(${PeruViajeroDbHelper.COL_MONTO}) " +
                "FROM ${PeruViajeroDbHelper.TABLE_GASTOS} " +
                "GROUP BY ${PeruViajeroDbHelper.COL_CATEGORIA} " +
                "ORDER BY SUM(${PeruViajeroDbHelper.COL_MONTO}) DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getDouble(1)
            }
        }
        return map
    }

    // ======================== 2. EQUIPAJE INTELIGENTE ========================

    fun listarEquipaje(regionFiltro: String = "Todos"): List<ItemEquipaje> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<ItemEquipaje>()
        val selection = if (regionFiltro.equals("Todos", ignoreCase = true)) null else "${PeruViajeroDbHelper.COL_REGION_OBJETIVO} = ?"
        val args = if (selection != null) arrayOf(regionFiltro) else null

        db.query(
            PeruViajeroDbHelper.TABLE_EQUIPAJE,
            null,
            selection,
            args,
            null,
            null,
            "${PeruViajeroDbHelper.COL_EMPACADO} ASC, ${PeruViajeroDbHelper.COL_ID} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    ItemEquipaje(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        categoria = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CATEGORIA)),
                        nombreItem = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOMBRE_ITEM)),
                        regionObjetivo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_REGION_OBJETIVO)),
                        empacado = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_EMPACADO)) == 1,
                        cantidad = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CANTIDAD))
                    )
                )
            }
        }
        return result
    }

    fun insertarItemEquipaje(item: ItemEquipaje): Long {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_CATEGORIA, item.categoria)
            put(PeruViajeroDbHelper.COL_NOMBRE_ITEM, item.nombreItem)
            put(PeruViajeroDbHelper.COL_REGION_OBJETIVO, item.regionObjetivo)
            put(PeruViajeroDbHelper.COL_EMPACADO, if (item.empacado) 1 else 0)
            put(PeruViajeroDbHelper.COL_CANTIDAD, item.cantidad.coerceAtLeast(1))
        }
        return dbHelper.writableDatabase.insert(PeruViajeroDbHelper.TABLE_EQUIPAJE, null, cv)
    }

    fun toggleEmpacado(id: Long, empacado: Boolean): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_EMPACADO, if (empacado) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_EQUIPAJE,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun eliminarItemEquipaje(id: Long): Int {
        return dbHelper.writableDatabase.delete(
            PeruViajeroDbHelper.TABLE_EQUIPAJE,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun insertarKitSugeridoPorRegion(regionObjetivo: String): Int {
        val kit = when (regionObjetivo) {
            "Sierra / Frío" -> listOf(
                ItemEquipaje(categoria = "Ropa", nombreItem = "Chullo y guantes térmicos", regionObjetivo = regionObjetivo),
                ItemEquipaje(categoria = "Aventura", nombreItem = "Poncho de lluvia plegable", regionObjetivo = regionObjetivo),
                ItemEquipaje(categoria = "Botiquín", nombreItem = "Caramelos de coca / hidratante", regionObjetivo = regionObjetivo)
            )
            "Costa / Playa" -> listOf(
                ItemEquipaje(categoria = "Ropa", nombreItem = "Lentes de sol UV400 y sombrero", regionObjetivo = regionObjetivo),
                ItemEquipaje(categoria = "Ropa", nombreItem = "Ropa de baño y toalla microfibra", regionObjetivo = regionObjetivo),
                ItemEquipaje(categoria = "Botiquín", nombreItem = "Bloqueador solar resistente al agua", regionObjetivo = regionObjetivo)
            )
            else -> listOf(
                ItemEquipaje(categoria = "Ropa", nombreItem = "Polos manga larga transpirables", regionObjetivo = "Selva / Lluvia"),
                ItemEquipaje(categoria = "Aventura", nombreItem = "Funda impermeable para celular", regionObjetivo = "Selva / Lluvia"),
                ItemEquipaje(categoria = "Botiquín", nombreItem = "Repelente extra fuerte + gel calmante", regionObjetivo = "Selva / Lluvia")
            )
        }
        val existentes = listarEquipaje("Todos").map { it.nombreItem.lowercase() }.toSet()
        var agregados = 0
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (item in kit) {
                if (!existentes.contains(item.nombreItem.lowercase())) {
                    insertarItemEquipaje(item)
                    agregados++
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return agregados
    }

    // ======================== 3. BITÁCORA / DIARIO OFFLINE ========================

    fun listarNotas(): List<NotaBitacora> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<NotaBitacora>()
        db.query(
            PeruViajeroDbHelper.TABLE_BITACORA,
            null,
            null,
            null,
            null,
            null,
            "${PeruViajeroDbHelper.COL_ID} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    NotaBitacora(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        titulo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TITULO)),
                        destinoNombre = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESTINO)),
                        region = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_REGION)),
                        contenido = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CONTENIDO)),
                        estadoAnimo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ESTADO_ANIMO)),
                        fechaCreacion = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_FECHA_CREACION))
                    )
                )
            }
        }
        return result
    }

    fun insertarNota(nota: NotaBitacora): Long {
        val regionValida = asegurarRegionEnPasaporte(nota.region)
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_TITULO, nota.titulo)
            put(PeruViajeroDbHelper.COL_DESTINO, nota.destinoNombre)
            put(PeruViajeroDbHelper.COL_REGION, regionValida)
            put(PeruViajeroDbHelper.COL_CONTENIDO, nota.contenido)
            put(PeruViajeroDbHelper.COL_ESTADO_ANIMO, nota.estadoAnimo)
            put(PeruViajeroDbHelper.COL_FECHA_CREACION, nota.fechaCreacion)
        }
        return dbHelper.writableDatabase.insert(PeruViajeroDbHelper.TABLE_BITACORA, null, cv)
    }

    fun eliminarNota(id: Long): Int {
        return dbHelper.writableDatabase.delete(
            PeruViajeroDbHelper.TABLE_BITACORA,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    private fun asegurarRegionEnPasaporte(region: String): String {
        val clean = region.trim().ifEmpty { "Cusco" }
        val db = dbHelper.writableDatabase
        db.rawQuery(
            "SELECT ${PeruViajeroDbHelper.COL_REGION} FROM ${PeruViajeroDbHelper.TABLE_PASAPORTE} WHERE LOWER(${PeruViajeroDbHelper.COL_REGION}) = LOWER(?) LIMIT 1",
            arrayOf(clean)
        ).use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        db.insert(
            PeruViajeroDbHelper.TABLE_PASAPORTE,
            null,
            ContentValues().apply {
                put(PeruViajeroDbHelper.COL_REGION, clean)
                put(PeruViajeroDbHelper.COL_LEMA, "Región explorada en PerúViajero")
                put(PeruViajeroDbHelper.COL_DESBLOQUEADO, 0)
            }
        )
        return clean
    }

    // ======================== 4. PASAPORTE VIAJERO ========================

    fun listarSellos(): List<SelloPasaporte> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<SelloPasaporte>()
        db.query(
            PeruViajeroDbHelper.TABLE_PASAPORTE,
            null,
            null,
            null,
            null,
            null,
            "${PeruViajeroDbHelper.COL_DESBLOQUEADO} DESC, ${PeruViajeroDbHelper.COL_REGION} ASC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    SelloPasaporte(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        region = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_REGION)),
                        lema = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_LEMA)),
                        desbloqueado = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESBLOQUEADO)) == 1,
                        fechaVisita = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_FECHA_VISITA)),
                        destinosVisitados = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESTINOS_VISITADOS)),
                        notaRecuerdo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOTA_RECUERDO))
                    )
                )
            }
        }
        return result
    }

    fun actualizarSello(
        id: Long,
        desbloqueado: Boolean,
        fechaVisita: String,
        destinosVisitados: Int,
        notaRecuerdo: String
    ): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_DESBLOQUEADO, if (desbloqueado) 1 else 0)
            put(PeruViajeroDbHelper.COL_FECHA_VISITA, fechaVisita)
            put(PeruViajeroDbHelper.COL_DESTINOS_VISITADOS, destinosVisitados.coerceAtLeast(0))
            put(PeruViajeroDbHelper.COL_NOTA_RECUERDO, notaRecuerdo)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_PASAPORTE,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    // ======================== 5. CUPONES DE AGENCIA ========================

    fun listarCupones(soloActivos: Boolean = false): List<CuponAgencia> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<CuponAgencia>()
        val selection = if (soloActivos) "${PeruViajeroDbHelper.COL_ACTIVO} = 1" else null
        db.query(
            PeruViajeroDbHelper.TABLE_CUPONES,
            null,
            selection,
            null,
            null,
            null,
            "${PeruViajeroDbHelper.COL_DESCUENTO} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    CuponAgencia(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        codigo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CODIGO)),
                        titulo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TITULO)),
                        descuentoPorcentaje = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESCUENTO)),
                        regionAplica = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_REGION_APLICA)),
                        activo = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ACTIVO)) == 1,
                        fechaVencimiento = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_FECHA_VENCIMIENTO))
                    )
                )
            }
        }
        return result
    }

    fun insertarCupon(cupon: CuponAgencia): Long {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_CODIGO, cupon.codigo.uppercase().trim())
            put(PeruViajeroDbHelper.COL_TITULO, cupon.titulo.trim())
            put(PeruViajeroDbHelper.COL_DESCUENTO, cupon.descuentoPorcentaje.coerceIn(5, 70))
            put(PeruViajeroDbHelper.COL_REGION_APLICA, cupon.regionAplica.trim())
            put(PeruViajeroDbHelper.COL_ACTIVO, if (cupon.activo) 1 else 0)
            put(PeruViajeroDbHelper.COL_FECHA_VENCIMIENTO, cupon.fechaVencimiento.trim())
        }
        return dbHelper.writableDatabase.insertWithOnConflict(
            PeruViajeroDbHelper.TABLE_CUPONES,
            null,
            cv,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun buscarCuponPorCodigo(codigo: String): CuponAgencia? {
        val clean = codigo.trim().uppercase()
        if (clean.isEmpty()) return null
        dbHelper.readableDatabase.query(
            PeruViajeroDbHelper.TABLE_CUPONES,
            null,
            "UPPER(${PeruViajeroDbHelper.COL_CODIGO}) = ?",
            arrayOf(clean),
            null,
            null,
            null,
            "1"
        ).use { c ->
            if (!c.moveToFirst()) return null
            return CuponAgencia(
                id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                codigo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CODIGO)),
                titulo = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TITULO)),
                descuentoPorcentaje = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_DESCUENTO)),
                regionAplica = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_REGION_APLICA)),
                activo = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ACTIVO)) == 1,
                fechaVencimiento = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_FECHA_VENCIMIENTO))
            )
        }
    }

    fun toggleCuponActivo(id: Long, activo: Boolean): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_ACTIVO, if (activo) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_CUPONES,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun eliminarCupon(id: Long): Int {
        return dbHelper.writableDatabase.delete(
            PeruViajeroDbHelper.TABLE_CUPONES,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    // ======================== 5B. CONTACTO DE EMERGENCIA SOS ========================

    fun obtenerContactoEmergencia(): ContactoEmergencia {
        dbHelper.readableDatabase.query(
            PeruViajeroDbHelper.TABLE_CONTACTO_SOS,
            null,
            "${PeruViajeroDbHelper.COL_ID} = 1",
            null,
            null,
            null,
            null,
            "1"
        ).use { c ->
            if (c.moveToFirst()) {
                return ContactoEmergencia(
                    id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                    nombre = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOMBRE_CONTACTO)),
                    telefono = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TELEFONO)),
                    parentesco = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_PARENTESCO)),
                    mensajeSos = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_MENSAJE_SOS))
                )
            }
        }
        return ContactoEmergencia(
            nombre = "Contacto de Emergencia",
            telefono = "984112233",
            parentesco = "Familiar"
        )
    }

    fun guardarContactoEmergencia(contacto: ContactoEmergencia) {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_ID, 1L)
            put(PeruViajeroDbHelper.COL_NOMBRE_CONTACTO, contacto.nombre.trim())
            put(PeruViajeroDbHelper.COL_TELEFONO, contacto.telefono.trim())
            put(PeruViajeroDbHelper.COL_PARENTESCO, contacto.parentesco.trim().ifEmpty { "Familiar" })
            put(PeruViajeroDbHelper.COL_MENSAJE_SOS, contacto.mensajeSos.trim())
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            PeruViajeroDbHelper.TABLE_CONTACTO_SOS,
            null,
            cv,
            android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    // ======================== 5C. TERMINALES Y GUÍAS OFICIALES (ADMIN B2B) ========================

    fun listarTerminales(soloActivos: Boolean = false): List<TerminalEmbarque> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<TerminalEmbarque>()
        val sel = if (soloActivos) "${PeruViajeroDbHelper.COL_ACTIVO} = 1" else null
        db.query(
            PeruViajeroDbHelper.TABLE_TERMINALES,
            null,
            sel,
            null,
            null,
            null,
            "${PeruViajeroDbHelper.COL_ID} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    TerminalEmbarque(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        nombreTerminal = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOMBRE_TERMINAL)),
                        ciudad = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CIUDAD)),
                        horario = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_HORARIO)),
                        tipoMovilidad = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TIPO_MOVILIDAD)),
                        activo = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ACTIVO)) == 1
                    )
                )
            }
        }
        return result
    }

    fun insertarTerminal(t: TerminalEmbarque): Long {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_NOMBRE_TERMINAL, t.nombreTerminal.trim())
            put(PeruViajeroDbHelper.COL_CIUDAD, t.ciudad.trim())
            put(PeruViajeroDbHelper.COL_HORARIO, t.horario.trim())
            put(PeruViajeroDbHelper.COL_TIPO_MOVILIDAD, t.tipoMovilidad.trim())
            put(PeruViajeroDbHelper.COL_ACTIVO, if (t.activo) 1 else 0)
        }
        return dbHelper.writableDatabase.insert(PeruViajeroDbHelper.TABLE_TERMINALES, null, cv)
    }

    fun actualizarTerminal(t: TerminalEmbarque): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_NOMBRE_TERMINAL, t.nombreTerminal.trim())
            put(PeruViajeroDbHelper.COL_CIUDAD, t.ciudad.trim())
            put(PeruViajeroDbHelper.COL_HORARIO, t.horario.trim())
            put(PeruViajeroDbHelper.COL_TIPO_MOVILIDAD, t.tipoMovilidad.trim())
            put(PeruViajeroDbHelper.COL_ACTIVO, if (t.activo) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_TERMINALES,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(t.id.toString())
        )
    }

    fun eliminarTerminal(id: Long): Int = dbHelper.writableDatabase.delete(
        PeruViajeroDbHelper.TABLE_TERMINALES,
        "${PeruViajeroDbHelper.COL_ID} = ?",
        arrayOf(id.toString())
    )

    fun listarGuias(soloActivos: Boolean = false): List<GuiaOficial> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<GuiaOficial>()
        val sel = if (soloActivos) "${PeruViajeroDbHelper.COL_ACTIVO} = 1" else null
        db.query(
            PeruViajeroDbHelper.TABLE_GUIAS,
            null,
            sel,
            null,
            null,
            null,
            "${PeruViajeroDbHelper.COL_ID} DESC"
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    GuiaOficial(
                        id = c.getLong(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ID)),
                        nombre = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_NOMBRE_GUIA)),
                        idiomas = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_IDIOMAS)),
                        telefono = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_TELEFONO)),
                        licenciaMincetur = c.getString(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_LICENCIA_MINCETUR)),
                        calificacion = c.getDouble(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_CALIFICACION)),
                        activo = c.getInt(c.getColumnIndexOrThrow(PeruViajeroDbHelper.COL_ACTIVO)) == 1
                    )
                )
            }
        }
        return result
    }

    fun insertarGuia(g: GuiaOficial): Long {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_NOMBRE_GUIA, g.nombre.trim())
            put(PeruViajeroDbHelper.COL_IDIOMAS, g.idiomas.trim())
            put(PeruViajeroDbHelper.COL_TELEFONO, g.telefono.trim())
            put(PeruViajeroDbHelper.COL_LICENCIA_MINCETUR, g.licenciaMincetur.trim())
            put(PeruViajeroDbHelper.COL_CALIFICACION, g.calificacion.coerceIn(1.0, 5.0))
            put(PeruViajeroDbHelper.COL_ACTIVO, if (g.activo) 1 else 0)
        }
        return dbHelper.writableDatabase.insert(PeruViajeroDbHelper.TABLE_GUIAS, null, cv)
    }

    fun actualizarGuia(g: GuiaOficial): Int {
        val cv = ContentValues().apply {
            put(PeruViajeroDbHelper.COL_NOMBRE_GUIA, g.nombre.trim())
            put(PeruViajeroDbHelper.COL_IDIOMAS, g.idiomas.trim())
            put(PeruViajeroDbHelper.COL_TELEFONO, g.telefono.trim())
            put(PeruViajeroDbHelper.COL_LICENCIA_MINCETUR, g.licenciaMincetur.trim())
            put(PeruViajeroDbHelper.COL_CALIFICACION, g.calificacion.coerceIn(1.0, 5.0))
            put(PeruViajeroDbHelper.COL_ACTIVO, if (g.activo) 1 else 0)
        }
        return dbHelper.writableDatabase.update(
            PeruViajeroDbHelper.TABLE_GUIAS,
            cv,
            "${PeruViajeroDbHelper.COL_ID} = ?",
            arrayOf(g.id.toString())
        )
    }

    fun eliminarGuia(id: Long): Int = dbHelper.writableDatabase.delete(
        PeruViajeroDbHelper.TABLE_GUIAS,
        "${PeruViajeroDbHelper.COL_ID} = ?",
        arrayOf(id.toString())
    )

    // ======================== 6. DIAGNÓSTICO SQLITE ========================

    fun obtenerResumenDiagnostico(): SqliteResumenDiagnostico {
        val db = dbHelper.readableDatabase
        fun count(table: String, where: String? = null): Int {
            val sql = if (where == null) "SELECT COUNT(*) FROM $table" else "SELECT COUNT(*) FROM $table WHERE $where"
            db.rawQuery(sql, null).use { c ->
                return if (c.moveToFirst()) c.getInt(0) else 0
            }
        }

        val dbFile = context.getDatabasePath(PeruViajeroDbHelper.DB_NAME)
        val sizeKb = if (dbFile.exists()) dbFile.length() / 1024.0 else 0.0

        return SqliteResumenDiagnostico(
            dbName = PeruViajeroDbHelper.DB_NAME,
            dbVersion = PeruViajeroDbHelper.DB_VERSION,
            sizeKb = sizeKb,
            totalGastos = count(PeruViajeroDbHelper.TABLE_GASTOS),
            totalEquipaje = count(PeruViajeroDbHelper.TABLE_EQUIPAJE),
            totalBitacora = count(PeruViajeroDbHelper.TABLE_BITACORA),
            totalSellos = count(PeruViajeroDbHelper.TABLE_PASAPORTE),
            sellosDesbloqueados = count(PeruViajeroDbHelper.TABLE_PASAPORTE, "${PeruViajeroDbHelper.COL_DESBLOQUEADO} = 1"),
            totalCupones = count(PeruViajeroDbHelper.TABLE_CUPONES),
            totalTerminales = count(PeruViajeroDbHelper.TABLE_TERMINALES),
            totalGuias = count(PeruViajeroDbHelper.TABLE_GUIAS)
        )
    }
}
