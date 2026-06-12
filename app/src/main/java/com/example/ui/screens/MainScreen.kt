package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SampleType
import com.example.data.SavedRestoration
import com.example.data.GeminiEnhancementResult
import com.example.ui.viewmodel.ZoomViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ZoomViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }

    val activeSample by viewModel.activeSample.collectAsStateWithLifecycle()
    val zoomValue by viewModel.zoomValue.collectAsStateWithLifecycle()
    val liveViewfinder by viewModel.liveViewfinderBitmap.collectAsStateWithLifecycle()
    val isUpscaling by viewModel.isUpscaling.collectAsStateWithLifecycle()
    val upscaleResult by viewModel.upscaleResult.collectAsStateWithLifecycle()
    
    val compLeft by viewModel.comparisonBitmapLeft.collectAsStateWithLifecycle()
    val compRight by viewModel.comparisonBitmapRight.collectAsStateWithLifecycle()
    val historyList by viewModel.savedHistory.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitleInput by remember { mutableStateOf("") }
    var activeHistoryDetail by remember { mutableStateOf<SavedRestoration?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterCenterFocus,
                            contentDescription = "Zoom Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "APEX CENTRAL ZOOM",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.PhotoCamera, contentDescription = "Viewfinder") },
                    label = { Text("100x SLR", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_viewfinder")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { 
                        BadgedBox(badge = {
                            if (compRight != null) {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("RE_ST") }
                            }
                        }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Lab") 
                        }
                    },
                    label = { Text("AI Lab", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_lab")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { 
                        BadgedBox(badge = {
                            if (historyList.isNotEmpty()) {
                                Badge(containerColor = MaterialTheme.colorScheme.secondary) { Text("${historyList.size}") }
                            }
                        }) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Archive") 
                        }
                    },
                    label = { Text("Archive", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_archive")
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ViewfinderTab(
                    viewModel = viewModel,
                    activeSample = activeSample,
                    zoomValue = zoomValue,
                    liveViewfinder = liveViewfinder,
                    isUpscaling = isUpscaling,
                    onTriggerEnhance = {
                        viewModel.runAiUpscale()
                        selectedTab = 1 // Navigate to AI Lab comparing view
                    }
                )
                1 -> AiLabTab(
                    viewModel = viewModel,
                    compLeft = compLeft,
                    compRight = compRight,
                    isUpscaling = isUpscaling,
                    upscaleResult = upscaleResult,
                    activeSample = activeSample,
                    zoomValue = zoomValue,
                    onSaveClick = {
                        saveTitleInput = "Restored ${activeSample.displayName} [${"%.1f".format(zoomValue)}x]"
                        showSaveDialog = true
                    }
                )
                2 -> ArchiveTab(
                    historyList = historyList,
                    onSelectDetail = { activeHistoryDetail = it },
                    onDelete = { viewModel.deleteRestoration(it) }
                )
            }

            // Save Dialog committed to Room Database
            if (showSaveDialog) {
                AlertDialog(
                    onDismissRequest = { showSaveDialog = false },
                    title = {
                        Text(
                            "ARCHIVE RESTORATION",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Enter a descriptive name to commit this AI-sharpened magnification to Room Local Database:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextField(
                                value = saveTitleInput,
                                onValueChange = { saveTitleInput = it },
                                placeholder = { Text("E.g., Lunar Footprint Detail") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_title_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.saveRestorationToDb(saveTitleInput)
                                showSaveDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("dialog_confirm_save")
                        ) {
                            Text("SAVE TO DATABASE", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSaveDialog = false }) {
                            Text("CANCEL", color = Color.White, fontFamily = FontFamily.Monospace)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface
                )
            }

            // Archive Detail Viewer Dialog
            if (activeHistoryDetail != null) {
                HistoryDetailViewDialog(
                    restoration = activeHistoryDetail!!,
                    onDismiss = { activeHistoryDetail = null }
                )
            }
        }
    }
}

@Composable
fun ViewfinderTab(
    viewModel: ZoomViewModel,
    activeSample: SampleType,
    zoomValue: Float,
    liveViewfinder: Bitmap?,
    isUpscaling: Boolean,
    onTriggerEnhance: () -> Unit
) {
    var isPanningTipVisible by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val contentResolver = context.contentResolver

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                bitmap?.let {
                    viewModel.loadCustomSourceImage(it)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            viewModel.loadCustomSourceImage(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // 1. Selector of Preconfigured Ultra-High Resolution Photography Scenarios
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SampleType.values().forEach { type ->
                val isSelected = activeSample == type
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.setSampleType(type) },
                    label = { 
                        Text(
                            text = type.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        ) 
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (type) {
                                SampleType.LUNAR_CRATER -> Icons.Default.Brightness2
                                SampleType.EAGLE_EYE -> Icons.Default.Visibility
                                SampleType.ANCIENT_SCROLL -> Icons.Default.MenuBook
                                SampleType.COSMIC_NEBULA -> Icons.Default.BlurCircular
                                SampleType.CAMERA_CAPTURE -> Icons.Default.PhotoCamera
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.Black,
                        selectedLeadingIconColor = Color.Black,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = Color.LightGray,
                        iconColor = Color.LightGray
                    ),
                    modifier = Modifier.testTag("sample_chip_${type.name}")
                )
            }
        }

        // 2. High Resolution Telemetry Bar (DSLR Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFF49454F), RoundedCornerShape(8.dp))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryIndicator(label = "FOCAL EQUIV", value = "${(24 * zoomValue).toInt()}mm")
            Spacer(modifier = Modifier.width(4.dp))
            TelemetryIndicator(label = "APERTURE", value = "f/1.2 LENS")
            Spacer(modifier = Modifier.width(4.dp))
            TelemetryIndicator(label = "ISO", value = "100 RAW")
            Spacer(modifier = Modifier.width(4.dp))
            TelemetryIndicator(label = "SHUTTER", value = "1/8000s")
        }

        // Camera / Gallery Action controls for CAMERA_CAPTURE scenario
        if (activeSample == SampleType.CAMERA_CAPTURE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    modifier = Modifier.weight(1f).testTag("capture_camera_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SNAP CAMERA", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f).testTag("import_gallery_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25232A),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CHOOSE PHOTO", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // 3. Main SLR Viewfinder Canvas Box
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color.Black, RoundedCornerShape(30.dp))
                .border(1.dp, Color(0xFF49454F), RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .pointerInput(Unit) {
                    // Touch Pan Gestures inside high-resolution photography canvas
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoom != 1f) {
                            val newZoom = zoomValue * zoom
                            viewModel.updateZoom(newZoom)
                        }
                        if (pan.x != 0f || pan.y != 0f) {
                            viewModel.updatePan(pan.x, pan.y, sensitivity = 1.5f)
                            isPanningTipVisible = false
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (liveViewfinder != null) {
                Image(
                    bitmap = liveViewfinder.asImageBitmap(),
                    contentDescription = "Viewfinder Screen",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                CircularProgressIndicator()
            }

            // Viewfinder Grid Overlay (Rule of thirds DSLR markings)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Vertical lines
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(w / 3f, 0f),
                    end = Offset(w / 3f, h),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(2f * w / 3f, 0f),
                    end = Offset(2f * w / 3f, h),
                    strokeWidth = 1f
                )
                
                // Horizontal lines
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, h / 3f),
                    end = Offset(w, h / 3f),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, 2f * h / 3f),
                    end = Offset(w, 2f * h / 3f),
                    strokeWidth = 1f
                )

                // SLR Centered Crosshair Bracket
                val crossHairAlpha = 0.45f
                val crossSize = 25.dp.toPx()
                val thickness = 2.dp.toPx()

                // Top-Left bracket
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f - crossSize, h/2f - crossSize),
                    size = Size(8.dp.toPx(), thickness)
                )
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f - crossSize, h/2f - crossSize),
                    size = Size(thickness, 8.dp.toPx())
                )

                // Top-Right bracket
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f + crossSize - 8.dp.toPx(), h/2f - crossSize),
                    size = Size(8.dp.toPx(), thickness)
                )
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f + crossSize - thickness, h/2f - crossSize),
                    size = Size(thickness, 8.dp.toPx())
                )

                // Bottom-Left bracket
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f - crossSize, h/2f + crossSize - thickness),
                    size = Size(8.dp.toPx(), thickness)
                )
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f - crossSize, h/2f + crossSize - 8.dp.toPx()),
                    size = Size(thickness, 8.dp.toPx())
                )

                // Bottom-Right bracket
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f + crossSize - 8.dp.toPx(), h/2f + crossSize - thickness),
                    size = Size(8.dp.toPx(), thickness)
                )
                drawRect(
                    color = Color(0xFF00FF66).copy(alpha = crossHairAlpha),
                    topLeft = Offset(w/2f + crossSize - thickness, h/2f + crossSize - 8.dp.toPx()),
                    size = Size(thickness, 8.dp.toPx())
                )
            }

            // Floating details badge (Z-Index top)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(6.dp)
            ) {
                Text(
                    text = "ZOOM: ${"%.1f".format(zoomValue)}x",
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Category Label indicator
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(6.dp)
            ) {
                Text(
                    text = activeSample.category.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    color = Color.LightGray,
                    fontSize = 10.sp
                )
            }

            if (isPanningTipVisible && zoomValue > 1.2f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(20.dp))
                        .padding(vertical = 6.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "DRAG TO PAN VECTOR REGION",
                        fontSize = 10.sp,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. Quick Zoom Focal Presets Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val presets = listOf(1f, 5f, 10f, 25f, 50f, 100f)
            presets.forEach { preset ->
                val active = (zoomValue == preset)
                OutlinedButton(
                    onClick = { viewModel.updateZoom(preset) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else Color(0xFF49454F)
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .testTag("preset_zoom_${preset.toInt()}")
                ) {
                    Text(
                        text = "${preset.toInt()}x",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 5. Analog Slider Dial
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "FINE OPTICAL ZOOM ADJUSTER",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1x", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Slider(
                    value = zoomValue,
                    onValueChange = { viewModel.updateZoom(it) },
                    valueRange = 1f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.DarkGray
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("viewfinder_zoom_slider")
                )
                Text("100x", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        // 6. Large Green AI Upscale Capture Action Button
        Button(
            onClick = onTriggerEnhance,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("ai_upscale_capture_button"),
            shape = RoundedCornerShape(8.dp)
        ) {
            if (isUpscaling) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "CONVOLUTING SUB-PIXELS...",
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "AI RECONSTRUCT & UPSCALE (100x)",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AiLabTab(
    viewModel: ZoomViewModel,
    compLeft: Bitmap?,
    compRight: Bitmap?,
    isUpscaling: Boolean,
    upscaleResult: GeminiEnhancementResult?,
    activeSample: SampleType,
    zoomValue: Float,
    onSaveClick: () -> Unit
) {
    var swipeFraction by remember { mutableStateOf(0.5f) }

    if (isUpscaling) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 5.dp, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "CONNECTING NEURAL LAYERS",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Analyzing low-res cropped aperture with Gemini & running vector detail synthesized filters...",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    } else if (compLeft == null || compRight == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "LABORATORY IDLE",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.LightGray
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Select a photographic category in the viewfinder, adjust zoom up to 100x, and click the capture button to activate the AI Super-Resolution Lab.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = Color.Gray
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ACTIVE SUPER-RESOLUTION",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Text(
                                text = activeSample.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Magnification Index: ${"%.1f".format(zoomValue)}x",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        IconButton(
                            onClick = onSaveClick,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .size(36.dp)
                                .testTag("save_to_archive_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            item {
                Text(
                    text = "SLIDE DIVIDER TO REVEAL ORIGINAL VS AI RECONSTRUCTION:",
                    color = Color.Gray,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(Color.Black, RoundedCornerShape(30.dp))
                        .border(1.dp, Color(0xFF49454F), RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val fractionDelta = dragAmount.x / size.width
                                swipeFraction = (swipeFraction + fractionDelta).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Image(
                        bitmap = compLeft.asImageBitmap(),
                        contentDescription = "Before zoom",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Image(
                        bitmap = compRight.asImageBitmap(),
                        contentDescription = "After upscale",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(HalfClipShape(swipeFraction)),
                        contentScale = ContentScale.Crop
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val handleX = maxWidth * swipeFraction
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(2.dp)
                                .offset(x = handleX - 1.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .offset(x = handleX - 18.dp, y = maxHeight / 2.5f)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .border(2.dp, Color.Black, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = "RAW 100x APERTURE",
                            color = Color.Red,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                .padding(4.dp)
                        )

                        Text(
                            text = "AI NEURO-RESTORED",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                .padding(4.dp)
                        )
                    }
                }
            }

            // AI Diagnostics Statistics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val scaleFactor = "1024x1024"
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.PhotoSizeSelectLarge, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("DENSITY RES", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(scaleFactor, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                            Text("16x pixel map", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("SHARPNESS RATING", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                "%.2f".format(upscaleResult?.sharpnessIndex ?: 0.94f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Sub-pixel unsharp", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("AI CONFIDENCE", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                "${upscaleResult?.reconstructionConfidence ?: 96}%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text("Validation pass", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            // Gemini Cognitive Analysis details
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "GEMINI COGNITIVE AI RECONSTRUCTION LOG",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White
                            )
                        }

                        Divider(color = Color.DarkGray.copy(alpha = 0.5f))

                        Text(
                            text = upscaleResult?.aiOutput ?: "Resolving deep contrast channels...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray,
                            lineHeight = 18.sp
                        )

                        if (upscaleResult?.detectedDetails?.isNotEmpty() == true) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "DETECTED SUB-PIXEL PHENOMENA:",
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            upscaleResult.detectedDetails.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(start = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                    )
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveTab(
    historyList: List<SavedRestoration>,
    onSelectDetail: (SavedRestoration) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (historyList.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.FolderZip,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "ARCHIVE STORAGE EMPTY",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.LightGray
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Your committed photographic restorations will be catalogued securely in Room local memory. None stored yet.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = Color.Gray
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(historyList) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDetail(item) }
                        .testTag("archive_card_${item.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bitmap = remember(item.originalImgBase64) {
                            try {
                                val bytes = Base64.decode(item.originalImgBase64, Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            } catch (e: Exception) {
                                null
                            }
                        }

                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, Color.DarkGray, RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(Color.Black, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.BrokenImage, contentDescription = null, tint = Color.DarkGray)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White
                            )
                            Text(
                                text = "${item.sourceName} @ ${"%.1f".format(item.zoomFactor)}x zoom",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp
                            )
                            val dateStr = remember(item.timestamp) {
                                val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                                sdf.format(Date(item.timestamp))
                            }
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }

                        IconButton(
                            onClick = { onDelete(item.id) },
                            modifier = Modifier.testTag("delete_archive_${item.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryDetailViewDialog(
    restoration: SavedRestoration,
    onDismiss: () -> Unit
) {
    var swipeFraction by remember { mutableStateOf(0.5f) }

    val rawBitmap = remember(restoration.originalImgBase64) {
        try {
            val bytes = Base64.decode(restoration.originalImgBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }

    val upscaledBitmap = remember(restoration.upscaledImgBase64) {
        try {
            val bytes = Base64.decode(restoration.upscaledImgBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF49454F))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = restoration.title,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Source: ${restoration.sourceName} (${"%.1f".format(restoration.zoomFactor)}x Zoom)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Divider(color = Color(0xFF49454F))

                if (rawBitmap != null && upscaledBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Black, RoundedCornerShape(30.dp))
                            .border(1.dp, Color(0xFF49454F), RoundedCornerShape(30.dp))
                            .clip(RoundedCornerShape(30.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val delta = dragAmount.x / size.width
                                    swipeFraction = (swipeFraction + delta).coerceIn(0f, 1f)
                                }
                            }
                    ) {
                        Image(
                            bitmap = rawBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        Image(
                            bitmap = upscaledBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(HalfClipShape(swipeFraction)),
                            contentScale = ContentScale.Crop
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val handleX = maxWidth * swipeFraction

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(2.dp)
                                    .offset(x = handleX - 1.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .offset(x = handleX - 16.dp, y = maxHeight / 2.5f)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .border(2.dp, Color.Black, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Error rendering comparison Bitmaps.", color = Color.Gray)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "GEMINI HISTORIC CONV RECONSTRUCTION:",
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = restoration.aiAnalysis ?: "No analysis text saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray,
                            lineHeight = 15.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "RESOLUTION PATHWAY: ${restoration.resolutionInfo}",
                            color = Color.Gray,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TelemetryIndicator(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 7.5.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.5.sp
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

class HalfClipShape(val fraction: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        return Outline.Rectangle(
            Rect(
                left = size.width * fraction,
                top = 0f,
                right = size.width,
                bottom = size.height
            )
        )
    }
}
