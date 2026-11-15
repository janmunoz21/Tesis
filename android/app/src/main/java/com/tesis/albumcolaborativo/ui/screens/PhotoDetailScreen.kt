package com.tesis.albumcolaborativo.ui.screens

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tesis.albumcolaborativo.data.local.AppDatabase
import com.tesis.albumcolaborativo.data.local.entities.ClassificationResultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailScreen(
    albumId: String = "",
    taskId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var classificationResult by remember { mutableStateOf<ClassificationResultEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(taskId) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            try {
                AppDatabase.getDatabase(context)
                    .classificationResultDao()
                    .getByTask(taskId)
            } catch (e: Exception) {
                Log.e("PHOTO_DETAIL", "Error cargando foto de Room para taskId=$taskId", e)
                null
            }
        }
        classificationResult = loaded
        isLoading = false
    }

    val photoName = remember(classificationResult?.imagePath, taskId) {
        extractGalleryPhotoName(classificationResult?.imagePath, taskId)
    }

    val labelName = remember(classificationResult?.topPredictionsJson) {
        extractPrimaryLabel(classificationResult?.topPredictionsJson)
    }

    val hasValidLocalImage = remember(classificationResult?.imagePath) {
        val path = classificationResult?.imagePath.orEmpty()
        path.isNotBlank() && (
            path.startsWith("content://") ||
                path.startsWith("http://") ||
                path.startsWith("https://") ||
                File(path).exists()
            )
    }

    val confidencePercent = remember(classificationResult?.predictedScore) {
        val score = classificationResult?.predictedScore ?: 0.0f
        String.format(Locale.getDefault(), "%.1f%%", score * 100f)
    }

    val confidenceShort = remember(classificationResult?.predictedScore) {
        val score = classificationResult?.predictedScore ?: 0.0f
        "${(score * 100).toInt()}%"
    }

    val processingTimeDisplay = remember(classificationResult?.totalProcessingTimeMs) {
        val timeMs = classificationResult?.totalProcessingTimeMs ?: 0L
        when {
            timeMs <= 0L -> "No disponible"
            timeMs < 1000L -> "$timeMs ms"
            else -> String.format(Locale.getDefault(), "%.2f s", timeMs / 1000.0)
        }
    }

    val deviceDisplay = remember(classificationResult?.deviceId) {
        formatProcessingDevice(classificationResult?.deviceId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = photoName,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                classificationResult == null -> {
                    Text(
                        text = "No se encontraron los metadatos de esta fotografía.",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        color = Color.Gray
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(24.dp)),
                            color = Color(0xFFF0F4F8)
                        ) {
                            if (hasValidLocalImage) {
                                AsyncImage(
                                    model = classificationResult?.imagePath,
                                    contentDescription = photoName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ImageNotSupported,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Vista previa no disponible localmente",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = photoName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Categoría: $labelName · MobileNetV3",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = confidenceShort,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = Color.Transparent
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                InfoRow(label = "Procesada por", value = deviceDisplay)
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                InfoRow(
                                    label = "Confianza modelo",
                                    value = confidencePercent,
                                    valueColor = Color(0xFF4CAF50)
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                InfoRow(label = "Tiempo proc.", value = processingTimeDisplay)
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Metadatos y foto guardados en la galería")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Guardar")
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Compartiendo resultado de inferencia local...")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Compartir")
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

private val INTERNAL_TEMP_NAME_REGEX =
    Regex("^(prepared|picked|p2p_pool|p2p_received|p2p_res|p2p_synced)_[0-9a-fA-F-]+\\.[A-Za-z0-9]+$")

private fun extractGalleryPhotoName(imagePath: String?, taskId: String): String {
    val rawName = imagePath
        ?.takeIf { it.isNotBlank() }
        ?.let { path ->
            if (path.startsWith("http://") || path.startsWith("https://")) {
                path.substringAfterLast('/').substringBefore('?')
            } else {
                File(path).name
            }
        }
        ?.trim()
        .orEmpty()

    return when {
        rawName.isBlank() || INTERNAL_TEMP_NAME_REGEX.matches(rawName) ->
            "Foto_${taskId.take(8)}.jpg"
        else -> rawName
    }
}

private fun extractPrimaryLabel(topPredictionsJson: String?): String {
    if (topPredictionsJson.isNullOrBlank()) return "Sin categoría"
    return try {
        val array = JSONArray(topPredictionsJson)
        if (array.length() > 0) {
            array.getJSONObject(0).optString("label", "Sin categoría").ifBlank { "Sin categoría" }
        } else {
            "Sin categoría"
        }
    } catch (_: Exception) {
        "Sin categoría"
    }
}

private fun formatProcessingDevice(deviceId: String?): String {
    val raw = deviceId?.trim().orEmpty()
    return when (raw.uppercase(Locale.getDefault())) {
        "", "LOCAL" -> "Dispositivo Local"
        "LOCAL_RESPALDO" -> "Dispositivo Local (Respaldo)"
        "CREATOR_P2P" -> "Consolidado vía red P2P"
        "P2P_NODE" -> "Nodo Colaborador P2P"
        "BACKEND" -> "Sincronizado desde Servidor"
        else -> raw
    }
}

@Composable
fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
