package com.saqr.nazzil

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SerializationProbeTest {
    @Test
    fun serializationPluginRoundTrips() {
        val json = Json.encodeToString(SerializationProbe("ok"))
        assertEquals("""{"value":"ok"}""", json)
        assertEquals(SerializationProbe("ok"), Json.decodeFromString<SerializationProbe>(json))
    }
}
