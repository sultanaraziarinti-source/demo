package com.example.my_application

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val units: List<String> = (1..5).flatMap { floor ->
        listOf("a", "b", "c").map { "$floor$it" }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<View>(R.id.detailsButton).setOnClickListener {
            startActivity(Intent(this, DetailActivity::class.java))
        }

        buildUnitGrid()
    }

    private fun buildUnitGrid() {
        val grid = findViewById<GridLayout>(R.id.unitsGrid)
        grid.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val density = resources.displayMetrics.density

        for ((index, unitId) in units.withIndex()) {
            val cell = inflater.inflate(R.layout.item_unit_button, grid, false)

            val purple = ContextCompat.getColor(this, R.color.nav_purple)
            val background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(purple)
                cornerRadius = 20f * density
            }
            cell.background = background

            val label = cell.findViewById<TextView>(R.id.unitLabel)
            label.text = unitId.uppercase()

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = (100 * density).toInt()
                columnSpec = GridLayout.spec(index % 3, 1f)
                rowSpec = GridLayout.spec(index / 3)
                setMargins(
                    (6 * density).toInt(),
                    (6 * density).toInt(),
                    (6 * density).toInt(),
                    (6 * density).toInt()
                )
            }
            cell.layoutParams = params

            cell.setOnClickListener {
                val intent = Intent(this, CalendarActivity::class.java).apply {
                    putExtra(CalendarActivity.EXTRA_UNIT, unitId)
                }
                startActivity(intent)
            }

            grid.addView(cell)
        }
    }
}