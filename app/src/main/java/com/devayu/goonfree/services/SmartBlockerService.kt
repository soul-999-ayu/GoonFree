package com.devayu.goonfree.services

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.devayu.goonfree.MainActivity
import com.devayu.goonfree.R
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.max

class SmartBlockerService : AccessibilityService() {

    private var currentPackage: String = ""
    private var sessionStartTime: Long = 0L
    private var initialSessionUsage: Long = 0L
    private val usageCache = mutableMapOf<String, Long>()

    // Tracks the current day to trigger midnight resets
    private var lastResetDate = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    private val handler = Handler(Looper.getMainLooper())
    private val checkRunnable = object : Runnable {
        override fun run() {
            try { checkCurrentAppLimit() } catch(e: Exception) {}
            handler.postDelayed(this, 1000)
        }
    }

    private val NOTIFICATION_ID = 9999
    private val CHANNEL_ID = "goonfree_service_v4"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return Service.START_STICKY
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.post(checkRunnable)
        startForegroundService()
    }

    private fun startForegroundService() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "GoonFree Protection", NotificationManager.IMPORTANCE_LOW)
            channel.setShowBadge(false)
            manager.createNotificationChannel(channel)
        }

        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)

        val icon = if (getDrawable(R.drawable.ic_notification) != null) R.drawable.ic_notification else android.R.drawable.ic_lock_lock

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GoonFree Active")
            .setContentText("Monitoring discipline protocols.")
            .setSmallIcon(icon)
            .setContentIntent(pendingIntent)
            .setOngoing(false)
            .build()

        try {
            startForeground(NOTIFICATION_ID, notification)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_DETACH)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            val newPackage = event?.packageName?.toString() ?: return
            if (newPackage == "com.devayu.goonfree") return

            if (newPackage != currentPackage) {
                currentPackage = newPackage
                sessionStartTime = System.currentTimeMillis()
                initialSessionUsage = getUsageTime(currentPackage)
            }

            val rootNode = rootInActiveWindow
            if (rootNode != null && !isSafeContext(rootNode)) {
                val prefs = getSharedPreferences("goonfree_prefs", Context.MODE_PRIVATE)
                val blockedKeywords = prefs.getStringSet("blocked_words", emptySet()) ?: emptySet()
                if (blockedKeywords.isNotEmpty() && scanForBlockedContent(rootNode, blockedKeywords)) {
                    blockAction("⚠️ Restricted Keyword Detected", false)
                }
            }
        } catch (e: Exception) { }
    }

    private fun checkCurrentAppLimit() {
        if (currentPackage.isEmpty()) return

        // --- MIDNIGHT RESET TRIGGER ---
        // Checks if the system day has changed since the last check
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (today != lastResetDate) {
            usageCache.clear() // Wipes yesterday's usage from memory
            initialSessionUsage = 0L
            lastResetDate = today
        }

        val prefs = getSharedPreferences("goonfree_prefs", Context.MODE_PRIVATE)
        val isException = prefs.getBoolean("except_$currentPackage", false)
        val limit = prefs.getInt("limit_$currentPackage", -1)

        if (!isException && limit != -1) {
            // Recalculates total usage based strictly on today's data
            val total = getUsageTime(currentPackage) + (System.currentTimeMillis() - sessionStartTime)
            usageCache[currentPackage] = total

            if (total > limit * 60 * 1000L) {
                blockAction("⏳ Limit reached for today.", true)
            }
        }
    }

    private fun getUsageTime(pkg: String): Long {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()

        // Sets the query window to start exactly at 12:00 AM today
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val stats = usm.queryAndAggregateUsageStats(startOfToday, now)
        return stats[pkg]?.totalTimeInForeground ?: 0L
    }

    private fun blockAction(msg: String, showTime: Boolean) {
        performGlobalAction(GLOBAL_ACTION_BACK)
        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 200)
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun isSafeContext(node: AccessibilityNodeInfo): Boolean {
        if (node.packageName?.toString() == "com.android.settings") return true
        return false
    }

    private fun scanForBlockedContent(node: AccessibilityNodeInfo, keywords: Set<String>): Boolean {
        val text = node.text?.toString()?.lowercase()
        if (text != null) {
            for (k in keywords) { if (text.contains(k)) return true }
        }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { if(scanForBlockedContent(it, keywords)) return true }
        }
        return false
    }

    override fun onInterrupt() {}
}