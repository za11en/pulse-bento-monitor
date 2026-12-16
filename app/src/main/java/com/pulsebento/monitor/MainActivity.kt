package com.pulsebento.monitor

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pulsebento.monitor.data.model.MetricType
import com.pulsebento.monitor.ui.PulseBentoMainScreen

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_METRIC = "extra_metric"
    }

    private var deepLinkMetric by mutableStateOf<MetricType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        setContent {
            PulseBentoMainScreen(
                deepLinkMetric = deepLinkMetric,
                onClearDeepLink = { deepLinkMetric = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        val raw = intent?.getStringExtra(EXTRA_METRIC) ?: return
        deepLinkMetric = runCatching { MetricType.valueOf(raw) }.getOrNull()
    }
}
