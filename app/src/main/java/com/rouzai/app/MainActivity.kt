package com.rouzai.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("rouz_settings", Context.MODE_PRIVATE) }
    private val bg = Color.rgb(6, 17, 31)
    private val panel = Color.rgb(19, 43, 67)
    private val panelLight = Color.rgb(29, 61, 91)
    private val cyan = Color.rgb(48, 183, 246)
    private val muted = Color.rgb(151, 174, 202)
    private val white = Color.rgb(245, 249, 255)
    private lateinit var page: LinearLayout
    private var tab = 0
    private var game = "Brawl Stars"
    private var english = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        english = prefs.getBoolean("english", false)
        game = prefs.getString("game", "Brawl Stars") ?: "Brawl Stars"
        if (!prefs.getBoolean("language_selected", false)) chooseLanguage(true) else buildApp()
    }

    private fun t(ru: String, en: String) = if (english) en else ru

    private fun chooseLanguage(first: Boolean) {
        AlertDialog.Builder(this)
            .setTitle("Выберите язык приложения / Choose app language")
            .setItems(arrayOf("Русский", "English")) { _, which ->
                english = which == 1
                prefs.edit().putBoolean("english", english).putBoolean("language_selected", true).apply()
                if (first) buildApp() else showTab()
            }
            .setCancelable(!first)
            .show()
    }

    private fun buildApp() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val header = TextView(this).apply {
            text = "ROUZ AI"
            textSize = 29f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(white)
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
        }
        root.addView(header, LinearLayout.LayoutParams(-1, dp(66)))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(20))
        }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(7), dp(7), dp(7), dp(7))
            background = rounded(panel, 25)
        }
        val labels = arrayOf(t("ГЛАВНАЯ", "HOME"), t("СТАТИСТИКА", "STATISTICS"), t("НАСТРОЙКИ", "SETTINGS"))
        labels.forEachIndexed { index, title ->
            val item = TextView(this).apply {
                text = title
                gravity = Gravity.CENTER
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (tab == index) cyan else muted)
                background = if (tab == index) rounded(Color.rgb(20, 72, 91), 20) else rounded(Color.TRANSPARENT, 20)
                setOnClickListener { tab = index; showTab() }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, dp(56), 1f))
        }
        val navWrap = LinearLayout(this).apply {
            setPadding(dp(14), dp(5), dp(14), dp(9))
            setBackgroundColor(bg)
            addView(nav, LinearLayout.LayoutParams(-1, dp(70)))
        }
        root.addView(navWrap)
        setContentView(root)
        showTab()
    }

    private fun showTab() {
        if (!::page.isInitialized) return
        page.removeAllViews()
        when (tab) {
            0 -> home()
            1 -> stats()
            else -> settings()
        }
    }

    private fun home() {
        addText(t("ВЫБЕРИ ИГРУ", "CHOOSE A GAME"), 13f, cyan, true)
        gameCard("Brawl Stars", t("Тактика и анализ матчей", "Tactics and match analysis"))
        gameCard("Black Russia", t("Игровой помощник", "Gaming assistant"))
        addText(t("АКТИВНЫЙ ПРОФИЛЬ", "ACTIVE PROFILE"), 13f, cyan, true)
        val fighter = card()
        val avatar = TextView(this).apply {
            text = "★"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(Color.rgb(55, 139, 202), 22)
        }
        fighter.addView(avatar, LinearLayout.LayoutParams(dp(78), dp(78)).apply { gravity = Gravity.CENTER })
        fighter.addView(label(if (game == "Brawl Stars") t("БОЕЦ", "BRAWLER") else t("ПРОФИЛЬ", "PROFILE"), 12f, muted, true).apply { gravity = Gravity.CENTER })
        fighter.addView(label(if (game == "Brawl Stars") "Shelly" else "Black Russia", 24f, white, true).apply { gravity = Gravity.CENTER })
        fighter.addView(label(t("НАЧАЛЬНЫЙ", "BEGINNER"), 13f, cyan, true).apply { gravity = Gravity.CENTER })
        page.addView(fighter)
        val start = actionButton(t("▶   ЗАПУСТИТЬ", "▶   START"))
        start.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("ROUZ AI")
                .setMessage(t("Интерфейс готов. Модуль анализа игры ещё подключается — бот пока не управляет игровым процессом.", "The interface is ready. The game analysis module is still being connected; the bot does not control gameplay yet."))
                .setPositiveButton("OK", null).show()
        }
        page.addView(start, LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(8); bottomMargin = dp(18) })
    }

    private fun gameCard(name: String, subtitle: String) {
        val selected = game == name
        val box = card()
        box.orientation = LinearLayout.HORIZONTAL
        val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(label(name, 18f, if (selected) cyan else white, true))
        textCol.addView(label(subtitle, 12f, muted))
        box.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        box.addView(label(if (selected) "✓" else "›", 24f, if (selected) cyan else muted, true).apply { gravity = Gravity.CENTER })
        box.setOnClickListener {
            game = name
            prefs.edit().putString("game", name).apply()
            showTab()
        }
        page.addView(box)
    }

    private fun stats() {
        addText(t("СТАТИСТИКА", "STATISTICS"), 24f, white, true)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(statCard("0", t("МАТЧЕЙ", "MATCHES"), cyan), LinearLayout.LayoutParams(0, dp(118), 1f).apply { rightMargin = dp(7) })
        row1.addView(statCard("0", t("ПОБЕД", "WINS"), Color.rgb(72, 218, 153)), LinearLayout.LayoutParams(0, dp(118), 1f).apply { leftMargin = dp(7) })
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(statCard("0%", t("ВИНРЕЙТ", "WIN RATE"), cyan), LinearLayout.LayoutParams(0, dp(118), 1f).apply { rightMargin = dp(7) })
        row2.addView(statCard("0,0 ч", t("ВРЕМЯ", "TIME"), Color.rgb(255, 190, 65)), LinearLayout.LayoutParams(0, dp(118), 1f).apply { leftMargin = dp(7) })
        grid.addView(row1); grid.addView(row2)
        page.addView(grid)
        val history = card()
        history.minimumHeight = dp(155)
        history.gravity = Gravity.CENTER
        history.addView(label(t("Пока нет завершённых матчей", "No completed matches yet"), 14f, muted).apply { gravity = Gravity.CENTER })
        page.addView(history)
    }

    private fun statCard(value: String, caption: String, color: Int): LinearLayout {
        val box = card()
        box.gravity = Gravity.CENTER
        box.addView(label(value, 29f, color, true).apply { gravity = Gravity.CENTER })
        box.addView(label(caption, 12f, muted, true).apply { gravity = Gravity.CENTER })
        return box
    }

    private fun settings() {
        addText(t("НАСТРОЙКИ", "SETTINGS"), 24f, white, true)
        section(t("ОТЛАДКА", "DEBUG"), t("Визуализация детекций", "Detection visualization"))
        val toggles = listOf(
            Triple("debug_vision", t("DEBUG VISION", "DEBUG VISION"), t("Показывать рамки детекций на экране", "Show detection boxes on screen")),
            Triple("visual_mode", t("ВИЗУАЛЬНЫЙ РЕЖИМ", "VISUAL MODE"), t("Показывать тапы и причину клика", "Show taps and click reasons")),
            Triple("smooth_move", t("ПЛАВНОЕ ПЕРЕДВИЖЕНИЕ", "SMOOTH MOVEMENT"), t("Сглаживать перемещение указателя", "Smooth pointer movement")),
            Triple("autoclick", t("АВТОКЛИКЕР", "AUTO CLICKER"), t("Режим для слабых устройств", "Mode for low-end devices")),
            Triple("bot_state", t("ПИСАТЬ СОСТОЯНИЕ БОТА", "SHOW BOT STATUS"), t("Показывать состояние рядом с панелью", "Show status beside the panel")),
            Triple("performance", t("ПРОИЗВОДИТЕЛЬНОСТЬ НЕЙРОСЕТИ", "AI PERFORMANCE"), t("FPS и реакция бота", "FPS and bot response"))
        )
        val toggleBox = card()
        toggles.forEach { item ->
            addToggle(toggleBox, item.first, item.second, item.third)
        }
        page.addView(toggleBox)

        section(t("ПЛЕЙСТАЙЛ", "PLAYSTYLE"), t("Стратегия поведения бота в бою", "Bot behavior strategy"))
        val styles = arrayOf("RUSH (Aggressive)", "Default — RIGHT", "Default — UP", "Follower", "Showdown Survivor", "Showdown Follower")
        optionCard("playstyle", styles, styles[0])

        section(t("ЯЗЫК", "LANGUAGE"), t("Язык интерфейса", "Interface language"))
        optionCard("language_choice", arrayOf("Русский", "English"), if (english) "English" else "Русский") { selected ->
            english = selected == "English"
            prefs.edit().putBoolean("english", english).apply()
            showTab()
        }

        section(t("МОДЕЛИ ДЕТЕКЦИИ", "DETECTION MODELS"), "")
        optionCard("model", arrayOf(t("ЛЕГКОВЕСНАЯ МОДЕЛЬ", "LIGHTWEIGHT MODEL"), t("ТЯЖЁЛАЯ МОДЕЛЬ", "HEAVY MODEL")), t("ЛЕГКОВЕСНАЯ МОДЕЛЬ", "LIGHTWEIGHT MODEL"))

        section(t("РАЗРЕШЕНИЯ", "PERMISSIONS"), t("Доступность и отображение поверх окон", "Accessibility and display over apps"))
        val permissions = card()
        permissionButton(permissions, t("ЗАХВАТ ЭКРАНА", "SCREEN CAPTURE")) { requestScreenCapture() }
        permissionButton(permissions, t("ПОВЕРХ ДРУГИХ ОКОН", "DISPLAY OVER OTHER APPS")) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        permissionButton(permissions, t("СЛУЖБА ДОСТУПНОСТИ", "ACCESSIBILITY SERVICE")) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        page.addView(permissions)
        addText("ROUZ AI", 12f, muted, true, Gravity.CENTER)
    }

    private fun section(title: String, subtitle: String) {
        addText(title, 13f, white, true)
        if (subtitle.isNotEmpty()) addText(subtitle, 12f, muted, false)
    }

    private fun addToggle(parent: LinearLayout, key: String, title: String, description: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(title, 14f, white, true))
        texts.addView(label(description, 11f, muted))
        row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        val toggle = Switch(this).apply {
            isChecked = prefs.getBoolean(key, key == "performance")
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
            buttonTintList = android.content.res.ColorStateList.valueOf(cyan)
        }
        row.addView(toggle)
        parent.addView(row)
    }

    private fun optionCard(key: String, options: Array<String>, defaultValue: String, onSelected: ((String) -> Unit)? = null) {
        val box = card()
        val saved = prefs.getString(key, defaultValue) ?: defaultValue
        options.forEach { option ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }
            row.addView(label(option, 14f, if (option == saved) cyan else white, true), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(label(if (option == saved) t("ВЫБРАНО", "SELECTED") else t("ВЫБРАТЬ", "SELECT"), 10f, if (option == saved) bg else muted, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (option == saved) cyan else panelLight, 18)
                setPadding(dp(13), dp(10), dp(13), dp(10))
            })
            row.setOnClickListener {
                prefs.edit().putString(key, option).apply()
                onSelected?.invoke(option) ?: showTab()
            }
            box.addView(row)
        }
        page.addView(box)
    }

    private fun permissionButton(parent: LinearLayout, title: String, action: () -> Unit) {
        val b = actionButton(title)
        b.textSize = 12f
        b.setOnClickListener { action() }
        parent.addView(b, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(8) })
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), 4102)
    }

    @Deprecated("Legacy result callback used for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4102) {
            val message = if (resultCode == RESULT_OK && data != null)
                t("Разрешение выдано для текущей сессии. Анализ экрана ещё не подключён.", "Permission granted for this session. Screen analysis is not connected yet.")
            else t("Разрешение не выдано.", "Permission was not granted.")
            AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show()
        }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = bordered(panel, 20, Color.rgb(49, 83, 117))
        val p = LinearLayout.LayoutParams(-1, -2)
        p.bottomMargin = dp(12)
        layoutParams = p
    }

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, gravity: Int = Gravity.START) {
        val v = label(value, size, color, bold)
        v.gravity = gravity
        v.setPadding(dp(2), dp(9), dp(2), dp(8))
        page.addView(v)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        }

    private fun actionButton(value: String): Button = Button(this).apply {
        text = value
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(25, 111, 190), 22)
        isAllCaps = false
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun bordered(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
