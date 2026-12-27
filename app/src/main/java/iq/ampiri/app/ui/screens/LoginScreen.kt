package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.ui.components.AmpiriLogo
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.theme.AmpiriColors

@Composable
fun LoginScreen(
    settings: AppSettings,
    onCompleteSetup: (generatorName: String, ownerPhone: String, pinCode: String) -> Unit,
    onUnlockSuccess: () -> Unit
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(AmpiriColors.NavyDark, AmpiriColors.NavyDeep, Color(0xFF10284E))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
    ) {
        when {
            !settings.setupCompleted -> FirstTimeSetupContent(
                initialName = settings.generatorName,
                onStart = onCompleteSetup
            )
            settings.hasPin -> PinUnlockContent(
                settings = settings,
                onSuccess = onUnlockSuccess
            )
            else -> QuickWelcomeContent(
                settings = settings,
                onEnter = onUnlockSuccess
            )
        }
    }
}

@Composable
private fun FirstTimeSetupContent(
    initialName: String,
    onStart: (generatorName: String, ownerPhone: String, pinCode: String) -> Unit
) {
    var genName by remember { mutableStateOf(initialName) }
    var ownerPhone by remember { mutableStateOf("") }
    var enablePin by remember { mutableStateOf(false) }
    var pinCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        AmpiriLogo(size = 104.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "أمبيري",
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AmpiriColors.ElectricYellow
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "إدارة اشتراكات المولدة الأهلية بكل سهولة",
            style = MaterialTheme.typography.bodyLarge,
            color = AmpiriColors.TextOnNavyMuted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        // Offline-ready pill
        Surface(
            color = Color.White.copy(alpha = 0.08f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, AmpiriColors.ElectricYellow.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = AmpiriColors.ElectricYellow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "يعمل بدون إنترنت • جاهز للمزامنة لاحقاً",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            color = AmpiriColors.NavyCard.copy(alpha = 0.92f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إعداد مولدتك (نسخة صاحب المولدة)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmpiriColors.ElectricYellow,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = AmpiriColors.ElectricYellow,
                    unfocusedLabelColor = AmpiriColors.TextOnNavyMuted,
                    cursorColor = AmpiriColors.ElectricYellow
                )

                OutlinedTextField(
                    value = genName,
                    onValueChange = { genName = it; errorMsg = null },
                    label = { Text("اسم المولدة") },
                    placeholder = { Text("مثال: مولدة النور الأهلية", color = Color.White.copy(alpha = 0.4f)) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = ownerPhone,
                    onValueChange = { ownerPhone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("رقم هاتفك (يظهر في الوصولات - اختياري)") },
                    placeholder = { Text("07701234567", color = Color.White.copy(alpha = 0.4f)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AmpiriColors.ElectricYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "حماية التطبيق برمز PIN",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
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
                        label = { Text("رمز دخول من 4 أرقام") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = Color(0xFFFF8A80),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(Modifier.height(4.dp))

                BigYellowButton(
                    text = "ابدأ إدارة مولدتك",
                    icon = Icons.Default.ElectricBolt,
                    onClick = {
                        if (genName.trim().isEmpty()) {
                            errorMsg = "يرجى إدخال اسم المولدة"
                            return@BigYellowButton
                        }
                        if (enablePin && pinCode.length != 4) {
                            errorMsg = "يرجى إدخال رمز PIN مكون من 4 أرقام"
                            return@BigYellowButton
                        }
                        onStart(genName.trim(), ownerPhone.trim(), if (enablePin) pinCode else "")
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "تم تضمين بيانات تجريبية لتسهيل تجربة التطبيق فوراً\nويمكنك مسحها من الإعدادات في أي وقت.",
            style = MaterialTheme.typography.labelSmall,
            color = AmpiriColors.TextOnNavyMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickWelcomeContent(
    settings: AppSettings,
    onEnter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AmpiriLogo(size = 112.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            text = "أمبيري",
            fontSize = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AmpiriColors.ElectricYellow
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = settings.generatorName,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "مرحباً بعودتك • جميع بياناتك محفوظة بأمان على جهازك",
            style = MaterialTheme.typography.bodyMedium,
            color = AmpiriColors.TextOnNavyMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(36.dp))
        BigYellowButton(
            text = "دخول إلى لوحة التحكم",
            icon = Icons.Default.ElectricBolt,
            onClick = onEnter
        )
    }
}

@Composable
private fun PinUnlockContent(
    settings: AppSettings,
    onSuccess: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    fun pressDigit(d: String) {
        if (entered.length < 4) {
            error = false
            val next = entered + d
            entered = next
            if (next.length == 4) {
                if (next == settings.pinCode) {
                    onSuccess()
                } else {
                    error = true
                    entered = ""
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            AmpiriLogo(size = 84.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "أمبيري",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AmpiriColors.ElectricYellow
            )
            Text(
                text = settings.generatorName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = if (error) "رمز الدخول غير صحيح، حاول مرة أخرى" else "أدخل رمز الدخول (PIN)",
                style = MaterialTheme.typography.bodyLarge,
                color = if (error) Color(0xFFFF8A80) else AmpiriColors.TextOnNavyMuted
            )
            Spacer(Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) AmpiriColors.ElectricYellow else Color.Transparent
                            )
                            .border(
                                width = 2.dp,
                                color = if (error) Color(0xFFFF5252) else if (filled) AmpiriColors.ElectricYellow else Color.White.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(0.2f))
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.size(72.dp))
                        } else if (key == "DEL") {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "مسح",
                                    tint = AmpiriColors.ElectricYellow,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(AmpiriColors.NavyCard)
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable { pressDigit(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(0.2f))
                }
            }
        }
    }
}
