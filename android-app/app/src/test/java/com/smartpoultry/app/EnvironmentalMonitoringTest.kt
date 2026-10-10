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
}
