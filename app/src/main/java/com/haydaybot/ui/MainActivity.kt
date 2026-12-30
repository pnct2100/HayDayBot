package com.haydaybot.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.method.ScrollingMovementMethod
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.switchmaterial.SwitchMaterial
import com.haydaybot.R
import com.haydaybot.databinding.ActivityMainBinding
import com.haydaybot.service.BotAccessibilityService
import com.haydaybot.service.BotForegroundService
import com.haydaybot.service.ScreenshotService
import com.haydaybot.utils.BotConfig
import com.haydaybot.utils.BotLogger
import com.haydaybot.utils.BotStats
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private var screenshotResultCode: Int = -1
    private var screenshotData: Intent? = null
    private lateinit var switchCrops: SwitchMaterial
    private lateinit var switchAnimals: SwitchMaterial
    private lateinit var switchFactory: SwitchMaterial
    private lateinit var switchOrders: SwitchMaterial
    private lateinit var switchBoat: SwitchMaterial
    private lateinit var switchFishing: SwitchMaterial
    private lateinit var switchFarmTogether: SwitchMaterial

    private val screenshotPermLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            screenshotResultCode = result.resultCode
            screenshotData = result.data
            b.btnScreenshot.backgroundTintList = getColorStateList(android.R.color.holo_green_dark)
            b.btnScreenshot.text = getString(R.string.perm_screenshot_granted)
            addLog(getString(R.string.log_screenshot_granted))
        }
    }

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startBot() else addLog(getString(R.string.log_notification_required))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        switchCrops   = b.toggleCrops.findViewById(R.id.switchTask)
        switchAnimals = b.toggleAnimals.findViewById(R.id.switchTask)
        switchFactory = b.toggleFactory.findViewById(R.id.switchTask)
        switchOrders  = b.toggleOrders.findViewById(R.id.switchTask)
        switchBoat = b.toggleBoat.findViewById(R.id.switchTask)
        switchFishing = b.toggleFishing.findViewById(R.id.switchTask)
        switchFarmTogether = b.toggleFarmTogether.findViewById(R.id.switchTask)
        switchBoat.isChecked = false
        switchFishing.isChecked = false
        switchFarmTogether.isChecked = false

        b.toggleCrops.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_crops)
        b.toggleAnimals.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_animals)
        b.toggleFactory.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_factory)
        b.toggleOrders.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_orders)
        b.toggleBoat.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_boat)
        b.toggleFishing.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_fishing)
        b.toggleFarmTogether.findViewById<android.widget.TextView>(R.id.tvTaskName).setText(R.string.task_farm_together)

        setupButtons()
        observeStats()
        observeLogs()
        b.tvLog.movementMethod = ScrollingMovementMethod()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionButtons()
        refreshStartStopButton()
    }

    private fun setupButtons() {
        b.btnAccessibility.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        b.btnScreenshot.setOnClickListener {
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            screenshotPermLauncher.launch(mpm.createScreenCaptureIntent())
        }
        b.btnStartStop.setOnClickListener {
            if (BotAccessibilityService.isRunning) stopBot() else startBot()
        }
    }

    private fun startBot() {
        val svc = BotAccessibilityService.instance ?: run {
            addLog(getString(R.string.log_accessibility_required))
            return
        }
        if (screenshotData == null) {
            addLog(getString(R.string.log_screenshot_required))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        startForegroundService(Intent(this, ScreenshotService::class.java).apply {
            putExtra(ScreenshotService.EXTRA_CODE, screenshotResultCode)
            putExtra(ScreenshotService.EXTRA_DATA, screenshotData)
        })
        screenshotResultCode = -1
        screenshotData = null
        b.btnScreenshot.backgroundTintList = getColorStateList(android.R.color.holo_orange_dark)
        b.btnScreenshot.setText(R.string.perm_screenshot)
        startForegroundService(Intent(this, BotForegroundService::class.java))
        svc.startBot(BotConfig(
            cropsEnabled = switchCrops.isChecked, animalsEnabled = switchAnimals.isChecked,
            factoryEnabled = switchFactory.isChecked, ordersEnabled = switchOrders.isChecked,
            boatEnabled = switchBoat.isChecked, fishingEnabled = switchFishing.isChecked,
            farmTogetherEnabled = switchFarmTogether.isChecked
        ))
        refreshStartStopButton()
        addLog(getString(R.string.log_bot_started))
    }

    private fun stopBot() {
        BotAccessibilityService.instance?.stopBot()
        stopService(Intent(this, BotForegroundService::class.java))
        refreshStartStopButton()
        addLog(getString(R.string.log_bot_stopped))
    }

    private fun observeStats() {
        lifecycleScope.launch { BotStats.harvests.collectLatest { b.tvHarvests.text = it.toString() } }
        lifecycleScope.launch { BotStats.orders.collectLatest { b.tvOrders.text = it.toString() } }
        lifecycleScope.launch { BotStats.produced.collectLatest { b.tvProduced.text = it.toString() } }
        lifecycleScope.launch { BotStats.taskLabel.collectLatest {
            b.tvCurrentTask.text = it
            b.tvStatus.text = if (BotAccessibilityService.isRunning) {
                getString(R.string.status_running_task, it)
            } else {
                getString(R.string.status_idle)
            }
        }}
    }

    private fun observeLogs() {
        lifecycleScope.launch { BotLogger.logFlow.collectLatest { addLog(it) } }
    }

    private fun addLog(line: String) {
        runOnUiThread {
            val lines = b.tvLog.text.toString().split("\n").takeLast(60)
            b.tvLog.text = (lines + line).joinToString("\n")
            val layout = b.tvLog.layout ?: return@runOnUiThread
            val scrollY = layout.getLineTop(b.tvLog.lineCount) - b.tvLog.height
            if (scrollY > 0) b.tvLog.scrollTo(0, scrollY)
        }
    }

    private fun refreshPermissionButtons() {
        val a = BotAccessibilityService.instance != null
        b.btnAccessibility.backgroundTintList = getColorStateList(if (a) android.R.color.holo_green_dark else android.R.color.holo_orange_dark)
        b.btnAccessibility.text = getString(
            if (a) R.string.perm_accessibility_enabled else R.string.perm_accessibility
        )
    }

    private fun refreshStartStopButton() {
        val r = BotAccessibilityService.isRunning
        b.btnStartStop.text = if (r) getString(R.string.btn_stop) else getString(R.string.btn_start)
        b.btnStartStop.backgroundTintList = getColorStateList(if (r) android.R.color.holo_red_dark else android.R.color.holo_green_dark)
        b.tvStatus.text = if (r) getString(R.string.status_running) else getString(R.string.status_idle)
    }
}
