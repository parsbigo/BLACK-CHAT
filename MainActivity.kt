package com.blackchat.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Night = Color(0xFF101014)
private val Panel = Color(0xFF24242B)
private val Red = Color(0xFFFF4655)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var speakReady = false
    private var onRecognized: ((String) -> Unit)? = null

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        setContent {
            var heard by remember { mutableStateOf("برای صحبت، میکروفون را لمس کن.") }
            var status by remember { mutableStateOf("آماده شنیدن") }
            var input by remember { mutableStateOf("") }
            onRecognized = { phrase ->
                heard = phrase
                status = "در حال بررسی فرمان"
                handleCommand(phrase) { response -> heard = response; status = "آماده شنیدن"; say(response) }
            }
            MaterialTheme(colorScheme = darkColorScheme(primary = Red, background = Night, surface = Panel)) {
                Surface(Modifier.fillMaxSize(), color = Night) {
                    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF321A20), modifier = Modifier.size(48.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Pets, null, tint = Red, modifier = Modifier.size(29.dp)) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("BLACK", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                                Text("دستیار شخصی هوشمند", color = Color.LightGray, fontSize = 12.sp)
                            }
                            AssistChip(onClick = {}, label = { Text(status, fontSize = 10.sp) }, leadingIcon = { Icon(Icons.Default.Circle, null, tint = Color(0xFF55D68B), modifier = Modifier.size(9.dp)) })
                        }
                        Spacer(Modifier.height(62.dp))
                        Surface(shape = CircleShape, color = Color(0xFF2B171D), modifier = Modifier.size(138.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = Red, modifier = Modifier.size(72.dp)) }
                        }
                        Spacer(Modifier.height(24.dp))
                        Text("سلام، چه کاری برات انجام بدم؟", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text(heard, color = Color.LightGray, textAlign = TextAlign.Center, minLines = 2)
                        Spacer(Modifier.height(32.dp))
                        Button(onClick = {
                            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startListening()
                            else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }, colors = ButtonDefaults.buttonColors(containerColor = Red), shape = CircleShape, modifier = Modifier.size(82.dp)) {
                            Icon(Icons.Default.Mic, "شروع مکالمه", modifier = Modifier.size(34.dp), tint = Color.White)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("برای صحبت با بلک لمس کن", color = Color.Gray, fontSize = 12.sp)
                        Spacer(Modifier.height(38.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickAction("تماس", Icons.Default.Call, Modifier.weight(1f)) { startActivity(Intent(Intent.ACTION_DIAL)) }
                            QuickAction("پیامک", Icons.Default.Message, Modifier.weight(1f)) { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))) }
                            QuickAction("جست‌وجو", Icons.Default.Search, Modifier.weight(1f)) { startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, "")) }
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("دستورت را بنویس...") }, trailingIcon = {
                            IconButton(onClick = { val q = input.trim(); if (q.isNotEmpty()) { heard = q; handleCommand(q) { r -> heard = r; say(r) }; input = "" } }) { Icon(Icons.Default.Send, "ارسال", tint = Red) }
                        })
                        Spacer(Modifier.height(12.dp))
                        Text("BLACK CHAT · نسخه آزمایشی ۰٫۱", color = Color.DarkGray, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    private fun startListening() {
        val r = recognizer ?: run { say("تشخیص گفتار روی این گوشی در دسترس نیست."); return }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "با بلک صحبت کن")
        }
        r.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { say("متوجه نشدم. دوباره امتحان کن.") }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (phrase != null) onRecognized?.invoke(phrase)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(intent)
    }

    private fun handleCommand(text: String, done: (String) -> Unit) {
        val q = text.trim()
        when {
            q.contains("تماس") || q.contains("زنگ") -> {
                val number = Regex("[+0-9۰-۹]{5,}").find(q)?.value
                if (number != null) { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))); done("صفحه تماس باز شد. قبل از برقراری تماس شماره را بررسی کن.") }
                else { startActivity(Intent(Intent.ACTION_DIAL)); done("صفحه تماس باز شد. مخاطب را انتخاب کن.") }
            }
            q.contains("پیام") -> { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))); done("صفحه پیامک باز شد. گیرنده و متن را بررسی و خودت ارسال کن.") }
            q.contains("جستجو") || q.contains("سرچ") || q.contains("گوگل") -> {
                val query = q.replace("جستجو", "").replace("سرچ", "").replace("گوگل", "").trim()
                startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, query)); done("جست‌وجو را باز کردم.")
            }
            q.contains("سلام") -> done("سلام! من بلک هستم. چه کمکی از دستم برمیاد؟")
            else -> done("فرمانت را دریافت کردم. برای پاسخ هوشمند و اجرای فرمان‌های پیشرفته، اتصال امن به سرویس هوش مصنوعی در مرحله بعد اضافه می‌شود.")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("fa", "IR"))
            speakReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            // صدای زنانه به موتور گفتار نصب‌شده روی گوشی وابسته است؛ انتخاب صدای زنانه در مرحله تنظیمات اضافه می‌شود.
        }
    }
    private fun say(text: String) { if (speakReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "black_reply") }
    override fun onDestroy() { recognizer?.destroy(); tts?.shutdown(); super.onDestroy() }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, action: () -> Unit) {
    Surface(onClick = action, color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier.height(76.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = Red)
            Spacer(Modifier.height(6.dp))
            Text(label, color = Color.White, fontSize = 12.sp)
        }
    }
}
