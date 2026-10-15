package com.smartpoultry.app.ui.screens.prediction

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import coil.compose.AsyncImage
import com.smartpoultry.app.R
import com.smartpoultry.app.ui.components.FloatingBottomNavigation
import com.smartpoultry.app.ui.components.MicroscopeIllustration
import com.smartpoultry.app.ui.components.PrimaryButton
import com.smartpoultry.app.ui.components.ScreenContainer
import com.smartpoultry.app.util.DiseaseTranslationHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PredictionScreen(
    navController: NavController,
    onNavigateBack: () -> Unit,
    viewModel: PredictionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isCameraMode by remember { mutableStateOf(false) }
    
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val imageCapture = remember { ImageCapture.Builder().build() }

    val cameraPermissionMsg = stringResource(R.string.camera_permission_required)

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedImageUri = uri
                viewModel.resetState()
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                isCameraMode = true
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(cameraPermissionMsg)
                }
            }
        }
    )

    val firestoreError by viewModel.firestoreError.collectAsState()

    LaunchedEffect(firestoreError) {
        firestoreError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFirestoreError()
        }
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is PredictionUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    if (isCameraMode) {
        CameraPreviewLayout(
            imageCapture = imageCapture,
            onImageCaptured = { uri ->
                selectedImageUri = uri
                isCameraMode = false
                viewModel.uploadImage(uri)
            },
            onClose = { isCameraMode = false }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .padding(bottom = 88.dp) // Space for bottom bar
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header (Futuristic look)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF60A5FA).copy(alpha = 0.12f),
                                    Color(0xFF1E293B).copy(alpha = 0.5f)
                                )
                            )
                        )
                        .padding(top = 44.dp, start = 20.dp, end = 20.dp, bottom = 24.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.diagnostics_lab_title),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.diagnostics_lab_subtitle),
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Upload Card with vector illustration
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF1E293B))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(24.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedImageUri != null) {
                            var imgWidth by remember { mutableStateOf(0f) }
                            var imgHeight by remember { mutableStateOf(0f) }
                            var containerWidth by remember { mutableStateOf(0f) }
                            var containerHeight by remember { mutableStateOf(0f) }
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onGloballyPositioned { coordinates ->
                                        containerWidth = coordinates.size.width.toFloat()
                                        containerHeight = coordinates.size.height.toFloat()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = selectedImageUri,
                                    contentDescription = stringResource(R.string.fecal_sample_preview),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    onSuccess = { state ->
                                        imgWidth = state.painter.intrinsicSize.width
                                        imgHeight = state.painter.intrinsicSize.height
                                    }
                                )
                                
                                if (uiState is PredictionUiState.Success) {
                                    val predData = (uiState as PredictionUiState.Success).prediction
                                    val seg = predData.segmentation
                                    val bbox = predData.boundingBox
                                    
                                    val w = if (seg != null && seg.width > 0) seg.width.toFloat() else imgWidth
                                    val h = if (seg != null && seg.height > 0) seg.height.toFloat() else imgHeight
                                    
                                    if (w > 0f && h > 0f && containerWidth > 0f && containerHeight > 0f) {
                                        val scale = minOf(containerWidth / w, containerHeight / h)
                                        val dispWidth = w * scale
                                        val dispHeight = h * scale
                                        val offsetX = (containerWidth - dispWidth) / 2f
                                        val offsetY = (containerHeight - dispHeight) / 2f
                                        
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            if (seg != null && seg.polygon.isNotEmpty()) {
                                                val points = seg.polygon.map { pt ->
                                                    Offset(
                                                        x = pt.x.toFloat() * scale + offsetX,
                                                        y = pt.y.toFloat() * scale + offsetY
                                                    )
                                                }
                                                
                                                val path = Path().apply {
                                                    moveTo(points[0].x, points[0].y)
                                                    for (i in 1 until points.size) {
                                                        lineTo(points[i].x, points[i].y)
                                                    }
                                                    close()
                                                }
                                                
                                                // Translucent orange overlay
                                                drawPath(
                                                    path = path,
                                                    color = Color(0xFFFF6400).copy(alpha = 0.35f)
                                                )
                                                
                                                // Solid orange contour outline
                                                drawPath(
                                                    path = path,
                                                    color = Color(0xFFFF6400),
                                                    style = Stroke(width = 3.dp.toPx())
                                                )
                                            }
                                            
                                            if (bbox != null) {
                                                drawRect(
                                                    color = Color.Cyan,
                                                    topLeft = Offset(bbox.x1.toFloat() * scale + offsetX, bbox.y1.toFloat() * scale + offsetY),
                                                    size = Size(
                                                        (bbox.x2 - bbox.x1).toFloat() * scale,
                                                        (bbox.y2 - bbox.y1).toFloat() * scale
                                                    ),
                                                    style = Stroke(width = 2.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                MicroscopeIllustration(modifier = Modifier.size(96.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.ready_to_scan),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.ready_to_scan_desc),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                
                                if (hasPermission) {
                                    isCameraMode = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF34D399)
                            ),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                width = 1.5.dp
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_camera), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF34D399)
                            ),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                width = 1.5.dp
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_gallery), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }

                    // Analyze sample button (Gradient primary look)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selectedImageUri != null && uiState !is PredictionUiState.Loading) {
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF34D399), Color(0xFF059669))
                                    )
                                } else {
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF1E293B), Color(0xFF1E293B))
                                    )
                                }
                            )
                            .clickable(enabled = selectedImageUri != null && uiState !is PredictionUiState.Loading) {
                                selectedImageUri?.let { viewModel.uploadImage(it) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState is PredictionUiState.Loading) {
                            CircularProgressIndicator(color = Color(0xFF0F172A), modifier = Modifier.size(24.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.btn_analyze_sample),
                                color = if (selectedImageUri != null) Color(0xFF0F172A) else Color(0xFF64748B),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Reveal Prediction Result Card
                    AnimatedVisibility(
                        visible = uiState is PredictionUiState.Success,
                        enter = fadeIn(animationSpec = tween(500)) + slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = tween(500)
                        )
                    ) {
                        if (uiState is PredictionUiState.Success) {
                            val prediction = (uiState as PredictionUiState.Success).prediction
                            PremiumResultCard(prediction = prediction, selectedImageUri = selectedImageUri)
                        }
                    }
                }
            }

            // Overlay floating bottom bar
            FloatingBottomNavigation(
                navController = navController,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 88.dp)
            )
        }
    }
}

@Composable
fun PremiumResultCard(
    prediction: com.smartpoultry.app.domain.model.Prediction,
    selectedImageUri: Uri?
) {
    val isHealthy = prediction.disease.lowercase().contains("healthy") && 
                    !prediction.disease.lowercase().contains("no detection") &&
                    !prediction.disease.lowercase().contains("uncertain")
    val isNoDetection = prediction.disease.lowercase().contains("no detection") || 
                        prediction.disease.lowercase().contains("uncertain") ||
                        !prediction.success

    val accentColor = when {
        isNoDetection -> Color(0xFFF59E0B)
        isHealthy -> Color(0xFF22C55E)
        else -> Color(0xFFEF4444)
    }
    
    val animatedProgress by animateFloatAsState(
        targetValue = (prediction.confidence / 100f).toFloat(),
        animationSpec = tween(durationMillis = 1200)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.result_card_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_diagnosis_class),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF94A3B8)
            )
            Text(
                text = DiseaseTranslationHelper.getLocalizedDiseaseName(prediction.disease),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Confidence progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.label_confidence),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }
                Text(
                    text = "${prediction.confidence}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.12f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.05f))
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Fields list
            ResultFieldRow(
                icon = Icons.Default.Refresh,
                iconColor = Color(0xFF60A5FA),
                label = stringResource(R.string.label_inference_speed),
                value = "${prediction.processingTimeMs} ms"
            )
            Spacer(modifier = Modifier.height(10.dp))
            ResultFieldRow(
                icon = Icons.Default.Settings,
                iconColor = Color(0xFF60A5FA),
                label = stringResource(R.string.label_model),
                value = stringResource(R.string.label_model_value)
            )
            Spacer(modifier = Modifier.height(10.dp))
            val statusStr = if (isNoDetection) {
                stringResource(R.string.status_no_detection)
            } else if (prediction.success) {
                stringResource(R.string.status_success)
            } else {
                stringResource(R.string.status_failed)
            }
            ResultFieldRow(
                icon = if (isNoDetection) Icons.Default.Info else Icons.Default.Check,
                iconColor = accentColor,
                label = stringResource(R.string.label_prediction_status),
                value = statusStr
            )
            if (prediction.segmentation != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ResultFieldRow(
                    icon = Icons.Default.Info,
                    iconColor = Color(0xFFFF6400),
                    label = stringResource(R.string.label_segmentation),
                    value = stringResource(R.string.segmentation_active)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // AI Recommendation Box (Futuristic Treatment Plan)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F172A))
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.treatment_recommendation_title),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF60A5FA)
                )
                Spacer(modifier = Modifier.height(6.dp))
                
                val recommendation = DiseaseTranslationHelper.getLocalizedRecommendation(
                    rawDisease = prediction.disease,
                    success = prediction.success
                )
                Text(
                    text = recommendation,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 16.sp
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()

            val downloadDiagnosisLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("image/png")
            ) { targetUri ->
                if (targetUri != null && selectedImageUri != null) {
                    coroutineScope.launch {
                        val bitmap = generateDiagnosticReport(context, selectedImageUri, prediction)
                        if (bitmap != null) {
                            try {
                                context.contentResolver.openOutputStream(targetUri)?.use { outStream ->
                                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, outStream)
                                }
                                android.widget.Toast.makeText(context, context.getString(R.string.report_downloaded), android.widget.Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, context.getString(R.string.report_failed, e.message ?: ""), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF34D399), RoundedCornerShape(16.dp))
                        .clickable(enabled = (prediction.success || isNoDetection) && selectedImageUri != null) {
                            val diseaseClean = prediction.disease.replace(" ", "_")
                            val timeStr = System.currentTimeMillis()
                            downloadDiagnosisLauncher.launch("Diagnosis_Report_${diseaseClean}_${timeStr}.png")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.btn_download),
                        color = Color(0xFF34D399),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                PrimaryButton(
                    text = stringResource(R.string.btn_share),
                    onClick = {
                        if (selectedImageUri != null) {
                            coroutineScope.launch {
                                val bitmap = generateDiagnosticReport(context, selectedImageUri, prediction)
                                if (bitmap != null) {
                                    shareReportImage(context, bitmap)
                                } else {
                                    android.widget.Toast.makeText(context, context.getString(R.string.error_generating_report), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = (prediction.success || isNoDetection) && selectedImageUri != null
                )
            }
        }
    }
}

@Composable
fun ResultFieldRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, fontSize = 13.sp, color = Color(0xFF94A3B8))
        }
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun CameraPreviewLayout(
    imageCapture: ImageCapture,
    onImageCaptured: (Uri) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).also {
                    previewView = it
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        LaunchedEffect(previewView) {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView?.surfaceProvider)
            }
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
            } catch (exc: Exception) {
                exc.printStackTrace()
            }
        }

        // Camera control buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Close
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(54.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_camera),
                    tint = Color.White
                )
            }

            // Capture
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        val photoFile = File(
                            context.cacheDir,
                            "scan_${System.currentTimeMillis()}.jpg"
                        )
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    val savedUri = Uri.fromFile(photoFile)
                                    onImageCaptured(savedUri)
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    exception.printStackTrace()
                                }
                            }
                        )
                    }
            )

            // Placeholder to align capture button in center
            Spacer(modifier = Modifier.size(54.dp))
        }
    }
}

private fun generateDiagnosticReport(
    context: android.content.Context,
    imageUri: android.net.Uri,
    prediction: com.smartpoultry.app.domain.model.Prediction
): android.graphics.Bitmap? {
    return try {
        val contentResolver = context.contentResolver
        val inputStream = contentResolver.openInputStream(imageUri) ?: return null
        val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream) ?: return null
        
        // Fit original image within a 1000x1000 box preserving aspect ratio
        val maxBox = 1000f
        val scaleToFit = minOf(maxBox / originalBitmap.width, maxBox / originalBitmap.height)
        val targetW = (originalBitmap.width * scaleToFit).toInt()
        val targetH = (originalBitmap.height * scaleToFit).toInt()
        
        val scaledOriginal = android.graphics.Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true)
        if (scaledOriginal != originalBitmap) {
            originalBitmap.recycle()
        }
        
        val reportWidth = 1080
        val headerH = 150f
        val imgY = headerH + 20f
        val infoY = imgY + targetH + 30f
        val infoH = 430f
        val recY = infoY + infoH + 20f
        val recH = 260f
        val reportHeight = (recY + recH + 40f).toInt()
        
        val reportBitmap = android.graphics.Bitmap.createBitmap(reportWidth, reportHeight, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(reportBitmap)
        
        // BG Slate-950
        val bgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#0F172A")
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, reportWidth.toFloat(), reportHeight.toFloat(), bgPaint)
        
        val isHealthy = prediction.disease.lowercase().contains("healthy") && 
                        !prediction.disease.lowercase().contains("no detection") &&
                        !prediction.disease.lowercase().contains("uncertain")
        val isNoDetection = prediction.disease.lowercase().contains("no detection") || 
                            prediction.disease.lowercase().contains("uncertain") ||
                            !prediction.success

        val accentColor = when {
            isNoDetection -> android.graphics.Color.parseColor("#F59E0B") // Amber
            isHealthy -> android.graphics.Color.parseColor("#22C55E") // Green
            else -> android.graphics.Color.parseColor("#EF4444") // Red
        }
        
        // Header
        val headerPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = reportWidth * 0.05f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        
        val subHeaderPaint = android.graphics.Paint().apply {
            color = accentColor
            textSize = reportWidth * 0.035f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        
        canvas.drawText(context.getString(R.string.app_name).uppercase(java.util.Locale.getDefault()), reportWidth / 2f, headerH * 0.45f, headerPaint)
        canvas.drawText("AI DIAGNOSTIC REPORT", reportWidth / 2f, headerH * 0.8f, subHeaderPaint)
        
        // Center the scaled image horizontally
        val imgX = (reportWidth - targetW) / 2f
        canvas.drawBitmap(scaledOriginal, imgX, imgY, null)
        
        // Draw frame border around the image
        val framePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#334155") // Slate-700
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }
        canvas.drawRect(imgX, imgY, imgX + targetW, imgY + targetH, framePaint)
        
        // Overlay mask/box
        val overlayScale = scaleToFit
        prediction.segmentation?.let { seg ->
            if (seg.polygon.isNotEmpty()) {
                val polyPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(90, 255, 100, 0)
                    style = android.graphics.Paint.Style.FILL
                    isAntiAlias = true
                }
                val borderPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#FF6400")
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = maxOf(3f, reportWidth * 0.005f)
                    isAntiAlias = true
                }
                val path = android.graphics.Path().apply {
                    val first = seg.polygon.first()
                    moveTo(imgX + (first.x * overlayScale), imgY + (first.y * overlayScale))
                    for (i in 1 until seg.polygon.size) {
                        val pt = seg.polygon[i]
                        lineTo(imgX + (pt.x * overlayScale), imgY + (pt.y * overlayScale))
                    }
                    close()
                }
                canvas.drawPath(path, polyPaint)
                canvas.drawPath(path, borderPaint)
            }
        }
        
        prediction.boundingBox?.let { bbox ->
            val boxPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.CYAN
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = maxOf(2f, reportWidth * 0.004f)
                isAntiAlias = true
            }
            canvas.drawRect(
                imgX + (bbox.x1.toFloat() * overlayScale),
                imgY + (bbox.y1.toFloat() * overlayScale),
                imgX + (bbox.x2.toFloat() * overlayScale),
                imgY + (bbox.y2.toFloat() * overlayScale),
                boxPaint
            )
        }
        
        // Details Card
        val cardPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#1E293B")
            style = android.graphics.Paint.Style.FILL
        }
        val cardMargin = 40f
        canvas.drawRoundRect(
            cardMargin,
            infoY,
            reportWidth - cardMargin,
            infoY + infoH,
            24f, 24f,
            cardPaint
        )
        
        val textX = cardMargin + 30f
        val textValX = reportWidth - cardMargin - 30f
        
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = reportWidth * 0.035f
            typeface = android.graphics.Typeface.DEFAULT
            isAntiAlias = true
        }
        
        val valPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = reportWidth * 0.038f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.RIGHT
            isAntiAlias = true
        }
        
        val classValPaint = android.graphics.Paint().apply {
            color = accentColor
            textSize = reportWidth * 0.045f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.RIGHT
            isAntiAlias = true
        }
        
        var currentY = infoY + 50f
        val spacing = 65f
        
        canvas.drawText("Diagnosis Class", textX, currentY, labelPaint)
        canvas.drawText(prediction.disease, textValX, currentY, classValPaint)
        currentY += spacing
        
        canvas.drawText("Confidence", textX, currentY, labelPaint)
        canvas.drawText("${prediction.confidence}%", textValX, currentY, valPaint)
        currentY += spacing
        
        canvas.drawText("Inference Speed", textX, currentY, labelPaint)
        canvas.drawText("${prediction.processingTimeMs} ms", textValX, currentY, valPaint)
        currentY += spacing
        
        canvas.drawText("Model", textX, currentY, labelPaint)
        canvas.drawText("YOLOv5 Segmentation", textValX, currentY, valPaint)
        currentY += spacing
        
        canvas.drawText("Prediction Status", textX, currentY, labelPaint)
        val statusText = if (isNoDetection) "No Detection" else if (prediction.success) "Success" else "Failed"
        canvas.drawText(statusText, textValX, currentY, valPaint)
        currentY += spacing
        
        canvas.drawText("AI Segmentation", textX, currentY, labelPaint)
        val segText = if (prediction.segmentation != null) "Fecal region overlay active" else "Not available"
        val segColor = if (prediction.segmentation != null) android.graphics.Color.parseColor("#FF6400") else android.graphics.Color.GRAY
        val segValPaint = android.graphics.Paint().apply {
            color = segColor
            textSize = reportWidth * 0.038f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText(segText, textValX, currentY, segValPaint)
        
        // Recommendation Card
        val recCardPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#1E293B")
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRoundRect(
            cardMargin,
            recY,
            reportWidth - cardMargin,
            recY + recH,
            20f, 20f,
            recCardPaint
        )
        
        val recTitlePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#60A5FA")
            textSize = reportWidth * 0.032f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("AI TREATMENT RECOMMENDATION", cardMargin + 30f, recY + 50f, recTitlePaint)
        
        val recTextPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = reportWidth * 0.033f
            typeface = android.graphics.Typeface.DEFAULT
            isAntiAlias = true
        }
        
        val recommendationText = when {
            isNoDetection -> "No clear poultry fecal dropping detected. Ensure the sample is well-lit, centered, and in focus, then capture or select a clearer image."
            isHealthy -> "Maintain current biosecurity protocols. Keep flock litter dry and ensure clean ventilation to sustain current flock status."
            else -> "Quarantine affected birds immediately. Consult veterinarian to introduce specific antibiotics or electrolyte therapy. Clean feed trays with sanitizers."
        }
        
        val maxTextWidth = reportWidth - cardMargin * 2f - 60f
        val words = recommendationText.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()
        
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "${currentLine} ${word}"
            val measuredWidth = recTextPaint.measureText(testLine)
            if (measuredWidth > maxTextWidth) {
                lines.add(currentLine.toString())
                currentLine = StringBuilder(word)
            } else {
                currentLine.append(if (currentLine.isEmpty()) word else " ${word}")
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        
        var recTextY = recY + 95f
        val textLineSpacing = 45f
        for (line in lines) {
            canvas.drawText(line, cardMargin + 30f, recTextY, recTextPaint)
            recTextY += textLineSpacing
        }
        
        scaledOriginal.recycle()
        reportBitmap
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun shareReportImage(context: android.content.Context, bitmap: android.graphics.Bitmap) {
    try {
        val cachePath = java.io.File(context.cacheDir, "images")
        cachePath.mkdirs()
        val imageFile = java.io.File(cachePath, "diagnostic_report.png")
        val stream = java.io.FileOutputStream(imageFile)
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        stream.close()
        
        val contentUri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "com.smartpoultry.app.fileprovider",
            imageFile
        )
        
        if (contentUri != null) {
            val shareIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setDataAndType(contentUri, context.contentResolver.getType(contentUri))
                putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
                type = "image/png"
            }
            context.startActivity(android.content.Intent.createChooser(shareIntent, context.getString(R.string.share_report_chooser)))
        }
    } catch (e: Exception) {
        e.printStackTrace()
        android.widget.Toast.makeText(context, context.getString(R.string.error_generating_report), android.widget.Toast.LENGTH_LONG).show()
    }
}
