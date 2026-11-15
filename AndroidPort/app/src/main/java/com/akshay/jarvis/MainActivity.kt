package com.akshay.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var speakButton: Button
    private lateinit var tts: TextToSpeech
    private val worker = Executors.newSingleThreadExecutor()
    private val gemini = GeminiClient()
    private val requestCodeAudio = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        status = TextView(this).apply { text = "JARVIS online shell. Tap below and speak."; textSize = 18f; setPadding(24, 24, 24, 24) }
        speakButton = Button(this).apply { text = "Speak to JARVIS"; setOnClickListener { startListening() } }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 48, 24, 24)
            addView(status)
            addView(speakButton)
        }
        setContentView(layout)
        if (BuildConfig.GEMINI_API_KEY.isBlank()) status.text = "Add GEMINI_API_KEY to AndroidPort/local.properties, then sync and rebuild."
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts.language = Locale.getDefault()
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestCodeAudio)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("Speech recognition is not available on this phone.")
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        status.text = "Listening..."
        speakButton.isEnabled = false
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Thinking..." }
            override fun onError(error: Int) { status.text = "Couldn't hear that. Tap to try again."; speakButton.isEnabled = true; recognizer.destroy() }
            override fun onResults(results: Bundle?) {
                val command = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                recognizer.destroy()
                if (command.isBlank()) { status.text = "No speech detected."; speakButton.isEnabled = true; return }
                status.text = "You: $command\nJARVIS is thinking..."
                worker.execute {
                    try {
                        val result = gemini.interpret(command)
                        runOnUiThread { handleResult(result) }
                    } catch (e: Exception) {
                        runOnUiThread { status.text = "JARVIS: ${e.message ?: "Something went wrong."}"; say("I couldn't process that command."); speakButton.isEnabled = true }
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun handleResult(result: GeminiClient.IntentResult) {
        try {
            when (result.kind) {
                "open_app" -> {
                    val launch = if (result.packageName.isNotBlank()) packageManager.getLaunchIntentForPackage(result.packageName) else null
                    if (launch != null) { say("Opening ${result.appName.ifBlank { "the app" }}."); startActivity(launch) }
                    else { say("I couldn't identify that installed app. Tell me its exact name.") }
                }
                "call" -> {
                    if (result.phoneNumber.isBlank()) say("Please tell me the phone number.")
                    else { say("Opening the dialer. Please review and confirm the call."); startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(result.phoneNumber)}"))) }
                }
                "sms" -> {
                    if (result.phoneNumber.isBlank()) say("Please provide the recipient's phone number first.")
                    else { say("Opening your messaging app. Review the message before sending."); startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(result.phoneNumber)}")).putExtra("sms_body", result.message)) }
                }
                "open_url" -> {
                    val url = if (result.url.startsWith("http://") || result.url.startsWith("https://")) result.url else "https://${result.url}"
                    say("Opening the website."); startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
                "web_search" -> {
                    val q = URLEncoder.encode(result.query, "UTF-8")
                    say("Searching the web."); startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q")))
                }
                else -> say(result.response.ifBlank { "I'm listening." })
            }
            status.text = "JARVIS: ${result.response}"
        } catch (e: Exception) {
            status.text = "Action couldn't be completed: ${e.message}"
            say("I couldn't complete that action.")
        } finally {
            speakButton.isEnabled = true
        }
    }

    private fun say(text: String) {
        if (::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) tts.shutdown()
        worker.shutdownNow()
        super.onDestroy()
    }
}
