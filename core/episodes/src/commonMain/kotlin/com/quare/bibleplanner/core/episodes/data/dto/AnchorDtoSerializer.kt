package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

// Why: an anchor is either {"line": n, "at": fraction} or the string "end", which no generated serializer reads.
internal object AnchorDtoSerializer : KSerializer<AnchorDto> {
    private const val END = "end"
    private const val LINE = "line"
    private const val AT = "at"
    private const val LINE_START = 0.0

    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): AnchorDto {
        val element = (decoder as? JsonDecoder)?.decodeJsonElement()
            ?: throw SerializationException("An anchor can only be read from JSON")
        return when (element) {
            is JsonPrimitive -> if (element.isString && element.content == END) {
                EndAnchorDto
            } else {
                throw SerializationException("Unknown anchor: $element")
            }

            is JsonObject -> LineAnchorDto(
                line = element[LINE].asNumber()?.intOrNull ?: throw SerializationException("An anchor needs a line"),
                // Why: an anchor with no fraction, or a null one, points at the start of its line.
                at = if (element[AT] == null || element[AT] == JsonNull) {
                    LINE_START
                } else {
                    element[AT].asNumber()?.doubleOrNull ?: throw SerializationException("Invalid anchor fraction")
                },
            )

            else -> throw SerializationException("Unknown anchor: $element")
        }
    }

    private fun JsonElement?.asNumber(): JsonPrimitive? = (this as? JsonPrimitive)?.takeIf { primitive ->
        !primitive.isString && primitive != JsonNull
    }

    override fun serialize(
        encoder: Encoder,
        value: AnchorDto,
    ) {
        val jsonEncoder =
            encoder as? JsonEncoder ?: throw SerializationException("An anchor can only be written as JSON")
        val element = when (value) {
            EndAnchorDto -> JsonPrimitive(END)

            is LineAnchorDto -> buildJsonObject {
                put(LINE, value.line)
                put(AT, value.at)
            }
        }
        jsonEncoder.encodeJsonElement(element)
    }
}
