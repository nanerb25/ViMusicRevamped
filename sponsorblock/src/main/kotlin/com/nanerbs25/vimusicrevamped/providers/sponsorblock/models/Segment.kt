package com.nanerbs25.vimusicrevamped.providers.sponsorblock.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Segment(
    private val segment: List<Float>,
    val uuid: String? = null,
    val category: Category,
    @SerialName("actionType") val action: Action,
    val description: String
) {
    val start: Float get() = segment[0]
    val end: Float get() = segment[1]
    val parsedUuid: UUID? get() = uuid?.let(UUID::fromString)
}
