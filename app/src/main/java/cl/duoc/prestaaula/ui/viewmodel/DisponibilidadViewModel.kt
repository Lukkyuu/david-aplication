package cl.duoc.prestaaula.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.remote.DefaultEduForalCatalogoDataSource
import cl.duoc.prestaaula.data.remote.EduForalCatalogoDataSource
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class DisponibilidadUiState(
    val fechaSeleccionada: String = LocalDate.now().toString(),
    val bloqueSeleccionadoId: Long = 1L,
    val tipoFiltro: TipoEquipo? = null,
    /**
     * Filtro por nombre que representa la disponibilidad del catálogo de práctica (API de EduForal).
     * Las reglas de fecha y bloque horario se mantienen en la lógica local (Room).
     */
    val nombreFiltro: String = "",
    val origenCatalogoLabel: String = "Filtro por nombre: Disponibilidad del catálogo de práctica (API EduForal). Reglas de fecha y bloque: Lógica local (Room).",
    val bloques: List<BloqueHorarioEntity> = emptyList(),
    val equiposDisponibles: List<EquipoEntity> = emptyList(),
    val sinResultadosBusqueda: Boolean = false,
    val mensajeConsultaCatalogo: String? = null,
    val isLoading: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DisponibilidadViewModel(
    private val equipoRepository: EquipoRepository,
    private val bloqueHorarioRepository: BloqueHorarioRepository,
    private val eduForalCatalogoDataSource: EduForalCatalogoDataSource = DefaultEduForalCatalogoDataSource()
) : ViewModel() {

    private val _filterState = MutableStateFlow(DisponibilidadUiState())

    val uiState: StateFlow<DisponibilidadUiState> = combine(
        _filterState,
        bloqueHorarioRepository.getBloques()
    ) { state, bloquesList ->
        state.copy(bloques = bloquesList)
    }.flatMapLatest { state ->
        // 1. Las reglas de fecha y bloque horario se resuelven en la lógica local (Room)
        equipoRepository.getDisponiblesParaFechaYBloque(
            fecha = state.fechaSeleccionada,
            bloqueId = state.bloqueSeleccionadoId,
            tipo = state.tipoFiltro,
            nombre = state.nombreFiltro
        ).map { equiposLocales ->
            // 2. El filtro por nombre representa la disponibilidad del catálogo de práctica (API de EduForal)
            val query = state.nombreFiltro.trim()
            val catalogoRemoto = if (query.isNotEmpty()) {
                eduForalCatalogoDataSource.consultarDisponiblesPorNombre(query)
            } else {
                null
            }

            val equiposFiltrados = equiposLocales.filter { equipo ->
                eduForalCatalogoDataSource.coincideConFiltroCatalogo(
                    equipo = equipo,
                    nombreQuery = query,
                    catalogoRemoto = catalogoRemoto
                )
            }

            val sinResultados = query.isNotEmpty() && equiposFiltrados.isEmpty()
            val mensaje = when {
                query.isEmpty() -> null
                equiposFiltrados.isNotEmpty() ->
                    "Catálogo de práctica (API EduForal): ${equiposFiltrados.size} equipo(s) disponible(s) para '$query'. La consulta es de solo lectura y no crea ni asigna una reserva."
                else ->
                    "El equipo '$query' no aparece disponible en el catálogo de práctica para la fecha y bloque seleccionados. La consulta no creó ni asignó ninguna reserva."
            }

            state.copy(
                equiposDisponibles = equiposFiltrados,
                sinResultadosBusqueda = sinResultados,
                mensajeConsultaCatalogo = mensaje,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DisponibilidadUiState(isLoading = true)
    )

    /**
     * Consulta de equipos disponibles por nombre desde el ViewModel.
     *
     * Señala que este filtro representa la disponibilidad del catálogo de práctica (API EduForal),
     * dejando las reglas de fecha y bloque horario a la lógica local (Room).
     *
     * Importante: Esta consulta NO crea ni asigna ninguna reserva.
     */
    fun consultarEquiposDisponiblesPorNombre(nombre: String) {
        _filterState.update { it.copy(nombreFiltro = nombre) }
    }

    fun onNombreFiltroChanged(nombre: String) {
        consultarEquiposDisponiblesPorNombre(nombre)
    }

    fun limpiarFiltroNombre() {
        consultarEquiposDisponiblesPorNombre("")
    }

    fun onFechaChanged(fecha: String) {
        _filterState.update { it.copy(fechaSeleccionada = fecha) }
    }

    fun onBloqueChanged(bloqueId: Long) {
        _filterState.update { it.copy(bloqueSeleccionadoId = bloqueId) }
    }

    fun onTipoFiltroChanged(tipo: TipoEquipo?) {
        _filterState.update { it.copy(tipoFiltro = tipo) }
    }
}
