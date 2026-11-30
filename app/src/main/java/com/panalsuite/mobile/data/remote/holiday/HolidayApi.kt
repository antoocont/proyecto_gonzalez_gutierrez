package com.panalsuite.mobile.data.remote.holiday

import retrofit2.http.GET
import retrofit2.http.Path

interface HolidayApi {

    @GET("api/v3/PublicHolidays/{year}/{countryCode}")
    suspend fun getPublicHolidays(
        @Path("year") year: Int,
        @Path("countryCode") countryCode: String
    ): List<HolidayDto>

    companion object {
        const val BASE_URL = "https://date.nager.at/"
        const val CHILE = "CL"
    }
}