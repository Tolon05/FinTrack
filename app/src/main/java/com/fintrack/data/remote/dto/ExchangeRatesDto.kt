package com.fintrack.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExchangeRatesDto(
    val result: String,
    @SerialName("base_code") val baseCode: String = "",
    @SerialName("time_last_update_utc") val timeLastUpdateUtc: String = "",
    @SerialName("time_last_update_unix") val timeLastUpdateUnix: Long = 0,
    val rates: Map<String, Double> = emptyMap(),
)
