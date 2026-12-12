package com.mipresion.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mipresion.app.domain.model.BloodPressureCategory
import com.mipresion.app.ui.theme.StatusGreenBg
import com.mipresion.app.ui.theme.StatusGreenDot
import com.mipresion.app.ui.theme.StatusGreenFg
import com.mipresion.app.ui.theme.StatusOrangeBg
import com.mipresion.app.ui.theme.StatusOrangeDot
import com.mipresion.app.ui.theme.StatusOrangeFg
import com.mipresion.app.ui.theme.StatusRedBg
import com.mipresion.app.ui.theme.StatusRedDot
import com.mipresion.app.ui.theme.StatusRedFg

data class CategoryVisuals(
    val bgColor: Color,
    val fgColor: Color,
    val dotColor: Color,
    val icon: ImageVector
)

fun BloodPressureCategory.visuals(): CategoryVisuals = when (this) {
    BloodPressureCategory.NORMAL -> CategoryVisuals(
        bgColor = StatusGreenBg,
        fgColor = StatusGreenFg,
        dotColor = StatusGreenDot,
        icon = Icons.Rounded.CheckCircle
    )
    BloodPressureCategory.HIGH -> CategoryVisuals(
        bgColor = StatusOrangeBg,
        fgColor = StatusOrangeFg,
        dotColor = StatusOrangeDot,
        icon = Icons.Rounded.Warning
    )
    BloodPressureCategory.DANGER -> CategoryVisuals(
        bgColor = StatusRedBg,
        fgColor = StatusRedFg,
        dotColor = StatusRedDot,
        icon = Icons.Rounded.Error
    )
}

@Composable
fun StatusBadge(
    category: BloodPressureCategory,
    modifier: Modifier = Modifier,
    useShortLabel: Boolean = true
) {
    val visuals = category.visuals()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(visuals.bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = visuals.icon,
            contentDescription = category.label,
            tint = visuals.fgColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = if (useShortLabel) category.shortLabel else category.label,
            style = MaterialTheme.typography.labelLarge,
            color = visuals.fgColor
        )
    }
}
