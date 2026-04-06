package com.activityalarm.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.activityalarm.service.FocusModeService
import com.activityalarm.ui.theme.ActivityAlarmTheme

class FocusModeActivity : ComponentActivity() {

    private var activityName: String = "Activity"
    private var totalDurationMs: Long = 0L
    private var endTimeMs: Long = 0L

    private val finishReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Block back button/gesture during focus mode
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally empty — block back navigation during focus mode
            }
        })

        activityName = intent.getStringExtra("ACTIVITY_NAME") ?: "Activity"
        val durationMinutes = intent.getIntExtra("DURATION_MINUTES", 30)
        totalDurationMs = durationMinutes * 60 * 1000L

        // Use end time from service if available, otherwise compute from duration
        endTimeMs = intent.getLongExtra("END_TIME_MS", 0L)
        if (endTimeMs <= 0L) {
            endTimeMs = System.currentTimeMillis() + totalDurationMs
        }

        registerReceiver(
            finishReceiver,
            IntentFilter(FocusModeService.ACTION_FOCUS_FINISHED),
            RECEIVER_NOT_EXPORTED
        )

        setContent {
            ActivityAlarmTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FocusModeScreen(
                        activityName = activityName,
                        endTimeMs = endTimeMs,
                        totalDurationMs = totalDurationMs,
                        onEndEarly = { endFocusMode() }
                    )
                }
            }
        }
    }

    private fun endFocusMode() {
        val stopIntent = Intent(this, FocusModeService::class.java)
        stopService(stopIntent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(finishReceiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered
        }
    }
}

@Composable
fun FocusModeScreen(
    activityName: String,
    endTimeMs: Long,
    totalDurationMs: Long,
    onEndEarly: () -> Unit
) {
    var remainingMs by remember { mutableLongStateOf(endTimeMs - System.currentTimeMillis()) }
    var showConfirmEnd by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val thread = Thread {
            while (remainingMs > 0) {
                try {
                    Thread.sleep(1000)
                } catch (_: InterruptedException) {
                    break
                }
                remainingMs = (endTimeMs - System.currentTimeMillis()).coerceAtLeast(0)
            }
        }
        thread.isDaemon = true
        thread.start()
        onDispose { thread.interrupt() }
    }

    val progress by animateFloatAsState(
        targetValue = if (totalDurationMs > 0) remainingMs.toFloat() / totalDurationMs.toFloat() else 0f,
        label = "progress"
    )

    val minutes = (remainingMs / 1000 / 60).toInt()
    val seconds = ((remainingMs / 1000) % 60).toInt()
    val timeString = String.format("%02d:%02d", minutes, seconds)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Focus Mode",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = activityName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = progress,
                    modifier = Modifier.size(200.dp),
                    strokeWidth = 8.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeString,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "remaining",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Phone is locked for this activity.\nCalls and messages are still available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            if (!showConfirmEnd) {
                Button(
                    onClick = { showConfirmEnd = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("End Focus Early")
                }
            } else {
                Text(
                    text = "Are you sure? You should complete your activity!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onEndEarly,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Yes, End Focus Mode")
                }
            }
        }
    }
}
