package io.github.azimamdan.lilytv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** The safe screen. It runs in its own process and uses nothing of the home screen: no Compose, images or network. */
class SafeActivity : Activity() {
    private class Choice(val text: String, val run: () -> Unit)
    private class Launcher(val name: String, val component: ComponentName)

    private val focused = intArrayOf(android.R.attr.state_focused)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showStart()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        showStart()
    }

    // The manifest turns off the back gesture for this screen, so Back is a key on each Android version.
    @SuppressLint("GestureBackNavigation")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) showStart()
        return true
    }

    private fun showStart() {
        val launchers = otherLaunchers()
        show(
            getString(R.string.safe_title),
            getString(R.string.safe_text),
            listOfNotNull(
                Choice(getString(R.string.try_again)) {
                    FailedStarts(this).allowOneMore()
                    startHomeScreen()
                },
                Choice(getString(R.string.open_android_settings)) { open(Intent(Settings.ACTION_SETTINGS)) },
                Choice(getString(R.string.open_another_launcher)) { showLaunchers(launchers) }
                    .takeIf { launchers.isNotEmpty() },
                Choice(getString(R.string.reset)) { askReset() },
            ),
        )
    }

    private fun showLaunchers(launchers: List<Launcher>) = show(
        getString(R.string.open_another_launcher),
        null,
        launchers.map { launcher ->
            Choice(launcher.name) {
                open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(launcher.component))
            }
        },
    )

    private fun askReset() = show(
        getString(R.string.reset),
        getString(R.string.reset_text),
        listOf(
            Choice(getString(R.string.keep_everything)) { showStart() },
            Choice(getString(R.string.reset)) {
                // Everything of LilyTV is in these folders, also the number of failed starts.
                listOf(filesDir, cacheDir).forEach { folder -> folder.listFiles()?.forEach { it.deleteRecursively() } }
                startHomeScreen()
            },
        ),
    )

    private fun startHomeScreen() {
        open(Intent().setClassName(this, "io.github.azimamdan.lilytv.HomeActivity"))
        finish()
    }

    private fun open(intent: Intent) {
        val _ = runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun otherLaunchers(): List<Launcher> = runCatching {
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            // Android settings have an empty home screen for the start of the TV, with a priority below zero.
            .filter { it.activityInfo.packageName != packageName && it.priority >= 0 }
            .map { Launcher(it.loadLabel(packageManager).toString(), ComponentName(it.activityInfo.packageName, it.activityInfo.name)) }
    }.getOrDefault(emptyList())

    private fun show(title: String, text: String?, choices: List<Choice>) {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(120), dp(75), dp(48), dp(27))
        }
        column.addView(label(title, 32f, Color.WHITE), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        if (text != null) {
            column.addView(
                label(text, 18f, Color.rgb(0xB8, 0xB8, 0xB8)),
                LinearLayout.LayoutParams(dp(550), WRAP_CONTENT).apply { topMargin = dp(10) },
            )
        }
        choices.forEachIndexed { index, choice ->
            column.addView(
                button(choice),
                LinearLayout.LayoutParams(dp(450), dp(42)).apply { topMargin = dp(if (index == 0) 28 else 10) },
            )
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            isFocusable = false
            addView(column)
        })
        column.getChildAt(column.childCount - choices.size).requestFocus()
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
    }

    private fun button(choice: Choice) = Button(this, null, 0).apply {
        text = choice.text
        textSize = 18f
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(17), 0, dp(17), 0)
        isFocusable = true
        isFocusableInTouchMode = true
        defaultFocusHighlightEnabled = false
        setTextColor(ColorStateList(arrayOf(focused, intArrayOf()), intArrayOf(Color.BLACK, Color.WHITE)))
        background = StateListDrawable().apply {
            addState(focused, GradientDrawable().apply { setColor(Color.WHITE) })
            addState(intArrayOf(), GradientDrawable().apply { setStroke(dp(1), Color.rgb(0x77, 0x77, 0x77)) })
        }
        setOnClickListener { choice.run() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
