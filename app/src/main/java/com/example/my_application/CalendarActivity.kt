package com.example.my_application

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private lateinit var unitId: String
    private lateinit var store: MessageStore

    private val today: Calendar = Calendar.getInstance()
    private val cursor: Calendar = Calendar.getInstance()
    private var selectedDate: String? = null

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val prettyFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
    private val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val markedDates = mutableSetOf<String>()
    private val dayCells = mutableMapOf<String, View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        unitId = intent.getStringExtra(EXTRA_UNIT) ?: "1a"
        store = MessageStore(this)

        findViewById<TextView>(R.id.headerTitle).text =
            getString(R.string.title_calendar, unitId.uppercase())

        clampCursorToRange()
        updateMonthLabel()
        updateNavButtonsState()

        findViewById<View>(R.id.backButton).setOnClickListener { finish() }
        findViewById<View>(R.id.prevMonthButton).setOnClickListener { stepMonth(-1) }
        findViewById<View>(R.id.nextMonthButton).setOnClickListener { stepMonth(1) }
        findViewById<View>(R.id.monthLabel).setOnClickListener { showMonthYearPicker() }

        buildWeekdayHeader()
        refreshCalendar()

        findViewById<View>(R.id.saveButton).setOnClickListener { onSaveClicked() }
        findViewById<View>(R.id.deleteButton).setOnClickListener { onDeleteClicked() }
    }

    private fun clampCursorToRange() {
        val year = cursor.get(Calendar.YEAR)
        if (year < MIN_YEAR) {
            cursor.set(MIN_YEAR, Calendar.JANUARY, 1)
        } else if (year > MAX_YEAR) {
            cursor.set(MAX_YEAR, Calendar.DECEMBER, 1)
        }
    }

    private fun stepMonth(delta: Int) {
        val candidate = (cursor.clone() as Calendar).apply { add(Calendar.MONTH, delta) }
        val y = candidate.get(Calendar.YEAR)
        if (y < MIN_YEAR || y > MAX_YEAR) return
        cursor.time = candidate.time
        clearInputs()
        updateMonthLabel()
        updateNavButtonsState()
        refreshCalendar()
    }

    private fun jumpTo(year: Int, monthZeroBased: Int) {
        cursor.set(year, monthZeroBased, 1)
        clearInputs()
        updateMonthLabel()
        updateNavButtonsState()
        refreshCalendar()
    }

    private fun clearInputs() {
        selectedDate = null
        findViewById<TextView>(R.id.selectedDateValue).text = ""
        findViewById<TextView>(R.id.selectedDateLabel).text = getString(R.string.label_pick_date)
        findViewById<EditText>(R.id.messageInput).setText("")
        findViewById<EditText>(R.id.nameInput).setText("")
        findViewById<EditText>(R.id.amountInput).setText("")
        findViewById<View>(R.id.deleteButton).visibility = View.GONE
    }

    private fun updateMonthLabel() {
        findViewById<TextView>(R.id.monthLabel).text = monthFormat.format(cursor.time)
    }

    private fun updateNavButtonsState() {
        val y = cursor.get(Calendar.YEAR)
        val m = cursor.get(Calendar.MONTH)
        val canPrev = !(y == MIN_YEAR && m == Calendar.JANUARY)
        val canNext = !(y == MAX_YEAR && m == Calendar.DECEMBER)
        findViewById<TextView>(R.id.prevMonthButton).apply {
            isEnabled = canPrev
            alpha = if (canPrev) 1f else 0.35f
        }
        findViewById<TextView>(R.id.nextMonthButton).apply {
            isEnabled = canNext
            alpha = if (canNext) 1f else 0.35f
        }
    }

    private fun showMonthYearPicker() {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(pad, pad, pad, pad)
            gravity = Gravity.CENTER
        }

        val monthNames = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        val monthPicker = NumberPicker(this).apply {
            minValue = 0
            maxValue = 11
            displayedValues = monthNames
            value = cursor.get(Calendar.MONTH)
            wrapSelectorWheel = true
        }
        val yearPicker = NumberPicker(this).apply {
            minValue = MIN_YEAR
            maxValue = MAX_YEAR
            value = cursor.get(Calendar.YEAR)
            wrapSelectorWheel = false
        }

        val lp = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )
        container.addView(monthPicker, lp)
        container.addView(yearPicker, LinearLayout.LayoutParams(lp))

        AlertDialog.Builder(this)
            .setTitle("Go to month")
            .setView(container)
            .setPositiveButton("Go") { _, _ ->
                jumpTo(yearPicker.value, monthPicker.value)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun buildWeekdayHeader() {
        val container = findViewById<GridLayout>(R.id.weekdayHeader)
        container.removeAllViews()
        val firstDay = Calendar.getInstance().firstDayOfWeek
        val labels = arrayOfNulls<String>(7)
        val symbols = SimpleDateFormat("EEE", Locale.getDefault())
        val cal = Calendar.getInstance()
        for (i in 0 until 7) {
            cal.set(Calendar.DAY_OF_WEEK, ((firstDay - 1 + i) % 7) + 1)
            labels[i] = symbols.format(cal.time)
        }
        for (label in labels) {
            val tv = TextView(this)
            tv.text = label
            tv.gravity = Gravity.CENTER
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_muted))
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            tv.setTypeface(null, Typeface.BOLD)
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            }
            tv.layoutParams = params
            container.addView(tv)
        }
    }

    private fun refreshCalendar() {
        markedDates.clear()
        markedDates.addAll(store.markedDates(unitId))
        dayCells.clear()

        val grid = findViewById<GridLayout>(R.id.calendarGrid)
        grid.removeAllViews()

        val month = Calendar.getInstance().apply {
            set(cursor.get(Calendar.YEAR), cursor.get(Calendar.MONTH), 1)
        }
        val firstDayOfWeek = Calendar.getInstance().firstDayOfWeek
        val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val startOffset = ((month.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek) + 7) % 7

        val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
        val density = resources.displayMetrics.density
        val cellHeight = (44 * density).toInt()

        for (index in 0 until totalCells) {
            val dayNumber = index - startOffset + 1
            val cell = FrameLayout(this)
            cell.layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                height = cellHeight
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(
                    (2 * density).toInt(),
                    (2 * density).toInt(),
                    (2 * density).toInt(),
                    (2 * density).toInt()
                )
            }

            val text = TextView(this)
            val frameParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            text.layoutParams = frameParams
            text.gravity = Gravity.CENTER
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            cell.addView(text)

            if (dayNumber in 1..daysInMonth) {
                val cellCal = Calendar.getInstance().apply {
                    set(cursor.get(Calendar.YEAR), cursor.get(Calendar.MONTH), dayNumber, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val iso = isoFormat.format(cellCal.time)
                text.text = dayNumber.toString()
                styleDay(cell, text, iso, isToday(cellCal))
                dayCells[iso] = cell
                cell.setOnClickListener { onDateSelected(iso) }
            } else {
                text.text = ""
                text.setTextColor(ContextCompat.getColor(this, R.color.calendar_other_month))
            }
            grid.addView(cell)
        }
    }

    private fun styleDay(cell: View, text: TextView, iso: String, isToday: Boolean) {
        val marked = markedDates.contains(iso)
        val selected = iso == selectedDate

        when {
            marked -> {
                cell.setBackgroundResource(R.drawable.bg_day_marked)
                text.setTextColor(Color.WHITE)
                text.setTypeface(null, Typeface.BOLD)
            }
            selected -> {
                cell.setBackgroundResource(R.drawable.bg_day_selected)
                text.setTextColor(ContextCompat.getColor(this, R.color.brand_primary))
                text.setTypeface(null, Typeface.BOLD)
            }
            isToday -> {
                cell.setBackgroundResource(R.drawable.bg_day_today)
                text.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
                text.setTypeface(null, Typeface.BOLD)
            }
            else -> {
                cell.setBackgroundResource(R.drawable.bg_day_default)
                text.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
                text.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun isToday(cal: Calendar): Boolean {
        return cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
            cal.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)
    }

    private fun onDateSelected(iso: String) {
        val previous = selectedDate
        selectedDate = iso

        val parsed = isoFormat.parse(iso) ?: return
        findViewById<TextView>(R.id.selectedDateLabel).text = getString(R.string.label_selected_date)
        findViewById<TextView>(R.id.selectedDateValue).text = prettyFormat.format(parsed)

        val entry = store.getEntry(unitId, iso)
        val messageInput = findViewById<EditText>(R.id.messageInput)
        val existingMessage = entry?.message.orEmpty()
        messageInput.setText(existingMessage)
        messageInput.setSelection(existingMessage.length)
        findViewById<EditText>(R.id.nameInput).setText(entry?.name.orEmpty())
        findViewById<EditText>(R.id.amountInput).setText(entry?.amount.orEmpty())

        findViewById<View>(R.id.deleteButton).visibility =
            if (markedDates.contains(iso)) View.VISIBLE else View.GONE

        previous?.let { restyleCell(it) }
        restyleCell(iso)
    }

    private fun restyleCell(iso: String) {
        val cell = dayCells[iso] ?: return
        val text = (cell as FrameLayout).getChildAt(0) as TextView
        val parsed = isoFormat.parse(iso) ?: return
        val cal = Calendar.getInstance().apply { time = parsed }
        styleDay(cell, text, iso, isToday(cal))
    }

    private fun onSaveClicked() {
        val date = selectedDate
        if (date == null) {
            Toast.makeText(this, R.string.label_pick_date, Toast.LENGTH_SHORT).show()
            return
        }
        val message = findViewById<EditText>(R.id.messageInput).text.toString().trim()
        val name = findViewById<EditText>(R.id.nameInput).text.toString().trim()
        val amount = findViewById<EditText>(R.id.amountInput).text.toString().trim()
        if (message.isEmpty() || name.isEmpty() || amount.isEmpty()) {
            Toast.makeText(this, R.string.msg_required_fields, Toast.LENGTH_SHORT).show()
            return
        }
        store.saveMessage(unitId, date, message, name, amount)
        markedDates.add(date)
        restyleCell(date)
        findViewById<View>(R.id.deleteButton).visibility = View.VISIBLE
        showSavedDialog(date, message, name, amount)
    }

    private fun showSavedDialog(iso: String, message: String, name: String, amount: String) {
        val prettyDate = try {
            isoFormat.parse(iso)?.let { prettyFormat.format(it) } ?: iso
        } catch (_: Exception) {
            iso
        }

        val summary = SpannableStringBuilder().apply {
            appendBold("✓ Saved for ")
            append(prettyDate)
            append("\n\n")
            appendBold("Unit: ")
            append(unitId.uppercase())
            append("\n")
            appendBold("Name: ")
            append(name)
            append("\n")
            appendBold("Amount: ")
            append(amount)
            append("\n\n")
            appendBold("Message:\n")
            append(message)
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.msg_saved))
            .setMessage(summary)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun SpannableStringBuilder.appendBold(text: CharSequence) {
        val start = length
        append(text)
        setSpan(StyleSpan(Typeface.BOLD), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun onDeleteClicked() {
        val date = selectedDate ?: return
        store.deleteMessage(unitId, date)
        markedDates.remove(date)
        findViewById<EditText>(R.id.messageInput).setText("")
        findViewById<EditText>(R.id.nameInput).setText("")
        findViewById<EditText>(R.id.amountInput).setText("")
        findViewById<View>(R.id.deleteButton).visibility = View.GONE
        restyleCell(date)
        Toast.makeText(this, R.string.msg_deleted, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_UNIT = "extra_unit"
        private const val MIN_YEAR = 2024
        private const val MAX_YEAR = 2050
    }
}