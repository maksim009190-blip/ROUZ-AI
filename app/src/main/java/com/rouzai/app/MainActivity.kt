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
    private val cyan = Color.rgb(52, 220, 235)
    private val bg = Color.rgb(9, 15, 27)
    private val panel = Color.rgb(25, 34, 52)
    private val muted = Color.rgb(155, 171, 190)
    private lateinit var page: LinearLayout
    private lateinit var pageScroll: ScrollView
    private var tab = 0
    private var game = "Brawl Stars"
    private var screenGranted = false
    private var english = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        english = prefs.getBoolean("english", false)
        game = prefs.getString("game", "Brawl Stars") ?: "Brawl Stars"
        if (!prefs.contains("language_selected")) chooseLanguage(true) else buildApp()
    }

    override fun onResume() {
        super.onResume()
        if (::page.isInitialized && tab == 0) showTab()
    }

    private fun chooseLanguage(first: Boolean) {
        val choices = arrayOf("Русский", "English")
        AlertDialog.Builder(this).setTitle("Выберите язык приложения / Choose app language")
            .setItems(choices) { _, which ->
                english = which == 1
                prefs.edit().putBoolean("english", english).putBoolean("language_selected", true).apply()
                if (first) buildApp() else showTab()
            }.setCancelable(!first).show()
    }

    private fun t(ru: String, en: String): String = if (english) en else ru

    private fun buildApp() {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val header = TextView(this).apply {
            text = "ROUZ AI"
            textSize = 29f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(cyan)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(12))
        }
        shell.addView(header, LinearLayout.LayoutParams(-1, dp(64)))
        pageScroll = ScrollView(this).apply { isFillViewport = true }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(18))
        }
        pageScroll.addView(page)
        shell.addView(pageScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.rgb(15, 23, 39))
        }
        val labels = arrayOf(t("Главная", "Home"), t("Статистика", "Stats"), t("Настройки", "Settings"))
        labels.forEachIndexed { index, label ->
            val b = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (tab == index) cyan else muted)
                setPadding(0, dp(12), 0, dp(12))
                setOnClickListener { tab = index; showTab() }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        shell.addView(nav, LinearLayout.LayoutParams(-1, dp(64)))
        setContentView(shell)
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
        addText(t("ТВОЙ ИГРОВОЙ ИИ-ПОМОЩНИК", "YOUR AI GAMING COMPANION"), 21f, Color.WHITE, true, Gravity.CENTER)
        addText(t("Выбери игру", "Choose a game"), 14f, muted, false)
        gameCard("Brawl Stars", t("Тактика, анализ матча и подсказки", "Tactics, match analysis and tips"))
        gameCard("Black Russia", t("Помощник и игровые подсказки", "Assistant and game tips"))
        addText(t("БЫСТРЫЙ ДОСТУП", "QUICK ACCESS"), 12f, cyan, true)
        settingCard(t("Разрешения", "Permissions"), t("Настрой доступ к экрану и панели ROUZ AI", "Set up screen access and the ROUZ AI overlay")) { tab = 2; showTab() }
        settingCard(t("Настройки детекции", "Detection settings"), t("Визуализация и модели", "Visualization and models")) { tab = 2; showTab() }
        addText(t("Анализ экрана пока не запущен. Сначала настрой разрешения.", "Screen analysis is not running yet. Set up permissions first."), 12f, muted, false)
    }

    private fun gameCard(name: String, subtitle: String) {
        val selected = game == name
        val box = card()
        val title = TextView(this).apply {
            text = (if (selected) "✓  " else "") + name
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (selected) cyan else Color.WHITE)
        }
        box.addView(title)
        box.addView(label(subtitle, 12f, muted))
        box.setOnClickListener { game = name; prefs.edit().putString("game", name).apply(); showTab() }
        page.addView(box)
    }

    private fun stats() {
        addText(t("Статистика", "Statistics"), 23f, Color.WHITE, true)
        val box = card()
        box.addView(label(t("ПОКАЗАТЕЛИ", "OVERVIEW"), 12f, cyan))
        box.addView(label(t("Матчи: пока нет данных", "Matches: no data yet"), 15f, Color.WHITE))
        box.addView(label(t("Победы: пока нет данных", "Wins: no data yet"), 15f, Color.WHITE))
        box.addView(label(t("Точность детекции: не измерена", "Detection accuracy: not measured"), 15f, Color.WHITE))
        page.addView(box)
        addText(t("Статистика появится после подключения анализа игровых кадров.", "Statistics will appear after game-frame analysis is connected."), 13f, muted, false)
    }

    private fun settings() {
        addText(t("Настройки", "Settings"), 23f, Color.WHITE, true)
        addText(t("ДЕТЕКЦИЯ И ПОВЕДЕНИЕ", "DETECTION & BEHAVIOR"), 12f, cyan, true)
        settingCard(t("Визуализация детекций", "Detection visualization"), t("Отображение найденных объектов на экране", "Show detected objects on screen")) {
            val current = prefs.getBoolean("visual", true)
            AlertDialog.Builder(this).setTitle(t("Визуализация детекций", "Detection visualization"))
                .setSingleChoiceItems(arrayOf(t("Включена", "Enabled"), t("Выключена", "Disabled")), if (current) 0 else 1) { d, which ->
                    prefs.edit().putBoolean("visual", which == 0).apply(); d.dismiss(); showTab()
                }.setNegativeButton(t("Отмена", "Cancel"), null).show()
        }
        settingCard(t("Плейстайл", "Playstyle"), prefs.getString("playstyle", t("Сбалансированный", "Balanced")) ?: "") {
            chooseOption(t("Плейстайл", "Playstyle"), arrayOf(t("Агрессивный", "Aggressive"), t("Сбалансированный", "Balanced"), t("Осторожный", "Defensive")), "playstyle")
        }
        settingCard(t("Стратегия поведения бота в бою", "Bot battle strategy"), prefs.getString("strategy", t("Адаптивная", "Adaptive")) ?: "") {
            chooseOption(t("Стратегия поведения", "Behavior strategy"), arrayOf(t("Адаптивная", "Adaptive"), t("Атакующая", "Attack-focused"), t("Защитная", "Defensive"), t("Поддержка команды", "Team support")), "strategy")
        }
        addText(t("ПРИЛОЖЕНИЕ", "APP"), 12f, cyan, true)
        settingCard(t("Язык интерфейса", "Interface language"), t(if (english) "English" else "Русский", if (english) "English" else "Русский")) { chooseLanguage(false) }
        settingCard(t("Модели детекции", "Detection models"), prefs.getString("model", "ROUZ Vision") ?: "ROUZ Vision") {
            chooseOption(t("Модели детекции", "Detection models"), arrayOf("ROUZ Vision", "Lightweight", "High accuracy"), "model")
        }
        settingCard(t("Разрешения", "Permissions"), t("Захват экрана, поверх приложений, жесты", "Screen capture, overlay and gestures")) { permissions() }
        addText(t("Некоторые функции появятся после подключения моделей анализа.", "Some features will be available after analysis models are connected."), 11f, muted, false)
    }

    private fun chooseOption(title: String, options: Array<String>, key: String) {
        val saved = prefs.getString(key, null)
        val checked = options.indexOf(saved).let { if (it < 0) 0 else it }
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options, checked) { d, which ->
            prefs.edit().putString(key, options[which]).apply(); d.dismiss(); showTab()
        }.setNegativeButton(t("Отмена", "Cancel"), null).show()
    }

    private fun permissions() {
        page.removeAllViews()
        addText(t("Разрешения", "Permissions"), 23f, Color.WHITE, true)
        addText(t("Выдавай доступ только если хочешь использовать соответствующую функцию.", "Grant access only if you want to use the related feature."), 13f, muted, false)
        permissionCard(t("Захват экрана", "Screen capture"), t("Системный запрос Android для передачи изображения экрана.", "Android system prompt to share the screen image.")) { requestScreenCapture() }
        permissionCard(t("Поверх других приложений", "Display over other apps"), t("Для плавающей панели ROUZ AI.", "For the ROUZ AI floating panel.")) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        permissionCard(t("Специальные возможности", "Accessibility gestures"), t("Необязательно. Жесты должны запускаться только по твоей команде.", "Optional. Gestures should run only on your command.")) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        val back = button(t("НАЗАД К НАСТРОЙКАМ", "BACK TO SETTINGS"))
        back.setOnClickListener { showTab() }
        page.addView(back, lp(-1, 50))
    }

    private fun permissionCard(title: String, desc: String, action: () -> Unit) {
        val box = card()
        box.addView(label(title, 17f, Color.WHITE, true))
        box.addView(label(desc, 12f, muted))
        val b = button(t("ОТКРЫТЬ", "OPEN"))
        b.setOnClickListener { action() }
        box.addView(b, lp(-1, 46))
        page.addView(box)
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), 4102)
    }

    @Deprecated("Legacy result callback used for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4102) {
            screenGranted = resultCode == RESULT_OK && data != null
            AlertDialog.Builder(this).setMessage(if (screenGranted) t("Разрешение на захват экрана выдано для этой сессии. Постоянный анализ ещё не запущен.", "Screen capture permission granted for this session. Continuous analysis is not running yet.") else t("Разрешение не выдано.", "Permission was not granted."))
                .setPositiveButton("OK", null).show()
        }
    }

    private fun settingCard(title: String, subtitle: String, action: () -> Unit) {
        val box = card()
        box.addView(label(title, 16f, Color.WHITE, true))
        box.addView(label(subtitle, 12f, muted))
        box.setOnClickListener { action() }
        page.addView(box)
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(15), dp(16), dp(15))
        background = rounded(panel, 18)
        elevation = dp(2).toFloat()
        val p = lp(-1, -2); p.bottomMargin = dp(11); layoutParams = p
    }

    private fun addText(value: String, size: Float, color: Int, bold: Boolean, gravity: Int = Gravity.START) {
        val v = label(value, size, color, bold)
        v.gravity = gravity
        v.setPadding(dp(3), dp(8), dp(3), dp(10))
        page.addView(v)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun button(value: String): Button = Button(this).apply {
        text = value; textSize = 12f; setTextColor(cyan)
        background = rounded(Color.rgb(35, 54, 75), 13)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun lp(w: Int, h: Int) = LinearLayout.LayoutParams(w, h)
}
