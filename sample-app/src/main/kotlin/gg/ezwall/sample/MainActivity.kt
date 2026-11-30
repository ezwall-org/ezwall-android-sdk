package gg.ezwall.sample

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import gg.ezwall.sdk.Ezwall
import gg.ezwall.sdk.EzwallConfig
import gg.ezwall.sdk.EzwallError
import gg.ezwall.sdk.EzwallListener
import gg.ezwall.sdk.EzwallOptions
import gg.ezwall.sdk.EzwallView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Demo "Gem Game" for end-to-end physical-device QA of the Ezwall Android SDK.
 * Pre-filled with https://dev.ezwall.org; remembers settings in SharedPreferences.
 */
class MainActivity : Activity() {
    private lateinit var baseUrlInput: EditText
    private lateinit var placementIdInput: EditText
    private lateinit var userIdInput: EditText
    private lateinit var sessionUrlInput: EditText
    private lateinit var collectGaidCheck: CheckBox
    private lateinit var logOutput: TextView
    private lateinit var quickFieldsContainer: LinearLayout
    private lateinit var secureFieldsContainer: LinearLayout

    private var selectedMode = MODE_QUICK
    private var selectedView = EzwallView.ALL
    private val logs = ArrayDeque<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        loadSavedSettings()
        appendLog("Ready. Enter an approved Android placement UUID and tap Earn Free Gems.")
    }

    private fun buildUi(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F5FBF7"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        // Mock game header card
        val gameCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBox(Color.parseColor("#183B56"), dp(16))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        gameCard.addView(TextView(this).apply {
            text = "DEMO GAME · EZWALL ANDROID SDK"
            setTextColor(Color.parseColor("#8CECB8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
        })
        gameCard.addView(TextView(this).apply {
            text = "250 Gems"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        })
        gameCard.addView(TextView(this).apply {
            text = "Test opening the Ezwall offerwall, launching offers to Google Play, and running surveys."
            setTextColor(Color.parseColor("#D1DCE5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        })

        val earnButton = Button(this).apply {
            text = "Earn Free Gems"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            background = roundedBox(Color.parseColor("#20D472"), dp(12))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(16) }
            setOnClickListener { launchWall() }
        }
        gameCard.addView(earnButton)
        root.addView(gameCard)

        // Settings card
        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBox(Color.WHITE, dp(14), Color.parseColor("#DCE6DF"))
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(16) }
        }

        formCard.addView(sectionTitle("Environment & Launch Mode"))
        formCard.addView(fieldLabel("Ezwall Base URL"))
        baseUrlInput = styledInput("https://dev.ezwall.org", InputType.TYPE_TEXT_VARIATION_URI)
        formCard.addView(baseUrlInput)

        // Quick vs Secure mode selector
        val modeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            setPadding(0, dp(10), 0, dp(4))
        }
        val rbQuick = RadioButton(this).apply { id = View.generateViewId(); text = "Quick launch"; isChecked = true }
        val rbSecure = RadioButton(this).apply { id = View.generateViewId(); text = "Secure session URL" }
        modeGroup.addView(rbQuick)
        modeGroup.addView(rbSecure)
        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedMode = if (checkedId == rbSecure.id) MODE_SECURE else MODE_QUICK
            updateModeVisibility()
        }
        formCard.addView(modeGroup)

        quickFieldsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        quickFieldsContainer.addView(fieldLabel("Placement UUID (approved Android placement)"))
        placementIdInput = styledInput("11111111-1111-4111-8111-111111111111", InputType.TYPE_CLASS_TEXT)
        quickFieldsContainer.addView(placementIdInput)

        quickFieldsContainer.addView(fieldLabel("External User ID"))
        userIdInput = styledInput("demo-player-1", InputType.TYPE_CLASS_TEXT)
        quickFieldsContainer.addView(userIdInput)

        quickFieldsContainer.addView(fieldLabel("Wall sections"))
        val viewGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val rbAll = RadioButton(this).apply { id = View.generateViewId(); text = "All"; isChecked = true }
        val rbOffers = RadioButton(this).apply { id = View.generateViewId(); text = "Offers" }
        val rbSurveys = RadioButton(this).apply { id = View.generateViewId(); text = "Surveys" }
        viewGroup.addView(rbAll)
        viewGroup.addView(rbOffers)
        viewGroup.addView(rbSurveys)
        viewGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedView = when (checkedId) {
                rbOffers.id -> EzwallView.OFFERS
                rbSurveys.id -> EzwallView.SURVEYS
                else -> EzwallView.ALL
            }
        }
        quickFieldsContainer.addView(viewGroup)
        formCard.addView(quickFieldsContainer)

        secureFieldsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        secureFieldsContainer.addView(fieldLabel("Single-use Session URL (from POST /api/v1/partner/sessions)"))
        sessionUrlInput = styledInput("https://dev.ezwall.org/wall/<id>#s=<code...>", InputType.TYPE_TEXT_VARIATION_URI)
        secureFieldsContainer.addView(sessionUrlInput)
        formCard.addView(secureFieldsContainer)

        collectGaidCheck = CheckBox(this).apply {
            text = "Collect optional Google Advertising ID (GAID)"
            isChecked = true
            setPadding(0, dp(10), 0, 0)
        }
        formCard.addView(collectGaidCheck)
        root.addView(formCard)

        // SDK Event Log card
        val logCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBox(Color.WHITE, dp(14), Color.parseColor("#DCE6DF"))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(16) }
        }
        logCard.addView(sectionTitle("SDK Event Log"))
        logOutput = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#183B56"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(6), 0, 0)
        }
        logCard.addView(logOutput)
        root.addView(logCard)

        scroll.addView(root)
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            val topInset: Int
            val bottomInset: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                topInset = bars.top
                bottomInset = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                topInset = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottomInset = insets.systemWindowInsetBottom
            }
            view.setPadding(0, topInset, 0, bottomInset)
            insets
        }
        scroll.requestApplyInsets()
        return scroll
    }

    private fun updateModeVisibility() {
        quickFieldsContainer.visibility = if (selectedMode == MODE_QUICK) View.VISIBLE else View.GONE
        secureFieldsContainer.visibility = if (selectedMode == MODE_SECURE) View.VISIBLE else View.GONE
    }

    private fun launchWall() {
        val baseUrl = baseUrlInput.text.toString().trim()
        val collectGaid = collectGaidCheck.isChecked
        saveSettings()

        try {
            Ezwall.configure(EzwallConfig(baseUrl = baseUrl, collectGaid = collectGaid))
        } catch (ex: IllegalArgumentException) {
            appendLog("ERROR configure: ${ex.message}")
            return
        }

        val listener = object : EzwallListener {
            override fun onOpened() {
                appendLog("onOpened() [collectGaid=$collectGaid]")
            }

            override fun onClosed() {
                appendLog("onClosed()")
            }

            override fun onError(error: EzwallError) {
                appendLog("onError(${error.code}): ${error.message}")
            }
        }

        if (selectedMode == MODE_QUICK) {
            val placementId = placementIdInput.text.toString().trim()
            val userId = userIdInput.text.toString().trim()
            appendLog("Launching Quick mode (view=$selectedView)...")
            Ezwall.showOfferwall(
                activity = this,
                placementId = placementId,
                externalUserId = userId,
                options = EzwallOptions(view = selectedView),
                listener = listener,
            )
        } else {
            val sessionUrl = sessionUrlInput.text.toString().trim()
            appendLog("Launching Secure session URL...")
            Ezwall.showOfferwallWithSessionUrl(
                activity = this,
                sessionUrl = sessionUrl,
                listener = listener,
            )
        }
    }

    private fun saveSettings() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BASE_URL, baseUrlInput.text.toString().trim())
            .putString(KEY_PLACEMENT_ID, placementIdInput.text.toString().trim())
            .putString(KEY_USER_ID, userIdInput.text.toString().trim())
            .putBoolean(KEY_COLLECT_GAID, collectGaidCheck.isChecked)
            .apply()
    }

    private fun loadSavedSettings() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        baseUrlInput.setText(prefs.getString(KEY_BASE_URL, "https://dev.ezwall.org"))
        placementIdInput.setText(prefs.getString(KEY_PLACEMENT_ID, ""))
        userIdInput.setText(prefs.getString(KEY_USER_ID, "demo-player-1"))
        collectGaidCheck.isChecked = prefs.getBoolean(KEY_COLLECT_GAID, true)
    }

    private fun appendLog(line: String) {
        val stamp = timeFmt.format(Date())
        logs.addFirst("[$stamp] $line")
        while (logs.size > 15) logs.removeLast()
        logOutput.text = logs.joinToString("\n")
    }

    private fun sectionTitle(text: String) = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#183B56"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun fieldLabel(text: String) = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#485865"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(0, dp(10), 0, dp(4))
    }

    private fun styledInput(hintText: String, inputTypeFlags: Int) = EditText(this).apply {
        hint = hintText
        inputType = inputTypeFlags
        setSingleLine(true)
        setTextColor(Color.parseColor("#183B56"))
        setHintTextColor(Color.parseColor("#94A3B8"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        background = roundedBox(Color.parseColor("#F8FAFC"), dp(10), Color.parseColor("#CBD5E1"))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun roundedBox(fillColor: Int, radiusPx: Int, strokeColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = radiusPx.toFloat()
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        private const val PREFS = "ezwall_demo_prefs"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_PLACEMENT_ID = "placement_id"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_COLLECT_GAID = "collect_gaid"
        private const val MODE_QUICK = 0
        private const val MODE_SECURE = 1
    }
}
