package com.dsboly.assistant.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class BolyAccessibilityService : AccessibilityService() {

    companion object {
        private val _isEnabled = MutableStateFlow(false)
        val isEnabled: StateFlow<Boolean> = _isEnabled
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isEnabled.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // ব্যবহারকারীর অনুমোদনে প্রয়োজনীয় UI ইভেন্ট পর্যবেক্ষণের জন্য প্রস্তুত
    }

    override fun onInterrupt() {
        // সার্ভিস সাময়িকভাবে বাধাগ্রস্ত হলে নিরাপদ হ্যান্ডলিং
    }

    override fun onDestroy() {
        _isEnabled.value = false
        super.onDestroy()
    }
}
