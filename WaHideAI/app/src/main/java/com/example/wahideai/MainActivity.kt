package com.example.wahideai

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.CheckBox
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sp = Prefs.sp(this)
        val d = resources.displayMetrics.density
        fun dp(n: Int) = (n * d).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        fun text(s: String, size: Float = 15f, bold: Boolean = false) = TextView(this).apply {
            this.text = s
            textSize = size
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(4))
        }

        col.addView(text("WA Hide AI", 24f, true))
        col.addView(text(
            "Hides the Meta AI floating button in WhatsApp by covering it with a patch " +
                "that matches the background.\n\n" +
                "1. Tap the button below and enable \"WA Hide AI\" under Accessibility " +
                "(Installed apps / Downloaded apps).\n" +
                "2. If Android says the setting is restricted: Settings > Apps > WA Hide AI > " +
                "\u22EE menu > Allow restricted settings, then try again.\n" +
                "3. Open WhatsApp."
        ))

        status = text("", 15f, true)
        col.addView(status)

        col.addView(Button(this).apply {
            text = "Open Accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })

        col.addView(text("Patch colour", 17f, true))
        val group = RadioGroup(this)
        val names = listOf("Auto (follow phone dark mode)", "Always light (white)", "Always dark")
        names.forEachIndexed { i, n ->
            group.addView(RadioButton(this).apply { text = n; id = 1000 + i })
        }
        group.check(1000 + sp.getInt(Prefs.MODE, 0))
        col.addView(group)

        col.addView(text("Custom colour (optional hex, e.g. #0B141A)"))
        val colorEt = EditText(this).apply {
            setText(sp.getString(Prefs.COLOR, ""))
            setSingleLine()
        }
        col.addView(colorEt)

        col.addView(text("Extra button descriptions to hide (optional, comma separated). " +
            "Use this if your WhatsApp language/version labels the button differently."))
        val kwEt = EditText(this).apply {
            setText(sp.getString(Prefs.KEYWORDS, ""))
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "e.g. meta ai, ask ai"
        }
        col.addView(kwEt)

        col.addView(Button(this).apply {
            text = "Save"
            setOnClickListener {
                val mode = group.checkedRadioButtonId - 1000
                sp.edit()
                    .putInt(Prefs.MODE, if (mode in 0..2) mode else 0)
                    .putString(Prefs.COLOR, colorEt.text.toString().trim())
                    .putString(Prefs.KEYWORDS, kwEt.text.toString().trim())
                    .apply()
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
            }
        })

        col.addView(text("Troubleshooting", 17f, true))
        col.addView(text("1. Tick the box below. 2. Open WhatsApp on the chats screen where the " +
            "button shows. 3. Come back here, tap Show recorded buttons, then Copy and send it to me."))
        col.addView(CheckBox(this).apply {
            text = "Record buttons seen in WhatsApp"
            isChecked = sp.getBoolean(Prefs.DEBUG, false)
            setOnCheckedChangeListener { _, on -> sp.edit().putBoolean(Prefs.DEBUG, on).apply() }
        })
        val dumpView = TextView(this).apply {
            textSize = 11f
            setTextIsSelectable(true)
        }
        col.addView(Button(this).apply {
            text = "Show recorded buttons"
            setOnClickListener {
                val s = Prefs.dumpSp(this@MainActivity).getString("dump", "").orEmpty()
                dumpView.text = if (s.isEmpty()) "Nothing recorded yet." else s
            }
        })
        col.addView(Button(this).apply {
            text = "Copy"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("dump", dumpView.text))
                Toast.makeText(this@MainActivity, "Copied", Toast.LENGTH_SHORT).show()
            }
        })
        col.addView(dumpView)

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty().contains("$packageName/${HideService::class.java.name}")
        status.text = if (enabled) "Status: ACTIVE" else "Status: not enabled yet"
        status.visibility = View.VISIBLE
    }
}
