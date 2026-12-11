package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fires scheduled recordings at their exact start/end alarm times. */
class RecordingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recordingId = intent.getLongExtra(StreamRecordingService.EXTRA_RECORDING_ID, -1L)
        when (intent.getStringExtra(EXTRA_MODE)) {
            MODE_START -> StreamRecordingService.start(
                context = context,
                recordingId = recordingId,
                channelName = intent.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty(),
                streamUrl = intent.getStringExtra(EXTRA_STREAM_URL).orEmpty(),
                durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 3_600_000L)
            )
            MODE_STOP -> StreamRecordingService.stop(context, recordingId)
        }
    }

    companion object {
        const val EXTRA_MODE = "alarm_mode"
        const val MODE_START = "start"
        const val MODE_STOP = "stop"
        const val EXTRA_CHANNEL_NAME = "alarm_channel_name"
        const val EXTRA_STREAM_URL = "alarm_stream_url"
        const val EXTRA_DURATION_MS = "alarm_duration_ms"
    }
}
