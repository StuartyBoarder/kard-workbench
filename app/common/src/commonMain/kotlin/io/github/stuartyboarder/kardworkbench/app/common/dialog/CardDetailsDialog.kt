package io.github.stuartyboarder.kardworkbench.app.common.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.time.Clock

private const val DISCRIMINATOR = "kind"

private val treeJson =
    Json {
        encodeDefaults = true
        classDiscriminator = DISCRIMINATOR
    }

internal data class TreeNode(
    val label: String,
    val value: String? = null,
    val children: List<TreeNode> = emptyList(),
    val expired: Boolean = false,
)

internal fun JsonElement.toTree(label: String): TreeNode =
    when (this) {
        is JsonObject -> {
            val kind = (this[DISCRIMINATOR] as? JsonPrimitive)?.content?.substringAfterLast('.')
            val date = (this["date"] as? JsonPrimitive)?.content

            if (label.isExpiry() && kind == "Valid" && date != null) {
                TreeNode(label, date, expired = date.isPastDate())
            } else {
                TreeNode(
                    label = label,
                    value = kind,
                    children =
                        filterKeys { it != DISCRIMINATOR }
                            .map { (key, value) -> value.toTree(key) },
                )
            }
        }
        is JsonArray -> {
            TreeNode(label, children = mapIndexed { i, value -> value.toTree("${i + 1}") })
        }
        JsonNull -> {
            TreeNode(label, "—")
        }
        is JsonPrimitive -> {
            TreeNode(label, content, expired = label.isExpiry() && content.isPastDate())
        }
    }

// A single part of the card, addressed by the field names leading to it (array items count from 1).
internal data class DetailsFocus(
    val title: String,
    val path: List<String>,
)

internal fun TreeNode.focusOn(focus: DetailsFocus): TreeNode =
    focus.path
        .fold(this) { node, label -> node.children.first { it.label == label } }
        .copy(label = focus.title)

internal fun TreeNode.expandablePaths(path: String = label): Set<String> =
    if (children.isEmpty()) {
        emptySet()
    } else {
        setOf(path) + children.flatMap { it.expandablePaths("$path/${it.label}") }
    }

@Composable
internal fun EmvCardDetails(
    result: ReadEmvCardResult.Success,
    onDismiss: () -> Unit,
    focus: DetailsFocus? = null,
) {
    CardDetails(result = result, rootLabel = "EMV Card", focus = focus, onDismiss = onDismiss)
}

@Composable
internal fun ItsoShellDetails(
    result: ReadItsoShellResult.Success,
    onDismiss: () -> Unit,
    focus: DetailsFocus? = null,
) {
    CardDetails(result = result, rootLabel = "ITSO Shell", focus = focus, onDismiss = onDismiss)
}

@Composable
private inline fun <reified T> CardDetails(
    result: T,
    rootLabel: String,
    focus: DetailsFocus?,
    noinline onDismiss: () -> Unit,
) {
    val tree =
        remember(result, rootLabel, focus) {
            val full = treeJson.encodeToJsonElement(result).toTree(rootLabel)
            if (focus == null) full else full.focusOn(focus)
        }
    // A focused view is small enough to open fully; the whole card starts collapsed.
    var expanded by remember(tree) {
        mutableStateOf(if (focus == null) setOf(tree.label) else tree.expandablePaths())
    }

    DetailsPanel(
        onDismiss = onDismiss,
        actions = { compact ->
            PrimaryButton("Expand", onClick = { expanded = tree.expandablePaths() })
            PrimaryButton("Collapse", onClick = { expanded = setOf(tree.label) })
            if (!compact) {
                Spacer(Modifier.weight(1f))
            }
            PrimaryButton("Close", onClick = onDismiss)
        },
    ) { compact ->
        SelectionContainer {
            TreeView(
                node = tree,
                expanded = expanded,
                onToggle = { path ->
                    expanded = if (path in expanded) expanded - path else expanded + path
                },
                compact = compact,
            )
        }
    }
}

internal val CompactWidthThreshold = 600.dp

internal data class DetailsDialogSize(
    val width: Dp,
    val height: Dp,
)

internal fun detailsDialogSize(
    windowWidth: Dp,
    windowHeight: Dp,
): DetailsDialogSize =
    if (windowWidth < CompactWidthThreshold) {
        DetailsDialogSize(windowWidth, windowHeight)
    } else {
        DetailsDialogSize(windowWidth * 0.6f, windowHeight * 0.9f)
    }

@Composable
internal fun DetailsPanel(
    onDismiss: () -> Unit,
    actions: @Composable FlowRowScope.(compact: Boolean) -> Unit = {},
    content: @Composable ColumnScope.(compact: Boolean) -> Unit,
) {
    val windowSize = LocalWindowInfo.current.containerSize // pixels
    val (windowWidth, windowHeight) =
        with(LocalDensity.current) {
            windowSize.width.toDp() to windowSize.height.toDp()
        }
    val compact = windowWidth < CompactWidthThreshold
    val size = detailsDialogSize(windowWidth, windowHeight)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .then(if (compact) Modifier.fillMaxSize() else Modifier)
                .safeDrawingPadding()
                .padding(if (compact) 16.dp else 0.dp),
        ) {
            Surface(
                modifier =
                    if (compact) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.width(size.width).height(size.height)
                    },
                shape = AlertDialogDefaults.shape,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        actions(compact)
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        content(compact)
                    }
                }
            }
        }
    }
}

private val acronyms =
    setOf(
        "isrn",
        "iin",
        "oid",
        "issn",
        "chd",
        "fvc",
        "ksc",
        "kvc",
        "mcrn",
        "se",
        "crc",
        "ipe",
        "typ",
        "ptyp",
    )

@Composable
internal fun TreeView(
    node: TreeNode,
    expanded: Set<String>,
    onToggle: (String) -> Unit,
    path: String = node.label,
    depth: Int = 0,
    compact: Boolean = false,
) {
    val isExpanded = path in expanded
    val indent = (16.dp * depth).coerceAtMost(if (compact) 48.dp else 96.dp)

    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = node.hasChildren) { onToggle(path) }
                .padding(start = indent, top = 3.dp, bottom = 3.dp),
        ) {
            Box(Modifier.width(20.dp).alignByBaseline()) {
                if (node.hasChildren) {
                    Text(if (isExpanded) "▾" else "▸", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (compact) {
                Row(Modifier.weight(1f)) {
                    Text(
                        node.prettyLabel,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        style = node.style,
                    )
                    node.value?.let {
                        Text(
                            it,
                            modifier = Modifier.weight(1f),
                            style = node.style,
                            color = if (node.expired) AppTheme.colors.error else Color.Unspecified,
                        )
                    }
                }
            } else {
                Text(
                    node.prettyLabel,
                    modifier =
                        Modifier
                            .width((300.dp - 16.dp * depth).coerceAtLeast(160.dp))
                            .padding(end = 12.dp),
                    style = node.style,
                )
                node.value?.let {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        style = node.style,
                        color = if (node.expired) AppTheme.colors.error else Color.Unspecified,
                    )
                }
            }
        }
        if (isExpanded) {
            node.children.forEach {
                TreeView(it, expanded, onToggle, "$path/${it.label}", depth + 1, compact)
            }
        }
    }
}

private val TreeNode.hasChildren: Boolean
    get() = children.isNotEmpty()

private val TreeNode.style: TextStyle
    @Composable
    get() = if (hasChildren) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall

private val TreeNode.prettyLabel: String
    get() = prettyLabel(label)

internal fun prettyLabel(label: String): String =
    label
        .replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ")
        .split(" ")
        .joinToString(" ") { word ->
            if (word.lowercase() in acronyms) {
                word.uppercase()
            } else {
                word.replaceFirstChar { it.uppercase() }
            }
        }

internal fun String.isPastDate(): Boolean {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    return runCatching { LocalDate.parse(take(10)) < today }.getOrDefault(false)
}

private fun String.isExpiry() = contains("expiry", ignoreCase = true)
