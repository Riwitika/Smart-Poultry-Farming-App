package com.smartpoultry.app

import com.smartpoultry.app.domain.model.EnvironmentalDemoThresholds
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.domain.model.MetricStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.StringReader

class EnvironmentalMonitoringTest {

    @Test
    fun testResidualAndOutlierDetection() {
        val normalReading = EnvironmentalReading(
            date = "2024-01-01",
            farmId = 1,
            temperature = 25.0,
            humidity = 65.0,
            growthRate = 1.50,
            behaviorScore = 7,
            mortalityRate = 0.05,
            welfareScore = 6.5,
            predictedGrowthRate = 1.45
        )
        // residual = 1.50 - 1.45 = 0.05 (<= 0.2)
        assertEquals(0.05, normalReading.residual, 0.0001)
        assertFalse(normalReading.isOutlier)

        val outlierReading = EnvironmentalReading(
            date = "2024-01-02",
            farmId = 2,
            temperature = 28.0,
            humidity = 70.0,
            growthRate = 1.85,
            behaviorScore = 8,
            mortalityRate = 0.02,
            welfareScore = 7.8,
            predictedGrowthRate = 1.50
        )
        // residual = 1.85 - 1.50 = 0.35 (> 0.2)
        assertEquals(0.35, outlierReading.residual, 0.0001)
        assertTrue(outlierReading.isOutlier)
    }

    @Test
    fun testStatusEvaluation() {
        val thresholds = EnvironmentalDemoThresholds()

        val optimal = EnvironmentalReading(
            date = "2024-01-03",
            farmId = 1,
            temperature = 24.5,
            humidity = 62.0,
            growthRate = 1.5,
            behaviorScore = 8,
            mortalityRate = 0.03,
            welfareScore = 7.7,
            predictedGrowthRate = 1.5
        )
        assertEquals(MetricStatus.OPTIMAL, optimal.getTemperatureStatus(thresholds))
        assertEquals(MetricStatus.OPTIMAL, optimal.getHumidityStatus(thresholds))
        assertEquals(MetricStatus.OPTIMAL, optimal.getWelfareStatus(thresholds))

        val warning = EnvironmentalReading(
            date = "2024-01-04",
            farmId = 1,
            temperature = 29.5, // 28 - 31 is Warning
            humidity = 73.0,   // 70 - 75 is Warning
            growthRate = 1.4,
            behaviorScore = 6,
            mortalityRate = 0.06,
            welfareScore = 5.4, // 5.0 - 6.5 is Warning
            predictedGrowthRate = 1.4
        )
        assertEquals(MetricStatus.WARNING, warning.getTemperatureStatus(thresholds))
        assertEquals(MetricStatus.WARNING, warning.getHumidityStatus(thresholds))
        assertEquals(MetricStatus.WARNING, warning.getWelfareStatus(thresholds))

        val critical = EnvironmentalReading(
            date = "2024-01-05",
            farmId = 1,
            temperature = 34.0, // > 31 is Alert
            humidity = 85.0,   // > 75 is Alert
            growthRate = 1.1,
            behaviorScore = 4,
            mortalityRate = 0.12,
            welfareScore = 2.8, // < 5.0 is Alert
            predictedGrowthRate = 1.3
        )
        assertEquals(MetricStatus.CRITICAL, critical.getTemperatureStatus(thresholds))
        assertEquals(MetricStatus.CRITICAL, critical.getHumidityStatus(thresholds))
        assertEquals(MetricStatus.CRITICAL, critical.getWelfareStatus(thresholds))
    }

    @Test
    fun testCsvParsingLogicResilience() {
        val sampleCsv = """
            Date,FarmID,Temperature,Humidity,GrowthRate,BehaviorScore,MortalityRate,WelfareScore,PredictedGrowthRate
            2024-01-01,3,26.878,77.247,1.294,6,0.077,5.222,1.469
            2024-01-02,4,26.575,57.186,1.385,5,0.081,4.187,1.543
            invalid_row_too_short,1,2,3
            2024-01-03,not_a_number,25.0,60.0,1.5,5,0.05,5.0,1.5
            
            2024-01-04,1,27.704,54.346,1.851,9,0.081,8.189,1.581
        """.trimIndent()

        val parsed = mutableListOf<EnvironmentalReading>()
        BufferedReader(StringReader(sampleCsv)).use { reader ->
            var lineIndex = 0
            reader.forEachLine { line ->
                lineIndex++
                val trimmed = line.trim()
                if (trimmed.isEmpty() || lineIndex == 1 && trimmed.startsWith("Date", ignoreCase = true)) {
                    return@forEachLine
                }
                val tokens = trimmed.split(",").map { it.trim() }
                if (tokens.size >= 8) {
                    val date = tokens[0]
                    val farmId = tokens[1].toIntOrNull()
                    val temperature = tokens[2].toDoubleOrNull()
                    val humidity = tokens[3].toDoubleOrNull()
                    val growthRate = tokens[4].toDoubleOrNull()
                    val behaviorScore = tokens[5].toIntOrNull()
                    val mortalityRate = tokens[6].toDoubleOrNull()
                    val welfareScore = tokens[7].toDoubleOrNull()
                    val predictedGrowthRate = if (tokens.size >= 9) tokens[8].toDoubleOrNull() ?: growthRate ?: 0.0 else growthRate ?: 0.0

                    if (farmId != null && temperature != null && humidity != null &&
                        growthRate != null && behaviorScore != null &&
                        mortalityRate != null && welfareScore != null
                    ) {
                        parsed.add(
                            EnvironmentalReading(
                                date = date,
                                farmId = farmId,
                                temperature = temperature,
                                humidity = humidity,
                                growthRate = growthRate,
                                behaviorScore = behaviorScore,
                                mortalityRate = mortalityRate,
                                welfareScore = welfareScore,
                                predictedGrowthRate = predictedGrowthRate
                            )
                        )
                    }
                }
            }
        }

        // Expected: exactly 3 valid rows (2024-01-01, 2024-01-02, 2024-01-04)
        assertEquals(3, parsed.size)
        assertEquals("2024-01-01", parsed[0].date)
        assertEquals(3, parsed[0].farmId)
        assertEquals("2024-01-04", parsed[2].date)
        assertEquals(1, parsed[2].farmId)
    }

    @Test
    fun testActualBundledCsvStatisticsAndJanuaryFirstRow() {
        // Load the actual bundled CSV from file system
        val csvFile = java.io.File("src/main/assets/mock_poultry_data_with_predictions.csv")
        assertTrue("Asset file must exist", csvFile.exists())

        val readings = mutableListOf<EnvironmentalReading>()
        csvFile.forEachLine { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("Date", ignoreCase = true)) {
                val tokens = trimmed.split(",").map { it.trim() }
                if (tokens.size >= 8) {
                    val date = tokens[0]
                    val farmId = tokens[1].toIntOrNull()
                    val temp = tokens[2].toDoubleOrNull()
                    val hum = tokens[3].toDoubleOrNull()
                    val growth = tokens[4].toDoubleOrNull()
                    val beh = tokens[5].toIntOrNull()
                    val mort = tokens[6].toDoubleOrNull()
                    val welf = tokens[7].toDoubleOrNull()
                    val pred = if (tokens.size >= 9) tokens[8].toDoubleOrNull() ?: growth ?: 0.0 else growth ?: 0.0

                    if (farmId != null && temp != null && hum != null && growth != null && beh != null && mort != null && welf != null) {
                        readings.add(
                            EnvironmentalReading(
                                date = date,
                                farmId = farmId,
                                temperature = temp,
                                humidity = hum,
                                growthRate = growth,
                                behaviorScore = beh,
                                mortalityRate = mort,
                                welfareScore = welf,
                                predictedGrowthRate = pred
                            )
                        )
                    }
                }
            }
        }

        // Verify total count
        assertEquals(100, readings.size)

        // Verify January 1, 2024 exact record (Farm 3)
        val jan1 = readings[0]
        assertEquals("2024-01-01", jan1.date)
        assertEquals(3, jan1.farmId)
        assertEquals(26.88, jan1.temperature, 0.05)
        assertEquals(77.25, jan1.humidity, 0.05)
        assertEquals(5.22, jan1.welfareScore, 0.01)
        assertEquals(0.0777, jan1.mortalityRate, 0.001)
        assertEquals(1.29, jan1.growthRate, 0.01)
        assertEquals(1.47, jan1.predictedGrowthRate, 0.01)

        // Verify All Farms summary statistics
        val minTemp = readings.minOf { it.temperature }
        val maxTemp = readings.maxOf { it.temperature }
        val avgTemp = readings.map { it.temperature }.average()
        assertEquals(18.1, minTemp, 0.05)
        assertEquals(31.8, maxTemp, 0.05)
        assertEquals(26.0, avgTemp, 0.1)

        val minHum = readings.minOf { it.humidity }
        val maxHum = readings.maxOf { it.humidity }
        val avgHum = readings.map { it.humidity }.average()
        assertEquals(50.2, minHum, 0.05)
        assertEquals(79.6, maxHum, 0.05)
        assertEquals(65.5, avgHum, 0.1)

        val avgWelfare = readings.map { it.welfareScore }.average()
        assertEquals(6.43, avgWelfare, 0.01)

        val avgMort = readings.map { it.mortalityRate }.average() * 100
        assertEquals(5.79, avgMort, 0.01)
    }

    @Test
    fun testFarmFilteringAndScopePartitioning() {
        val csvFile = java.io.File("src/main/assets/mock_poultry_data_with_predictions.csv")
        val readings = mutableListOf<EnvironmentalReading>()
        csvFile.forEachLine { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("Date", ignoreCase = true)) {
                val tokens = trimmed.split(",").map { it.trim() }
                if (tokens.size >= 8) {
                    val farmId = tokens[1].toIntOrNull()
                    val temp = tokens[2].toDoubleOrNull()
                    val hum = tokens[3].toDoubleOrNull()
                    val growth = tokens[4].toDoubleOrNull()
                    val beh = tokens[5].toIntOrNull()
                    val mort = tokens[6].toDoubleOrNull()
                    val welf = tokens[7].toDoubleOrNull()
                    val pred = if (tokens.size >= 9) tokens[8].toDoubleOrNull() ?: 0.0 else 0.0
                    if (farmId != null && temp != null && hum != null && growth != null && beh != null && mort != null && welf != null) {
                        readings.add(
                            EnvironmentalReading(
                                date = tokens[0],
                                farmId = farmId,
                                temperature = temp,
                                humidity = hum,
                                growthRate = growth,
                                behaviorScore = beh,
                                mortalityRate = mort,
                                welfareScore = welf,
                                predictedGrowthRate = pred
                            )
                        )
                    }
                }
            }
        }

        val farm1 = readings.filter { it.farmId == 1 }
        val farm2 = readings.filter { it.farmId == 2 }
        val farm3 = readings.filter { it.farmId == 3 }
        val farm4 = readings.filter { it.farmId == 4 }

        assertEquals(20, farm1.size)
        assertEquals(26, farm2.size)
        assertEquals(24, farm3.size)
        assertEquals(30, farm4.size)
        assertEquals(100, farm1.size + farm2.size + farm3.size + farm4.size)

        // Verify farm-specific averages match independent recalculations
        assertEquals(25.9, farm1.map { it.temperature }.average(), 0.1)
        assertEquals(63.3, farm1.map { it.humidity }.average(), 0.1)
        assertEquals(6.25, farm1.map { it.welfareScore }.average(), 0.05)

        // Farm 2 verification (matches Environmental_Report_Farm2_2024-01-10.pdf)
        val f2First = farm2[0]
        assertEquals("2024-01-10", f2First.date)
        assertEquals(2, f2First.farmId)
        assertEquals(28.1, f2First.temperature, 0.1)
        assertEquals(71.8, f2First.humidity, 0.1)
        assertEquals(7.58, f2First.welfareScore, 0.01)
        assertEquals(0.0416, f2First.mortalityRate, 0.001)
        assertEquals(1.10, f2First.growthRate, 0.01)
        assertEquals(1.46, f2First.predictedGrowthRate, 0.01)

        assertEquals(18.2, farm2.minOf { it.temperature }, 0.05)
        assertEquals(31.0, farm2.maxOf { it.temperature }, 0.05)
        assertEquals(26.1, farm2.map { it.temperature }.average(), 0.1)
        assertEquals(50.5, farm2.minOf { it.humidity }, 0.05)
        assertEquals(78.9, farm2.maxOf { it.humidity }, 0.05)
        assertEquals(66.1, farm2.map { it.humidity }.average(), 0.1)
        assertEquals(6.65, farm2.map { it.welfareScore }.average(), 0.01)
        assertEquals(6.22, farm2.map { it.mortalityRate }.average() * 100, 0.01)

        // Farm 3 & 4 counts and ranges
        assertEquals(24, farm3.size)
        assertEquals(25.3, farm3.map { it.temperature }.average(), 0.1)
        assertEquals(66.9, farm3.map { it.humidity }.average(), 0.1)

        assertEquals(30, farm4.size)
        assertEquals(26.5, farm4.map { it.temperature }.average(), 0.1)
        assertEquals(65.3, farm4.map { it.humidity }.average(), 0.1)
    }

    @Test
    fun testSingleRecordAndEmptyDatasetResilience() {
        val emptyList = emptyList<EnvironmentalReading>()
        val avgTempEmpty = if (emptyList.isNotEmpty()) emptyList.map { it.temperature }.average() else 0.0
        val minTempEmpty = emptyList.minOfOrNull { it.temperature } ?: 0.0
        assertEquals(0.0, avgTempEmpty, 0.001)
        assertEquals(0.0, minTempEmpty, 0.001)

        val single = listOf(
            EnvironmentalReading(
                date = "2024-05-01",
                farmId = 1,
                temperature = 25.0,
                humidity = 60.0,
                growthRate = 1.5,
                behaviorScore = 7,
                mortalityRate = 0.02,
                welfareScore = 8.0,
                predictedGrowthRate = 1.5
            )
        )
        val minData = single.minOf { it.temperature }.toFloat()
        val maxData = single.maxOf { it.temperature }.toFloat()
        val delta = maxData - minData
        val margin = if (delta == 0f) maxData * 0.15f else delta * 0.15f
        val yMin = minData - margin
        val yMax = maxData + margin

        assertTrue("Range must be strictly greater than 0", (yMax - yMin) > 0f)
        assertEquals(25.0f * 0.15f, margin, 0.001f)
    }
}

