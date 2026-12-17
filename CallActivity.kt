package com.luxdialer.app

import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class CallActivity : ComponentActivity() {
    private var callerPhoto: android.graphics.Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        callerPhoto = loadCallerPhoto()
        render()
    }

    override fun onResume() { super.onResume(); render() }

    private fun loadCallerPhoto(): android.graphics.Bitmap? {
        val number = ActiveCall.current?.details?.handle?.schemeSpecificPart ?: return null
        return try {
            val uri = android.net.Uri.withAppendedPath(
                android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                android.net.Uri.encode(number)
            )
            contentResolver.query(
                uri,
                arrayOf(android.provider.ContactsContract.PhoneLookup._ID),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val contactUri = android.content.ContentUris.withAppendedId(
                        android.provider.ContactsContract.Contacts.CONTENT_URI, id
                    )
                    android.provider.ContactsContract.Contacts.openContactPhotoInputStream(
                        contentResolver, contactUri, true
                    )?.use { android.graphics.BitmapFactory.decodeStream(it) }
                } else null
            }
        } catch (_: Exception) { null }
    }

    private fun render() {
        val p = getSharedPreferences("lux_settings", MODE_PRIVATE)
        setContent {
            CallScreen(
                ActiveCall.current,
                p.getString("call_style", "aurora") ?: "aurora",
                p.getString("name_font", "sans") ?: "sans",
                p.getString("accent", "gold") ?: "gold",
                callerPhoto
            )
        }
    }
}

@Composable
private fun CallScreen(
    call: Call?,
    style: String,
    fontKey: String,
    accentKey: String,
    callerPhoto: android.graphics.Bitmap?
) {
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var state by remember { mutableIntStateOf(call?.state ?: Call.STATE_DISCONNECTED) }
    DisposableEffect(call) {
        val callback = object : Call.Callback() { override fun onStateChanged(c: Call, s: Int) { state = s } }
        call?.registerCallback(callback)
        onDispose { call?.unregisterCallback(callback) }
    }
    val accent = when (accentKey) { "blue" -> Color(0xFF8CB8FF); "violet" -> Color(0xFFC3A0FF); "rose" -> Color(0xFFFFA7B8); else -> Color(0xFFD8B878) }
    val font = when (fontKey) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; "cursive" -> FontFamily.Cursive; else -> FontFamily.SansSerif }
    val incoming = state == Call.STATE_RINGING
    val title = when (state) {
        Call.STATE_RINGING -> "تماس ورودی"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "در حال برقراری تماس"
        Call.STATE_ACTIVE -> "در حال مکالمه"
        Call.STATE_HOLDING -> "تماس در انتظار"
        else -> "تماس"
    }
    val callerName = call?.details?.handle?.schemeSpecificPart ?: "شماره ناشناس"

    if (style == "ios_depth") {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (callerPhoto != null) {
                androidx.compose.foundation.Image(
                    bitmap = callerPhoto.asImageBitmap(),
                    contentDescription = "تصویر مخاطب",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF39404C), Color(0xFF090B10)))), contentAlignment = Alignment.Center) {
                    Text("LUX", color = accent, fontSize = 64.sp, fontWeight = FontWeight.Light, letterSpacing = 8.sp)
                }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .05f), Color.Transparent, Color.Black.copy(alpha = .78f)))))
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = Color.White.copy(alpha = .9f), fontSize = 14.sp, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                // Full-bleed portrait treatment. True subject cut-out/depth masking is a separate ML feature.
                Text(callerName, color = Color.White, fontSize = 35.sp, fontWeight = FontWeight.SemiBold, fontFamily = font, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(if (incoming) "تماس ورودی" else "LUX DIALER", color = Color.White.copy(alpha = .78f), fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                if (!incoming) Row(horizontalArrangement = Arrangement.spacedBy(35.dp)) {
                    CallOption("میکروفون", muted, Icons.Default.Mic) { muted = !muted; ActiveCall.service?.setMuted(muted) }
                    CallOption("بلندگو", speaker, Icons.Default.VolumeUp) { speaker = !speaker; ActiveCall.service?.setAudioRoute(if (speaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE) }
                }
                Spacer(Modifier.height(30.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (incoming) RoundCallButton(Color(0xFF2C9B68), "پاسخ", Icons.Default.Call) { call?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) }
                    RoundCallButton(Color(0xFFCB4E57), "پایان", Icons.Default.CallEnd) { call?.disconnect() }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    } else {
        val bg = when (style) {
            "glass" -> Brush.verticalGradient(listOf(Color(0xFF354454), Color(0xFF101722), Color(0xFF070A10)))
            "studio" -> Brush.verticalGradient(listOf(Color(0xFF090A0D), Color(0xFF090A0D)))
            else -> Brush.verticalGradient(listOf(Color(0xFF302A38), Color(0xFF171923), Color(0xFF090B10)))
        }
        Column(Modifier.fillMaxSize().background(bg).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(70.dp))
            Text(title, color = accent, fontSize = 15.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(38.dp))
            if (callerPhoto != null) {
                androidx.compose.foundation.Image(
                    bitmap = callerPhoto.asImageBitmap(),
                    contentDescription = "تصویر مخاطب",
                    modifier = Modifier.size(170.dp).clip(CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(Modifier.size(158.dp).background(Color(0xFF252A35), CircleShape), contentAlignment = Alignment.Center) {
                    Text("L", color = accent, fontSize = 68.sp, fontWeight = FontWeight.Light)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(callerName, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Medium, fontFamily = font)
            Spacer(Modifier.height(8.dp))
            Text(if (incoming) "برای پاسخ، دکمه سبز را بزنید" else "LUX DIALER", color = Color(0xFF9299A8), fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            if (!incoming) Row(horizontalArrangement = Arrangement.spacedBy(35.dp)) {
                CallOption("میکروفون", muted, Icons.Default.Mic) { muted = !muted; ActiveCall.service?.setMuted(muted) }
                CallOption("بلندگو", speaker, Icons.Default.VolumeUp) { speaker = !speaker; ActiveCall.service?.setAudioRoute(if (speaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE) }
            }
            Spacer(Modifier.height(40.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (incoming) RoundCallButton(Color(0xFF2C9B68), "پاسخ", Icons.Default.Call) { call?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) }
                RoundCallButton(Color(0xFFCB4E57), "پایان", Icons.Default.CallEnd) { call?.disconnect() }
            }
            Spacer(Modifier.height(38.dp))
        }
    }
}

@Composable
private fun CallOption(label: String, active: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = action, modifier = Modifier.size(58.dp).background(if (active) Color(0xFFD8B878) else Color(0xFF292F3A), CircleShape)) { Icon(icon, null, tint = if (active) Color.Black else Color.White) }
        Spacer(Modifier.height(7.dp)); Text(label, color = Color.White, fontSize = 11.sp)
    }
}
@Composable
private fun RoundCallButton(color: Color, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = action, modifier = Modifier.size(72.dp).background(color, CircleShape)) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.height(8.dp)); Text(label, color = Color.White, fontSize = 12.sp)
    }
}
