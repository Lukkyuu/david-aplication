package cl.duoc.prestaaula.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.local.relation.PrestamoConDetalle
import cl.duoc.prestaaula.data.local.relation.ReservaConDetalle
import cl.duoc.prestaaula.data.remote.external.FeriadoChileDto
import cl.duoc.prestaaula.data.remote.external.FeriadosChileDataSource
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.PrestamoRepository
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DocenteHomeUiState(
    val docenteNombre: String = "",
    val reservasHoy: List<ReservaConDetalle> = emptyList(),
    val prestamosActivos: List<PrestamoConDetalle> = emptyList(),
    val proximosFeriados: List<FeriadoChileDto> = emptyList(),
    val feriadosCargando: Boolean = false,
    val feriadosMensaje: String? = null,
    val isLoading: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteHomeViewModel(
    private val authRepository: AuthRepository,
    private val reservaRepository: ReservaRepository,
    private val prestamoRepository: PrestamoRepository,
    private val feriadosDataSource: FeriadosChileDataSource? = null
) : ViewModel() {

    private val hoyStr = LocalDate.now().toString()
    private val _feriadosState = MutableStateFlow<Triple<List<FeriadoChileDto>, Boolean, String?>>(
        Triple(emptyList(), false, null)
    )

    init {
        cargarFeriadosChile()
    }

    fun cargarFeriadosChile() {
        val dataSource = feriadosDataSource ?: return
        viewModelScope.launch {
            _feriadosState.value = Triple(_feriadosState.value.first, true, null)
            dataSource.obtenerProximosFeriados(desdeFecha = hoyStr, limite = 3)
                .onSuccess { lista ->
                    val msg = if (lista.isEmpty()) "No quedan feriados registrados este año." else null
                    _feriadosState.value = Triple(lista, false, msg)
                }
                .onFailure {
                    _feriadosState.value = Triple(
                        emptyList(),
                        false,
                        "Sin conexión a API externa de feriados (los datos locales siguen operativos)."
                    )
                }
        }
    }

    val uiState: StateFlow<DocenteHomeUiState> = combine(
        authRepository.currentSession.flatMapLatest { session ->
            val userId = session.userId
            if (userId <= 0L) {
                flowOf(Triple("", emptyList<ReservaConDetalle>(), emptyList<PrestamoConDetalle>()))
            } else {
                combine(
                    reservaRepository.getReservasHoyPorDocente(userId, hoyStr),
                    prestamoRepository.getPrestamosActivosPorDocente(userId)
                ) { reservas, prestamos ->
                    Triple(session.nombre.ifBlank { "Docente" }, reservas, prestamos)
                }
            }
        },
        _feriadosState
    ) { (nombre, reservas, prestamos), (feriados, cargandoFeriados, msgFeriados) ->
        DocenteHomeUiState(
            docenteNombre = nombre,
            reservasHoy = reservas,
            prestamosActivos = prestamos,
            proximosFeriados = feriados,
            feriadosCargando = cargandoFeriados,
            feriadosMensaje = msgFeriados,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DocenteHomeUiState(isLoading = true)
    )
}
