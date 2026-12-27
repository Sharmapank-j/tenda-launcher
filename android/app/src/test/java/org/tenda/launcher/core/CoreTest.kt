package org.tenda.launcher.core
import org.junit.Assert.*
import org.junit.Test
class CoreTest {
    @Test fun exactBeforePrefix() { assertEquals(listOf(1,0,2), Search.rank(listOf("Calculator","Cal","My Cal"),"CAL")) }
    @Test fun fuzzyAndNoMatch() { assertEquals(listOf(0), Search.rank(listOf("Camera","Notes"),"cmr")); assertTrue(Search.rank(listOf("Camera"),"xyz").isEmpty()) }
    @Test fun workspacePinMove() { assertEquals(listOf("b","a"), Workspace().pin("a").pin("a").pin("b").move("b",-1).pins) }
    @Test fun unpin() { assertEquals(emptyList<String>(), Workspace().pin("a").unpin("a").pins) }
}
