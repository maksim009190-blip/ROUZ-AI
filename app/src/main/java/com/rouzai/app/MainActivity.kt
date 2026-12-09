package com.rouzai.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.*

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var screenStatus: TextView
    private lateinit var overlayStatus: TextView
    private lateinit var gestureStatus: TextView
    private var screenGranted = false

    private val cyan = Color.rgb(52, 220, 235)
    private val muted = Color.rgb(155, 171, 190)
    private val panel = Color.rgb(25, 34, 52)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 27)
        window.navigationBarColor = Color.rgb(9, 15, 27)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::overlayStatus.isInitialized) refreshStatuses()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(9, 15, 27)) }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(30))
        }
        scroll.addView(root)
        setContentView(scroll)

        val brand = TextView(this).apply {
            text = "ROUZ AI"
            textSize = 34f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        root.addView(brand)
        root.addView(label("BRAWL STARS • SMART COMPANION", 12f, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(18))
        })

        val hero = TextView(this).apply {
            text = "ТВОЙ ИГРОВОЙ\nИИ-ПОМОЩНИК"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(25), dp(18), dp(12))
        }
        root.addView(hero)
        root.addView(label("Настрой разрешения, чтобы ROUZ AI мог анализировать игровой экран.", 14f, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), dp(22))
        })

        val statusCard = card()
        statusCard.addView(label("СОСТОЯНИЕ СИСТЕМЫ", 13f, cyan, true))
        screenStatus = statusLine()
        overlayStatus = statusLine()
        gestureStatus = statusLine()
        statusCard.addView(screenStatus)
        statusCard.addView(overlayStatus)
        statusCard.addView(gestureStatus)
        root.addView(statusCard)

        addPermissionCard(
            "01", "Захват экрана", "Разреши Android передавать изображение экрана для анализа матча.",
            "РАЗРЕШИТЬ ЗАХВАТ ЭКРАНА"
        ) { requestScreenCapture() }

        addPermissionCard(
            "02", "Поверх других приложений", "Нужно, чтобы компактная панель ROUZ AI отображалась поверх игры.",
            "ОТКРЫТЬ НАСТРОЙКИ ОКОН"
        ) { openOverlaySettings() }

        addPermissionCard(
            "03", "Специальные возможности", "Необязательно. Нужны только для разрешённых пользователем жестов. ROUZ AI не будет нажимать кнопки без твоей команды.",
            "НАСТРОИТЬ ЖЕСТЫ"
        ) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        val start = Button(this).apply {
            text = "ПРОДОЛЖИТЬ"
            textSize = 15f
            setTextColor(Color.rgb(8, 20, 32))
            setBackground(round(cyan, 18))
            setOnClickListener {
                if (!screenGranted) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Сначала разреши захват экрана")
                        .setMessage("Нажми «Разрешить захват экрана» и подтверди системный запрос Android.")
                        .setPositiveButton("Понятно", null).show()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Разрешение получено")
                        .setMessage("Следующий этап — подключить безопасный захват кадров и анализ изображения. Сейчас постоянный просмотр экрана ещё не запущен.")
                        .setPositiveButton("ОК", null).show()
                }
            }
        }
        root.addView(start, lp(-1, dp(54)).apply { topMargin = dp(10) })
        root.addView(label("Захват экрана включается только после системного подтверждения. Его можно остановить в любой момент.", 11f, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(14), dp(8), 0)
        })
        refreshStatuses()
    }

    private fun addPermissionCard(number: String, title: String, description: String, buttonText: String, action: () -> Unit) {
        val box = card()
        val heading = TextView(this).apply {
            text = "$number   $title"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        box.addView(heading)
        box.addView(label(description, 13f, muted, false).apply { setPadding(0, dp(8), 0, dp(14)) })
        val button = Button(this).apply {
            text = buttonText
            textSize = 12f
            setTextColor(cyan)
            setBackground(round(Color.rgb(35, 54, 75), 14))
            setOnClickListener { action() }
        }
        box.addView(button, lp(-1, dp(48)))
        root.addView(box)
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(17), dp(17), dp(17))
            background = round(panel, 20)
            elevation = dp(3).toFloat()
            val p = lp(-1, -2)
            p.bottomMargin = dp(14)
            layoutParams = p
        }
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun statusLine(): TextView = label("• Проверка…", 13f, Color.WHITE, false).apply {
        setPadding(0, dp(8), 0, 0)
    }

    private fun refreshStatuses() {
        if (!::screenStatus.isInitialized) return
        screenStatus.text = if (screenGranted) "● Захват экрана: разрешение выдано" else "○ Захват экрана: не разрешён"
        screenStatus.setTextColor(if (screenGranted) cyan else Color.WHITE)
        val overlay = Settings.canDrawOverlays(this)
        overlayStatus.text = if (overlay) "● Поверх приложений: разрешено" else "○ Поверх приложений: не разрешено"
        overlayStatus.setTextColor(if (overlay) cyan else Color.WHITE)
        val manager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName && it.resolveInfo.serviceInfo.name.endsWith("RouzGestureService") }
        gestureStatus.text = if (enabled) "● Жесты: служба включена" else "○ Жесты: не включены"
        gestureStatus.setTextColor(if (enabled) cyan else Color.WHITE)
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    private fun openOverlaySettings() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else {
            AlertDialog.Builder(this).setMessage("Разрешение поверх других приложений уже включено.")
                .setPositiveButton("ОК", null).show()
        }
    }

    @Deprecated("Legacy result callback used for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE) {
            screenGranted = resultCode == RESULT_OK && data != null
            refreshStatuses()
        }
    }

    private fun round(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun lp(width: Int, height: Int) = LinearLayout.LayoutParams(width, height)

    companion object { private const val REQUEST_CAPTURE = 4102 }
}
