package cl.duoc.prestaaula.data.remote.external

import java.time.LocalDate

interface FeriadosChileDataSource {
    suspend fun obtenerProximosFeriados(desdeFecha: String = LocalDate.now().toString(), limite: Int = 3): Result<List<FeriadoChileDto>>
    suspend fun buscarFeriadoEnFecha(fechaIso: String): FeriadoChileDto?
}

class DefaultFeriadosChileDataSource(
    private val apiService: FeriadosChileApiService
) : FeriadosChileDataSource {

    private val cachePorAnio = mutableMapOf<Int, List<FeriadoChileDto>>()

    override suspend fun obtenerProximosFeriados(desdeFecha: String, limite: Int): Result<List<FeriadoChileDto>> {
        val year = runCatching { LocalDate.parse(desdeFecha).year }.getOrDefault(LocalDate.now().year)
        return runCatching {
            val feriadosAnio = cachePorAnio[year] ?: apiService.getFeriadosChile(year).also {
                cachePorAnio[year] = it
            }
            feriadosAnio
                .filter { it.date >= desdeFecha }
                .sortedBy { it.date }
                .take(limite)
        }
    }

    override suspend fun buscarFeriadoEnFecha(fechaIso: String): FeriadoChileDto? {
        val year = runCatching { LocalDate.parse(fechaIso.trim()).year }.getOrNull() ?: return null
        val feriados = runCatching {
            cachePorAnio[year] ?: apiService.getFeriadosChile(year).also {
                cachePorAnio[year] = it
            }
        }.getOrNull() ?: return null

        return feriados.find { it.date == fechaIso.trim() }
    }
}
