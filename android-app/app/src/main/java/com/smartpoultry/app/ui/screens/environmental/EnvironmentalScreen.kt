package com.smartpoultry.app.ui.screens.environmental

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.ui.components.FloatingBottomNavigation
import com.smartpoultry.app.util.EnvironmentalPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun EnvironmentalScreen(
    navController: NavController,
    onNavigateBack: () -> Unit,
    viewModel: EnvironmentalViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Storage Access Framework launcher for PDF Download
    val downloadReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                val success = EnvironmentalPdfGenerator.generateReport(context, uri, uiState)
                withContext(Dispatchers.Main) {
                    if (success) {
                        Toast.makeText(context, "Report downloaded successfully", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Failed to export report", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF34D399))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Header Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF34D399).copy(alpha = 0.12f),
                                    Color(0xFF1E293B).copy(alpha = 0.5f)
                                )
                            )
                        )
                        .padding(top = 44.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F172A).copy(alpha = 0.7f))
                                    .clickable { onNavigateBack() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "Environmental Monitoring",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Shed Microclimate & Flock Performance",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Compact, balanced Download Action Button matching Back button dimensions
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B))
                                .border(1.dp, Color(0xFF34D399).copy(alpha = 0.45f), CircleShape)
                                .clickable {
                                    val farmStr = if (uiState.selectedFarmId != null) "Farm${uiState.selectedFarmId}" else "AllFarms"
                                    val dateStr = uiState.currentReading?.date ?: "latest"
                                    downloadReportLauncher.launch("Environmental_Report_${farmStr}_${dateStr}.pdf")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DownloadIcon(
                                modifier = Modifier.size(17.dp),
                                tint = Color(0xFF34D399)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Farm Filter Chips & Compact Secondary Download Action
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Farm Location",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8)
                            )

                            // Compact secondary action with single-line label
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val farmStr = if (uiState.selectedFarmId != null) "Farm${uiState.selectedFarmId}" else "AllFarms"
                                        val dateStr = uiState.currentReading?.date ?: "latest"
                                        downloadReportLauncher.launch("Environmental_Report_${farmStr}_${dateStr}.pdf")
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DownloadIcon(
                                    modifier = Modifier.size(13.dp),
                                    tint = Color(0xFF34D399)
                                )
                                Text(
                                    text = "Download Report",
                                    fontSize = 11.sp,
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FarmChip(
                                    label = "All Farms",
                                    selected = uiState.selectedFarmId == null,
                                    onClick = { viewModel.selectFarm(null) }
                                )
                            }
                            items(uiState.availableFarms) { farmId ->
                                FarmChip(
                                    label = "Farm $farmId",
                                    selected = uiState.selectedFarmId == farmId,
                                    onClick = { viewModel.selectFarm(farmId) }
                                )
                            }
                        }
                    }

                    // Timeline & Observation Date Navigator Card
                    val current = uiState.currentReading
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                val farmInfo = if (uiState.selectedFarmId == null) {
                                    if (current != null) " • Farm #${current.farmId}" else ""
                                } else {
                                    " • Farm #${uiState.selectedFarmId}"
                                }
                                Text(
                                    text = "Observation Date$farmInfo",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = current?.date ?: "—",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            }

                            // Stepper Controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF334155))
                                        .clickable { viewModel.stepBackward() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "‹", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399))
                                        .clickable { viewModel.togglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPlaying) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                        contentDescription = "Playback",
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF334155))
                                        .clickable { viewModel.stepForward() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "›", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (current != null) {
                        // Section: Environmental Snapshot Cards (2x3 Grid)
                        Text(
                            text = "Microclimate Conditions",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    label = "Temperature",
                                    value = String.format(Locale.US, "%.1f°C", current.temperature),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    label = "Humidity",
                                    value = String.format(Locale.US, "%.1f%%", current.humidity),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    label = "Welfare Score",
                                    value = String.format(Locale.US, "%.2f / 10", current.welfareScore),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    label = "Mortality Rate",
                                    value = String.format(Locale.US, "%.2f%%", current.mortalityRate * 100),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    label = "Growth Rate",
                                    value = String.format(Locale.US, "%.2f", current.growthRate),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    label = "Predicted Growth",
                                    value = String.format(Locale.US, "%.2f", current.predictedGrowthRate),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Section: Historical Trends
                        Text(
                            text = "Historical Trends",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 6.dp)
                        )

                        val allObservations = uiState.historicalReadings
                        val activeIdx = uiState.currentIndex

                        // Chart 1: Temperature Trend
                        ChartBox(title = "Temperature (°C)") {
                            TimeSeriesChart(
                                values = allObservations.map { it.temperature.toFloat() },
                                selectedIndex = activeIdx,
                                color = Color(0xFFF87171),
                                unit = "°C"
                            )
                        }

                        // Chart 2: Humidity Trend
                        ChartBox(title = "Relative Humidity (%)") {
                            TimeSeriesChart(
                                values = allObservations.map { it.humidity.toFloat() },
                                selectedIndex = activeIdx,
                                color = Color(0xFF60A5FA),
                                unit = "%"
                            )
                        }

                        // Chart 3: Welfare Score Trend
                        ChartBox(title = "Flock Welfare Score") {
                            TimeSeriesChart(
                                values = allObservations.map { it.welfareScore.toFloat() },
                                selectedIndex = activeIdx,
                                color = Color(0xFF34D399),
                                unit = "pts"
                            )
                        }

                        // Chart 4: Observed vs Predicted Growth Rate
                        ChartBox(title = "Growth Rate vs Model Prediction") {
                            ComparativeGrowthChart(
                                observed = allObservations.map { it.growthRate.toFloat() },
                                predicted = allObservations.map { it.predictedGrowthRate.toFloat() },
                                selectedIndex = activeIdx
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No records found for selected filter.",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Bottom Spacer to completely clear FloatingBottomNavigation and system insets
                    Spacer(modifier = Modifier.height(140.dp))
                }
            }
        }

        // Floating Bottom Navigation Bar
        FloatingBottomNavigation(
            navController = navController,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun FarmChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF34D399),
            selectedLabelColor = Color(0xFF0F172A),
            containerColor = Color(0xFF1E293B),
            labelColor = Color(0xFF94A3B8)
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color(0xFF334155),
            selectedBorderColor = Color(0xFF34D399)
        ),
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ChartBox(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun TimeSeriesChart(
    values: List<Float>,
    selectedIndex: Int,
    color: Color,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(130.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No observation data",
                color = Color(0xFF64748B),
                fontSize = 12.sp
            )
        }
        return
    }

    val minData = values.minOrNull() ?: 0f
    val maxData = values.maxOrNull() ?: 100f
    val delta = maxData - minData
    val margin = if (delta == 0f) kotlin.math.max(1f, maxData * 0.1f) else delta * 0.15f
    val yMin = minData - margin
    val yMax = maxData + margin
    val range = if (yMax - yMin == 0f) 1f else (yMax - yMin)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(top = 8.dp, bottom = 4.dp, start = 4.dp, end = 4.dp)
    ) {
        val width = size.width
        val height = size.height - 18f
        val count = values.size

        // Subdued horizontal gridlines
        val gridLineColor = Color(0xFF334155).copy(alpha = 0.4f)
        drawLine(gridLineColor, Offset(0f, 0f), Offset(width, 0f), 1f)
        drawLine(gridLineColor, Offset(0f, height / 2f), Offset(width, height / 2f), 1f)
        drawLine(Color(0xFF334155), Offset(0f, height), Offset(width, height), 1f)

        // Text scale labels using native canvas
        val labelPaint = android.graphics.Paint().apply {
            this.color = android.graphics.Color.rgb(100, 116, 139)
            textSize = 24f
            isAntiAlias = true
        }
        drawContext.canvas.nativeCanvas.drawText(
            String.format(Locale.US, "%.1f %s", maxData, unit),
            6f,
            24f,
            labelPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            String.format(Locale.US, "%.1f %s", minData, unit),
            6f,
            height - 6f,
            labelPaint
        )

        val stepX = if (count > 1) width / (count - 1) else width
        val path = Path()

        for (i in 0 until count) {
            val v = values[i]
            val x = i * stepX
            val y = height - ((v - yMin) / range) * height

            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }

            // Draw small point markers if dataset is reasonably sized
            if (count <= 35) {
                drawCircle(
                    color = color.copy(alpha = 0.5f),
                    radius = 3f,
                    center = Offset(x, y)
                )
            }

            // Draw cursor highlight for selected observation index
            if (i == selectedIndex || (selectedIndex !in 0 until count && i == count - 1)) {
                // Outer glow
                drawCircle(
                    color = color.copy(alpha = 0.25f),
                    radius = 8f,
                    center = Offset(x, y)
                )
                // Solid center
                drawCircle(
                    color = color,
                    radius = 4.5f,
                    center = Offset(x, y)
                )
            }
        }

        // Draw trend line
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.8f)
        )
    }
}

@Composable
private fun ComparativeGrowthChart(
    observed: List<Float>,
    predicted: List<Float>,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    if (observed.isEmpty()) return

    val minData = kotlin.math.min(observed.minOrNull() ?: 1f, predicted.minOrNull() ?: 1f)
    val maxData = kotlin.math.max(observed.maxOrNull() ?: 2f, predicted.maxOrNull() ?: 2f)
    val delta = maxData - minData
    val margin = if (delta == 0f) 0.2f else delta * 0.15f
    val yMin = minData - margin
    val yMax = maxData + margin
    val range = if (yMax - yMin == 0f) 1f else (yMax - yMin)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(top = 8.dp, bottom = 4.dp, start = 4.dp, end = 4.dp)
    ) {
        val width = size.width
        val height = size.height - 18f
        val count = observed.size
        val stepX = if (count > 1) width / (count - 1) else width

        // Gridlines
        drawLine(Color(0xFF334155).copy(alpha = 0.4f), Offset(0f, 0f), Offset(width, 0f), 1f)
        drawLine(Color(0xFF334155).copy(alpha = 0.4f), Offset(0f, height / 2f), Offset(width, height / 2f), 1f)
        drawLine(Color(0xFF334155), Offset(0f, height), Offset(width, height), 1f)

        val observedPath = Path()
        val predictedPath = Path()

        for (i in 0 until count) {
            val ox = i * stepX
            val oy = height - ((observed[i] - yMin) / range) * height
            val py = height - ((predicted[i] - yMin) / range) * height

            if (i == 0) {
                observedPath.moveTo(ox, oy)
                predictedPath.moveTo(ox, py)
            } else {
                observedPath.lineTo(ox, oy)
                predictedPath.lineTo(ox, py)
            }

            if (i == selectedIndex || (selectedIndex !in 0 until count && i == count - 1)) {
                drawCircle(Color(0xFF34D399), 4.5f, Offset(ox, oy))
                drawCircle(Color(0xFF60A5FA), 4.5f, Offset(ox, py))
            }
        }

        // Draw predicted line (Blue)
        drawPath(predictedPath, Color(0xFF60A5FA).copy(alpha = 0.7f), style = Stroke(width = 2.2f))
        // Draw observed line (Emerald)
        drawPath(observedPath, Color(0xFF34D399), style = Stroke(width = 2.8f))
    }

    // Legend
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF34D399))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Observed", fontSize = 11.sp, color = Color(0xFF94A3B8))

        Spacer(modifier = Modifier.width(18.dp))

        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF60A5FA))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Predicted", fontSize = 11.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
private fun DownloadIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF34D399)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.75.dp.toPx()

        // Tray line at bottom
        drawLine(
            color = tint,
            start = Offset(w * 0.15f, h * 0.85f),
            end = Offset(w * 0.85f, h * 0.85f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        // Vertical arrow stem
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.16f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        // Left arrow barb
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.44f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        // Right arrow barb
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.44f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

