package com.vzpyr.superdock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SizeControls(
    config: Config,
    onChange: (Config) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WidgetPreview(config = config)
        DimensionControl(
            label = stringResource(R.string.label_width),
            dimension = config.width,
            range = MIN_WIDTH_DP..MAX_WIDTH_DP,
            onChange = { onChange(config.copy(width = it)) },
        )
        DimensionControl(
            label = stringResource(R.string.label_height),
            dimension = config.height,
            range = MIN_HEIGHT_DP..MAX_HEIGHT_DP,
            onChange = { onChange(config.copy(height = it)) },
        )
        RadiusControl(
            radius = config.radius,
            onChange = { onChange(config.copy(radius = it)) },
        )
    }
}

@Composable
private fun WidgetPreview(config: Config) {
    val scheme = MaterialTheme.colorScheme
    val previewHeight = 104.dp
    val slotWidth = if (config.height.mode == DimensionMode.Custom && config.height.dp < 48) {
        config.height.dp.dp
    } else {
        48.dp
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(previewHeight)
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, scheme.outlineVariant, MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center,
    ) {
        val widthModifier = when (config.width.mode) {
            DimensionMode.Auto -> Modifier.fillMaxWidth()
            DimensionMode.Custom -> Modifier.width(config.width.dp.dp.coerceAtMost(maxWidth))
        }
        val heightModifier = when (config.height.mode) {
            DimensionMode.Auto -> Modifier.fillMaxHeight()
            DimensionMode.Custom -> Modifier.height(config.height.dp.dp.coerceAtMost(previewHeight))
        }

        Row(
            modifier = widthModifier
                .then(heightModifier)
                .clip(RoundedCornerShape(config.radius.dp))
                .background(config.colors.color(scheme))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            config.left.forEach { PreviewSlot(it, slotWidth, scheme) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = config.hint,
                    color = config.hintColor.color(scheme),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (config.uniformPaddings) {
                        Modifier.padding(start = 8.dp)
                    } else {
                        Modifier
                    },
                )
            }
            config.right.forEach { PreviewSlot(it, slotWidth, scheme) }
        }
    }
}

@Composable
private fun PreviewSlot(slot: Slot, width: Dp, scheme: ColorScheme) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(slot.icon.drawable),
            contentDescription = null,
            tint = slot.colors.color(scheme),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun DimensionControl(
    label: String,
    dimension: Dimension,
    range: IntRange,
    onChange: (Dimension) -> Unit,
) {
    val valueLabel = when (dimension.mode) {
        DimensionMode.Auto -> stringResource(R.string.size_auto)
        DimensionMode.Custom -> stringResource(R.string.size_dp, dimension.dp)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ControlHeader(label = label, value = valueLabel)
        DimensionModeRow(
            mode = dimension.mode,
            onChange = { onChange(dimension.copy(mode = it)) },
        )
        if (dimension.mode == DimensionMode.Custom) {
            DpSlider(
                value = dimension.dp,
                range = range,
                onChange = { onChange(dimension.copy(dp = it)) },
            )
        }
    }
}

@Composable
private fun RadiusControl(radius: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ControlHeader(
            label = stringResource(R.string.label_corner_radius),
            value = stringResource(R.string.size_dp, radius),
        )
        DpSlider(
            value = radius,
            range = 0..MAX_RADIUS_DP,
            onChange = onChange,
        )
    }
}

@Composable
private fun ControlHeader(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DimensionModeRow(
    mode: DimensionMode,
    onChange: (DimensionMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        DimensionMode.Auto to stringResource(R.string.size_auto),
        DimensionMode.Custom to stringResource(R.string.size_custom),
    )

    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = mode == value,
                onClick = { onChange(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun DpSlider(
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    Slider(
        value = value.toFloat(),
        onValueChange = { raw ->
            val next = raw.roundToInt().coerceIn(range.first, range.last)
            if (next != value) {
                onChange(next)
            }
        },
        valueRange = range.first.toFloat()..range.last.toFloat(),
    )
}
