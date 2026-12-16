package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleGeometry as G
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleGeometry.FruitScales
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

/**
 * Marktwaage: links die Quitte ([incoming], was du bekommst), rechts die Pflaume ([outgoing], was du
 * schuldest). Der Balken neigt sich zur schwereren Seite und pendelt sich mit einer gedämpften Feder ein;
 * die Schalen hängen immer senkrecht. Seitenverhältnis 352 : 212, die Breite gibt [modifier] vor.
 */
@Composable
fun BalanceScale(
    incoming: Money,
    outgoing: Money,
    modifier: Modifier = Modifier,
    colors: BalanceScaleColors = BalanceScaleDefaults.colors(),
) {
    val target = G.tiltDegrees(incoming, outgoing)
    val animate = rememberAnimationsEnabled()
    // Startet waagrecht und pendelt sich beim ersten Anzeigen ein.
    val tilt = remember { Animatable(if (animate) 0f else target) }
    LaunchedEffect(target, animate) {
        if (animate) {
            tilt.animateTo(target, BalanceScaleSpring)
        } else {
            tilt.snapTo(target)
        }
    }
    val description = stringResource(
        R.string.components_scale_description,
        incoming.abs().format(),
        outgoing.abs().format(),
    )
    BalanceScaleDrawing(
        tilt = { tilt.value },
        fruits = G.fruitScales(incoming, outgoing),
        colors = colors,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    )
}

/** Nur die Zeichnung der Waage; Neigung in Grad und Bewegung bestimmt der Aufrufer („Quitt!“). */
@Composable
internal fun BalanceScaleDrawing(
    tilt: () -> Float,
    fruits: FruitScales,
    colors: BalanceScaleColors,
    modifier: Modifier = Modifier,
) {
    val paths = remember { ScalePaths() }
    Canvas(modifier.aspectRatio(G.WIDTH / G.HEIGHT)) {
        drawScale(tilt(), fruits, paths, colors)
    }
}

/** Feder der Waage. Unter 0,1° ist keine Bewegung mehr zu sehen, dann gilt sie als eingerastet. */
internal val BalanceScaleSpring = spring(dampingRatio = 0.45f, stiffness = 60f, visibilityThreshold = 0.1f)

/** Einmal eingelesene Pfade; beim Zeichnen werden sie nur verschoben und skaliert. */
private class ScalePaths {
    val quince = parse(FruitShapes.QUINCE)
    val plum = parse(FruitShapes.PLUM)
    val furrow = parse(FruitShapes.PLUM_FURROW)
    val leaf = parse(FruitShapes.LEAF)
    val stem = parse(FruitShapes.STEM)
    val pan = parse(FruitShapes.PAN)
    val strings = parse(FruitShapes.PAN_STRINGS)

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}

private fun DrawScope.drawScale(tilt: Float, fruits: FruitScales, paths: ScalePaths, colors: BalanceScaleColors) {
    val ends = G.beamEnds(tilt)
    scale(size.width / G.WIDTH, pivot = Offset.Zero) {
        drawPan(ends.leftX, ends.leftY, fruits.incoming, quince = true, paths, colors)
        drawPan(ends.rightX, ends.rightY, fruits.outgoing, quince = false, paths, colors)
        drawLine(
            color = colors.frame,
            start = Offset(ends.leftX, ends.leftY),
            end = Offset(ends.rightX, ends.rightY),
            strokeWidth = G.BEAM_WIDTH,
            cap = StrokeCap.Round,
        )
        val pivot = Offset(G.PIVOT_X, G.PIVOT_Y)
        drawCircle(colors.frame, radius = G.PIVOT_RADIUS, center = pivot)
        drawCircle(colors.hole, radius = G.PIVOT_HOLE_RADIUS, center = pivot)
    }
}

/** Schale samt Fäden und Frucht, aufgehängt am Balkenende ([x], [y]). */
private fun DrawScope.drawPan(
    x: Float,
    y: Float,
    fruit: Float?,
    quince: Boolean,
    paths: ScalePaths,
    colors: BalanceScaleColors,
) = translate(x, y) {
    drawPath(paths.strings, colors.frame, alpha = G.STRING_ALPHA, style = Stroke(G.STRING_WIDTH))
    if (fruit != null) {
        translate(-FruitShapes.FOOT_X * fruit, G.FRUIT_FOOT - FruitShapes.FOOT_Y * fruit) {
            scale(fruit, pivot = Offset.Zero) { drawFruit(quince, paths, colors) }
        }
    }
    drawPath(paths.pan, colors.frame)
}

private fun DrawScope.drawFruit(quince: Boolean, paths: ScalePaths, colors: BalanceScaleColors) {
    drawPath(paths.stem, colors.stem)
    if (quince) {
        drawPath(paths.quince, colors.quince)
    } else {
        drawPath(paths.plum, colors.plum)
        drawPath(paths.furrow, colors.furrow, alpha = G.FURROW_ALPHA, style = Stroke(G.FURROW_WIDTH))
    }
    drawPath(paths.leaf, colors.leaf)
}

@Preview(widthDp = 352)
@Composable
private fun BalanceScalePreview() {
    QuittTheme(darkTheme = true) {
        BalanceScale(
            incoming = Money.of(187, 70),
            outgoing = Money.of(39, 50),
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
        )
    }
}
