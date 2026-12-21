package com.rpkmanov.framed.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.BodyFont
import com.rpkmanov.framed.ui.theme.Danger
import com.rpkmanov.framed.ui.theme.Faint
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface as SurfaceColor
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import com.rpkmanov.framed.ui.theme.SurfaceHigher

@Composable
fun FramedMark(
    modifier: Modifier = Modifier,
    lineColor: Color = Paper,
    accent: Color = Amber,
    stroke: Dp = 2.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val inset = w * 0.08f
        val arm = w * 0.22f
        val sw = stroke.toPx()
        val left = inset
        val top = inset
        val right = w - inset
        val bottom = h - inset
        fun bracket(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            drawLine(lineColor, Offset(x1, y1), Offset(x2, y2), sw, StrokeCap.Round)
            drawLine(lineColor, Offset(x2, y2), Offset(x3, y3), sw, StrokeCap.Round)
        }
        bracket(left, top + arm, left, top, left + arm, top)
        bracket(right - arm, top, right, top, right, top + arm)
        bracket(right, bottom - arm, right, bottom, right - arm, bottom)
        bracket(left + arm, bottom, left, bottom, left, bottom - arm)
        drawCircle(accent, radius = w * 0.145f, center = Offset(w / 2f, h / 2f), style = androidx.compose.ui.graphics.drawscope.Stroke(sw * 0.85f))
        drawCircle(accent, radius = w * 0.065f, center = Offset(w / 2f, h / 2f))
    }
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber,
                )
                Spacer(Modifier.height(3.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = actions,
        )
    }
}

@Composable
fun BackHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconRoundButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Paper,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = actions,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier,
    )
}

enum class FramedButtonKind { PRIMARY, SECONDARY, GHOST, DANGER }

@Composable
fun FramedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: FramedButtonKind = FramedButtonKind.PRIMARY,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
) {
    val background = when (kind) {
        FramedButtonKind.PRIMARY -> Amber
        FramedButtonKind.SECONDARY -> SurfaceHigh
        FramedButtonKind.GHOST -> Color.Transparent
        FramedButtonKind.DANGER -> Danger.copy(alpha = 0.16f)
    }
    val foreground = when (kind) {
        FramedButtonKind.PRIMARY -> Ink
        FramedButtonKind.SECONDARY -> Paper
        FramedButtonKind.GHOST -> Amber
        FramedButtonKind.DANGER -> Danger
    }
    val border = when (kind) {
        FramedButtonKind.SECONDARY -> BorderStroke(1.dp, Line)
        FramedButtonKind.GHOST -> BorderStroke(1.dp, Amber.copy(alpha = 0.45f))
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height).alpha(if (enabled) 1f else 0.38f),
        shape = RoundedCornerShape(14.dp),
        color = background,
        contentColor = foreground,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = foreground)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun IconRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Paper,
    background: Color = SurfaceColor.copy(alpha = 0.72f),
    size: Dp = 44.dp,
    enabled: Boolean = true,
    borderColor: Color = Color.White.copy(alpha = 0.08f),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

@Composable
fun ChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = if (selected) Amber else SurfaceHigh,
        contentColor = if (selected) Ink else Paper,
        border = if (selected) null else BorderStroke(1.dp, Line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun FramedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Amber else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (selected) Ink else Muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun FramedSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueText: String,
    onReset: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Paper,
                modifier = Modifier.weight(1f),
            )
            if (onReset != null) {
                Text(
                    text = "RESET",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onReset() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Amber,
                activeTrackColor = Amber,
                inactiveTrackColor = SurfaceHigher,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun FramedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Ink,
            checkedTrackColor = Amber,
            checkedBorderColor = Amber,
            uncheckedThumbColor = Muted,
            uncheckedTrackColor = SurfaceHigh,
            uncheckedBorderColor = Line,
        ),
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        titleContentColor = Paper,
        textContentColor = Muted,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = Paper)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = Muted)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) Danger else Amber,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissLabel, color = Muted, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
fun LoadingView(label: String = "Loading", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Amber, strokeWidth = 2.dp, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun InfoPill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Ink.copy(alpha = 0.66f),
    color: Color = Paper,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = BodyFont),
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

val Hairline = Color(0xFF23272D)
val MutedFaint = Faint
