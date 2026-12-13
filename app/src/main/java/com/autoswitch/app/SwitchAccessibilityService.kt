package com.autoswitch.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SwitchAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastTarget = ""
    private var switching = false
    private var vpnAppOpenedFor = ""

    companion object {
        private const val YOUTUBE = "com.google.android.youtube"
        private const val TELEGRAM = "org.telegram.messenger"
        private const val BYEDPI = "io.github.dovecoteescapee.byedpi"
        private const val HAPP_PLAY = "com.happproxy"
        private const val HAPP_GITHUB = "su.happ.proxyutility"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val prefs = getSharedPreferences("autoswitch", MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", true)) return
        val pkg = event.packageName?.toString() ?: return
        val desiredVpn = when (pkg) {
            YOUTUBE -> BYEDPI
            TELEGRAM -> resolveHappPackage() ?: return
            else -> return
        }
        if (lastTarget == pkg || switching) return
        lastTarget = pkg
        vpnAppOpenedFor = pkg
        switching = true
        launchPackage(desiredVpn)
        handler.postDelayed({ operateVpnScreen(desiredVpn, 0) }, 900)
    }

    private fun resolveHappPackage(): String? = when {
        isInstalled(HAPP_PLAY) -> HAPP_PLAY
        isInstalled(HAPP_GITHUB) -> HAPP_GITHUB
        else -> null
    }

    private fun isInstalled(packageName: String): Boolean =
        try { packageManager.getPackageInfo(packageName, 0); true } catch (_: Exception) { false }

    private fun launchPackage(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else switching = false
    }

    private fun operateVpnScreen(packageName: String, attempt: Int) {
        if (attempt > 8) { switching = false; return }
        val root = rootInActiveWindow
        if (root == null || root.packageName?.toString() != packageName) {
            handler.postDelayed({ operateVpnScreen(packageName, attempt + 1) }, 500)
            return
        }
        if (isConnected(root)) { returnToTarget(); return }
        val connectButton = findClickableText(root, listOf("Connect", "Подключить"))
        if (connectButton != null) {
            connectButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            handler.postDelayed({ returnToTarget() }, 1600)
            return
        }
        if (packageName == HAPP_PLAY || packageName == HAPP_GITHUB) {
            val dm = resources.displayMetrics
            tap(dm.widthPixels * 0.50f, dm.heightPixels * 0.25f)
            handler.postDelayed({ returnToTarget() }, 1800)
        } else switching = false
    }

    private fun isConnected(node: AccessibilityNodeInfo): Boolean {
        val value = ((node.text?.toString() ?: "") + " " +
            (node.contentDescription?.toString() ?: "")).lowercase()
        val en = value.contains("connected") && !value.contains("disconnected")
        val ru = value.contains("подключен") && !value.contains("не подключен")
        if (en || ru) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (isConnected(child)) return true
        }
        return false
    }

    private fun findClickableText(node: AccessibilityNodeInfo, values: List<String>): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        if (values.any { text.contains(it.lowercase()) || desc.contains(it.lowercase()) } && node.isClickable)
            return node
        for (i in 0 until node.childCount) {
            val result = node.getChild(i)?.let { findClickableText(it, values) }
            if (result != null) return result
        }
        return null
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 80, 100)).build()
        dispatchGesture(gesture, null, null)
    }

    private fun returnToTarget() {
        val target = vpnAppOpenedFor
        handler.postDelayed({
            packageManager.getLaunchIntentForPackage(target)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(it)
            }
            switching = false
        }, 400)
    }

    override fun onInterrupt() { switching = false }
}
