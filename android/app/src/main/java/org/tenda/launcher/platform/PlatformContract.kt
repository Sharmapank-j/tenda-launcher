package org.tenda.launcher.platform

import org.tenda.launcher.core.Workspace
import org.tenda.launcher.core.WorkspaceLoadResult

/** Platform abstraction contracts preparing for modular and future OS adapters. */
interface AppCatalog {
    fun apps(): List<AppEntry>
    fun launch(entry: AppEntry): Boolean
}

interface WorkspaceRepository {
    fun load(): Workspace
    fun loadWithDiagnostics(): WorkspaceLoadResult
    fun save(state: Workspace)
}

/** Runtime-detected device capabilities; never hardcode OEM names or specs. */
data class CapabilitySnapshot(
    val apiLevel: Int,
    val isLowRamDevice: Boolean,
    val supportsPredictiveBack: Boolean,
    val supportsWidgets: Boolean,
)
