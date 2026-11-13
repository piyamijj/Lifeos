package com.lifeos.app

import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProfilesTest {
    private val default = AiProfile(AiProfile.DEFAULT_ID, "Varsayılan", "https://d/api/v1", "m0", "")
    private val a = AiProfile("a", "A", "https://a/v1", "ma", "key-a")
    private val b = AiProfile("b", "B", "https://b/v1", "mb", "key-b")

    @Test fun jsonRoundTrip() {
        assertEquals(listOf(a, b), AiProfiles.fromJson(AiProfiles.toJson(listOf(a, b))))
    }

    @Test fun badOrEmptyJsonGivesEmptyList() {
        assertTrue(AiProfiles.fromJson(null).isEmpty())
        assertTrue(AiProfiles.fromJson("not json").isEmpty())
    }

    @Test fun defaultIdIsNeverStoredAsCustom() {
        val json = AiProfiles.toJson(listOf(a.copy(id = AiProfile.DEFAULT_ID), b))
        assertEquals(listOf(b), AiProfiles.fromJson(json))
    }

    @Test fun resolveFallsBackToDefault() {
        assertEquals(a, AiProfiles.resolve("a", listOf(a, b), default))
        assertEquals(default, AiProfiles.resolve("zzz", listOf(a, b), default))
        assertEquals(default, AiProfiles.resolve(AiProfile.DEFAULT_ID, listOf(a), default))
    }

    @Test fun upsertKeepsOldKeyWhenBlank() {
        val updated = AiProfiles.upsert(listOf(a, b), a.copy(model = "new", apiKey = ""))
        assertEquals("new", updated[0].model)
        assertEquals("key-a", updated[0].apiKey)
        assertEquals(2, updated.size)
    }

    @Test fun upsertAddsNewAndRemoveDeletes() {
        val added = AiProfiles.upsert(listOf(a), b)
        assertEquals(listOf(a, b), added)
        assertEquals(listOf(b), AiProfiles.remove(added, "a"))
    }
}
