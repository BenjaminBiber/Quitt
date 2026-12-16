package io.github.benjaminbiber.quitt.feature.settle

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.feature.person.firstName
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleDefaults
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleDrawing
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleGeometry
import io.github.benjaminbiber.quitt.ui.components.BalanceScaleSpring
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.rememberAnimationsEnabled
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

/**
 * Der große Moment: Die gelbe Fläche wächst aus [origin] (Mitte des Knopfs) über den Bildschirm, dann
 * schwingt die Waage aus der Neigung des alten Saldos [balance] ins Lot und rastet mit einem Vibrieren ein.
 * Ohne Animationen steht sofort das Ende da. [onCovered] meldet, dass die Fläche alles verdeckt.
 */
@Composable
internal fun QuittCelebration(
    name: String,
    balance: Money,
    origin: Offset?,
    onCovered: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = rememberAnimationsEnabled()
    // Nach einer Drehung des Geräts läuft der Moment nicht noch einmal ab.
    var played by rememberSaveable { mutableStateOf(false) }
    val atEnd = remember { played || !animate }
    val reveal = remember { Animatable(if (atEnd) 1f else 0f) }
    val tilt = remember { Animatable(if (atEnd) 0f else oldTilt(balance)) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (!atEnd) reveal.animateTo(1f, tween(REVEAL_MILLIS))
        onCovered()
        if (!atEnd) tilt.animateTo(0f, BalanceScaleSpring)
        if (!played) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            played = true
        }
    }
    DarkSystemBarIcons()
    val title = stringResource(R.string.settle_done)
    Column(
        modifier = modifier
            .fillMaxSize()
            .revealFrom(origin) { reveal.value }
            .background(MaterialTheme.balanceColors.incoming)
            .semantics { paneTitle = title }
            .safeDrawingPadding(),
    ) {
        Message(title, firstName(name), balance.abs(), tilt = { tilt.value }, Modifier.weight(1f))
        QuittButton(
            text = stringResource(R.string.settle_done_button),
            onClick = onDone,
            style = QuittButtonStyle.OnIncoming,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                .fillMaxWidth()
                .heightIn(min = 58.dp),
        )
    }
}

@Composable
private fun Message(title: String, name: String, paid: Money, tilt: () -> Float, modifier: Modifier) {
    val ink = MaterialTheme.balanceColors.onIncoming
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(104.dp))
        // Schmuck: Was die Waage zeigt, sagt der Text darunter.
        BalanceScaleDrawing(
            tilt = tilt,
            fruits = BalanceScaleGeometry.FruitScales(incoming = FRUIT_SCALE, outgoing = FRUIT_SCALE),
            colors = BalanceScaleDefaults.onIncomingColors(),
            modifier = Modifier.padding(horizontal = 20.dp).widthIn(max = 352.dp).fillMaxWidth(),
        )
        Spacer(Modifier.height(26.dp))
        BasicText(
            text = title,
            style = MaterialTheme.typography.displayLarge.copy(
                color = ink,
                textAlign = TextAlign.Center,
                lineHeight = 1.08.em,
                letterSpacing = (-0.01).em,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 104.sp, stepSize = 1.sp),
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().semantics { heading() },
        )
        Text(
            text = stringResource(R.string.settle_done_text, name, paid.format()),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 27.sp),
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 10.dp, bottom = 16.dp),
        )
    }
}

/** Zeichnet nur den Kreis um [origin]; bei 1 reicht er bis in die fernste Ecke. Ohne [origin] von unten Mitte. */
private fun Modifier.revealFrom(origin: Offset?, progress: () -> Float): Modifier = drawWithContent {
    val part = progress()
    if (part >= 1f) {
        drawContent()
    } else {
        val center = origin ?: Offset(size.width / 2, size.height)
        val circle = Path().apply { addOval(Rect(center, farthestCorner(center, size) * part)) }
        clipPath(circle) { this@drawWithContent.drawContent() }
    }
}

private fun farthestCorner(from: Offset, size: Size): Float = listOf(
    Offset.Zero,
    Offset(size.width, 0f),
    Offset(0f, size.height),
    Offset(size.width, size.height),
).maxOf { (it - from).getDistance() }

/** Neigung, in der die Waage mit nur diesem Saldo stand. */
private fun oldTilt(balance: Money): Float = if (balance.isPositive) {
    BalanceScaleGeometry.tiltDegrees(incoming = balance, outgoing = Money.ZERO)
} else {
    BalanceScaleGeometry.tiltDegrees(incoming = Money.ZERO, outgoing = balance)
}

/** Dunkle Schrift und Symbole in Status- und Navigationsleiste, solange die gelbe Fläche steht. */
@Composable
private fun DarkSystemBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val status = bars.isAppearanceLightStatusBars
        val navigation = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = true
        bars.isAppearanceLightNavigationBars = true
        onDispose {
            bars.isAppearanceLightStatusBars = status
            bars.isAppearanceLightNavigationBars = navigation
        }
    }
}

private const val REVEAL_MILLIS = 350

/** Beide Früchte gleich groß, wie in der Bildvorlage. */
private const val FRUIT_SCALE = 1.05f

@Preview(widthDp = 392, heightDp = 844)
@Composable
private fun QuittCelebrationPreview() {
    QuittTheme(darkTheme = true) {
        QuittCelebration("Lena Maurer", Money.of(96, 40), origin = null, onCovered = {}, onDone = {})
    }
}
