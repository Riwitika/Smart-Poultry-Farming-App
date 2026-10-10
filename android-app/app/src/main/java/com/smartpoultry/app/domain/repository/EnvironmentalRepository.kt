package com.smartpoultry.app.domain.repository

import com.smartpoultry.app.domain.model.EnvironmentalReading

interface EnvironmentalRepository {
    /**
     * Retrieves all successfully parsed environmental readings from the asset dataset.
     */
    fun getAllReadings(): List<EnvironmentalReading>

    /**
     * Retrieves environmental readings filtered by farm identifier.
     */
    fun getReadingsByFarm(farmId: Int): List<EnvironmentalReading>

    /**
     * Retrieves the distinct list of farm IDs present in the dataset, sorted ascending.
     */
    fun getAvailableFarms(): List<Int>
}
