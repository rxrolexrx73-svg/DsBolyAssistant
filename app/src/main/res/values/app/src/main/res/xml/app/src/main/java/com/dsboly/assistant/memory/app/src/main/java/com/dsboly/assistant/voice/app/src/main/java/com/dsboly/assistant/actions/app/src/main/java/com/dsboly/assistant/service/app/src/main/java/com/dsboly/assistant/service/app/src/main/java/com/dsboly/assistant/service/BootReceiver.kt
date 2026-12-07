package com.dsboly.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dsboly.assistant.memory.MemoryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val memoryStore = MemoryStore(context.applicationContext)
                    val shouldStart = memoryStore.alwaysReadyFlow.first()
                    if (shouldStart) {
                        BolyForegroundService.startService(context.applicationContext)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
