package cl.duoc.prestaaula.data.repository

import cl.duoc.prestaaula.data.local.dao.EquipoDao
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EquipoRepositoryImpl(
    private val equipoDao: EquipoDao,
    private val syncDataSource: MicroserviceSyncDataSource? = null
) : EquipoRepository {

    override fun getEquipos(query: String, tipo: TipoEquipo?, estado: EstadoEquipo?): Flow<List<EquipoEntity>> {
        return equipoDao.filtrarEquipos(query.trim(), tipo, estado)
    }

    override fun getEquipoById(id: Long): Flow<EquipoEntity?> {
        return equipoDao.getByIdFlow(id)
    }

    override suspend fun getEquipoByIdSync(id: Long): EquipoEntity? {
        return equipoDao.getById(id)
    }

    override suspend fun getEquipoByCodigo(codigo: String): EquipoEntity? {
        return equipoDao.getByCodigo(codigo.trim())
    }

    override fun getDisponiblesParaFechaYBloque(
        fecha: String,
        bloqueId: Long,
        tipo: TipoEquipo?,
        nombre: String
    ): Flow<List<EquipoEntity>> {
        val cleanQuery = nombre.trim()
        return equipoDao.getDisponiblesParaFechaYBloque(fecha, bloqueId, tipo, cleanQuery)
            .map { equipos ->
                if (cleanQuery.isEmpty()) {
                    equipos
                } else {
                    equipos.filter { eq ->
                        val fullName = "${eq.tipo.displayName} ${eq.marca} ${eq.modelo} ${eq.codigoInterno}"
                        fullName.contains(cleanQuery, ignoreCase = true)
                    }
                }
            }
    }

    override suspend fun insertEquipo(equipo: EquipoEntity): Long {
        val existing = equipoDao.getByCodigo(equipo.codigoInterno.trim())
        if (existing != null) {
            throw IllegalArgumentException("Ya existe un equipo registrado con el código ${equipo.codigoInterno}.")
        }
        val localId = equipoDao.insert(equipo)
        syncDataSource?.sincronizarCrearEquipo(equipo.copy(id = localId))
        return localId
    }

    override suspend fun updateEquipo(equipo: EquipoEntity) {
        equipoDao.update(equipo)
        syncDataSource?.sincronizarActualizarEquipo(equipo)
    }

    override suspend fun deleteEquipo(equipo: EquipoEntity) {
        equipoDao.delete(equipo)
        syncDataSource?.sincronizarEliminarEquipo(equipo.id)
    }

    override suspend fun updateEstado(id: Long, estado: EstadoEquipo) {
        equipoDao.updateEstado(id, estado)
        syncDataSource?.sincronizarEstadoEquipo(id, estado)
    }

    override fun countPorEstadoFlow(estado: EstadoEquipo): Flow<Int> {
        return equipoDao.countPorEstadoFlow(estado)
    }

    override suspend fun sincronizarConMicroservicio(): Result<Int> {
        val remoteSource = syncDataSource
            ?: return Result.failure(IllegalStateException("Servicio de microservicios no configurado"))
        remoteSource.verificarSaludMicroservicios()
        return remoteSource.obtenerEquiposRemotos().map { equiposRemotos ->
            var actualizados = 0
            for (remoto in equiposRemotos) {
                val localPorCodigo = equipoDao.getByCodigo(remoto.codigoInterno)
                if (localPorCodigo == null) {
                    equipoDao.insert(remoto.copy(id = 0L))
                    actualizados++
                } else {
                    equipoDao.update(
                        localPorCodigo.copy(
                            tipo = remoto.tipo,
                            marca = remoto.marca,
                            modelo = remoto.modelo,
                            estado = remoto.estado,
                            observaciones = remoto.observaciones,
                            fotoUri = remoto.fotoUri ?: localPorCodigo.fotoUri
                        )
                    )
                    actualizados++
                }
            }
            actualizados
        }
    }
}
