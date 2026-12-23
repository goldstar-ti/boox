package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tifunction.xo.muxlauncher.logo.Design
import com.tifunction.xo.muxlauncher.logo.DesignKey
import com.tifunction.xo.muxlauncher.logo.IDENTITY_ID
import com.tifunction.xo.muxlauncher.logo.LogoFile
import com.tifunction.xo.muxlauncher.logo.LogoModel
import com.tifunction.xo.muxlauncher.logo.Svg
import com.tifunction.xo.muxlauncher.logo.SvgEl
import com.tifunction.xo.muxlauncher.logo.design
import com.tifunction.xo.muxlauncher.logo.withDesign

/** The panel's tabs. */
enum class LogoMode { VERSIONS, X, MU, TILE, BACKGROUND }

/** What a colour picker is choosing for. */
enum class PaintTarget { PART_FILL, PART_STROKE, MU, SHADOW, TILE, BG_FILL, BG_STROKE }

/** A question the panel asks before it does something: delete a version, go live with warnings, go back to the identity. */
sealed interface LogoConfirm {
    data class Delete(val id: String, val name: String) : LogoConfirm
    data class LiveWithWarnings(val id: String, val count: Int) : LogoConfirm
    data object Reset : LogoConfirm
}

/**
 * Everything the editor is showing, as Compose state, so any change redraws what depends on it.
 * The versions themselves are in [file]; [save] writes it through LogoStore.
 *
 * Changes go through [change], which refuses a locked version (the identity and the live one:
 * the owner edits a copy, as in μx) and keeps the model before the change on the undo list.
 * Undo and Redo cover the version being edited, back to when the editor opened it.
 */
class LogoEditorState(
    file: LogoFile,
    val identity: LogoModel,
    private val undoLimit: Int,
    private val save: (LogoFile) -> Unit,
    /** The words shown when a change is refused because the version is locked. */
    val lockedText: String,
    /** A swatch's colour as config.yaml writes it, for the background's SVG; null for a name that is not a swatch. */
    val swatchHex: (String) -> String?,
) {
    var file by mutableStateOf(file)
        private set
    var versionId by mutableStateOf(file.live)
        private set
    var designKey by mutableStateOf(DesignKey.LIGHT)
    var mode by mutableStateOf(LogoMode.VERSIONS)

    // The x: which part and which of its points.
    var part by mutableStateOf("through")
    var point by mutableStateOf(0)

    // The background: the tool, the selected top elements, and the node being edited.
    var tool by mutableStateOf("select")
    var selected by mutableStateOf(setOf<Int>())

    var picking by mutableStateOf<PaintTarget?>(null)
    var confirm by mutableStateOf<LogoConfirm?>(null)
    var message by mutableStateOf("")

    // A change being dragged on the stage: drawn, but not saved or put on the undo list until the drag ends.
    var preview by mutableStateOf<LogoModel?>(null)

    private var undoList by mutableStateOf(listOf<LogoModel>())
    private var redoList by mutableStateOf(listOf<LogoModel>())

    val canUndo get() = undoList.isNotEmpty() && !locked
    val canRedo get() = redoList.isNotEmpty() && !locked

    /** The version being edited, as saved. */
    val model: LogoModel get() = if (versionId == IDENTITY_ID) identity else file.find(versionId)?.model ?: identity

    /** What the stage draws: the drag in progress, or the saved model. */
    val shown: LogoModel get() = preview ?: model

    val design: Design get() = shown.design(designKey)

    val locked: Boolean get() = file.locked(versionId)

    /** One colour that follows Light has nothing of its own to edit. */
    val editable: Boolean get() = !locked && !(designKey == DesignKey.MONO && model.mono.follow)

    fun versionName(id: String, identityName: String): String =
        if (id == IDENTITY_ID) identityName else file.find(id)?.name ?: identityName

    fun open(id: String) {
        versionId = id
        undoList = emptyList()
        redoList = emptyList()
        selected = emptySet()
        point = 0
        preview = null
    }

    /** Saves [next] as the version's model, keeping the old one for Undo. Refused when locked. */
    fun change(next: LogoModel): Boolean {
        preview = null
        if (locked) {
            message = lockedText
            return false
        }
        val before = model
        if (next == before) return true
        undoList = (undoList + before).takeLast(undoLimit)
        redoList = emptyList()
        replaceFile(file.update(versionId, next))
        return true
    }

    /** Saves [design] as the design being edited. */
    fun changeDesign(design: Design): Boolean {
        if (!editable) {
            preview = null
            message = lockedText
            return false
        }
        return change(model.withDesign(designKey, design))
    }

    /** Shows [design] on the stage while a drag goes on, without saving it. */
    fun previewDesign(design: Design) {
        if (editable) preview = model.withDesign(designKey, design)
    }

    fun undo() {
        if (!canUndo) return
        val last = undoList.last()
        undoList = undoList.dropLast(1)
        redoList = redoList + model
        replaceFile(file.update(versionId, last))
    }

    fun redo() {
        if (!canRedo) return
        val next = redoList.last()
        redoList = redoList.dropLast(1)
        undoList = undoList + model
        replaceFile(file.update(versionId, next))
    }

    /** Replaces the whole file: for Duplicate, Rename, Delete, Make live and Back to the identity. */
    fun replaceFile(next: LogoFile) {
        file = next
        save(next)
    }

    /** The background's top elements of the design being edited. */
    val background: List<SvgEl> get() = Svg.parseFragment(design.background.svg)

    fun changeBackground(nodes: List<SvgEl>, keepSelected: Set<Int> = selected): Boolean {
        val d = design
        val ok = changeDesign(d.copy(background = d.background.copy(svg = Svg.write(nodes))))
        if (ok) selected = keepSelected.filter { it in nodes.indices }.toSet()
        return ok
    }

    fun previewBackground(nodes: List<SvgEl>) {
        val d = model.design(designKey)
        previewDesign(d.copy(background = d.background.copy(svg = Svg.write(nodes))))
    }
}
