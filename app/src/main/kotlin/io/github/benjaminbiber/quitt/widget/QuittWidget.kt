package io.github.benjaminbiber.quitt.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Gesamtsaldo und die größten offenen Posten auf dem Startbildschirm (FR-53). */
class QuittWidget internal constructor(private val states: (Context) -> Flow<WidgetState>) : GlanceAppWidget() {
    constructor() : this({ context ->
        EntryPointAccessors.fromApplication(context, Dependencies::class.java).widgetStateSource().states
    })

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun widgetStateSource(): WidgetStateSource
    }

    override val sizeMode = SizeMode.Responsive(SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val flow = states(context)
        val initial = flow.first()
        provideContent {
            // Läuft die Sitzung noch, ruft Glance provideGlance nicht erneut auf: Der Stand muss mitfließen.
            val state by flow.collectAsState(initial)
            QuittWidgetContent(state)
        }
    }

    companion object {
        // Der Startbildschirm nimmt die größte, die hineinpasst. Je feiner die Stufen, desto weniger bleibt leer.
        // 2×2 und 4×2, jeweils im Querformat (niedrig) und im Hochformat.
        internal val SMALL_LOW = DpSize(110.dp, 110.dp)
        internal val SMALL = DpSize(130.dp, 170.dp)
        internal val WIDE_LOW = DpSize(250.dp, 110.dp)
        internal val WIDE = DpSize(250.dp, 170.dp)

        // Übliche Handys geben einem 3×2 rund 266×224 dp und einem 4×2 rund 360×224 dp.
        internal val WIDE_TALL = DpSize(250.dp, 220.dp)
        internal val ROOMY = DpSize(330.dp, 220.dp)
        internal val ROOMY_TALL = DpSize(330.dp, 280.dp)
        internal val SIZES = setOf(SMALL_LOW, SMALL, WIDE_LOW, WIDE, WIDE_TALL, ROOMY, ROOMY_TALL)
    }
}
