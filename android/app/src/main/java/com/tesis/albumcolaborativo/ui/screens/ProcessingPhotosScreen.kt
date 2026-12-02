package com.tesis.albumcolaborativo.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tesis.albumcolaborativo.ui.viewmodels.ProcessingPhotosViewModel

private val Blue = Color(0xFF2196F3)
private val Green = Color(0xFF4CAF50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessingPhotosScreen(
    albumId: String,
    onNavigateBack: () -> Unit = {},
    onProcessingComplete: () -> Unit = {},
    viewModel: ProcessingPhotosViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val accentBlueText = if (isDark) Color(0xFF90CAF9) else Color(0xFF1565C0)
    val dashColor = MaterialTheme.colorScheme.outlineVariant

    LaunchedEffect(albumId) {
        viewModel.observeAlbum(albumId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Procesamiento de Fotos", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = when {
                    uiState.totalTasks == 0 -> "No hay tareas en este álbum"
                    uiState.isComplete -> "Procesamiento completado"
                    uiState.completedTasks > 0 -> "Procesamiento en curso..."
                    else -> "Tareas preparadas para procesar"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(32.dp))

            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        color = dashColor,
                        style = Stroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(10f, 10f),
                                0f
                            )
                        )
                    )
                }

                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(2.dp, Blue)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("📸", fontSize = 32.sp)
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // Barra de Progreso
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Progreso del álbum",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "${uiState.progressPercent}%",
                    color = Blue,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            val animatedProgress by animateFloatAsState(
                targetValue = uiState.progress,
                animationSpec = tween(durationMillis = 300),
                label = "albumProgress"
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape),
                color = Green,
                trackColor = Green.copy(alpha = 0.2f)
            )

            Spacer(Modifier.height(24.dp))

            // Tarjeta con métricas de la base de datos
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Resumen de Procesamiento P2P",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    StatusRow(
                        label = "Total de imágenes del álbum",
                        count = uiState.totalTasks,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    StatusRow(
                        label = "Fotos en tu bloque asignado",
                        count = if (uiState.assignedTasks > 0) uiState.assignedTasks else uiState.totalTasks,
                        color = Blue
                    )

                    StatusRow(
                        label = "Completadas",
                        count = uiState.completedTasks,
                        color = Green
                    )

                    if (uiState.otherTasks > 0) {
                        StatusRow(
                            label = "Otros estados",
                            count = uiState.otherTasks,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Tarjeta con métricas de rendimiento y recursos
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Blue.copy(alpha = 0.35f)),
                color = Blue.copy(alpha = 0.12f)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "⚡ Métricas de Rendimiento P2P",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = accentBlueText
                    )

                    HorizontalDivider(color = Blue.copy(alpha = 0.25f))

                    MetricDetailRow(
                        icon = "⏱️",
                        label = "T. Promedio / Foto (Bloque)",
                        value = "${uiState.avgInferenceTimeMs} ms / foto",
                        valueColor = accentBlueText
                    )

                    MetricDetailRow(
                        icon = "📊",
                        label = "Recursos de Hardware Usados",
                        value = "RAM: ${uiState.ramUsedMb} MB · CPU: ~${uiState.cpuLoadPercent}% (${uiState.cpuCores} núcleos)",
                        valueColor = accentBlueText
                    )

                    MetricDetailRow(
                        icon = "🚀",
                        label = "Tiempo Total Proceso Completo",
                        value = String.format(
                            java.util.Locale.getDefault(),
                            "%.2f s",
                            maxOf(0.1f, uiState.totalExecutionTimeMs / 1000.0f)
                        ),
                        valueColor = accentBlueText
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = when {
                    uiState.totalTasks == 0 ->
                        "No se encontraron imágenes guardadas para este álbum."

                    uiState.isComplete ->
                        "Todas las fotos del álbum han sido clasificadas con éxito."

                    else ->
                        "El sistema está clasificando cada foto mediante la red neuronal MobileNetV3."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onProcessingComplete,
                enabled = uiState.isComplete,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Blue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Ver Álbum Clasificado",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusRow(
    label: String,
    count: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (label == "Completadas" && count > 0) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
        } else if (label == "Pendientes" && count > 0) {
            Icon(
                Icons.Default.HourglassEmpty,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
        }

        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = count.toString(),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MetricDetailRow(
    icon: String,
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
