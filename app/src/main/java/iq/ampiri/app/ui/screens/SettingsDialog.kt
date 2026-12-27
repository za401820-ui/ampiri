package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.ConfirmDeleteDialog
import iq.ampiri.app.ui.theme.AmpiriColors

@Composable
fun SettingsDialog(
    settings: AppSettings,
    unsyncedCount: Int,
    onSaveSettings: (AppSettings) -> Unit,
    onResetDemoData: () -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var genName by remember { mutableStateOf(settings.generatorName) }
    var ownerPhone by remember { mutableStateOf(settings.ownerPhone) }
    var stdPrice by remember { mutableStateOf(settings.standardPricePerAmp.toString()) }
    var goldPrice by remember { mutableStateOf(settings.goldPricePerAmp.toString()) }
    var currency by remember { mutableStateOf(settings.currencyLabel) }
    var enablePin by remember { mutableStateOf(settings.hasPin) }
    var pinCode by remember { mutableStateOf(settings.pinCode) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmResetDemo by remember { mutableStateOf(false) }

    if (confirmClear) {
        ConfirmDeleteDialog(
            title = "مسح جميع البيانات",
            message = "سيتم حذف جميع المشتركين والدفعات والمصاريف والأعطال نهائياً من الجهاز. هل أنت متأكد؟",
            confirmText = "نعم، امسح الكل",
            onConfirm = {
                confirmClear = false
                onClearAllData()
                onDismiss()
            },
            onDismiss = { confirmClear = false }
        )
    }

    if (confirmResetDemo) {
        ConfirmDeleteDialog(
            title = "إعادة البيانات التجريبية",
            message = "سيتم استبدال البيانات الحالية ببيانات تجريبية لتجربة التطبيق.",
            confirmText = "استبدال",
            onConfirm = {
                confirmResetDemo = false
                onResetDemoData()
                onDismiss()
            },
            onDismiss = { confirmResetDemo = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إعدادات أمبيري", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                // Offline status banner
                Surface(
                    color = AmpiriColors.NavyDeep,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = AmpiriColors.ElectricYellow)
                        Column {
                            Text("وضع العمل بدون إنترنت", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "محفوظ محلياً على الجهاز • $unsyncedCount سجل جاهز للمزامنة مستقبلاً",
                                color = AmpiriColors.TextOnNavyMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = genName,
                    onValueChange = { genName = it; errorMsg = null },
                    label = { Text("اسم المولدة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = ownerPhone,
                    onValueChange = { ownerPhone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("رقم هاتف صاحب المولدة (للوصولات)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = stdPrice,
                        onValueChange = { stdPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("سعر الأمبير (عادي)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goldPrice,
                        onValueChange = { goldPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("سعر الأمبير (ذهبي)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = { Text("العملة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = AmpiriColors.DividerLight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AmpiriColors.NavyDeep, modifier = Modifier.size(18.dp))
                        Text("قفل التطبيق برمز PIN", fontWeight = FontWeight.Bold, color = AmpiriColors.NavyDeep)
                    }
                    Switch(
                        checked = enablePin,
                        onCheckedChange = {
                            enablePin = it
                            if (!it) pinCode = ""
                            errorMsg = null
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AmpiriColors.NavyDeep,
                            checkedTrackColor = AmpiriColors.ElectricYellow
                        )
                    )
                }

                if (enablePin) {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 4) pinCode = it.filter { c -> c.isDigit() }; errorMsg = null },
                        label = { Text("رمز PIN (4 أرقام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                }

                BigYellowButton(
                    text = "حفظ الإعدادات",
                    icon = Icons.Default.Save,
                    onClick = {
                        if (enablePin && pinCode.length != 4) {
                            errorMsg = "يرجى إدخال رمز PIN من 4 أرقام أو إلغاء التفعيل"
                            return@BigYellowButton
                        }
                        onSaveSettings(
                            settings.copy(
                                generatorName = genName.trim().ifEmpty { "مولدة أمبيري الأهلية" },
                                ownerPhone = ownerPhone.trim(),
                                standardPricePerAmp = stdPrice.toLongOrNull()?.coerceAtLeast(500L) ?: 10_000L,
                                goldPricePerAmp = goldPrice.toLongOrNull()?.coerceAtLeast(500L) ?: 15_000L,
                                currencyLabel = currency.trim().ifEmpty { "د.ع" },
                                pinCode = if (enablePin) pinCode else "",
                                setupCompleted = true
                            )
                        )
                        onDismiss()
                    }
                )

                HorizontalDivider(color = AmpiriColors.DividerLight)

                Text("إدارة البيانات", style = MaterialTheme.typography.labelLarge, color = AmpiriColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { confirmResetDemo = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بيانات تجريبية", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmpiriColors.StatusUnpaid.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = AmpiriColors.StatusUnpaid, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح الكل", color = AmpiriColors.StatusUnpaid, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "أمبيري • الإصدار 1.0 (نسخة صاحب المولدة - عربي RTL)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmpiriColors.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
