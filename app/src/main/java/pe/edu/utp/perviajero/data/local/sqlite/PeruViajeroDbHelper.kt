package pe.edu.utp.perviajero.data.local.sqlite

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de datos relacional SQLite nativa de PerúViajero (Semanas 16 y 17 — Unidad 5).
 * Administra 5 tablas normalizadas con claves primarias, restricciones UNIQUE/NOT NULL,
 * Foreign Keys activas y transacciones ACID.
 */
class PeruViajeroDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    companion object {
        const val DB_NAME = "peruviajero.db"
        const val DB_VERSION = 3

        // Tabla 1: Presupuesto y Gastos del Viaje
        const val TABLE_GASTOS = "gastos_viaje"
        const val COL_ID = "id"
        const val COL_DESTINO = "destino_nombre"
        const val COL_CATEGORIA = "categoria"
        const val COL_DESCRIPCION = "descripcion"
        const val COL_MONTO = "monto_soles"
        const val COL_FECHA = "fecha"
        const val COL_NOTAS = "notas"

        // Tabla 2: Checklist de Equipaje Inteligente
        const val TABLE_EQUIPAJE = "checklist_equipaje"
        const val COL_NOMBRE_ITEM = "nombre_item"
        const val COL_REGION_OBJETIVO = "region_objetivo"
        const val COL_EMPACADO = "empacado"
        const val COL_CANTIDAD = "cantidad"

        // Tabla 3: Pasaporte Viajero (Sellos por Región del Perú)
        const val TABLE_PASAPORTE = "pasaporte_sellos"
        const val COL_REGION = "region"
        const val COL_LEMA = "lema"
        const val COL_DESBLOQUEADO = "desbloqueado"
        const val COL_FECHA_VISITA = "fecha_visita"
        const val COL_DESTINOS_VISITADOS = "destinos_visitados"
        const val COL_NOTA_RECUERDO = "nota_recuerdo"

        // Tabla 4: Bitácora / Diario Offline (con relación a pasaporte_sellos)
        const val TABLE_BITACORA = "bitacora_viaje"
        const val COL_TITULO = "titulo"
        const val COL_CONTENIDO = "contenido"
        const val COL_ESTADO_ANIMO = "estado_animo"
        const val COL_FECHA_CREACION = "fecha_creacion"

        // Tabla 5: Cupones y Promociones de Agencia
        const val TABLE_CUPONES = "cupones_agencia"
        const val COL_CODIGO = "codigo"
        const val COL_DESCUENTO = "descuento_porcentaje"
        const val COL_REGION_APLICA = "region_aplica"
        const val COL_ACTIVO = "activo"
        const val COL_FECHA_VENCIMIENTO = "fecha_vencimiento"

        // Tabla 6: Contacto de Emergencia SOS (v2)
        const val TABLE_CONTACTO_SOS = "contacto_emergencia"
        const val COL_NOMBRE_CONTACTO = "nombre"
        const val COL_TELEFONO = "telefono"
        const val COL_PARENTESCO = "parentesco"
        const val COL_MENSAJE_SOS = "mensaje_sos"

        // Tabla 7: Terminales y Horarios SUTRAN (v3)
        const val TABLE_TERMINALES = "terminales_embarque"
        const val COL_NOMBRE_TERMINAL = "nombre_terminal"
        const val COL_CIUDAD = "ciudad"
        const val COL_HORARIO = "horario"
        const val COL_TIPO_MOVILIDAD = "tipo_movilidad"

        // Tabla 8: Guías Turísticos Oficiales MINCETUR (v3)
        const val TABLE_GUIAS = "guias_turisticos"
        const val COL_NOMBRE_GUIA = "nombre"
        const val COL_IDIOMAS = "idiomas"
        const val COL_LICENCIA_MINCETUR = "licencia_mincetur"
        const val COL_CALIFICACION = "calificacion"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PASAPORTE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_REGION TEXT NOT NULL UNIQUE,
                $COL_LEMA TEXT NOT NULL,
                $COL_DESBLOQUEADO INTEGER NOT NULL DEFAULT 0,
                $COL_FECHA_VISITA TEXT NOT NULL DEFAULT '',
                $COL_DESTINOS_VISITADOS INTEGER NOT NULL DEFAULT 0,
                $COL_NOTA_RECUERDO TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_GASTOS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_DESTINO TEXT NOT NULL,
                $COL_CATEGORIA TEXT NOT NULL,
                $COL_DESCRIPCION TEXT NOT NULL,
                $COL_MONTO REAL NOT NULL CHECK($COL_MONTO >= 0),
                $COL_FECHA TEXT NOT NULL,
                $COL_NOTAS TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_EQUIPAJE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CATEGORIA TEXT NOT NULL,
                $COL_NOMBRE_ITEM TEXT NOT NULL,
                $COL_REGION_OBJETIVO TEXT NOT NULL DEFAULT 'General',
                $COL_EMPACADO INTEGER NOT NULL DEFAULT 0,
                $COL_CANTIDAD INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_BITACORA (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITULO TEXT NOT NULL,
                $COL_DESTINO TEXT NOT NULL,
                $COL_REGION TEXT NOT NULL,
                $COL_CONTENIDO TEXT NOT NULL,
                $COL_ESTADO_ANIMO TEXT NOT NULL DEFAULT 'Épico',
                $COL_FECHA_CREACION TEXT NOT NULL,
                FOREIGN KEY($COL_REGION) REFERENCES $TABLE_PASAPORTE($COL_REGION) ON UPDATE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_CUPONES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CODIGO TEXT NOT NULL UNIQUE,
                $COL_TITULO TEXT NOT NULL,
                $COL_DESCUENTO INTEGER NOT NULL CHECK($COL_DESCUENTO > 0 AND $COL_DESCUENTO <= 80),
                $COL_REGION_APLICA TEXT NOT NULL,
                $COL_ACTIVO INTEGER NOT NULL DEFAULT 1,
                $COL_FECHA_VENCIMIENTO TEXT NOT NULL
            )
            """.trimIndent()
        )

        crearTablaContactoSos(db)
        crearTablasOperacionAgencia(db)
        poblarDatosIniciales(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Migración segura no destructiva v1 -> v2
            crearTablaContactoSos(db)
        }
        if (oldVersion < 3) {
            // Migración segura no destructiva v2 -> v3 (Terminales y Guías Oficiales)
            crearTablasOperacionAgencia(db)
        }
    }

    private fun crearTablasOperacionAgencia(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TERMINALES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NOMBRE_TERMINAL TEXT NOT NULL,
                $COL_CIUDAD TEXT NOT NULL,
                $COL_HORARIO TEXT NOT NULL,
                $COL_TIPO_MOVILIDAD TEXT NOT NULL,
                $COL_ACTIVO INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_GUIAS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NOMBRE_GUIA TEXT NOT NULL,
                $COL_IDIOMAS TEXT NOT NULL,
                $COL_TELEFONO TEXT NOT NULL,
                $COL_LICENCIA_MINCETUR TEXT NOT NULL DEFAULT 'MINCETUR-2026',
                $COL_CALIFICACION REAL NOT NULL DEFAULT 4.9,
                $COL_ACTIVO INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        // Semilla inicial solo si están vacías
        db.rawQuery("SELECT COUNT(*) FROM $TABLE_TERMINALES", null).use { c ->
            if (c.moveToFirst() && c.getInt(0) == 0) {
                val terminalesSeed = listOf(
                    arrayOf("Terminal Javier Prado (La Victoria)", "Lima", "06:00 AM", "Bus Crucero VIP 2D"),
                    arrayOf("Terminal Terrestre Plaza Norte", "Lima", "07:30 AM", "Bus Turístico Panorámico"),
                    arrayOf("Terminal Terrestre de Cusco (Wanchaq)", "Cusco", "05:30 AM", "Van Turística Sprinter"),
                    arrayOf("Estación de Tren San Pedro", "Cusco", "08:00 AM", "Tren Turístico Expedition"),
                    arrayOf("Terminal Terrestre de Arequipa", "Arequipa", "06:30 AM", "Minibús Turístico 4x4"),
                    arrayOf("Recojo directo en Hotel (Centro Histórico)", "Cusco / Lima", "05:00 AM", "Transfer Privado SUV")
                )
                for (t in terminalesSeed) {
                    db.insert(TABLE_TERMINALES, null, ContentValues().apply {
                        put(COL_NOMBRE_TERMINAL, t[0])
                        put(COL_CIUDAD, t[1])
                        put(COL_HORARIO, t[2])
                        put(COL_TIPO_MOVILIDAD, t[3])
                        put(COL_ACTIVO, 1)
                    })
                }
            }
        }

        db.rawQuery("SELECT COUNT(*) FROM $TABLE_GUIAS", null).use { c ->
            if (c.moveToFirst() && c.getInt(0) == 0) {
                val guiasSeed = listOf(
                    arrayOf("Carlos Mendoza Quispe", "Español, Quechua, Inglés", "+51 984 112 233", "MINCETUR-CUS-1042", 4.9),
                    arrayOf("María Elena Huamán", "Español, Francés, Inglés", "+51 951 667 788", "MINCETUR-AQP-0871", 4.8),
                    arrayOf("Jorge Luis Chávez", "Español, Alemán, Inglés", "+51 943 221 100", "MINCETUR-LIM-2219", 4.9)
                )
                for (g in guiasSeed) {
                    db.insert(TABLE_GUIAS, null, ContentValues().apply {
                        put(COL_NOMBRE_GUIA, g[0] as String)
                        put(COL_IDIOMAS, g[1] as String)
                        put(COL_TELEFONO, g[2] as String)
                        put(COL_LICENCIA_MINCETUR, g[3] as String)
                        put(COL_CALIFICACION, g[4] as Double)
                        put(COL_ACTIVO, 1)
                    })
                }
            }
        }
    }

    private fun crearTablaContactoSos(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CONTACTO_SOS (
                $COL_ID INTEGER PRIMARY KEY,
                $COL_NOMBRE_CONTACTO TEXT NOT NULL,
                $COL_TELEFONO TEXT NOT NULL,
                $COL_PARENTESCO TEXT NOT NULL DEFAULT 'Familiar',
                $COL_MENSAJE_SOS TEXT NOT NULL DEFAULT 'Necesito ayuda urgente. Esta es mi ubicación GPS actual en Perú:'
            )
            """.trimIndent()
        )
        db.insertWithOnConflict(
            TABLE_CONTACTO_SOS,
            null,
            ContentValues().apply {
                put(COL_ID, 1)
                put(COL_NOMBRE_CONTACTO, "Contacto de Emergencia")
                put(COL_TELEFONO, "984112233")
                put(COL_PARENTESCO, "Familiar")
                put(COL_MENSAJE_SOS, "Necesito ayuda urgente. Esta es mi ubicación GPS actual en Perú:")
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    private fun poblarDatosIniciales(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            // 1. Regiones del Pasaporte Peruano (10 regiones icónicas)
            val regiones = listOf(
                Triple("Cusco", "Capital Imperial del Tahuantinsuyo", true),
                Triple("Arequipa", "La Ciudad Blanca y el Colca", true),
                Triple("Ica", "Dunas, Oasis y Reserva de Paracas", false),
                Triple("Puno", "Lago Titicaca y Cultura Viva", false),
                Triple("Áncash", "Cordillera Blanca y Laguna 69", false),
                Triple("Amazonas", "Fortaleza de Kuélap y Gocta", false),
                Triple("Piura", "Playas del Norte y Sol Eterno", false),
                Triple("Loreto", "Amazonía y Río Amazonas", false),
                Triple("La Libertad", "Chan Chan y Moche Milenario", false),
                Triple("Lima", "Capital Gastronómica de América", true)
            )
            for ((region, lema, unlocked) in regiones) {
                db.insert(TABLE_PASAPORTE, null, ContentValues().apply {
                    put(COL_REGION, region)
                    put(COL_LEMA, lema)
                    put(COL_DESBLOQUEADO, if (unlocked) 1 else 0)
                    put(COL_FECHA_VISITA, if (unlocked) "15/11/2026" else "")
                    put(COL_DESTINOS_VISITADOS, if (unlocked) 2 else 0)
                    put(COL_NOTA_RECUERDO, if (unlocked) "Experiencia registrada con PerúViajero." else "")
                })
            }

            // 2. Gastos iniciales de ejemplo
            val gastosSeed = listOf(
                arrayOf("Machu Picchu", "Entradas", "Boleto Circuito 2 + Bus Consettur", 215.0, "14/11/2026", "Reserva anticipada"),
                arrayOf("Cusco Centro", "Comida", "Almuerzo típico trucha y chicha morada", 48.5, "14/11/2026", "Mercado San Pedro"),
                arrayOf("Valle Sagrado", "Transporte", "Van turística ida y vuelta", 85.0, "15/11/2026", "Terminal Pavitos"),
                arrayOf("Arequipa", "Hospedaje", "Noche en hotel boutique centro histórico", 160.0, "16/11/2026", "Incluye desayuno")
            )
            for (g in gastosSeed) {
                db.insert(TABLE_GASTOS, null, ContentValues().apply {
                    put(COL_DESTINO, g[0] as String)
                    put(COL_CATEGORIA, g[1] as String)
                    put(COL_DESCRIPCION, g[2] as String)
                    put(COL_MONTO, g[3] as Double)
                    put(COL_FECHA, g[4] as String)
                    put(COL_NOTAS, g[5] as String)
                })
            }

            // 3. Checklist de Equipaje Inteligente
            val equipajeSeed = listOf(
                arrayOf("Documentos", "DNI / Pasaporte original vigente", "General", 1, 1),
                arrayOf("Documentos", "Boleto QR PerúViajero descargado offline", "General", 1, 1),
                arrayOf("Botiquín", "Pastillas para el soroche y bloqueador SPF 50", "Sierra / Frío", 1, 1),
                arrayOf("Ropa", "Casaca cortaviento impermeable", "Sierra / Frío", 0, 1),
                arrayOf("Ropa", "Zapatillas de trekking antideslizantes", "Sierra / Frío", 0, 1),
                arrayOf("Tecnología", "Powerbank 20,000 mAh y cable USB-C", "General", 1, 1),
                arrayOf("Aventura", "Linterna frontal y tomatodo térmico", "Sierra / Frío", 0, 1),
                arrayOf("Botiquín", "Repelente de insectos DEET", "Selva / Lluvia", 0, 1)
            )
            for (e in equipajeSeed) {
                db.insert(TABLE_EQUIPAJE, null, ContentValues().apply {
                    put(COL_CATEGORIA, e[0] as String)
                    put(COL_NOMBRE_ITEM, e[1] as String)
                    put(COL_REGION_OBJETIVO, e[2] as String)
                    put(COL_EMPACADO, e[3] as Int)
                    put(COL_CANTIDAD, e[4] as Int)
                })
            }

            // 4. Bitácora / Diario Offline inicial
            val notasSeed = listOf(
                arrayOf(
                    "Amanecer sobre Huayna Picchu",
                    "Santuario Histórico de Machu Picchu",
                    "Cusco",
                    "A las 6:15 a. m. la neblina se abrió por completo y pudimos ver toda la ciudadela inca iluminada. El guía oficial nos contó la historia del Intihuatana.",
                    "Épico",
                    "15/11/2026"
                ),
                arrayOf(
                    "Ruta del Sillar y gastronomía arequipeña",
                    "Cañón del Colca",
                    "Arequipa",
                    "Probamos rocoto relleno y queso helado artesanal en Yanahuara antes de salir rumbo a Chivay.",
                    "Gastronomía",
                    "16/11/2026"
                )
            )
            for (n in notasSeed) {
                db.insert(TABLE_BITACORA, null, ContentValues().apply {
                    put(COL_TITULO, n[0])
                    put(COL_DESTINO, n[1])
                    put(COL_REGION, n[2])
                    put(COL_CONTENIDO, n[3])
                    put(COL_ESTADO_ANIMO, n[4])
                    put(COL_FECHA_CREACION, n[5])
                })
            }

            // 5. Cupones de Agencia
            val cuponesSeed = listOf(
                arrayOf("PERU15", "15% OFF en tours de Sierra y Selva", 15, "Todo el Perú", 1, "31/12/2026"),
                arrayOf("CUSCO20", "20% OFF en Paquete Machu Picchu + Valle", 20, "Cusco", 1, "31/12/2026"),
                arrayOf("VERANO10", "10% OFF en Paracas, Huacachina y Máncora", 10, "Costa", 1, "28/02/2027")
            )
            for (c in cuponesSeed) {
                db.insert(TABLE_CUPONES, null, ContentValues().apply {
                    put(COL_CODIGO, c[0] as String)
                    put(COL_TITULO, c[1] as String)
                    put(COL_DESCUENTO, c[2] as Int)
                    put(COL_REGION_APLICA, c[3] as String)
                    put(COL_ACTIVO, c[4] as Int)
                    put(COL_FECHA_VENCIMIENTO, c[5] as String)
                })
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
