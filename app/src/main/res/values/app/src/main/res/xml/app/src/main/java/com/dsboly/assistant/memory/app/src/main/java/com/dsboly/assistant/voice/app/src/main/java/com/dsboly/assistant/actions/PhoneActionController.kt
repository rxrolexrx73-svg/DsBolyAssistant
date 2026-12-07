package com.dsboly.assistant.actions

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.dsboly.assistant.model.AssistantAction

class PhoneActionController(private val context: Context) {

    fun executeAction(action: AssistantAction, activity: Activity? = null): String {
        return when (action) {
            is AssistantAction.OpenApp -> openApp(action.appName, action.packageName)
            is AssistantAction.CallContact -> prepareOrStartCall(action.nameOrNumber, action.phoneNumber)
            is AssistantAction.SendSms -> prepareSmsIntent(action.nameOrNumber, action.message, action.phoneNumber)
            is AssistantAction.OpenCamera -> openCamera()
            is AssistantAction.ToggleFlashlight -> toggleFlashlight(action.enable)
            is AssistantAction.SetAlarm -> setAlarm(action.hour, action.minute, action.label)
            is AssistantAction.AdjustVolume -> adjustVolume(action.increase)
            is AssistantAction.SetBrightness -> setBrightness(action.percent, activity)
            is AssistantAction.OpenSettings -> openSettings(action.settingsAction)
            is AssistantAction.SearchWeather -> openWeatherSearch()
            is AssistantAction.None -> ""
        }
    }

    private fun openApp(appName: String, packageName: String?): String {
        val pm = context.packageManager
        val launchIntent = if (packageName != null) {
            pm.getLaunchIntentForPackage(packageName)
        } else {
            null
        } ?: pm.getInstalledApplications(0)
            .firstOrNull { app ->
                pm.getApplicationLabel(app).toString().contains(appName, ignoreCase = true)
            }?.let { app -> pm.getLaunchIntentForPackage(app.packageName) }

        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "$appName চালু করা হয়েছে।"
        } else {
            "$appName অ্যাপটি ফোনে খুঁজে পাওয়া যায়নি।"
        }
    }

    private fun prepareOrStartCall(nameOrNumber: String, phoneNumber: String?): String {
        val dialTarget = phoneNumber?.trim().orEmpty().ifEmpty {
            nameOrNumber.filter { it.isDigit() || it == '+' }
        }
        return if (dialTarget.isNotEmpty()) {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialTarget")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "$nameOrNumber-এর ডায়ালার খুলে দেওয়া হয়েছে।"
        } else {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "'$nameOrNumber'-এর নম্বর নিশ্চিত করতে ডায়ালার খোলা হয়েছে।"
        }
    }

    private fun prepareSmsIntent(nameOrNumber: String, message: String, phoneNumber: String?): String {
        val target = phoneNumber?.trim().orEmpty().ifEmpty {
            nameOrNumber.filter { it.isDigit() || it == '+' }
        }
        val uri = Uri.parse("smsto:$target")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "$nameOrNumber-এর মেসেজ স্ক্রিন প্রস্তুত করা হয়েছে।"
        } else {
            "SMS অ্যাপ খোলা যায়নি।"
        }
    }

    private fun openCamera(): String {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "ক্যামেরা চালু করা হয়েছে।"
        } else {
            "ক্যামেরা চালু করা যায়নি।"
        }
    }

    private fun toggleFlashlight(enable: Boolean): String {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val hasFlash = characteristics.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                val lensFacing = characteristics.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull()

            if (cameraId != null) {
                cameraManager.setTorchMode(cameraId, enable)
                if (enable) "ফ্ল্যাশলাইট চালু করা হয়েছে।" else "ফ্ল্যাশলাইট বন্ধ করা হয়েছে।"
            } else {
                "এই ডিভাইসে ফ্ল্যাশলাইট পাওয়া যায়নি।"
            }
        }.getOrElse {
            "ফ্ল্যাশলাইট নিয়ন্ত্রণ করা যায়নি। ক্যামেরা বা ফ্ল্যাশ অনুমতি যাচাই করুন।"
        }
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "${hour}:${minute.toString().padStart(2, '0')} সময়ের অ্যালার্ম সেট করার স্ক্রিন খোলা হয়েছে।"
        } else {
            "অ্যালার্ম অ্যাপ পাওয়া যায়নি।"
        }
    }

    private fun adjustVolume(increase: Boolean): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        return if (increase) "মিডিয়া ভলিউম বাড়ানো হয়েছে।" else "মিডিয়া ভলিউম কমানো হয়েছে।"
    }

    private fun setBrightness(percent: Int, activity: Activity?): String {
        val clamped = percent.coerceIn(5, 100)
        val targetActivity = activity
        return if (targetActivity != null && !targetActivity.isFinishing) {
            targetActivity.runOnUiThread {
                val params = targetActivity.window.attributes
                params.screenBrightness = clamped / 100f
                targetActivity.window.attributes = params
            }
            "স্ক্রিনের ব্রাইটনেস $clamped% করা হয়েছে।"
        } else {
            openSettings(Settings.ACTION_DISPLAY_SETTINGS)
            "ব্রাইটনেস সেটিংস খোলা হয়েছে।"
        }
    }

    private fun openSettings(settingsAction: String): String {
        val intent = Intent(settingsAction).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "সংশ্লিষ্ট সেটিংস খোলা হয়েছে।"
        } else {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            "ফোনের সেটিংস খোলা হয়েছে।"
        }
    }

    private fun openWeatherSearch(): String {
        val query = Uri.encode("আজকের আবহাওয়া")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "আজকের আবহাওয়ার তথ্য অনুসন্ধান খোলা হয়েছে।"
    }
}

