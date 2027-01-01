package org.tenda.launcher.core

import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    @Test fun exactBeforePrefix() {
        assertEquals(listOf(1, 0, 2), Search.rank(listOf("Calculator", "Cal", "My Cal"), "CAL"))
    }

    @Test fun fuzzyAndNoMatch() {
        assertEquals(listOf(0), Search.rank(listOf("Camera", "Notes"), "cmr"))
        assertTrue(Search.rank(listOf("Camera"), "xyz").isEmpty())
    }

    @Test fun unicodeAndTies() {
        assertEquals(10, Search.score("École", "éco"))
        assertEquals(listOf(0, 1, 2), Search.rank(listOf("Cam", "Cam", "Camera"), "   "))
        assertEquals(listOf(0, 1), Search.rank(listOf("Alpha", "Alpha"), "alpha"))
    }

    @Test fun nativeRankingValidation() {
        assertTrue(Search.isValidRanking(3, intArrayOf(2, 0, 1)))
        assertTrue(Search.isValidRanking(3, intArrayOf()))
        assertFalse(Search.isValidRanking(3, null))
        assertFalse(Search.isValidRanking(3, intArrayOf(0, 0)))
        assertFalse(Search.isValidRanking(3, intArrayOf(3)))
        assertFalse(Search.isValidRanking(3, intArrayOf(-1)))
        assertFalse(Search.isValidRanking(2, intArrayOf(0, 1, 2)))
    }

    @Test fun workspacePinMove() {
        assertEquals(listOf("b", "a"), Workspace().pin("a").pin("a").pin("b").move("b", -1).pins)
    }

    @Test fun unpin() {
        assertEquals(emptyList<String>(), Workspace().pin("a").unpin("a").pins)
    }

    @Test fun codecRoundTrip() {
        val original = Workspace(
            pins = listOf("com.android.settings/.Settings", "com.example.app/.MainActivity"),
            columns = 5,
            lite = true,
            light = true,
            labels = false,
        )
        val encoded = WorkspaceCodec.encode(original)
        val decoded = WorkspaceCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(LoadSource.PRIMARY, decoded!!.source)
        assertEquals(original, decoded.state)
        assertEquals(0, decoded.droppedForeignPins)
        assertEquals(0, decoded.droppedInvalidPins)
    }

    @Test fun codecV1MigrationAndValidation() {
        val v1 = LegacyV1Snapshot(
            pins = listOf("com.a/.One", "bad-no-slash", "com.a/.One", "   ", "com.b/.Two"),
            columns = 99,
            lite = false,
            light = true,
            labels = false,
        )
        val res = WorkspaceCodec.resolveLoad(null, null, v1)
        assertEquals(LoadSource.MIGRATED_V1, res.source)
        assertEquals(listOf("com.a/.One", "com.b/.Two"), res.state.pins)
        assertEquals(Workspace.MAX_COLUMNS, res.state.columns)
        assertEquals(Workspace.CURRENT_SCHEMA_VERSION, res.state.schemaVersion)
        assertEquals(3, res.droppedInvalidPins)
    }

    @Test fun codecPreventsProfileLeakage() {
        val mixed = """{"schemaVersion":2,"profileId":0,"columns":4,"lite":false,"light":false,"labels":true,"pins":[{"component":"com.personal/.Home","profile":0},{"component":"com.work/.Secret","profile":10}]}"""
        val decoded = WorkspaceCodec.decode(mixed, Workspace.PERSONAL_PROFILE_ID)!!
        assertEquals(listOf("com.personal/.Home"), decoded.state.pins)
        assertEquals(1, decoded.droppedForeignPins)

        val foreignDoc = """{"schemaVersion":2,"profileId":10,"columns":4,"lite":false,"light":false,"labels":true,"pins":[{"component":"com.work/.Secret","profile":10}]}"""
        val blocked = WorkspaceCodec.decode(foreignDoc, Workspace.PERSONAL_PROFILE_ID)!!
        assertTrue(blocked.state.pins.isEmpty())
        assertEquals(1, blocked.droppedForeignPins)
    }

    @Test fun codecRecoveryAndFutureSchema() {
        val lkg = WorkspaceCodec.encode(Workspace(pins = listOf("com.ok/.App"), columns = 3))
        val fromLkg = WorkspaceCodec.resolveLoad("{truncated", lkg, null)
        assertEquals(LoadSource.LAST_KNOWN_GOOD, fromLkg.source)
        assertTrue(fromLkg.recovered)
        assertEquals(listOf("com.ok/.App"), fromLkg.state.pins)

        val corrupt = WorkspaceCodec.resolveLoad("not-json", "also-bad", null)
        assertEquals(LoadSource.DEFAULT_CORRUPT, corrupt.source)
        assertTrue(corrupt.recovered)

        val oversized = "x".repeat(WorkspaceCodec.MAX_PAYLOAD_BYTES + 1)
        assertNull(WorkspaceCodec.decode(oversized))

        val future = """{"schemaVersion":99,"profileId":0,"pins":[]}"""
        val ro = WorkspaceCodec.resolveLoad(future, lkg, null)
        assertEquals(LoadSource.FUTURE_SCHEMA_READ_ONLY, ro.source)
        assertTrue(ro.readOnlyFutureSchema)
    }
}
