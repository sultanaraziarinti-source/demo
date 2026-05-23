package com.example.my_application

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DetailActivity : AppCompatActivity() {

    private val units: List<String> = (1..5).flatMap { floor ->
        listOf("a", "b", "c").map { "$floor$it" }
    }

    private val monthNames = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dayFormat = SimpleDateFormat("d MMM", Locale.getDefault())

    private lateinit var store: MessageStore
    private var selectedUnit: String = "1a"
    private var year: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        store = MessageStore(this)
        year = Calendar.getInstance().get(Calendar.YEAR)

        findViewById<TextView>(R.id.yearLabel).text = getString(R.string.label_year, year)
        findViewById<View>(R.id.backButton).setOnClickListener { finish() }

        buildUnitSelector()
        renderMonths()
    }

    private fun buildUnitSelector() {
        val container = findViewById<LinearLayout>(R.id.unitSelector)
        container.removeAllViews()
        val density = resources.displayMetrics.density

        for (unitId in units) {
            val chip = TextView(this).apply {
                text = unitId.uppercase()
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
                setPadding(
                    (18 * density).toInt(),
                    (10 * density).toInt(),
                    (18 * density).toInt(),
                    (10 * density).toInt()
                )
            }
            applyChipStyle(chip, unitId == selectedUnit)

            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins((4 * density).toInt(), 0, (4 * density).toInt(), 0)
            }
            chip.layoutParams = lp

            chip.setOnClickListener {
                if (selectedUnit != unitId) {
                    selectedUnit = unitId
                    buildUnitSelector()
                    renderMonths()
                }
            }
            container.addView(chip)
        }
    }

    private fun applyChipStyle(chip: TextView, selected: Boolean) {
        val density = resources.displayMetrics.density
        val purple = ContextCompat.getColor(this, R.color.nav_purple)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 22f * density
            if (selected) {
                setColor(purple)
                setStroke((1 * density).toInt(), purple)
            } else {
                setColor(Color.WHITE)
                setStroke((1 * density).toInt(), purple)
            }
        }
        chip.background = bg
        chip.setTextColor(if (selected) Color.WHITE else purple)
    }

    private fun renderMonths() {
        val container = findViewById<LinearLayout>(R.id.monthsContainer)
        container.removeAllViews()
        val density = resources.displayMetrics.density

        val markedForYear = store.markedDates(selectedUnit)
            .filter { it.startsWith("$year-") }
            .sorted()

        val byMonth: Map<Int, List<String>> = markedForYear.groupBy {
            it.substring(5, 7).toIntOrNull() ?: 0
        }

        for (monthIndex in 1..12) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = ContextCompat.getDrawable(
                    this@DetailActivity, R.drawable.bg_detail_item
                )
                elevation = 2 * density
                setPadding(
                    (16 * density).toInt(),
                    (14 * density).toInt(),
                    (16 * density).toInt(),
                    (14 * density).toInt()
                )
            }
            val boxLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (12 * density).toInt()) }
            box.layoutParams = boxLp

            val datesInMonth = byMonth[monthIndex].orEmpty()
            box.addView(buildMonthHeader(monthIndex, datesInMonth.size))

            if (datesInMonth.isEmpty()) {
                val empty = TextView(this).apply {
                    text = getString(R.string.no_notes_for_month, monthNames[monthIndex - 1])
                    setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.text_muted))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setPadding(0, (8 * density).toInt(), 0, 0)
                }
                box.addView(empty)
            } else {
                for (iso in datesInMonth) {
                    val entry = store.getEntry(selectedUnit, iso)
                    box.addView(buildEntryRow(iso, entry))
                }
            }
            container.addView(box)
        }
    }

    private fun buildMonthHeader(monthIndex: Int, count: Int): View {
        val density = resources.displayMetrics.density
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = getString(R.string.month_year, monthNames[monthIndex - 1], year)
            setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.text_primary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        }



        row.addView(title)

        val badge = TextView(this).apply {
            text = if (count == 0) "—" else count.toString()
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            minWidth = (28 * density).toInt()
            setPadding(
                (10 * density).toInt(),
                (4 * density).toInt(),
                (10 * density).toInt(),
                (4 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f * density
                setColor(
                    if (count == 0)
                        ContextCompat.getColor(this@DetailActivity, R.color.text_muted)
                    else
                        ContextCompat.getColor(this@DetailActivity, R.color.nav_purple)
                )
            }
        }
        row.addView(badge)
        return row
    }

    private fun buildEntryRow(iso: String, entry: MessageEntry?): View {
        val density = resources.displayMetrics.density

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (10 * density).toInt(), 0, 0)
        }

        val tick = TextView(this).apply {
            text = "✓"
            setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.brand_green))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                (24 * density).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        wrap.addView(tick)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        }

        val dateLabel = TextView(this).apply {
            text = formatDay(iso)
            setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.text_primary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
        }
        column.addView(dateLabel)

        val name = entry?.name.orEmpty()
        val amount = entry?.amount.orEmpty()
        if (name.isNotEmpty() || amount.isNotEmpty()) {
            val nameAmount = TextView(this).apply {
                text = when {
                    name.isNotEmpty() && amount.isNotEmpty() ->
                        getString(R.string.label_name_amount, name, amount)
                    name.isNotEmpty() -> name
                    else -> amount
                }
                setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.nav_purple))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(null, Typeface.BOLD)
                setPadding(0, (2 * density).toInt(), 0, 0)
            }
            column.addView(nameAmount)
        }

        val message = entry?.message.orEmpty()
        if (message.isNotEmpty()) {
            val msgLabel = TextView(this).apply {
                text = message
                setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, (2 * density).toInt(), 0, 0)
            }
            column.addView(msgLabel)
        }
        wrap.addView(column)
        return wrap
    }

    private fun formatDay(iso: String): String {
        return try {
            val parsed = isoFormat.parse(iso) ?: return iso
            dayFormat.format(parsed)
        } catch (_: Exception) {
            iso
        }
    }
}