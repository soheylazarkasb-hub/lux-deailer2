package com.luxdialer.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Gold = Color(0xFFD8B878)
private val Muted = Color(0xFF9299A8)

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissions.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG, Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE))
        setContent { LuxDialerScreen(
            prefs = getSharedPreferences("lux_settings", Context.MODE_PRIVATE),
            onCall = { number -> placeCall(number) },
            onSetDefault = { requestDefaultDialer() }
        ) }
    }
    private fun placeCall(number: String) {
        if (number.isBlank()) return
        val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            try { telecom.placeCall(Uri.fromParts("tel", number, null), Bundle()) }
            catch (_: SecurityException) { startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))) }
        } else startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    }
    private fun requestDefaultDialer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER))
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 700)
        } else startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName))
    }
}

@Composable
private fun LuxDialerScreen(prefs: android.content.SharedPreferences, onCall: (String) -> Unit, onSetDefault: () -> Unit) {
    var number by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var fontChoice by remember { mutableStateOf(prefs.getString("name_font", "sans") ?: "sans") }
    var callStyle by remember { mutableStateOf(prefs.getString("call_style", "aurora") ?: "aurora") }
    var accentChoice by remember { mutableStateOf(prefs.getString("accent", "gold") ?: "gold") }
    val keys = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")
    val accent = when (accentChoice) { "blue" -> Color(0xFF8CB8FF); "violet" -> Color(0xFFC3A0FF); "rose" -> Color(0xFFFFA7B8); else -> Gold }
    val nameFont = fontFromKey(fontChoice)
    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = Ink, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B24), Ink, Ink))).padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("LUX", color = accent, fontSize = 13.sp, letterSpacing = 5.sp, fontWeight = FontWeight.Bold)
                    Text("Dialer", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onSetDefault) { Icon(Icons.Default.Settings, null, tint = accent) }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                NavItem("شماره‌گیر", tab == 0, accent) { tab = 0 }
                NavItem("شخصی‌سازی", tab == 1, accent) { tab = 1 }
                NavItem("تماس‌ها", tab == 2, accent) { tab = 2 }
            }
            Spacer(Modifier.height(18.dp))
            when (tab) {
                0 -> {
                    Spacer(Modifier.weight(0.35f))
                    Text(if (number.isEmpty()) "شماره را وارد کنید" else number, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), color = Color.White, fontSize = 30.sp, textAlign = TextAlign.Center, letterSpacing = 2.sp, maxLines = 1, fontFamily = nameFont)
                    Spacer(Modifier.height(12.dp))
                    for (row in keys.chunked(3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { (digit, letters) ->
                            Column(Modifier.weight(1f).padding(vertical = 5.dp).height(66.dp).clickable { number += digit }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(digit, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Light)
                                if (letters.isNotEmpty()) Text(letters, color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Spacer(Modifier.width(58.dp))
                        Box(Modifier.size(68.dp).background(Brush.linearGradient(listOf(accent.copy(alpha = .8f), accent)), CircleShape).clickable { onCall(number) }, contentAlignment = Alignment.Center) { Icon(Icons.Default.Call, contentDescription = "تماس", tint = Ink, modifier = Modifier.size(29.dp)) }
                        Box(Modifier.width(58.dp), contentAlignment = Alignment.Center) { IconButton(onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }) { Icon(Icons.Default.Backspace, null, tint = Muted) } }
                    }
                    Spacer(Modifier.weight(0.55f))
                }
                1 -> {
                    Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("شخصی‌سازی ظاهر", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text("فونت نام مخاطب", color = accent, fontSize = 14.sp)
                        Text("نمونه: سهیل آذرکسب  •  SOHEIL", color = Color.White, fontSize = 23.sp, fontFamily = nameFont)
                        ChoiceRow("فونت پیش‌فرض", "sans", fontChoice, accent) { fontChoice = it; prefs.edit().putString("name_font", it).apply() }
                        ChoiceRow("سریف / کلاسیک", "serif", fontChoice, accent) { fontChoice = it; prefs.edit().putString("name_font", it).apply() }
                        ChoiceRow("مونواسپیس", "mono", fontChoice, accent) { fontChoice = it; prefs.edit().putString("name_font", it).apply() }
                        ChoiceRow("دست‌نویس", "cursive", fontChoice, accent) { fontChoice = it; prefs.edit().putString("name_font", it).apply() }
                        Divider(color = Color(0xFF303642))
                        Text("قالب صفحه تماس", color = accent, fontSize = 14.sp)
                        StyleChoice("AURORA  •  گرادیان لوکس", "aurora", callStyle, accent) { callStyle = it; prefs.edit().putString("call_style", it).apply() }
                        StyleChoice("GLASS  •  شیشه‌ای", "glass", callStyle, accent) { callStyle = it; prefs.edit().putString("call_style", it).apply() }
                        StyleChoice("STUDIO  •  مینیمال", "studio", callStyle, accent) { callStyle = it; prefs.edit().putString("call_style", it).apply() }
                        StyleChoice("iOS DEPTH  •  عکس تمام‌صفحه", "ios_depth", callStyle, accent) { callStyle = it; prefs.edit().putString("call_style", it).apply() }
                        Divider(color = Color(0xFF303642))
                        Text("رنگ اصلی برنامه", color = accent, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("gold" to Gold, "blue" to Color(0xFF8CB8FF), "violet" to Color(0xFFC3A0FF), "rose" to Color(0xFFFFA7B8)).forEach { (key, color) ->
                                Box(Modifier.size(34.dp).background(color, CircleShape).clickable { accentChoice = key; prefs.edit().putString("accent", key).apply() }, contentAlignment = Alignment.Center) { if (accentChoice == key) Text("✓", color = Ink, fontWeight = FontWeight.Bold) }
                            }
                        }
                        Text("این نسخه از خانواده‌های فونت داخلی اندروید استفاده می‌کند. فونت‌های فارسی اختصاصی با فایل فونت در مرحله بعد اضافه می‌شوند.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
                    }
                }
                else -> {
                    Text("تماس‌های اخیر", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    Text("اتصال واقعی به گزارش تماس‌ها در مرحله بعد تکمیل می‌شود.", color = Muted, fontSize = 14.sp, lineHeight = 22.sp)
                    Spacer(Modifier.weight(1f))
                }
            }
            Text("LUX DIALER  •  VERSION 0.3", color = Color(0xFF626A79), fontSize = 9.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
        }
    }
}

private fun fontFromKey(key: String) = when (key) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "cursive" -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}

@Composable
private fun ChoiceRow(label: String, key: String, selected: String, accent: Color, onClick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (selected == key) Color(0xFF252B35) else Panel, RoundedCornerShape(12.dp)).clickable { onClick(key) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 14.sp)
        if (selected == key) Text("انتخاب‌شده", color = accent, fontSize = 11.sp)
    }
}
@Composable
private fun StyleChoice(label: String, key: String, selected: String, accent: Color, onClick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (selected == key) Color(0xFF252B35) else Panel, RoundedCornerShape(12.dp)).clickable { onClick(key) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
        if (selected == key) Text("✓", color = accent, fontSize = 17.sp)
    }
}
@Composable
private fun NavItem(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (selected) accent else Muted, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        Spacer(Modifier.height(7.dp))
        Box(Modifier.width(24.dp).height(2.dp).background(if (selected) accent else Color.Transparent, RoundedCornerShape(2.dp)))
    }
}
