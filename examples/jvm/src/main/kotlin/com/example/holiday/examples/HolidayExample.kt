package com.example.holiday.examples

import com.example.holiday.config.ApiKeyCredentials
import com.example.holiday.config.CredentialConfig
import com.example.holiday.config.googleCalendarConfig
import com.example.holiday.service.HolidayService
import java.time.LocalDate

fun main() {
    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(environmentVariable = "GOOGLE_API_KEY")
        }
    }

    val service = HolidayService(config)
    val queryDate = LocalDate.now()
    val calendarId = "en.usa#holiday@group.v.calendar.google.com"

    val result = service.isHoliday(calendarId = calendarId, date = queryDate)

    if (result.isHoliday) {
        println("The date $queryDate is a holiday: ${result.holiday?.name}")
    } else {
        println("The date $queryDate is not a holiday in the selected calendar.")
    }
}
