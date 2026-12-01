package cl.duoc.prestaaula.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.local.relation.PrestamoConDetalle
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncStatus
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.repository.PrestamoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CraDashboardUiState(
    val disponiblesCount: Int = 0,
    val prestadosCount: Int = 0,
    val mantencionCount: Int = 0,
    val totalEquiposCount: Int = 0,
    val prestamosActivos: List<PrestamoConDetalle> = emptyList(),
    val syncStatus: MicroserviceSyncStatus = MicroserviceSyncStatus(),
    val isLoading: Boolean = false
)

class CraDashboardViewModel(
    private val equipoRepository: EquipoRepository,
    private val prestamoRepository: PrestamoRepository,
    private val syncDataSource: MicroserviceSyncDataSource? = null
) : ViewModel() {

    private val defaultSyncFlow = MutableStateFlow(MicroserviceSyncStatus())

    init {
        viewModelScope.launch {
            syncDataSource?.verificarSaludMicroservicios()
        }
    }

    fun sincronizarMicroservicios() {
        viewModelScope.launch {
            equipoRepository.sincronizarConMicroservicio()
        }
    }

    val uiState: StateFlow<CraDashboardUiState> = combine(
        equipoRepository.countPorEstadoFlow(EstadoEquipo.DISPONIBLE),
        equipoRepository.countPorEstadoFlow(EstadoEquipo.PRESTADO),
        equipoRepository.countPorEstadoFlow(EstadoEquipo.EN_MANTENCION),
        prestamoRepository.getPrestamosActivos(),
        syncDataSource?.syncStatus ?: defaultSyncFlow
    ) { disp, pres, mant, prestamos, sync ->
        CraDashboardUiState(
            disponiblesCount = disp,
            prestadosCount = pres,
            mantencionCount = mant,
            totalEquiposCount = disp + pres + mant,
            prestamosActivos = prestamos,
            syncStatus = sync,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CraDashboardUiState(isLoading = true)
    )
}
