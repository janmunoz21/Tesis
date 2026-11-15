package com.tesis.albumcolaborativo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tesis.albumcolaborativo.ui.viewmodel.AlbumViewModel
import com.tesis.albumcolaborativo.ui.viewmodels.AlbumCategoriesViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadAlbumScreen(
    albumId: String,
    albumViewModel: AlbumViewModel = viewModel(),
    categoriesViewModel: AlbumCategoriesViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val albumDetalle by albumViewModel.albumDetalle.collectAsState()
    val categoriesState by categoriesViewModel.uiState.collectAsState()

    LaunchedEffect(albumId) {
        albumViewModel.cargarDetalleAlbum(albumId)
        categoriesViewModel.cargarFotosYCategorias(albumId)
    }

    val downloadOptions = remember(categoriesState.categories, categoriesState.totalPhotos) {
        if (categoriesState.totalPhotos == 0) {
            emptyList()
        } else {
            val allPhotos = categoriesState.categories.flatMap { it.photos }
            val totalBytes = calculatePhotosSizeBytes(allPhotos.map { it.imagePath })

            buildList {
                add(
                    DownloadOption(
                        id = "ALL",
                        icon = Icons.Default.Folder,
                        title = "Álbum completo",
                        description = formatPhotoCount(categoriesState.totalPhotos) + " organizadas por categoría",
                        size = formatSizeLabel(totalBytes)
                    )
                )
                categoriesState.categories.forEach { group ->
                    val groupBytes = calculatePhotosSizeBytes(group.photos.map { it.imagePath })
                    add(
                        DownloadOption(
                            id = group.categoryName,
                            icon = Icons.Default.PhotoLibrary,
                            title = "Solo ${group.categoryName}",
                            description = formatPhotoCount(group.photos.size),
                            size = formatSizeLabel(groupBytes)
                        )
                    )
                }
            }
        }
    }

    var selectedOptionId by remember { mutableStateOf("ALL") }
    LaunchedEffect(downloadOptions) {
        if (downloadOptions.isNotEmpty() && downloadOptions.none { it.id == selectedOptionId }) {
            selectedOptionId = downloadOptions.first().id
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Descargar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Button(
                    onClick = {
                        val chosen = downloadOptions.find { it.id == selectedOptionId }
                        scope.launch {
                            val msg = if (chosen != null) {
                                "Preparando descarga: ${chosen.title} (${chosen.description})"
                            } else {
                                "No hay fotos disponibles para descargar"
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    enabled = downloadOptions.isNotEmpty() && !categoriesState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Descargar selección", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
        ) {
            val albumName = albumDetalle?.nombre?.takeIf { it.isNotBlank() } ?: "este álbum"

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFE3F2FD).copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF2196F3).copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Elige qué quieres descargar de $albumName.",
                        fontSize = 14.sp,
                        color = Color(0xFF1976D2),
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when {
                categoriesState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF2196F3))
                    }
                }

                downloadOptions.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aún no hay fotos clasificadas en este álbum para descargar.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(downloadOptions, key = { it.id }) { option ->
                            DownloadOptionItem(
                                option = option,
                                isSelected = option.id == selectedOptionId,
                                onClick = { selectedOptionId = option.id }
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = Color.LightGray.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

data class DownloadOption(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val description: String,
    val size: String
)

@Composable
fun DownloadOptionItem(
    option: DownloadOption,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) Color(0xFFE3F2FD) else Color(0xFFF5F5F5)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color(0xFF1976D2) else Color(0xFF607D8B),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (isSelected) Color(0xFF1565C0) else Color.Unspecified
            )
            Text(option.description, fontSize = 12.sp, color = Color.Gray)
        }

        Text(option.size, fontSize = 12.sp, color = Color.Gray)

        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Seleccionado",
                tint = Color(0xFF2196F3),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun formatPhotoCount(count: Int): String {
    return if (count == 1) "1 foto" else "$count fotos"
}

private fun calculatePhotosSizeBytes(paths: List<String>): Long {
    return paths.sumOf { path ->
        try {
            if (path.isNotBlank()) {
                val f = File(path)
                if (f.exists()) f.length() else 0L
            } else 0L
        } catch (_: Exception) {
            0L
        }
    }
}

private fun formatSizeLabel(bytes: Long): String {
    return when {
        bytes <= 0L -> "—"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
