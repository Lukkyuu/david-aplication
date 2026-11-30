package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.local.entity.EquipoEntity

/**
 * Fuente de datos del catálogo de práctica de la API de EduForal.
 * Representa la disponibilidad de equipos en el catálogo de práctica filtrados por nombre,
 * dejando las reglas de fecha y bloque horario a la lógica local (Room).
 */
interface EduForalCatalogoDataSource {
    suspend fun consultarDisponiblesPorNombre(nombre: String): List<CatalogoPracticaItemDto>
    fun coincideConFiltroCatalogo(equipo: EquipoEntity, nombreQuery: String, catalogoRemoto: List<CatalogoPracticaItemDto>? = null): Boolean
}

class DefaultEduForalCatalogoDataSource(
    private val apiService: EduForalApiService? = null
) : EduForalCatalogoDataSource {

    /**
     * Catálogo de práctica de referencia de EduForal (respaldo local si el emulador está sin sesión remota).
     * Nota: Equipos en mantención (ej. NB-005 Asus ExpertBook B1) o dados de baja no figuran como disponibles.
     */
    private val catalogoPracticaRespaldo = listOf(
        CatalogoPracticaItemDto(1L, "NB-001", "Notebook Lenovo ThinkPad E14 Gen 4", "NOTEBOOK", "Lenovo", "ThinkPad E14 Gen 4", true),
        CatalogoPracticaItemDto(2L, "NB-002", "Notebook Lenovo ThinkPad E14 Gen 4", "NOTEBOOK", "Lenovo", "ThinkPad E14 Gen 4", true),
        CatalogoPracticaItemDto(4L, "NB-004", "Notebook HP ProBook 440 G9", "NOTEBOOK", "HP", "ProBook 440 G9", true),
        CatalogoPracticaItemDto(5L, "NB-005", "Notebook Asus ExpertBook B1", "NOTEBOOK", "Asus", "ExpertBook B1", false),
        CatalogoPracticaItemDto(6L, "PROY-001", "Proyector Epson PowerLite X49", "PROYECTOR", "Epson", "PowerLite X49", true),
        CatalogoPracticaItemDto(8L, "PROY-003", "Proyector ViewSonic PA503W", "PROYECTOR", "ViewSonic", "PA503W", true),
        CatalogoPracticaItemDto(9L, "PROY-004", "Proyector ViewSonic PA503W", "PROYECTOR", "ViewSonic", "PA503W", true),
        CatalogoPracticaItemDto(10L, "TAB-001", "Tablet Samsung Galaxy Tab A9+", "TABLET", "Samsung", "Galaxy Tab A9+", true),
        CatalogoPracticaItemDto(11L, "TAB-002", "Tablet Samsung Galaxy Tab A9+", "TABLET", "Samsung", "Galaxy Tab A9+", true),
        CatalogoPracticaItemDto(12L, "TAB-003", "Tablet Apple iPad 9na Gen", "TABLET", "Apple", "iPad 9na Gen", true),
        CatalogoPracticaItemDto(13L, "TAB-004", "Tablet Apple iPad 9na Gen", "TABLET", "Apple", "iPad 9na Gen", true),
        CatalogoPracticaItemDto(14L, "HDMI-001", "Cable HDMI Kramer HDMI 2.0 Blindado 2m", "CABLE_HDMI", "Kramer", "HDMI 2.0 Blindado 2m", true),
        CatalogoPracticaItemDto(15L, "HDMI-002", "Cable HDMI Kramer HDMI 2.0 Blindado 5m", "CABLE_HDMI", "Kramer", "HDMI 2.0 Blindado 5m", true),
        CatalogoPracticaItemDto(16L, "PARL-001", "Parlante Microlab Parlante Portátil 20W", "OTRO", "Microlab", "Parlante Portátil 20W", true)
    )

    override suspend fun consultarDisponiblesPorNombre(nombre: String): List<CatalogoPracticaItemDto> {
        val query = nombre.trim()
        val baseList = try {
            val remote = apiService?.consultarEquiposDisponiblesPorNombre(query)
            if (!remote.isNullOrEmpty()) remote else catalogoPracticaRespaldo
        } catch (_: Exception) {
            catalogoPracticaRespaldo
        }

        return baseList.filter { item ->
            item.disponible && (
                query.isEmpty() ||
                item.nombre.contains(query, ignoreCase = true) ||
                item.marca.contains(query, ignoreCase = true) ||
                item.modelo.contains(query, ignoreCase = true) ||
                item.codigo.contains(query, ignoreCase = true) ||
                item.tipo.contains(query, ignoreCase = true)
            )
        }
    }

    override fun coincideConFiltroCatalogo(
        equipo: EquipoEntity,
        nombreQuery: String,
        catalogoRemoto: List<CatalogoPracticaItemDto>?
    ): Boolean {
        val query = nombreQuery.trim()
        val nombreCompletoEquipo = "${equipo.tipo.displayName} ${equipo.marca} ${equipo.modelo} ${equipo.codigoInterno}"
        val coincideTexto = query.isEmpty() ||
            nombreCompletoEquipo.contains(query, ignoreCase = true) ||
            equipo.marca.contains(query, ignoreCase = true) ||
            equipo.modelo.contains(query, ignoreCase = true) ||
            equipo.codigoInterno.contains(query, ignoreCase = true) ||
            equipo.tipo.displayName.contains(query, ignoreCase = true)

        if (!coincideTexto) return false

        if (catalogoRemoto != null) {
            val itemEnCatalogo = catalogoRemoto.find {
                it.codigo.equals(equipo.codigoInterno, ignoreCase = true)
            }
            // Si el equipo está registrado en el catálogo remoto y no está disponible, se excluye
            if (itemEnCatalogo != null && !itemEnCatalogo.disponible) {
                return false
            }
        }
        return true
    }
}
