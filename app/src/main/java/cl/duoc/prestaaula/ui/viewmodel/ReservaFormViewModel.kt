package cl.duoc.prestaaula.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.remote.external.FeriadosChileDataSource
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.usecase.ReservarEquipoUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReservaFormUiState(
    val equipoId: Long = 0L,
    val equipo: EquipoEntity? = null,
    val docenteId: Long = 0L,
    val docenteNombre: String = "",
    val docenteEmail: String = "",
    val fecha: String = LocalDate.now().toString(),
    val bloqueId: Long = 1L,
    val curso: String = "",
    val observaciones: String = "",
    val bloques: List<BloqueHorarioEntity> = emptyList(),
    val equiposDisponibles: List<EquipoEntity> = emptyList(),
    val avisoFeriado: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

class ReservaFormViewModel(
    private val equipoIdArg: Long,
    private val authRepository: AuthRepository,
    private val equipoRepository: EquipoRepository,
    private val bloqueHorarioRepository: BloqueHorarioRepository,
    private val reservarEquipoUseCase: ReservarEquipoUseCase,
    private val feriadosDataSource: FeriadosChileDataSource? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReservaFormUiState(equipoId = equipoIdArg))
    val uiState: StateFlow<ReservaFormUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val session = authRepository.currentSession.first()
            val validDocenteId = if (session.userId > 0L) session.userId else 0L
            val bloquesList = bloqueHorarioRepository.getBloques().first()
            val initialBloqueId = bloquesList.firstOrNull()?.id ?: 1L
            val equipoSeleccionado = if (equipoIdArg > 0L) equipoRepository.getEquipoByIdSync(equipoIdArg) else null
            val equiposList = equipoRepository.getDisponiblesParaFechaYBloque(_uiState.value.fecha, initialBloqueId).first()

            _uiState.update {
                it.copy(
                    equipoId = equipoSeleccionado?.id ?: equipoIdArg,
                    equipo = equipoSeleccionado,
                    docenteId = validDocenteId,
                    docenteNombre = session.nombreCompleto.ifBlank { session.nombre },
                    docenteEmail = session.email,
                    bloques = bloquesList,
                    equiposDisponibles = equiposList,
                    bloqueId = initialBloqueId
                )
            }
        }
    }

    fun onEquipoChanged(id: Long) {
        viewModelScope.launch {
            val eq = equipoRepository.getEquipoByIdSync(id)
            _uiState.update { it.copy(equipoId = id, equipo = eq, errorMessage = null) }
        }
    }

    fun onFechaChanged(fecha: String) {
        _uiState.update { it.copy(fecha = fecha, errorMessage = null) }
        actualizarEquiposDisponibles()
        verificarFeriadoEnFecha(fecha)
    }

    private fun verificarFeriadoEnFecha(fecha: String) {
        val ds = feriadosDataSource ?: return
        viewModelScope.launch {
            val feriado = ds.buscarFeriadoEnFecha(fecha)
            val aviso = feriado?.let {
                "Aviso API Feriados Chile: El ${it.date} corresponde a '${it.localName}'."
            }
            _uiState.update { it.copy(avisoFeriado = aviso) }
        }
    }

    fun onBloqueChanged(bloqueId: Long) {
        _uiState.update { it.copy(bloqueId = bloqueId, errorMessage = null) }
        actualizarEquiposDisponibles()
    }

    fun onCursoChanged(curso: String) {
        _uiState.update { it.copy(curso = curso, errorMessage = null) }
    }

    fun onObservacionesChanged(obs: String) {
        _uiState.update { it.copy(observaciones = obs) }
    }

    private fun actualizarEquiposDisponibles() {
        viewModelScope.launch {
            val state = _uiState.value
            val list = equipoRepository.getDisponiblesParaFechaYBloque(state.fecha, state.bloqueId).first()
            _uiState.update { it.copy(equiposDisponibles = list) }
        }
    }

    fun confirmarReserva() {
        val state = _uiState.value
        val targetEquipoId = if (state.equipoId > 0L) state.equipoId else (state.equipo?.id ?: 0L)
        if (targetEquipoId <= 0L) {
            _uiState.update { it.copy(errorMessage = "Debe seleccionar un equipo para reservar") }
            return
        }
        if (state.curso.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Debe ingresar el curso o asignatura") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val session = authRepository.currentSession.first()
            val docenteId = if (session.userId > 0L) session.userId else 0L

            if (docenteId <= 0L) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No hay una sesión activa con identidad de docente válida para registrar la reserva"
                    )
                }
                return@launch
            }

            reservarEquipoUseCase(
                equipoId = targetEquipoId,
                docenteId = docenteId,
                curso = state.curso,
                fecha = state.fecha,
                bloqueId = state.bloqueId,
                observaciones = state.observaciones
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        docenteId = docenteId,
                        docenteNombre = session.nombreCompleto.ifBlank { session.nombre },
                        docenteEmail = session.email,
                        isLoading = false,
                        isSuccess = true
                    )
                }
            }.onFailure { exc ->
                _uiState.update { it.copy(isLoading = false, errorMessage = exc.message ?: "Error al realizar reserva") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
