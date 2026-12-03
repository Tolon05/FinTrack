package com.fintrack.data.remote.api

import com.fintrack.data.remote.dto.ExchangeRatesDto
import retrofit2.http.GET
import retrofit2.http.Path

/** https://www.exchangerate-api.com/docs/free — open endpoint, no API key. */
interface ExchangeRateApi {
    @GET("v6/latest/{base}")
    suspend fun latest(@Path("base") base: String): ExchangeRatesDto
}
