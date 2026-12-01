package cl.duoc.prestaaula.data.remote.microservice

import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.PrestamoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.domain.model.EstadoDevolucion
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MicroserviceSyncStatus(
    val msEquiposOnline: Boolean = false,
    val msPrestamosOnline: Boolean = false,
    val lastSyncMessage: String = "Sin sincronizar todavía",
    val lastSyncTimestamp: Long? = null,
    val isSyncing: Boolean = false
)

interface MicroserviceSyncDataSource {
    val syncStatus: StateFlow<MicroserviceSyncStatus>

    suspend fun verificarSaludMicroservicios(): MicroserviceSyncStatus
    suspend fun obtenerEquiposRemotos(): Result<List<EquipoEntity>>
    suspend fun sincronizarCrearEquipo(equipo: EquipoEntity): Result<EquipoEntity>
    suspend fun sincronizarActualizarEquipo(equipo: EquipoEntity): Result<EquipoEntity>
    suspend fun sincronizarEstadoEquipo(equipoId: Long, estado: EstadoEquipo): Result<EquipoEntity>
    suspend fun sincronizarEliminarEquipo(equipoId: Long): Result<Unit>

    suspend fun sincronizarCrearReserva(reserva: ReservaEntity): Result<ReservaEntity>
    suspend fun sincronizarCancelarReserva(reservaId: Long): Result<ReservaEntity>

    suspend fun sincronizarRegistrarPrestamo(prestamo: PrestamoEntity): Result<PrestamoEntity>
    suspend fun sincronizarRegistrarDevolucion(
        prestamoId: Long,
        estadoAlDevolver: EstadoDevolucion,
        observaciones: String,
        rutaFotoEvidencia: String?,
        encargadoRecibioId: Long?
    ): Result<PrestamoEntity>
}

class DefaultMicroserviceSyncDataSource(
    private val equiposApi: EquiposMicroserviceApi,
    private val prestamosApi: PrestamosMicroserviceApi
) : MicroserviceSyncDataSource {

    private val _syncStatus = MutableStateFlow(MicroserviceSyncStatus())
    override val syncStatus: StateFlow<MicroserviceSyncStatus> = _syncStatus.asStateFlow()

    override suspend fun verificarSaludMicroservicios(): MicroserviceSyncStatus {
        _syncStatus.update { it.copy(isSyncing = true) }
        val equiposUp = runCatching { equiposApi.health().status.equals("UP", ignoreCase = true) }.getOrDefault(false)
        val prestamosUp = runCatching { prestamosApi.health().status.equals("UP", ignoreCase = true) }.getOrDefault(false)
        val message = when {
            equiposUp && prestamosUp -> "Microservicios Spring Boot conectados (ms-equipos :8081 y ms-prestamos :8082)"
            equiposUp -> "Conectado solo a ms-equipos (:8081). ms-prestamos sin conexión."
            prestamosUp -> "Conectado solo a ms-prestamos (:8082). ms-equipos sin conexión."
            else -> "Modo local (Room): microservicios Spring Boot no detectados en localhost."
        }
        val updated = MicroserviceSyncStatus(
            msEquiposOnline = equiposUp,
            msPrestamosOnline = prestamosUp,
            lastSyncMessage = message,
            lastSyncTimestamp = System.currentTimeMillis(),
            isSyncing = false
        )
        _syncStatus.value = updated
        return updated
    }

    override suspend fun obtenerEquiposRemotos(): Result<List<EquipoEntity>> {
        return runCatching {
            val lista = equiposApi.listarEquipos().map { it.toEntity() }
            _syncStatus.update {
                it.copy(
                    msEquiposOnline = true,
                    lastSyncMessage = "Inventario sincronizado desde ms-equipos (${lista.size} equipos)",
                    lastSyncTimestamp = System.currentTimeMillis()
                )
            }
            lista
        }.onFailure {
            _syncStatus.update { state ->
                state.copy(
                    msEquiposOnline = false,
                    lastSyncMessage = "Sin conexión con ms-equipos; usando respaldo local Room."
                )
            }
        }
    }

    override suspend fun sincronizarCrearEquipo(equipo: EquipoEntity): Result<EquipoEntity> {
        return runCatching {
            val created = equiposApi.crearEquipo(EquipoRemoteDto.fromEntity(equipo)).toEntity()
            markEquiposSync("Equipo ${created.codigoInterno} enviado a ms-equipos")
            created
        }.onFailure {
            markEquiposOffline()
        }
    }

    override suspend fun sincronizarActualizarEquipo(equipo: EquipoEntity): Result<EquipoEntity> {
        return runCatching {
            val updated = equiposApi.actualizarEquipo(equipo.id, EquipoRemoteDto.fromEntity(equipo)).toEntity()
            markEquiposSync("Equipo ${updated.codigoInterno} actualizado en ms-equipos")
            updated
        }.onFailure {
            markEquiposOffline()
        }
    }

    override suspend fun sincronizarEstadoEquipo(equipoId: Long, estado: EstadoEquipo): Result<EquipoEntity> {
        return runCatching {
            val updated = equiposApi.actualizarEstado(equipoId, EstadoUpdateRequest(estado.name)).toEntity()
            markEquiposSync("Estado de equipo #$equipoId actualizado a ${estado.name} en ms-equipos")
            updated
        }.onFailure {
            markEquiposOffline()
        }
    }

    override suspend fun sincronizarEliminarEquipo(equipoId: Long): Result<Unit> {
        return runCatching {
            equiposApi.eliminarEquipo(equipoId)
            markEquiposSync("Equipo #$equipoId eliminado en ms-equipos")
        }.onFailure {
            markEquiposOffline()
        }
    }

    override suspend fun sincronizarCrearReserva(reserva: ReservaEntity): Result<ReservaEntity> {
        return runCatching {
            val created = prestamosApi.crearReserva(ReservaRemoteDto.fromEntity(reserva)).toEntity()
            markPrestamosSync("Reserva creada en ms-prestamos (#${created.id})")
            created
        }.onFailure {
            markPrestamosOffline()
        }
    }

    override suspend fun sincronizarCancelarReserva(reservaId: Long): Result<ReservaEntity> {
        return runCatching {
            val cancelled = prestamosApi.cancelarReserva(reservaId).toEntity()
            markPrestamosSync("Reserva #$reservaId cancelada en ms-prestamos")
            cancelled
        }.onFailure {
            markPrestamosOffline()
        }
    }

    override suspend fun sincronizarRegistrarPrestamo(prestamo: PrestamoEntity): Result<PrestamoEntity> {
        return runCatching {
            val created = prestamosApi.registrarPrestamo(PrestamoRemoteDto.fromEntity(prestamo)).toEntity()
            markPrestamosSync("Préstamo #${created.id} registrado en ms-prestamos")
            created
        }.onFailure {
            markPrestamosOffline()
        }
    }

    override suspend fun sincronizarRegistrarDevolucion(
        prestamoId: Long,
        estadoAlDevolver: EstadoDevolucion,
        observaciones: String,
        rutaFotoEvidencia: String?,
        encargadoRecibioId: Long?
    ): Result<PrestamoEntity> {
        return runCatching {
            val updated = prestamosApi.registrarDevolucion(
                id = prestamoId,
                request = DevolucionRemoteRequest(
                    estadoAlDevolver = estadoAlDevolver.name,
                    observaciones = observaciones,
                    rutaFotoEvidencia = rutaFotoEvidencia,
                    encargadoRecibioId = encargadoRecibioId
                )
            ).toEntity()
            markPrestamosSync("Devolución #$prestamoId registrada en ms-prestamos")
            updated
        }.onFailure {
            markPrestamosOffline()
        }
    }

    private fun markEquiposSync(message: String) {
        _syncStatus.update {
            it.copy(
                msEquiposOnline = true,
                lastSyncMessage = message,
                lastSyncTimestamp = System.currentTimeMillis()
            )
        }
    }

    private fun markEquiposOffline() {
        _syncStatus.update {
            it.copy(
                msEquiposOnline = false,
                lastSyncMessage = "Cambios guardados en Room (ms-equipos offline)"
            )
        }
    }

    private fun markPrestamosSync(message: String) {
        _syncStatus.update {
            it.copy(
                msPrestamosOnline = true,
                lastSyncMessage = message,
                lastSyncTimestamp = System.currentTimeMillis()
            )
        }
    }

    private fun markPrestamosOffline() {
        _syncStatus.update {
            it.copy(
                msPrestamosOnline = false,
                lastSyncMessage = "Cambios guardados en Room (ms-prestamos offline)"
            )
        }
    }
}
