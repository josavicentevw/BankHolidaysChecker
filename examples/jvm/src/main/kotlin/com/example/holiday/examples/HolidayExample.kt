package com.example.holiday.examples

import com.example.holiday.config.ApiKeyCredentials
import com.example.holiday.config.CredentialConfig
import com.example.holiday.config.googleCalendarConfig
import com.example.holiday.credentials.CredentialLoader
import com.example.holiday.http.GoogleCalendarApi
import com.example.holiday.service.HolidayService
import java.time.LocalDate
import java.time.format.DateTimeParseException
import io.ktor.client.HttpClient
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

fun main(args: Array<String>) {
    val apiKey = args.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: System.getenv("GOOGLE_API_KEY")
    if (apiKey.isNullOrBlank()) {
        println("Missing Google API key.")
        println("Provide it via arguments (./gradlew :examples:jvm:run --args=\"YOUR_KEY 2024-12-25 en.spain#holiday@group.v.calendar.google.com\") or set GOOGLE_API_KEY environment variable.")
        return
    }

    val queryDate = args.getOrNull(1)?.let {
        try {
            LocalDate.parse(it)
        } catch (ex: DateTimeParseException) {
            println("Invalid date '$it'. Use ISO format, e.g. 2024-12-25.")
            return
        }
    } ?: LocalDate.now()

    val calendarId = args.getOrNull(2)?.takeIf { it.isNotBlank() }
        ?: "en.usa#holiday@group.v.calendar.google.com"

    val config = googleCalendarConfig {
        credentials(CredentialConfig.Strategy.API_KEY) {
            apiKey(value = apiKey)
        }
    }

    val httpClient = HttpClient(Java) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                }
            )
        }
        install(Logging) {
            logger = object : io.ktor.client.plugins.logging.Logger {
                override fun log(message: String) {
                    println(message)
                }
            }
            level = LogLevel.BODY
        }
    }

    val resolvedCredentials = CredentialLoader.resolve(config.credentials)
    val api = GoogleCalendarApi(resolvedCredentials = resolvedCredentials, httpClient = httpClient)
    val service = HolidayService(config, api = api)
    val result = service.isHoliday(calendarId = calendarId, date = queryDate)

    if (result.isHoliday) {
        println("The date $queryDate is a holiday in $calendarId: ${result.holiday?.name}")
    } else {
        println("The date $queryDate is not a holiday in $calendarId.")
    }

    httpClient.close()
}
