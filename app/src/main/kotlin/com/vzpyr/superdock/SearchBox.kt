package com.vzpyr.superdock

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class SearchBox : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = ConfigStore(context)
        val initial = store.load()

        provideContent {
            val config by remember { store.observe() }.collectAsState(initial = initial)
            val tick by refreshTick.collectAsState()
            val scheme = remember(tick) { colorScheme(context, context.isNight()) }
            val background = ColorProvider(config.colors.color(scheme))
            val hint = ColorProvider(config.hintColor.color(scheme))
            val size = LocalSize.current
            val barWidth = config.width.takeIf { it.mode == DimensionMode.Custom }?.dp?.let { w ->
                if (size.width > 40.dp) minOf(w.dp, size.width) else w.dp
            }
            val barHeight = config.height.takeIf { it.mode == DimensionMode.Custom }?.dp?.let { h ->
                if (size.height > 40.dp) minOf(h.dp, size.height) else h.dp
            }
            val slotWidth = if (barHeight != null && barHeight < 48.dp) barHeight else 48.dp

            var barModifier = GlanceModifier
                .let { mod -> barWidth?.let { mod.width(it) } ?: mod.fillMaxWidth() }
                .let { mod -> barHeight?.let { mod.height(it) } ?: mod.fillMaxHeight() }
            if (config.radius > 0) {
                barModifier = barModifier.cornerRadius(config.radius.dp)
            }
            barModifier = barModifier
                .background(background)
                .padding(horizontal = 8.dp)

            GlanceTheme(
                colors = remember(tick) {
                    ColorProviders(
                        colorScheme(context, false),
                        colorScheme(context, true),
                    )
                },
            ) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = barModifier,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        config.left.forEach { SlotView(it, slotWidth, scheme) }
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .clickable(config.center.action(context)),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = config.hint,
                                modifier = if (config.uniformPaddings) {
                                    GlanceModifier.padding(start = 8.dp)
                                } else {
                                    GlanceModifier
                                },
                                style = TextStyle(color = hint),
                                maxLines = 1,
                            )
                        }
                        config.right.forEach { SlotView(it, slotWidth, scheme) }
                    }
                }
            }
        }
    }

    companion object {
        private val refreshTick = MutableStateFlow(0L)

        suspend fun refreshAll(context: Context) {
            refreshTick.value += 1
            SearchBox().updateAll(context)
        }
    }
}

@Composable
private fun RowScope.SlotView(slot: Slot, width: Dp, scheme: ColorScheme) {
    val context = LocalContext.current

    Row(
        modifier = GlanceModifier
            .width(width)
            .fillMaxHeight()
            .clickable(slot.action(context)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(slot.icon.drawable),
            contentDescription = context.getString(slot.icon.label),
            modifier = GlanceModifier.size(24.dp),
            colorFilter = ColorFilter.tint(ColorProvider(slot.colors.color(scheme))),
        )
    }
}

private fun Slot.action(context: Context): Action {
    val intent = target?.toComponentName()?.let { Intent().setComponent(it) }
        ?: context.launchIntent()
    return actionStartActivity(intent)
}

private fun Context.launchIntent(): Intent =
    packageManager.getLaunchIntentForPackage(packageName)
        ?: Intent().setComponent(ComponentName(this, MainActivity::class.java))

class SearchBoxReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SearchBox()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    SearchBox.refreshAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
