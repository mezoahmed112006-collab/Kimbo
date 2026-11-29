package com.kimbo.buddy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.app.Activity

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var grant: Button
    private lateinit var start: Button
    private lateinit var hide: Button
    private lateinit var stop: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
        }
        column.addView(TextView(this).apply {
            setText(R.string.app_name)
            textSize = 32f
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            textSize = 16f
            setPadding(0, pad, 0, pad)
        }
        column.addView(status)

        grant = column.button(R.string.grant) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
            )
        }
        start = column.button(R.string.start) { startPet() }
        hide = column.button(R.string.hide) { command(FloatingPetService.ACTION_HIDE) }
        stop = column.button(R.string.stop) { command(FloatingPetService.ACTION_STOP) }

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true // Android 15+ draws edge to edge
            addView(column)
        })
    }

    override fun onResume() {
        super.onResume()
        refresh() // the user may be returning from the permission screen
    }

    private fun startPet() {
        // Without this the pet still works, but its notification stays hidden on Android 13+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            return
        }
        command(FloatingPetService.ACTION_SHOW)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Start either way; declining notifications is the user's choice.
        if (requestCode == REQUEST_NOTIFICATIONS) command(FloatingPetService.ACTION_SHOW)
    }

    private fun command(action: String) {
        FloatingPetService.send(this, action)
        // The service updates asynchronously.
        status.postDelayed({ refresh() }, 300)
    }

    private fun refresh() {
        val allowed = Settings.canDrawOverlays(this)
        val running = FloatingPetService.isRunning
        status.setText(
            when {
                !allowed -> R.string.status_no_permission
                running -> R.string.status_running
                else -> R.string.status_ready
            },
        )
        grant.isEnabled = !allowed
        start.isEnabled = allowed
        hide.isEnabled = allowed && running
        stop.isEnabled = running
    }

    private fun LinearLayout.button(label: Int, onClick: () -> Unit): Button {
        val button = Button(context).apply {
            setText(label)
            setOnClickListener { onClick() }
        }
        addView(button, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return button
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 1
    }
}
