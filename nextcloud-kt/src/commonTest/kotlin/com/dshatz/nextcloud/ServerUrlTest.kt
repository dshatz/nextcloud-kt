package com.dshatz.nextcloud

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ServerUrlTest {
    @Test
    fun addsHttpsWhenSchemeMissing() = assertEquals("https://cloud.example.com", ServerUrl.parse("cloud.example.com").value)

    @Test
    fun keepsExplicitScheme() = assertEquals("http://localhost:8080", ServerUrl.parse("http://localhost:8080").value)

    @Test
    fun stripsTrailingSlashAndWhitespace() =
        assertEquals("https://example.com/nextcloud", ServerUrl.parse("  example.com/nextcloud/ ").value)

    @Test
    fun rejectsBlank() {
        assertFailsWith<IllegalArgumentException> { ServerUrl.parse("  ") }
    }

    @Test
    fun rejectsUnsupportedScheme() {
        assertFailsWith<IllegalArgumentException> { ServerUrl.parse("ftp://example.com") }
    }
}
