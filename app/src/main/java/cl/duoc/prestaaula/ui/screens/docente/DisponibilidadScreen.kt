package cl.duoc.prestaaula.ui.screens.docente

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.PrestaAulaApplication
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.ui.components.EquipoStatusChip
import cl.duoc.prestaaula.ui.viewmodel.AppViewModelFactory
import cl.duoc.prestaaula.ui.viewmodel.DisponibilidadViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisponibilidadScreen(
    onNavigateToReserva: (Long) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as PrestaAulaApplication
    val viewModel: DisponibilidadViewModel = viewModel(factory = AppViewModelFactory(app.container))
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Disponibilidad • Catálogo EduForal") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Banner explicativo requerido por la guía de EduForal
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = "API EduForal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Disponibilidad del catálogo de práctica (API EduForal)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Método: DisponibilidadViewModel.consultarEquiposDisponiblesPorNombre(nombre) • Reglas de fecha y bloque en lógica local (Room). Consultar no crea reservas.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Buscador por nombre (Disponibilidad del catálogo de práctica)
            OutlinedTextField(
                value = uiState.nombreFiltro,
                onValueChange = viewModel::consultarEquiposDisponiblesPorNombre,
                label = { Text("Buscar equipo disponible por nombre (Catálogo práctica)") },
                placeholder = { Text("Ej: ThinkPad, Epson, iPad, ExpertBook, MacBook...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar por nombre") },
                trailingIcon = {
                    if (uiState.nombreFiltro.isNotEmpty()) {
                        IconButton(onClick = viewModel::limpiarFiltroNombre) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Accesos rápidos para demostrar Caso 1 (disponible) y Caso 2 (no aparece)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AssistChip(
                        onClick = { viewModel.consultarEquiposDisponiblesPorNombre("ThinkPad") },
                        label = { Text("Caso 1: ThinkPad (Disponible)") }
                    )
                }
                item {
                    AssistChip(
                        onClick = { viewModel.consultarEquiposDisponiblesPorNombre("Epson") },
                        label = { Text("Caso 1: Epson (Disponible)") }
                    )
                }
                item {
                    AssistChip(
                        onClick = { viewModel.consultarEquiposDisponiblesPorNombre("ExpertBook") },
                        label = { Text("Caso 2: ExpertBook (No disponible)") }
                    )
                }
                item {
                    AssistChip(
                        onClick = { viewModel.consultarEquiposDisponiblesPorNombre("MacBook") },
                        label = { Text("Caso 2: MacBook (No existe)") }
                    )
                }
            }

            // Reglas locales: Fecha y Bloque
            OutlinedTextField(
                value = uiState.fechaSeleccionada,
                onValueChange = viewModel::onFechaChanged,
                label = { Text("Fecha local (YYYY-MM-DD)") },
                leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = "Fecha") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(text = "Tipo de Recurso:", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.tipoFiltro == null,
                        onClick = { viewModel.onTipoFiltroChanged(null) },
                        label = { Text("Todos") }
                    )
                }
                items(TipoEquipo.values()) { tipo ->
                    FilterChip(
                        selected = uiState.tipoFiltro == tipo,
                        onClick = { viewModel.onTipoFiltroChanged(tipo) },
                        label = { Text(tipo.displayName) }
                    )
                }
            }

            Text(text = "Bloque Horario (Regla local):", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.bloques) { bloque ->
                    FilterChip(
                        selected = uiState.bloqueSeleccionadoId == bloque.id,
                        onClick = { viewModel.onBloqueChanged(bloque.id) },
                        label = { Text("B${bloque.numeroBloque} (${bloque.horaInicio})") }
                    )
                }
            }

            uiState.mensajeConsultaCatalogo?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.sinResultadosBusqueda) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Estado consulta"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Text(
                text = "Equipos Disponibles (${uiState.equiposDisponibles.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (uiState.equiposDisponibles.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "No se encontraron equipos disponibles",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.nombreFiltro.isNotBlank()) {
                                "El equipo '${uiState.nombreFiltro}' no aparece en la disponibilidad del catálogo de práctica o está ocupado/en mantención según las reglas locales. Verificar la disponibilidad no creó ni asignó ninguna reserva."
                            } else {
                                "No hay equipos libres para la fecha y bloque seleccionados."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.equiposDisponibles) { equipo ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${equipo.tipo.displayName} • ${equipo.codigoInterno}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${equipo.marca} ${equipo.modelo}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Disponible en catálogo de práctica • Sin reserva asignada en este bloque",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    EquipoStatusChip(estado = equipo.estado)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(onClick = { onNavigateToReserva(equipo.id) }) {
                                        Text("Reservar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
