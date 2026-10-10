package com.smartpoultry.app.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.ui.screens.environmental.EnvironmentalUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EnvironmentalPdfGenerator {

    private const val PAGE_WIDTH = 595 // Standard A4 width in points
    private const val PAGE_HEIGHT = 842 // Standard A4 height in points

    fun generateReport(
        context: Context,
        targetUri: Uri,
        uiState: EnvironmentalUiState
    ): Boolean {
        val document = PdfDocument()

        try {
            val readings = uiState.activeDataset
            val farmLabel = if (uiState.selectedFarmId != null) {
                "Farm #${uiState.selectedFarmId}"
            } else {
                "All Farms"
            }
            val scopeDetail = "$farmLabel (${readings.size} observations)"
            val currentDateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

            val rowsPerPage = 34
            val totalRows = readings.size
            val logPages = if (totalRows > 0) (totalRows + rowsPerPage - 1) / rowsPerPage else 0
            val totalPages = 1 + logPages // Page 1: Overview & Charts, Pages 2..totalPages: Observation Table

            // --- PAGE 1: Overview, Snapshot, Summary Stats, Data Source Note & 4 Historical Charts ---
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = document.startPage(page1Info)
            drawPage1(
                canvas = page1.canvas,
                uiState = uiState,
                farmLabel = farmLabel,
                scopeDetail = scopeDetail,
                generationTime = currentDateStr,
                pageNumber = 1,
                totalPages = totalPages
            )
            document.finishPage(page1)

            // --- SUBSEQUENT PAGES: Observation Table Log ---
            var rowOffset = 0
            for (p in 2..totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, p).create()
                val page = document.startPage(pageInfo)
                val chunk = readings.drop(rowOffset).take(rowsPerPage)
                drawTablePage(
                    canvas = page.canvas,
                    farmLabel = farmLabel,
                    pageNumber = p,
                    totalPages = totalPages,
                    chunk = chunk,
                    startRowNumber = rowOffset + 1
                )
                document.finishPage(page)
                rowOffset += rowsPerPage
            }

            // Write to OutputStream via ContentResolver
            context.contentResolver.openOutputStream(targetUri)?.use { outStream ->
                document.writeTo(outStream)
            } ?: return false

            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        } finally {
            document.close()
        }
    }

    private fun drawPage1(
        canvas: Canvas,
        uiState: EnvironmentalUiState,
        farmLabel: String,
        scopeDetail: String,
        generationTime: String,
        pageNumber: Int,
        totalPages: Int
    ) {
        val current = uiState.currentReading
        val readings = uiState.activeDataset
        val selectedIdx = uiState.currentIndex

        // Background
        canvas.drawColor(Color.WHITE)

        // Top Accent Stripe
        val accentPaint = Paint().apply { color = Color.rgb(16, 185, 129) } // Emerald #10B981
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, accentPaint)

        // Header Section
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Slate 900
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("SMART POULTRY FARMING", 36f, 36f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.rgb(71, 85, 105) // Slate 600
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("Environmental Monitoring & Microclimate Report", 36f, 50f, subtitlePaint)

        // Metadata block (Right-aligned)
        val metaPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("Generated: $generationTime", (PAGE_WIDTH - 36).toFloat(), 36f, metaPaint)
        canvas.drawText("Scope: $scopeDetail", (PAGE_WIDTH - 36).toFloat(), 50f, metaPaint)

        // Divider
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(36f, 62f, (PAGE_WIDTH - 36).toFloat(), 62f, dividerPaint)

        // --- 1. CURRENT OBSERVATION SNAPSHOT CARD ---
        val sectionTitlePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val farmQualifier = if (uiState.selectedFarmId == null && current != null) " • Farm #${current.farmId}" else ""
        canvas.drawText("Current Observation (${current?.date ?: "N/A"}$farmQualifier)", 36f, 76f, sectionTitlePaint)

        val cardBgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val cardBorderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val cardRect = RectF(36f, 82f, (PAGE_WIDTH - 36).toFloat(), 144f)
        canvas.drawRoundRect(cardRect, 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 6f, 6f, cardBorderPaint)

        val colWidth = cardRect.width() / 3f
        val col1X = cardRect.left + 14f
        val col2X = cardRect.left + colWidth + 14f
        val col3X = cardRect.left + (colWidth * 2) + 14f

        val valLabelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8f
            isAntiAlias = true
        }
        val valBoldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Row 1
        canvas.drawText("Temperature", col1X, cardRect.top + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f °C", current?.temperature ?: 0.0), col1X, cardRect.top + 30f, valBoldPaint)

        canvas.drawText("Humidity", col2X, cardRect.top + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", current?.humidity ?: 0.0), col2X, cardRect.top + 30f, valBoldPaint)

        canvas.drawText("Flock Welfare", col3X, cardRect.top + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f / 10", current?.welfareScore ?: 0.0), col3X, cardRect.top + 30f, valBoldPaint)

        // Row 2
        canvas.drawText("Mortality Rate", col1X, cardRect.top + 43f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", (current?.mortalityRate ?: 0.0) * 100), col1X, cardRect.top + 55f, valBoldPaint)

        canvas.drawText("Growth Rate", col2X, cardRect.top + 43f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", current?.growthRate ?: 0.0), col2X, cardRect.top + 55f, valBoldPaint)

        canvas.drawText("Predicted Growth", col3X, cardRect.top + 43f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", current?.predictedGrowthRate ?: 0.0), col3X, cardRect.top + 55f, valBoldPaint)

        // --- 2. DATASET SUMMARY STATISTICS CARD ---
        val statY = 160f
        canvas.drawText("Dataset Summary Statistics ($farmLabel)", 36f, statY, sectionTitlePaint)

        val statRect = RectF(36f, statY + 6f, (PAGE_WIDTH - 36).toFloat(), statY + 54f)
        canvas.drawRoundRect(statRect, 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(statRect, 6f, 6f, cardBorderPaint)

        val statColWidth = statRect.width() / 4f
        val s1X = statRect.left + 12f
        val s2X = statRect.left + statColWidth + 12f
        val s3X = statRect.left + (statColWidth * 2) + 12f
        val s4X = statRect.left + (statColWidth * 3) + 12f

        val avgTemp = if (readings.isNotEmpty()) readings.map { it.temperature }.average() else 0.0
        val minTemp = readings.minOfOrNull { it.temperature } ?: 0.0
        val maxTemp = readings.maxOfOrNull { it.temperature } ?: 0.0

        val avgHum = if (readings.isNotEmpty()) readings.map { it.humidity }.average() else 0.0
        val minHum = readings.minOfOrNull { it.humidity } ?: 0.0
        val maxHum = readings.maxOfOrNull { it.humidity } ?: 0.0

        val avgWelfare = if (readings.isNotEmpty()) readings.map { it.welfareScore }.average() else 0.0
        val avgMort = if (readings.isNotEmpty()) readings.map { it.mortalityRate }.average() * 100 else 0.0

        canvas.drawText("Temperature Range", s1X, statRect.top + 16f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f° – %.1f°C", minTemp, maxTemp), s1X, statRect.top + 29f, valBoldPaint)
        canvas.drawText(String.format(Locale.US, "Avg: %.1f°C", avgTemp), s1X, statRect.top + 40f, valLabelPaint)

        canvas.drawText("Humidity Range", s2X, statRect.top + 16f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f%% – %.1f%%", minHum, maxHum), s2X, statRect.top + 29f, valBoldPaint)
        canvas.drawText(String.format(Locale.US, "Avg: %.1f%%", avgHum), s2X, statRect.top + 40f, valLabelPaint)

        canvas.drawText("Average Welfare", s3X, statRect.top + 16f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f / 10", avgWelfare), s3X, statRect.top + 29f, valBoldPaint)

        canvas.drawText("Average Mortality", s4X, statRect.top + 16f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", avgMort), s4X, statRect.top + 29f, valBoldPaint)

        // --- 3. DATA SOURCE DISCLOSURE NOTE ---
        val noteY = 230f
        val noteBgRect = RectF(36f, noteY, (PAGE_WIDTH - 36).toFloat(), noteY + 22f)
        val noteBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) } // Slate 100
        canvas.drawRoundRect(noteBgRect, 4f, 4f, noteBgPaint)

        val noteTextPaint = Paint().apply {
            color = Color.rgb(100, 116, 139) // Slate 500
            textSize = 7.5f
            isAntiAlias = true
        }
        canvas.drawText(
            "Data source: Bundled sample dataset included with the application. Values have not been verified as live measurements from physical farm sensors.",
            46f,
            noteY + 14f,
            noteTextPaint
        )

        // --- 4. HISTORICAL TREND CHARTS (2x2 Grid) ---
        val chartsHeadingY = 268f
        canvas.drawText("Historical Trends ($farmLabel — ${readings.size} observations)", 36f, chartsHeadingY, sectionTitlePaint)

        val chartTop = 278f
        val chartWidth = (cardRect.width() - 14f) / 2f
        val chartHeight = 236f

        val c1Left = 36f
        val c2Left = 36f + chartWidth + 14f
        val row1Top = chartTop
        val row2Top = chartTop + chartHeight + 12f

        // Chart 1: Temperature Trend
        drawTrendChart(
            canvas = canvas,
            rect = RectF(c1Left, row1Top, c1Left + chartWidth, row1Top + chartHeight),
            title = "Temperature Trend (°C)",
            values = readings.map { it.temperature.toFloat() },
            selectedIndex = selectedIdx,
            strokeColor = Color.rgb(239, 68, 68), // Red #EF4444
            unit = "°C"
        )

        // Chart 2: Relative Humidity Trend
        drawTrendChart(
            canvas = canvas,
            rect = RectF(c2Left, row1Top, c2Left + chartWidth, row1Top + chartHeight),
            title = "Relative Humidity Trend (%)",
            values = readings.map { it.humidity.toFloat() },
            selectedIndex = selectedIdx,
            strokeColor = Color.rgb(59, 130, 246), // Blue #3B82F6
            unit = "%"
        )

        // Chart 3: Welfare Score Trend
        drawTrendChart(
            canvas = canvas,
            rect = RectF(c1Left, row2Top, c1Left + chartWidth, row2Top + chartHeight),
            title = "Flock Welfare Score (/10)",
            values = readings.map { it.welfareScore.toFloat() },
            selectedIndex = selectedIdx,
            strokeColor = Color.rgb(16, 185, 129), // Emerald #10B981
            unit = "pts"
        )

        // Chart 4: Observed vs Predicted Growth Rate
        drawComparativeGrowthChart(
            canvas = canvas,
            rect = RectF(c2Left, row2Top, c2Left + chartWidth, row2Top + chartHeight),
            title = "Growth Rate vs Model Prediction",
            observed = readings.map { it.growthRate.toFloat() },
            predicted = readings.map { it.predictedGrowthRate.toFloat() },
            selectedIndex = selectedIdx
        )

        // Footer on Page 1
        drawFooter(canvas, pageNumber, totalPages)
    }

    private fun drawTrendChart(
        canvas: Canvas,
        rect: RectF,
        title: String,
        values: List<Float>,
        selectedIndex: Int,
        strokeColor: Int,
        unit: String
    ) {
        val cardBg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val cardBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 6f, 6f, cardBg)
        canvas.drawRoundRect(rect, 6f, 6f, cardBorder)

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(title, rect.left + 10f, rect.top + 16f, titlePaint)

        if (values.isEmpty()) {
            val emptyPaint = Paint().apply {
                color = Color.rgb(148, 163, 184)
                textSize = 8.5f
                isAntiAlias = true
            }
            canvas.drawText("No data available", rect.left + 10f, rect.centerY(), emptyPaint)
            return
        }

        val minData = values.minOrNull() ?: 0f
        val maxData = values.maxOrNull() ?: 0f
        val delta = maxData - minData
        val margin = if (delta == 0f) (if (maxData == 0f) 1f else maxData * 0.15f) else delta * 0.15f
        val yMin = minData - margin
        val yMax = maxData + margin
        val range = (yMax - yMin).coerceAtLeast(0.001f)

        val plotLeft = rect.left + 30f
        val plotRight = rect.right - 10f
        val plotTop = rect.top + 28f
        val plotBottom = rect.bottom - 16f
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

        val gridPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.75f
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        // Horizontal Gridlines & Y Labels
        canvas.drawLine(plotLeft, plotTop, plotRight, plotTop, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.1f%s", maxData, unit), plotLeft - 4f, plotTop + 2.5f, labelPaint)

        val midY = (plotTop + plotBottom) / 2f
        val midVal = (maxData + minData) / 2f
        canvas.drawLine(plotLeft, midY, plotRight, midY, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", midVal), plotLeft - 4f, midY + 2.5f, labelPaint)

        canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", minData), plotLeft - 4f, plotBottom + 2.5f, labelPaint)

        // Curve Path
        val path = Path()
        val stepX = if (values.size > 1) plotWidth / (values.size - 1) else 0f

        for (i in values.indices) {
            val x = plotLeft + i * stepX
            val norm = (values[i] - yMin) / range
            val y = plotBottom - (norm * plotHeight)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        val linePaint = Paint().apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        canvas.drawPath(path, linePaint)

        // Selected Observation Indicator
        if (selectedIndex in values.indices) {
            val activeX = plotLeft + selectedIndex * stepX
            val activeNorm = (values[selectedIndex] - yMin) / range
            val activeY = plotBottom - (activeNorm * plotHeight)

            val guidePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.75f
            }
            canvas.drawLine(activeX, plotTop, activeX, plotBottom, guidePaint)

            val dotOuter = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val dotInner = Paint().apply {
                color = strokeColor
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            canvas.drawCircle(activeX, activeY, 3.5f, dotOuter)
            canvas.drawCircle(activeX, activeY, 2.5f, dotInner)
        }
    }

    private fun drawComparativeGrowthChart(
        canvas: Canvas,
        rect: RectF,
        title: String,
        observed: List<Float>,
        predicted: List<Float>,
        selectedIndex: Int
    ) {
        val cardBg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val cardBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 6f, 6f, cardBg)
        canvas.drawRoundRect(rect, 6f, 6f, cardBorder)

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(title, rect.left + 10f, rect.top + 16f, titlePaint)

        // Mini Legend
        val legendPaint = Paint().apply {
            textSize = 7f
            isAntiAlias = true
        }
        val obsColor = Color.rgb(16, 185, 129) // Emerald
        val predColor = Color.rgb(59, 130, 246) // Blue

        val legRight = rect.right - 10f
        legendPaint.color = predColor
        canvas.drawText("■ Pred", legRight - 26f, rect.top + 16f, legendPaint)
        legendPaint.color = obsColor
        canvas.drawText("■ Obs", legRight - 56f, rect.top + 16f, legendPaint)

        if (observed.isEmpty()) {
            val emptyPaint = Paint().apply {
                color = Color.rgb(148, 163, 184)
                textSize = 8.5f
                isAntiAlias = true
            }
            canvas.drawText("No data available", rect.left + 10f, rect.centerY(), emptyPaint)
            return
        }

        val allVals = observed + predicted
        val minData = allVals.minOrNull() ?: 0f
        val maxData = allVals.maxOrNull() ?: 0f
        val delta = maxData - minData
        val margin = if (delta == 0f) (if (maxData == 0f) 1f else maxData * 0.15f) else delta * 0.15f
        val yMin = minData - margin
        val yMax = maxData + margin
        val range = (yMax - yMin).coerceAtLeast(0.001f)

        val plotLeft = rect.left + 30f
        val plotRight = rect.right - 10f
        val plotTop = rect.top + 28f
        val plotBottom = rect.bottom - 16f
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

        val gridPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.75f
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        canvas.drawLine(plotLeft, plotTop, plotRight, plotTop, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", maxData), plotLeft - 4f, plotTop + 2.5f, labelPaint)

        val midY = (plotTop + plotBottom) / 2f
        val midVal = (maxData + minData) / 2f
        canvas.drawLine(plotLeft, midY, plotRight, midY, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", midVal), plotLeft - 4f, midY + 2.5f, labelPaint)

        canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, gridPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", minData), plotLeft - 4f, plotBottom + 2.5f, labelPaint)

        val stepX = if (observed.size > 1) plotWidth / (observed.size - 1) else 0f

        // 1. Draw Predicted curve
        val predPath = Path()
        for (i in predicted.indices) {
            val x = plotLeft + i * stepX
            val norm = (predicted[i] - yMin) / range
            val y = plotBottom - (norm * plotHeight)
            if (i == 0) predPath.moveTo(x, y) else predPath.lineTo(x, y)
        }
        val predLinePaint = Paint().apply {
            color = predColor
            style = Paint.Style.STROKE
            strokeWidth = 1.25f
            isAntiAlias = true
        }
        canvas.drawPath(predPath, predLinePaint)

        // 2. Draw Observed curve
        val obsPath = Path()
        for (i in observed.indices) {
            val x = plotLeft + i * stepX
            val norm = (observed[i] - yMin) / range
            val y = plotBottom - (norm * plotHeight)
            if (i == 0) obsPath.moveTo(x, y) else obsPath.lineTo(x, y)
        }
        val obsLinePaint = Paint().apply {
            color = obsColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        canvas.drawPath(obsPath, obsLinePaint)

        // Active point indicator
        if (selectedIndex in observed.indices) {
            val activeX = plotLeft + selectedIndex * stepX
            val activeNorm = (observed[selectedIndex] - yMin) / range
            val activeY = plotBottom - (activeNorm * plotHeight)

            val guidePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.75f
            }
            canvas.drawLine(activeX, plotTop, activeX, plotBottom, guidePaint)

            val dotOuter = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val dotInner = Paint().apply {
                color = obsColor
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            canvas.drawCircle(activeX, activeY, 3.5f, dotOuter)
            canvas.drawCircle(activeX, activeY, 2.5f, dotInner)
        }
    }

    private fun drawTablePage(
        canvas: Canvas,
        farmLabel: String,
        pageNumber: Int,
        totalPages: Int,
        chunk: List<EnvironmentalReading>,
        startRowNumber: Int
    ) {
        canvas.drawColor(Color.WHITE)

        // Top Accent Stripe
        val accentPaint = Paint().apply { color = Color.rgb(16, 185, 129) }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, accentPaint)

        val headerPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("Observation Log ($farmLabel)", 36f, 34f, headerPaint)

        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText("Complete record sequence from bundled dataset", 36f, 46f, subPaint)

        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(36f, 54f, (PAGE_WIDTH - 36).toFloat(), 54f, dividerPaint)

        drawObservationTable(
            canvas = canvas,
            startY = 62f,
            readings = chunk,
            startRowNumber = startRowNumber
        )

        drawFooter(canvas, pageNumber, totalPages)
    }

    private fun drawObservationTable(
        canvas: Canvas,
        startY: Float,
        readings: List<EnvironmentalReading>,
        startRowNumber: Int
    ) {
        val tableLeft = 36f
        val tableRight = (PAGE_WIDTH - 36).toFloat()
        val rowHeight = 21f

        // Table Header
        val headerBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        canvas.drawRect(tableLeft, startY, tableRight, startY + rowHeight, headerBgPaint)

        val thPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val colX = floatArrayOf(
            tableLeft + 6f,          // #
            tableLeft + 28f,         // Date
            tableLeft + 90f,         // Farm
            tableLeft + 140f,        // Temp
            tableLeft + 205f,        // Humidity
            tableLeft + 278f,        // Welfare
            tableLeft + 342f,        // Mortality
            tableLeft + 412f,        // Growth
            tableLeft + 470f         // Pred. Growth
        )

        canvas.drawText("#", colX[0], startY + 13.5f, thPaint)
        canvas.drawText("Date", colX[1], startY + 13.5f, thPaint)
        canvas.drawText("Farm", colX[2], startY + 13.5f, thPaint)
        canvas.drawText("Temp (°C)", colX[3], startY + 13.5f, thPaint)
        canvas.drawText("Humidity (%)", colX[4], startY + 13.5f, thPaint)
        canvas.drawText("Welfare", colX[5], startY + 13.5f, thPaint)
        canvas.drawText("Mortality", colX[6], startY + 13.5f, thPaint)
        canvas.drawText("Growth", colX[7], startY + 13.5f, thPaint)
        canvas.drawText("Pred. Growth", colX[8], startY + 13.5f, thPaint)

        val cellPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
            strokeWidth = 1f
        }
        val zebraBgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }

        var currY = startY + rowHeight
        for (i in readings.indices) {
            val r = readings[i]
            val rowNum = startRowNumber + i

            if (i % 2 == 1) {
                canvas.drawRect(tableLeft, currY, tableRight, currY + rowHeight, zebraBgPaint)
            }
            canvas.drawLine(tableLeft, currY + rowHeight, tableRight, currY + rowHeight, linePaint)

            canvas.drawText(rowNum.toString(), colX[0], currY + 13.5f, cellPaint)
            canvas.drawText(r.date, colX[1], currY + 13.5f, cellPaint)
            canvas.drawText("Farm ${r.farmId}", colX[2], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", r.temperature), colX[3], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.1f%%", r.humidity), colX[4], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", r.welfareScore), colX[5], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f%%", r.mortalityRate * 100), colX[6], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", r.growthRate), colX[7], currY + 13.5f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", r.predictedGrowthRate), colX[8], currY + 13.5f, cellPaint)

            currY += rowHeight
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, totalPages: Int) {
        val footerPaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 8f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        val y = (PAGE_HEIGHT - 32).toFloat()
        canvas.drawLine(36f, y - 8f, (PAGE_WIDTH - 36).toFloat(), y - 8f, dividerPaint)
        canvas.drawText("Smart Poultry Farming • Environmental Telemetry Report", 36f, y + 4f, footerPaint)

        val pagePaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 8f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("Page $pageNumber of $totalPages", (PAGE_WIDTH - 36).toFloat(), y + 4f, pagePaint)
    }
}
