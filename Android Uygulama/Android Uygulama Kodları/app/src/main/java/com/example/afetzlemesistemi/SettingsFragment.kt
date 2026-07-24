package com.example.afetzlemesistemi

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsFragment : Fragment() {

    private lateinit var switchBackgroundService: SwitchMaterial
    private lateinit var switchNotifications: SwitchMaterial
    private lateinit var switchSound: SwitchMaterial
    private lateinit var switchVibration: SwitchMaterial
    private lateinit var switchStatusBar: SwitchMaterial
    private lateinit var switchDarkTheme: SwitchMaterial
    private lateinit var btnEditConnections: MaterialButton
    private lateinit var btnAbout: MaterialButton
    private lateinit var tvAppVersion: TextView
    private lateinit var tvPrimaryConnection: TextView
    private lateinit var tvPrimaryStatus: TextView
    private lateinit var tvSecondaryConnection: TextView
    private lateinit var tvSecondaryStatus: TextView

    private var isUserInteraction = false

    private val connectionUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateConnectionStatus()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            context?.let { ctx ->
                PreferencesManager.setNotificationsEnabled(ctx, true)
                isUserInteraction = false
                switchNotifications.isChecked = true
            }
        } else {
            Toast.makeText(context, "Bildirim izni verilmedi", Toast.LENGTH_SHORT).show()
            isUserInteraction = false
            switchNotifications.isChecked = false
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)

        switchBackgroundService = view.findViewById(R.id.switchBackgroundService)
        switchNotifications = view.findViewById(R.id.switchNotifications)
        switchSound = view.findViewById(R.id.switchSound)
        switchVibration = view.findViewById(R.id.switchVibration)
        switchStatusBar = view.findViewById(R.id.switchStatusBar)
        switchDarkTheme = view.findViewById(R.id.switchDarkTheme)
        btnEditConnections = view.findViewById(R.id.btnEditConnections)
        btnAbout = view.findViewById(R.id.btnAbout)
        tvAppVersion = view.findViewById(R.id.tvAppVersion)
        tvPrimaryConnection = view.findViewById(R.id.tvPrimaryConnection)
        tvPrimaryStatus = view.findViewById(R.id.tvPrimaryStatus)
        tvSecondaryConnection = view.findViewById(R.id.tvSecondaryConnection)
        tvSecondaryStatus = view.findViewById(R.id.tvSecondaryStatus)
        try {
            val packageInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            tvAppVersion.text = packageInfo.versionName
        } catch (e: Exception) {
            tvAppVersion.text = "1.0.0"
        }

        btnAbout.setOnClickListener {
            (requireActivity() as? MainActivity)?.showAbout()
        }
        loadSettings()
        setupListeners()
        updateConnectionStatus()

        return view
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED")
        ContextCompat.registerReceiver(
            requireContext(),
            connectionUpdateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateConnectionStatus()

        checkPermissionsAndUpdateUI()
    }

    override fun onPause() {
        super.onPause()
        try {
            requireContext().unregisterReceiver(connectionUpdateReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSettings() {
        context?.let { ctx ->
            switchBackgroundService.isChecked = PreferencesManager.isBackgroundServiceEnabled(ctx)
            switchNotifications.isChecked = PreferencesManager.isNotificationsEnabled(ctx)
            switchSound.isChecked = PreferencesManager.isSoundEnabled(ctx)
            switchVibration.isChecked = PreferencesManager.isVibrationEnabled(ctx)
            switchStatusBar.isChecked = PreferencesManager.isStatusBarEnabled(ctx)
            switchDarkTheme.isChecked = PreferencesManager.isDarkThemeEnabled(ctx)
        }
    }

    private fun setupListeners() {
        btnEditConnections.setOnClickListener {
            (requireActivity() as? MainActivity)?.showConnectionSettings()
        }

        switchBackgroundService.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                isUserInteraction = true
            }
            false
        }

        switchBackgroundService.setOnCheckedChangeListener { _, isChecked ->
            if (!isUserInteraction) return@setOnCheckedChangeListener
            isUserInteraction = false

            context?.let { ctx ->
                PreferencesManager.setBackgroundServiceEnabled(ctx, isChecked)

                if (isChecked) {
                    val serviceIntent = Intent(ctx, MonitoringService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ctx.startForegroundService(serviceIntent)
                    } else {
                        ctx.startService(serviceIntent)
                    }
                } else {
                    val serviceIntent = Intent(ctx, MonitoringService::class.java)
                    ctx.stopService(serviceIntent)
                }
            }
        }

        switchNotifications.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                isUserInteraction = true
            }
            false
        }

        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (!isUserInteraction) return@setOnCheckedChangeListener

            context?.let { ctx ->
                if (isChecked) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                            // İzin yok - iste
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            return@setOnCheckedChangeListener
                        }
                    }
                    // İzin var - aç
                    PreferencesManager.setNotificationsEnabled(ctx, true)
                } else {
                    PreferencesManager.setNotificationsEnabled(ctx, false)
                }
                isUserInteraction = false
            }
        }

        switchSound.setOnCheckedChangeListener { _, isChecked ->
            context?.let { ctx ->
                PreferencesManager.setSoundEnabled(ctx, isChecked)
            }
        }

        switchVibration.setOnCheckedChangeListener { _, isChecked ->
            context?.let { ctx ->
                PreferencesManager.setVibrationEnabled(ctx, isChecked)
            }
        }

        switchStatusBar.setOnCheckedChangeListener { _, isChecked ->
            context?.let { ctx ->
                PreferencesManager.setStatusBarEnabled(ctx, isChecked)
            }
        }

        switchDarkTheme.setOnCheckedChangeListener { _, isChecked ->
            context?.let { ctx ->
                PreferencesManager.setDarkThemeEnabled(ctx, isChecked)
                activity?.recreate()
            }
        }
    }

    private fun checkPermissionsAndUpdateUI() {
        context?.let { ctx ->
            // Bildirim izni kontrolü
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasNotificationPermission = ContextCompat.checkSelfPermission(
                    ctx, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

                if (!hasNotificationPermission && PreferencesManager.isNotificationsEnabled(ctx)) {
                    // İzin yok ama ayar açık - kapat
                    PreferencesManager.setNotificationsEnabled(ctx, false)
                    isUserInteraction = false
                    switchNotifications.isChecked = false
                }
            }
        }
    }

    private fun updateConnectionStatus() {
        context?.let { ctx ->
            val selectedConnections = PreferencesManager.getSelectedConnections(ctx)
            val currentIp = ConnectionManager.currentIp
            val isConnected = ConnectionManager.isConnected

            if (selectedConnections.isNotEmpty()) {
                val primary = selectedConnections[0]
                tvPrimaryConnection.text = "${primary.ipAddress}:${primary.port}"

                if (isConnected && currentIp == primary.ipAddress) {
                    tvPrimaryStatus.text = "● Bağlı"
                    tvPrimaryStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                } else {
                    tvPrimaryStatus.text = "● Bağlı Değil"
                    tvPrimaryStatus.setTextColor(android.graphics.Color.parseColor("#808080"))
                }
            } else {
                tvPrimaryConnection.text = "Seçili değil"
                tvPrimaryStatus.text = "● Yapılandırılmamış"
                tvPrimaryStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
            }

            if (selectedConnections.size >= 2) {
                val secondary = selectedConnections[1]
                tvSecondaryConnection.text = "${secondary.ipAddress}:${secondary.port}"

                if (isConnected && currentIp == secondary.ipAddress) {
                    tvSecondaryStatus.text = "● Bağlı"
                    tvSecondaryStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                } else {
                    tvSecondaryStatus.text = "● Yedek"
                    tvSecondaryStatus.setTextColor(android.graphics.Color.parseColor("#2196F3"))
                }
            } else {
                tvSecondaryConnection.text = "Seçili değil"
                tvSecondaryStatus.text = "● İsteğe Bağlı"
                tvSecondaryStatus.setTextColor(android.graphics.Color.parseColor("#808080"))
            }
        }
    }
}