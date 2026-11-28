package com.nanerbs25.vimusicrevamped.providers.sponsorblock

import com.nanerbs25.vimusicrevamped.providers.sponsorblock.models.Action
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.models.Category
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.models.Segment
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.util.UUID

object SponsorBlock {
    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            defaultRequest {
                url("https://sponsor.ajay.app")
                accept(ContentType.Application.Json)
                contentType(ContentType.Application.Json)
            }
            expectSuccess = true
        }
    }

    suspend fun segments(
        videoId: String,
        categories: List<Category> = listOf(Category.Sponsor),
        actions: List<Action> = listOf(Action.Skip),
        requiredSegments: List<UUID> = emptyList()
    ): Result<List<Segment>> = runCatching {
        client.get("/api/skipSegments") {
            parameter("videoID", videoId)
            categories.forEach { parameter("category", it.wireValue) }
            actions.forEach { parameter("action", it.wireValue) }
            requiredSegments.forEach { parameter("requiredSegment", it) }
            parameter("service", "YouTube")
        }.body()
    }
}
