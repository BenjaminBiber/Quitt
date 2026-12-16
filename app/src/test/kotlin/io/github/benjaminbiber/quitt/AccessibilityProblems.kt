package io.github.benjaminbiber.quitt

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.unit.dp

/**
 * Was TalkBack-Nutzende und große Finger stört: Bedienelemente ohne Ansage und solche, deren Berührungsfläche von
 * 48 dp in ein anderes Element hineinreicht. Googles Prüfung (`enableAccessibilityChecks`) findet unter Robolectric
 * nichts, sie braucht ein echtes Gerät.
 */
fun ComposeTestRule.accessibilityProblems(): List<String> {
    val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
    val actions = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)
    val nodes = onAllNodes(clickable or actions).fetchSemanticsNodes()
    val minimum = with(density) { MINIMUM.toPx() }
    val silent = nodes.filter { it.label().isBlank() }.map { "ohne Ansage: ${it.bounds()}" }
    val tight = nodes.filter { it.size.width + TOLERANCE < minimum || it.size.height + TOLERANCE < minimum }
        .flatMap { small ->
            val touch = small.bounds().atLeast(minimum)
            nodes.filter { it.id != small.id && !it.isRelatedTo(small) && touch.reallyOverlaps(it.bounds()) }
                .map { "„${small.label()}“ ist zu klein und reicht in „${it.label()}“" }
        }
    return silent + tight
}

private val MINIMUM = 48.dp

/** Rundung auf ganze Pixel. */
private const val TOLERANCE = 1.5f

private fun SemanticsNode.label(): String = listOfNotNull(
    config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
    config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
    config.getOrNull(SemanticsProperties.EditableText)?.text,
).joinToString(" ").trim()

/** Auch was aus dem sichtbaren Bereich ragt, zählt in voller Größe. */
private fun SemanticsNode.bounds(): Rect =
    Rect(layoutInfo.coordinates.positionInRoot(), Size(size.width.toFloat(), size.height.toFloat()))

private fun Rect.atLeast(minimum: Float): Rect {
    val halfWidth = maxOf(width, minimum) / 2
    val halfHeight = maxOf(height, minimum) / 2
    return Rect(center - Offset(halfWidth, halfHeight), center + Offset(halfWidth, halfHeight))
}

private fun Rect.reallyOverlaps(other: Rect): Boolean {
    val common = intersect(other)
    return common.width > TOLERANCE && common.height > TOLERANCE
}

private fun SemanticsNode.isRelatedTo(other: SemanticsNode): Boolean =
    generateSequence(parent) { it.parent }.any { it.id == other.id } ||
        generateSequence(other.parent) { it.parent }.any { it.id == id }
