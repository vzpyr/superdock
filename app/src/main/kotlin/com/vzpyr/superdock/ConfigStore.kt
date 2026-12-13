package com.vzpyr.superdock

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONArray
import org.json.JSONObject

class ConfigStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("searchbox", Context.MODE_PRIVATE)
    private val defaults = Config(hint = appContext.getString(R.string.placeholder_search))

    fun load(): Config {
        val raw = prefs.getString(KEY_CONFIG, null) ?: return defaults
        return runCatching { JSONObject(raw).toConfig() }.getOrDefault(defaults)
    }

    fun save(config: Config) {
        prefs.edit().putString(KEY_CONFIG, config.toJson().toString()).apply()
    }

    fun observe(): Flow<Config> = callbackFlow {
        trySend(load())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_CONFIG) {
                trySend(load())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    private companion object {
        const val KEY_CONFIG = "config"
    }
}

private fun Config.toJson(): JSONObject = JSONObject()
    .put("colors", colors.toJson())
    .put("hint", hint)
    .put("hintColor", hintColor.toJson())
    .put("uniformPaddings", uniformPaddings)
    .put("width", width.toJson())
    .put("height", height.toJson())
    .put("radius", radius)
    .put("left", left.toJson())
    .put("right", right.toJson())
    .put("center", center.toJson())

private fun Dimension.toJson(): JSONObject = JSONObject()
    .put("mode", mode.name)
    .put("dp", dp)

private fun List<Slot>.toJson(): JSONArray = JSONArray().apply {
    forEach { put(it.toJson()) }
}

private fun Slot.toJson(): JSONObject = JSONObject()
    .put("icon", icon.name)
    .put("target", target)
    .put("colors", colors.toJson())

private fun ColorSelection.toJson(): JSONObject = JSONObject()
    .put("mode", mode.name)
    .put("palette", paletteKey.name)
    .put("custom", custom)
    .put("alpha", alpha)

private fun JSONObject.toConfig(): Config = Config(
    colors = optJSONObject("colors")?.toColorSelection() ?: ColorSelection(),
    hint = optString("hint"),
    hintColor = optJSONObject("hintColor")
        ?.toColorSelection(PaletteKey.OnSurfaceVariant)
        ?: HintColor,
    uniformPaddings = optBoolean("uniformPaddings", true),
    width = optJSONObject("width")?.toDimension(
        fallbackDp = DEFAULT_WIDTH_DP,
        min = MIN_WIDTH_DP,
        max = MAX_WIDTH_DP,
    ) ?: Dimension(dp = DEFAULT_WIDTH_DP),
    height = optJSONObject("height")?.toDimension(
        fallbackDp = DEFAULT_HEIGHT_DP,
        min = MIN_HEIGHT_DP,
        max = MAX_HEIGHT_DP,
    ) ?: Dimension(dp = DEFAULT_HEIGHT_DP),
    radius = optInt("radius", 0).coerceIn(0, MAX_RADIUS_DP),
    left = optJSONArray("left").toSlots(),
    right = optJSONArray("right").toSlots(),
    center = optJSONObject("center")?.toSlot() ?: Slot(),
)

private fun JSONObject.toDimension(fallbackDp: Int, min: Int, max: Int): Dimension = Dimension(
    mode = enum("mode", DimensionMode.Auto),
    dp = optInt("dp", fallbackDp).coerceIn(min, max),
)

private fun JSONArray?.toSlots(): List<Slot> =
    if (this == null) {
        emptyList()
    } else {
        (0 until length()).mapNotNull { index -> optJSONObject(index)?.toSlot() }
    }

private fun JSONObject.toSlot(): Slot = Slot(
    icon = enum("icon", IconKey.Search),
    target = optString("target").takeIf { it.isNotEmpty() },
    colors = optJSONObject("colors")?.toColorSelection(PaletteKey.OnSurface)
        ?: Slot().colors,
)

private fun JSONObject.toColorSelection(
    fallback: PaletteKey = PaletteKey.SurfaceContainerHigh,
): ColorSelection = ColorSelection(
    mode = enum("mode", ColorMode.MaterialYou),
    paletteKey = enum("palette", fallback),
    custom = optInt("custom", ColorSelection().custom),
    alpha = optInt("alpha", ColorSelection().alpha),
)

private inline fun <reified T : Enum<T>> JSONObject.enum(name: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == optString(name) } ?: fallback
