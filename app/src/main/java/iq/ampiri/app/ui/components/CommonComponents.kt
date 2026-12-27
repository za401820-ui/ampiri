package iq.ampiri.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.theme.AmpiriColors

@Composable
fun AmpiriLogo(
    size: Dp = 64.dp,
    showGlowRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) / 2f

            // Navy badge base
            drawCircle(color = AmpiriColors.NavyCard, radius = r)
            if (showGlowRing) {
                drawCircle(
                    color = AmpiriColors.ElectricYellow.copy(alpha = 0.22f),
                    radius = r * 0.90f,
                    style = Stroke(width = r * 0.07f)
                )
            }
            drawCircle(
                color = AmpiriColors.NavyElevated,
                radius = r * 0.72f
            )

            // Stylized plug prongs at top
            val prongW = w * 0.08f
            val prongH = h * 0.14f
            drawRoundRect(
                color = AmpiriColors.ElectricYellow.copy(alpha = 0.75f),
                topLeft = Offset(cx - w * 0.15f, h * 0.18f),
                size = Size(prongW, prongH),
                cornerRadius = CornerRadius(prongW / 2f, prongW / 2f)
            )
            drawRoundRect(
                color = AmpiriColors.ElectricYellow.copy(alpha = 0.75f),
                topLeft = Offset(cx + w * 0.07f, h * 0.18f),
                size = Size(prongW, prongH),
                cornerRadius = CornerRadius(prongW / 2f, prongW / 2f)
            )

            // Plug body silhouette
            drawRoundRect(
                color = AmpiriColors.ElectricYellow.copy(alpha = 0.18f),
                topLeft = Offset(cx - w * 0.24f, h * 0.30f),
                size = Size(w * 0.48f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )

            // Center electric lightning bolt
            val bolt = Path().apply {
                moveTo(w * 0.56f, h * 0.26f)
                lineTo(w * 0.31f, h * 0.57f)
                lineTo(w * 0.49f, h * 0.57f)
                lineTo(w * 0.43f, h * 0.84f)
                lineTo(w * 0.70f, h * 0.48f)
                lineTo(w * 0.52f, h * 0.48f)
                close()
            }
            drawPath(path = bolt, color = AmpiriColors.ElectricYellow)

            // Highlight facet
            val highlight = Path().apply {
                moveTo(w * 0.56f, h * 0.26f)
                lineTo(w * 0.44f, h * 0.50f)
                lineTo(w * 0.53f, h * 0.50f)
                lineTo(w * 0.49f, h * 0.67f)
                lineTo(w * 0.64f, h * 0.48f)
                lineTo(w * 0.52f, h * 0.48f)
                close()
            }
            drawPath(path = highlight, color = Color(0xFFFFF59D))
        }
    }
}

@Composable
fun MonthSwitcherPill(
    monthKey: YearMonthKey,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bg = if (darkSurface) AmpiriColors.NavyCard else AmpiriColors.CardWhite
    val borderCol = if (darkSurface) Color.White.copy(alpha = 0.12f) else AmpiriColors.BorderLight
    val textCol = if (darkSurface) Color.White else AmpiriColors.NavyDeep
    val iconTint = if (darkSurface) AmpiriColors.ElectricYellow else AmpiriColors.NavyDeep

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "الشهر السابق",
                tint = iconTint
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = AmpiriColors.ElectricYellow,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = monthKey.shortLabelAr(),
                style = MaterialTheme.typography.titleMedium,
                color = textCol,
                maxLines = 1
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "الشهر التالي",
                tint = iconTint
            )
        }
    }
}

@Composable
fun StatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> AmpiriColors.StatusPaidBg to AmpiriColors.StatusPaid
        PaymentStatus.PARTIAL -> AmpiriColors.StatusPartialBg to AmpiriColors.StatusPartial
        PaymentStatus.UNPAID -> AmpiriColors.StatusUnpaidBg to AmpiriColors.StatusUnpaid
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = status.labelAr,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PillTag(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun BigYellowButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AmpiriColors.ElectricYellow,
            contentColor = AmpiriColors.NavyDeep,
            disabledContainerColor = AmpiriColors.ElectricYellow.copy(alpha = 0.45f),
            disabledContentColor = AmpiriColors.NavyDeep.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BigNavyButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AmpiriColors.NavyDeep,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier.height(50.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AmpiriColors.ElectricYellow,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (highlighted) AmpiriColors.ElectricYellow else AmpiriColors.CardWhite
    val iconBg = if (highlighted) AmpiriColors.NavyDeep else AmpiriColors.NavyDeep.copy(alpha = 0.08f)
    val iconTint = if (highlighted) AmpiriColors.ElectricYellow else AmpiriColors.NavyDeep
    val titleColor = AmpiriColors.NavyDeep
    val subtitleColor = if (highlighted) AmpiriColors.NavyDeep.copy(alpha = 0.78f) else AmpiriColors.TextSecondary
    val border = if (highlighted) null else BorderStroke(1.dp, AmpiriColors.BorderLight)

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = border,
        shadowElevation = if (highlighted) 3.dp else 0.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = titleColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = AmpiriColors.NavyDeep
        )
        if (actionText != null && onActionClick != null) {
            TextButton(onClick = onActionClick, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmpiriColors.NavyElevated
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AmpiriColors.NavyDeep.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AmpiriColors.NavyDeep,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AmpiriColors.NavyDeep,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AmpiriColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                BigYellowButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmText: String = "حذف",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, fontWeight = FontWeight.Bold, color = AmpiriColors.NavyDeep) },
        text = { Text(message, color = AmpiriColors.TextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmpiriColors.StatusUnpaid,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = AmpiriColors.TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
