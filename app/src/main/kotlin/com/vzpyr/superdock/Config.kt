package com.vzpyr.superdock

import android.content.ComponentName

enum class IconKey(val drawable: Int, val label: Int) {
    Search(R.drawable.ic_search, R.string.icon_search),
    Mic(R.drawable.ic_mic, R.string.icon_mic),
    Globe(R.drawable.ic_globe, R.string.icon_globe),
    Camera(R.drawable.ic_camera, R.string.icon_camera),
    Settings(R.drawable.ic_settings, R.string.icon_settings),
    Apps(R.drawable.ic_apps, R.string.icon_apps),
}

enum class Side { Left, Center, Right }

enum class ColorMode { MaterialYou, Custom }

enum class DimensionMode { Auto, Custom }

const val MIN_WIDTH_DP = 120
const val MAX_WIDTH_DP = 480
const val DEFAULT_WIDTH_DP = 320

const val MIN_HEIGHT_DP = 32
const val MAX_HEIGHT_DP = 96
const val DEFAULT_HEIGHT_DP = 56

const val MAX_RADIUS_DP = 48

data class Dimension(
    val mode: DimensionMode = DimensionMode.Auto,
    val dp: Int = DEFAULT_HEIGHT_DP,
)

data class ColorSelection(
    val mode: ColorMode = ColorMode.MaterialYou,
    val paletteKey: PaletteKey = PaletteKey.SurfaceContainerHigh,
    val custom: Int = 0xFFFFFFFF.toInt(),
    val alpha: Int = 255,
)

val HintColor = ColorSelection(paletteKey = PaletteKey.OnSurfaceVariant)

data class Slot(
    val icon: IconKey = IconKey.Search,
    val target: String? = null,
    val colors: ColorSelection = ColorSelection(paletteKey = PaletteKey.OnSurface),
)

data class Config(
    val colors: ColorSelection = ColorSelection(),
    val hint: String = "",
    val hintColor: ColorSelection = HintColor,
    val uniformPaddings: Boolean = true,
    val width: Dimension = Dimension(dp = DEFAULT_WIDTH_DP),
    val height: Dimension = Dimension(dp = DEFAULT_HEIGHT_DP),
    val radius: Int = 0,
    val left: List<Slot> = emptyList(),
    val right: List<Slot> = emptyList(),
    val center: Slot = Slot(),
)

data class SlotTarget(val side: Side, val index: Int) {
    fun bind(config: Config, component: ComponentName): Config =
        config.updateSlot(side, index) { it.copy(target = component.flattenToString()) }
}

fun Config.slots(side: Side): List<Slot> = when (side) {
    Side.Left -> left
    Side.Right -> right
    Side.Center -> listOf(center)
}

fun Config.withSlots(side: Side, slots: List<Slot>): Config = when (side) {
    Side.Left -> copy(left = slots)
    Side.Right -> copy(right = slots)
    Side.Center -> slots.firstOrNull()?.let { copy(center = it) } ?: this
}

fun Config.updateSlot(side: Side, index: Int, transform: (Slot) -> Slot): Config =
    withSlots(
        side,
        slots(side).mapIndexed { i, slot ->
            if (i == index) transform(slot) else slot
        },
    )

fun String.toComponentName(): ComponentName? =
    runCatching { ComponentName.unflattenFromString(this) }.getOrNull()
