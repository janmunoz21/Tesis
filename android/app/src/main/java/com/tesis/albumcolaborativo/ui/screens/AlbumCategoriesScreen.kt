package com.tesis.albumcolaborativo.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tesis.albumcolaborativo.data.local.TokenManager
import com.tesis.albumcolaborativo.ui.viewmodel.AlbumViewModel
import com.tesis.albumcolaborativo.ui.viewmodels.AlbumCategoriesViewModel
import com.tesis.albumcolaborativo.ui.viewmodels.CategoryGroup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumCategoriesScreen(
    albumId: String,
    albumViewModel: AlbumViewModel = viewModel(),
    categoriesViewModel: AlbumCategoriesViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToPhotoDetail: (String) -> Unit = {},
    onNavigateToDownload: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    onNavigateToP2P: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showMetricsPanel by remember { mutableStateOf(false) }

    var nuevoNombre by remember { mutableStateOf("") }
    var nuevaDescripcion by remember { mutableStateOf("") }
    var correoInvitado by remember { mutableStateOf("") }

    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val currentUserEmail = remember { tokenManager.obtenerEmailUsuario() }

    val albumDetalle by albumViewModel.albumDetalle.collectAsState()
    val categoriesState by categoriesViewModel.uiState.collectAsState()

    // Determinar si es creador
    val isCreator = remember(albumDetalle) {
        albumDetalle?.miRol.equals("CREADOR", ignoreCase = true)
    }

    // Colores adaptables
    val isDark = isSystemInDarkTheme()
    val brandBlue = Color(0xFF0288D1)
    val accentBlue = Color(0xFF2196F3)
    val accentBlueText = if (isDark) Color(0xFF90CAF9) else Color(0xFF1565C0)

    var selectedCategoryFilter by remember { mutableStateOf("TODOS") }

    LaunchedEffect(albumId) {
        albumViewModel.cargarDetalleAlbum(albumId)
        categoriesViewModel.cargarFotosYCategorias(albumId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = albumDetalle?.nombre ?: "Álbum Colaborativo",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        val countParticipantes = albumDetalle?.participantes?.size ?: 1
                        Text(
                            text = "${categoriesState.totalPhotos} fotos · $countParticipantes participantes",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToDownload) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Descargar",
                            tint = Color.White
                        )
                    }

                    // Siempre visible tanto para Creador como para Invitado/Participante
                    Box {
                        IconButton(onClick = { showMenu = !showMenu }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Opciones",
                                tint = Color.White
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (isCreator) {
                                DropdownMenuItem(
                                    text = { Text("Editar álbum") },
                                    onClick = {
                                        showMenu = false
                                        nuevoNombre = albumDetalle?.nombre.orEmpty()
                                        nuevaDescripcion = albumDetalle?.descripcion.orEmpty()
                                        showEditDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Gestionar participantes") },
                                    onClick = { showMenu = false; showMembersDialog = true }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Eliminar álbum",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = { showMenu = false; showDeleteDialog = true }
                                )
                            } else {
                                // El participante/invitado SOLO ve la opción de salir
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Salir del álbum",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = { showMenu = false; showLeaveDialog = true }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = brandBlue)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (categoriesState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = brandBlue
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    val tokenInvitacion = albumDetalle?.tokenInvitacion?.trim().orEmpty()
                    if (tokenInvitacion.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = brandBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, brandBlue.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Código de invitación",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tokenInvitacion,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = accentBlueText,
                                        letterSpacing = 1.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard =
                                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "Código de invitación",
                                                tokenInvitacion
                                            )
                                        )
                                        Toast.makeText(
                                            context,
                                            "Código copiado: $tokenInvitacion",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copiar código de invitación",
                                        tint = accentBlueText
                                    )
                                }
                            }
                        }
                    }

                    if (categoriesState.categories.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("📷", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Aún no hay fotos clasificadas.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Sube fotos para agruparlas automáticamente por IA.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            // ==========================================
                            // CARD DESPLEGABLE DE MÉTRICAS P2P DEL ÁLBUM
                            // ==========================================
                            categoriesState.metrics?.let { metrics ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .clickable { showMetricsPanel = !showMetricsPanel },
                                    shape = RoundedCornerShape(12.dp),
                                    color = accentBlue.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("⚡", fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    "Métricas de Rendimiento del Álbum",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = accentBlueText
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showMetricsPanel) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = accentBlueText
                                            )
                                        }

                                        if (showMetricsPanel) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            HorizontalDivider(color = accentBlue.copy(alpha = 0.25f))
                                            Spacer(modifier = Modifier.height(10.dp))

                                            AlbumMetricRow(
                                                label = "Modo de ejecución:",
                                                value = if (metrics.executionMode == "LOCAL")
                                                    "Local (1 Dispositivo)"
                                                else
                                                    "P2P Distribuido (${metrics.deviceCount} Dispositivos)",
                                                valueColor = accentBlueText
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            AlbumMetricRow(
                                                label = "Tiempo promedio / foto:",
                                                value = "${metrics.avgInferenceMs} ms / foto",
                                                valueColor = accentBlueText
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            AlbumMetricRow(
                                                label = "Recursos de hardware usados:",
                                                value = "RAM: ${metrics.ramUsedMb} MB · CPU: ~${metrics.cpuLoadPercent}% (${metrics.cpuCores} núcleos)",
                                                valueColor = accentBlueText
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            AlbumMetricRow(
                                                label = "Tiempo total de procesamiento:",
                                                value = String.format(
                                                    java.util.Locale.getDefault(),
                                                    "%.2f segundos",
                                                    maxOf(0.1f, metrics.totalDurationMs / 1000.0f)
                                                ),
                                                valueColor = accentBlueText
                                            )
                                        }
                                    }
                                }
                            }

                            // ==========================================
                            // BARRA HORIZONTAL DE CHIPS DE FILTRO
                            // ==========================================
                            val allCategories =
                                listOf("TODOS") + categoriesState.categories.map { it.categoryName }

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allCategories) { categoryName ->
                                    val isSelected = selectedCategoryFilter == categoryName

                                    Surface(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) accentBlue.copy(alpha = 0.5f)
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            )
                                            .clickable { selectedCategoryFilter = categoryName },
                                        color = if (isSelected) accentBlue.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = CircleShape
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 16.dp,
                                                vertical = 8.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (categoryName == "TODOS") "Todos" else categoryName,
                                                color = if (isSelected) accentBlueText
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // ==========================================
                            // SECCIONES VERTICALES DE FOTOS
                            // ==========================================
                            val filteredGroups = if (selectedCategoryFilter == "TODOS") {
                                categoriesState.categories
                            } else {
                                categoriesState.categories.filter { it.categoryName == selectedCategoryFilter }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                items(filteredGroups) { group ->
                                    CategorySection(
                                        group = group,
                                        onPhotoClick = onNavigateToPhotoDetail
                                    )
                                }
                                item {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- DIÁLOGOS DE CONTROL ---
    if (showInviteDialog && isCreator) {
        var isSending by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isSending) showInviteDialog = false },
            title = { Text("Invitar participante") },
            text = {
                Column {
                    Text("Ingresa el correo electrónico del participante:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = correoInvitado,
                        onValueChange = { correoInvitado = it; errorMessage = null },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMessage != null) {
                        Text(
                            errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSending = true
                        albumViewModel.invitarParticipante(
                            albumId,
                            correoInvitado.trim()
                        ) { exito, msg ->
                            isSending = false
                            if (exito) {
                                showInviteDialog = false; correoInvitado = ""
                            } else {
                                errorMessage = msg
                            }
                        }
                    }
                ) { Text("Enviar") }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showMembersDialog && isCreator) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text("Participantes") },
            text = {
                val participantes = albumDetalle?.participantes ?: emptyList()
                if (participantes.isEmpty()) {
                    Text("No hay otros participantes.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        items(participantes) { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(p.nombre, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (p.rol.equals("CREADOR", ignoreCase = true)) "Creador" else "Participante",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!p.rol.equals("CREADOR", ignoreCase = true)) {
                                    IconButton(onClick = {
                                        albumViewModel.removerParticipante(albumId, p.usuarioId) {
                                            albumViewModel.cargarDetalleAlbum(albumId)
                                        }
                                    }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMembersDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showEditDialog && isCreator) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Editar Álbum") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nuevoNombre,
                        onValueChange = { nuevoNombre = it },
                        label = { Text("Nuevo nombre") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nuevaDescripcion,
                        onValueChange = { nuevaDescripcion = it },
                        label = { Text("Nueva descripción") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    albumViewModel.editarAlbum(albumId, nuevoNombre, nuevaDescripcion) {
                        showEditDialog = false
                        onNavigateHome()
                    }
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showLeaveDialog && !isCreator) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("¿Salir de este álbum?") },
            text = { Text("Perderás acceso a las fotos compartidas.") },
            confirmButton = {
                Button(
                    onClick = {
                        albumViewModel.salirDeAlbum(albumId) {
                            showLeaveDialog = false; onNavigateHome()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Salir", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteDialog && isCreator) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("¿Eliminar este álbum?") },
            text = { Text("Esta acción eliminará el álbum del servidor central.") },
            confirmButton = {
                Button(
                    onClick = {
                        albumViewModel.eliminarAlbum(albumId) {
                            showDeleteDialog = false; onNavigateHome()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AlbumMetricRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

// ==========================================
// COMPOSABLE: SECCIÓN POR CATEGORÍA
// ==========================================
@Composable
fun CategorySection(
    group: CategoryGroup,
    onPhotoClick: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.categoryName,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            group.photos.chunked(3).forEach { rowPhotos ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPhotos.forEach { photo ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { onPhotoClick(photo.taskId) }
                        ) {
                            AsyncImage(
                                model = photo.imagePath,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    repeat(3 - rowPhotos.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}