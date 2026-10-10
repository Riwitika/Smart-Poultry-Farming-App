package com.smartpoultry.app.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.ui.screens.environmental.EnvironmentalUiState
import java.io.FileOutputStream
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
            val farmLabel = if (uiState.selectedFarmId != null) "Farm #${uiState.selectedFarmId}" else "All Farms"
            val currentDateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

            val rowsPerPage = 28
            val page1MaxRows = 16
            val totalRows = readings.size
            val remainingRows = (totalRows - page1MaxRows).coerceAtLeast(0)
            val additionalPages = if (remainingRows > 0) (remainingRows + rowsPerPage - 1) / rowsPerPage else 0
            val totalPages = 1 + additionalPages

            // --- PAGE 1 ---
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = document.startPage(page1Info)
            drawPage1(
                canvas = page1.canvas,
                uiState = uiState,
                farmLabel = farmLabel,
                generationTime = currentDateStr,
                pageNumber = 1,
                totalPages = totalPages,
                page1Readings = readings.take(page1MaxRows)
            )
            document.finishPage(page1)

            // --- ADDITIONAL PAGES ---
            var rowOffset = page1MaxRows
            for (p in 2..totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, p).create()
                val page = document.startPage(pageInfo)
                val chunk = readings.drop(rowOffset).take(rowsPerPage)
                drawSubsequentPage(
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
        generationTime: String,
        pageNumber: Int,
        totalPages: Int,
        page1Readings: List<EnvironmentalReading>
    ) {
        val current = uiState.currentReading
        val readings = uiState.activeDataset

        // Background
        canvas.drawColor(Color.WHITE)

        // Top Accent Stripe
        val accentPaint = Paint().apply { color = Color.rgb(16, 185, 129) } // #10B981 emerald
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, accentPaint)

        // Header
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Slate 900
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("SMART POULTRY FARMING", 36f, 38f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.rgb(71, 85, 105) // Slate 600
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("Environmental Monitoring & Microclimate Report", 36f, 54f, subtitlePaint)

        // Metadata box (Right-aligned)
        val metaPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("Generated: $generationTime", (PAGE_WIDTH - 36).toFloat(), 38f, metaPaint)
        canvas.drawText("Scope: $farmLabel", (PAGE_WIDTH - 36).toFloat(), 52f, metaPaint)

        // Divider
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(36f, 68f, (PAGE_WIDTH - 36).toFloat(), 68f, dividerPaint)

        // Current Observation Snapshot Box
        var y = 84f
        val sectionTitlePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("Current Observation (${current?.date ?: "N/A"})", 36f, y, sectionTitlePaint)

        y += 8f
        val cardBgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val cardBorderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val cardRect = RectF(36f, y, (PAGE_WIDTH - 36).toFloat(), y + 68f)
        canvas.drawRoundRect(cardRect, 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 6f, 6f, cardBorderPaint)

        val colWidth = (cardRect.width() / 3f)
        val col1X = cardRect.left + 16f
        val col2X = cardRect.left + colWidth + 16f
        val col3X = cardRect.left + (colWidth * 2) + 16f

        val valLabelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            isAntiAlias = true
        }
        val valBoldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Row 1 inside snapshot card
        canvas.drawText("Temperature", col1X, y + 22f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f °C", current?.temperature ?: 0.0), col1X, y + 36f, valBoldPaint)

        canvas.drawText("Humidity", col2X, y + 22f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f %%", current?.humidity ?: 0.0), col2X, y + 36f, valBoldPaint)

        canvas.drawText("Flock Welfare", col3X, y + 22f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f / 10", current?.welfareScore ?: 0.0), col3X, y + 36f, valBoldPaint)

        // Row 2 inside snapshot card
        canvas.drawText("Mortality Rate", col1X, y + 48f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", (current?.mortalityRate ?: 0.0) * 100), col1X, y + 60f, valBoldPaint)

        canvas.drawText("Growth Rate", col2X, y + 48f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", current?.growthRate ?: 0.0), col2X, y + 60f, valBoldPaint)

        canvas.drawText("Predicted Growth", col3X, y + 48f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", current?.predictedGrowthRate ?: 0.0), col3X, y + 60f, valBoldPaint)

        // Summary Statistics Section
        y += 84f
        canvas.drawText("Dataset Summary Statistics ($farmLabel)", 36f, y, sectionTitlePaint)

        y += 8f
        val statRect = RectF(36f, y, (PAGE_WIDTH - 36).toFloat(), y + 48f)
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

        canvas.drawText("Temperature Range", s1X, y + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f° - %.1f°C", minTemp, maxTemp), s1X, y + 32f, valBoldPaint)
        canvas.drawText(String.format(Locale.US, "Avg: %.1f°C", avgTemp), s1X, y + 42f, valLabelPaint)

        canvas.drawText("Humidity Range", s2X, y + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.1f%% - %.1f%%", minHum, maxHum), s2X, y + 32f, valBoldPaint)
        canvas.drawText(String.format(Locale.US, "Avg: %.1f%%", avgHum), s2X, y + 42f, valLabelPaint)

        canvas.drawText("Average Welfare", s3X, y + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f / 10", avgWelfare), s3X, y + 32f, valBoldPaint)

        canvas.drawText("Average Mortality", s4X, y + 18f, valLabelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f %%", avgMort), s4X, y + 32f, valBoldPaint)

        // Historical Observations Table
        y += 66f
        canvas.drawText("Observation Log (${readings.size} total entries)", 36f, y, sectionTitlePaint)

        y += 10f
        drawObservationTable(
            canvas = canvas,
            startY = y,
            readings = page1Readings,
            startRowNumber = 1
        )

        // Footer
        drawFooter(canvas, pageNumber, totalPages)
    }

    private fun drawSubsequentPage(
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
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("Observation Log (Continued — $farmLabel)", 36f, 36f, headerPaint)

        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(36f, 44f, (PAGE_WIDTH - 36).toFloat(), 44f, dividerPaint)

        drawObservationTable(
            canvas = canvas,
            startY = 54f,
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
        val rowHeight = 22f

        // Table Header
        val headerBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        canvas.drawRect(tableLeft, startY, tableRight, startY + rowHeight, headerBgPaint)

        val thPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val colX = floatArrayOf(
            tableLeft + 6f,          // #
            tableLeft + 30f,         // Date
            tableLeft + 105f,        // Farm
            tableLeft + 160f,        // Temp
            tableLeft + 240f,        // Humidity
            tableLeft + 325f,        // Welfare
            tableLeft + 400f,        // Mortality
            tableLeft + 465f         // Growth Rate
        )

        canvas.drawText("#", colX[0], startY + 14f, thPaint)
        canvas.drawText("Date", colX[1], startY + 14f, thPaint)
        canvas.drawText("Farm", colX[2], startY + 14f, thPaint)
        canvas.drawText("Temp (°C)", colX[3], startY + 14f, thPaint)
        canvas.drawText("Humidity (%)", colX[4], startY + 14f, thPaint)
        canvas.drawText("Welfare", colX[5], startY + 14f, thPaint)
        canvas.drawText("Mortality", colX[6], startY + 14f, thPaint)
        canvas.drawText("Growth", colX[7], startY + 14f, thPaint)

        val cellPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.5f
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

            canvas.drawText(rowNum.toString(), colX[0], currY + 14f, cellPaint)
            canvas.drawText(r.date, colX[1], currY + 14f, cellPaint)
            canvas.drawText("Farm ${r.farmId}", colX[2], currY + 14f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", r.temperature), colX[3], currY + 14f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.1f%%", r.humidity), colX[4], currY + 14f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", r.welfareScore), colX[5], currY + 14f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f%%", r.mortalityRate * 100), colX[6], currY + 14f, cellPaint)
            canvas.drawText(String.format(Locale.US, "%.2f", r.growthRate), colX[7], currY + 14f, cellPaint)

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
