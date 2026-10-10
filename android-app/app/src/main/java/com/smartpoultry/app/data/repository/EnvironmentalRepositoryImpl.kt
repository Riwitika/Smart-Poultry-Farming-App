package com.smartpoultry.app.data.repository

import android.content.Context
import android.util.Log
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.domain.repository.EnvironmentalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnvironmentalRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : EnvironmentalRepository {

    private val cachedReadings: List<EnvironmentalReading> by lazy {
        loadReadingsFromAssets()
    }

    override fun getAllReadings(): List<EnvironmentalReading> {
        return cachedReadings
    }

    override fun getReadingsByFarm(farmId: Int): List<EnvironmentalReading> {
        return cachedReadings.filter { it.farmId == farmId }
    }

    override fun getAvailableFarms(): List<Int> {
        return cachedReadings.map { it.farmId }.distinct().sorted()
    }

    /**
     * Safely reads and parses the CSV file from assets.
     * Fault-tolerant against missing files, corrupted lines, or invalid tokens.
     */
    private fun loadReadingsFromAssets(): List<EnvironmentalReading> {
        val list = mutableListOf<EnvironmentalReading>()
        val assetFileName = "mock_poultry_data_with_predictions.csv"

        try {
            context.assets.open(assetFileName).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var lineIndex = 0
                    reader.forEachLine { line ->
                        lineIndex++
                        val trimmed = line.trim()
                        // Skip empty lines or header line
                        if (trimmed.isEmpty() || lineIndex == 1 && trimmed.startsWith("Date", ignoreCase = true)) {
                            return@forEachLine
                        }

                        val tokens = trimmed.split(",").map { it.trim() }
                        // Expected schema: Date,FarmID,Temperature,Humidity,GrowthRate,BehaviorScore,MortalityRate,WelfareScore,PredictedGrowthRate
                        if (tokens.size >= 8) {
                            val date = tokens[0]
                            val farmId = tokens[1].toIntOrNull()
                            val temperature = tokens[2].toDoubleOrNull()
                            val humidity = tokens[3].toDoubleOrNull()
                            val growthRate = tokens[4].toDoubleOrNull()
                            val behaviorScore = tokens[5].toIntOrNull()
                            val mortalityRate = tokens[6].toDoubleOrNull()
                            val welfareScore = tokens[7].toDoubleOrNull()
                            val predictedGrowthRate = if (tokens.size >= 9) {
                                tokens[8].toDoubleOrNull() ?: growthRate ?: 0.0
                            } else {
                                growthRate ?: 0.0
                            }

                            if (farmId != null && temperature != null && humidity != null &&
                                growthRate != null && behaviorScore != null &&
                                mortalityRate != null && welfareScore != null
                            ) {
                                list.add(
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
                            } else {
                                Log.w(TAG, "Skipping malformed row $lineIndex: $line")
                            }
                        } else {
                            Log.w(TAG, "Skipping row $lineIndex with insufficient columns (${tokens.size}): $line")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load environmental dataset from assets: ${e.message}", e)
        }

        return list
    }

    companion object {
        private const val TAG = "EnvironmentalRepo"
    }
}
