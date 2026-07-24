package com.example.afetzlemesistemi

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.core.content.ContextCompat
import androidx.activity.OnBackPressedCallback

class MainActivity : AppCompatActivity() {

    private val PERMISSION_REQUEST_CODE = 1000

    // Ana fragmentlar
    private lateinit var mapFragment: MapFragment
    private lateinit var alertsFragment: AlertsFragment
    private lateinit var devicesFragment: DevicesFragment
    private lateinit var settingsFragment: SettingsFragment

    // Detail fragmentlar
    private lateinit var alertDetailFragment: AlertDetailFragment
    private lateinit var deviceDetailFragment: DeviceDetailFragment
    private lateinit var baseStationDetailFragment: BaseStationDetailFragment
    private lateinit var connectionSettingsFragment: ConnectionSettingsFragment
    private lateinit var aboutFragment: AboutFragment

    private lateinit var bottomNav: BottomNavigationView
    private var currentFragment: Fragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (PreferencesManager.isDarkThemeEnabled(this)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        window.statusBarColor = resources.getColor(R.color.anthracite, theme)
        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottom_navigation)

        checkPermissions()
        setupBackPressedHandler()

        if (savedInstanceState == null) {
            initializeFragments()
        } else {
            mapFragment = supportFragmentManager.findFragmentByTag("MAP") as MapFragment
            alertsFragment = supportFragmentManager.findFragmentByTag("ALERTS") as AlertsFragment
            devicesFragment = supportFragmentManager.findFragmentByTag("DEVICES") as DevicesFragment
            settingsFragment = supportFragmentManager.findFragmentByTag("SETTINGS") as SettingsFragment
            alertDetailFragment = supportFragmentManager.findFragmentByTag("ALERT_DETAIL") as AlertDetailFragment
            deviceDetailFragment = supportFragmentManager.findFragmentByTag("DEVICE_DETAIL") as DeviceDetailFragment
            baseStationDetailFragment = supportFragmentManager.findFragmentByTag("BASE_STATION_DETAIL") as BaseStationDetailFragment
            connectionSettingsFragment = supportFragmentManager.findFragmentByTag("CONNECTION_SETTINGS") as ConnectionSettingsFragment
            aboutFragment = supportFragmentManager.findFragmentByTag("ABOUT") as AboutFragment
        }

        showFragment(mapFragment)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.mapFragment -> {
                    showFragment(mapFragment)
                    true
                }
                R.id.alertsFragment -> {
                    showFragment(alertsFragment)
                    true
                }
                R.id.devicesFragment -> {
                    showFragment(devicesFragment)
                    true
                }
                R.id.settingsFragment -> {
                    showFragment(settingsFragment)
                    true
                }
                else -> false
            }
        }

    }

    private fun startMonitoringService() {
        if (PreferencesManager.isBackgroundServiceEnabled(this)) {
            val serviceIntent = Intent(this, MonitoringService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
    }

    private fun stopMonitoringService() {
        val serviceIntent = Intent(this, MonitoringService::class.java)
        stopService(serviceIntent)
    }

    private fun initializeFragments() {
        aboutFragment = AboutFragment()
        mapFragment = MapFragment()
        alertsFragment = AlertsFragment()
        devicesFragment = DevicesFragment()
        settingsFragment = SettingsFragment()
        alertDetailFragment = AlertDetailFragment()
        deviceDetailFragment = DeviceDetailFragment()
        baseStationDetailFragment = BaseStationDetailFragment()
        connectionSettingsFragment = ConnectionSettingsFragment()

        supportFragmentManager.beginTransaction().apply {
            add(R.id.nav_host_fragment, mapFragment, "MAP")
            add(R.id.nav_host_fragment, alertsFragment, "ALERTS")
            add(R.id.nav_host_fragment, devicesFragment, "DEVICES")
            add(R.id.nav_host_fragment, settingsFragment, "SETTINGS")
            add(R.id.nav_host_fragment, alertDetailFragment, "ALERT_DETAIL")
            add(R.id.nav_host_fragment, deviceDetailFragment, "DEVICE_DETAIL")
            add(R.id.nav_host_fragment, baseStationDetailFragment, "BASE_STATION_DETAIL")
            add(R.id.nav_host_fragment, connectionSettingsFragment, "CONNECTION_SETTINGS")
            add(R.id.nav_host_fragment, aboutFragment, "ABOUT")

            hide(aboutFragment)
            hide(mapFragment)
            hide(alertsFragment)
            hide(devicesFragment)
            hide(settingsFragment)
            hide(alertDetailFragment)
            hide(deviceDetailFragment)
            hide(baseStationDetailFragment)
            hide(connectionSettingsFragment)
            hide(aboutFragment)
            commit()
        }
    }
    fun showAbout() {
        showFragment(aboutFragment)
    }

    fun showConnectionSettings() {
        showFragment(connectionSettingsFragment)
    }
    fun showFragment(fragment: Fragment) {
        android.util.Log.d("MainActivity", "showFragment called: ${fragment::class.simpleName}, current: ${currentFragment?.let { it::class.simpleName } ?: "null"}")
        if (currentFragment == fragment) return

        supportFragmentManager.beginTransaction().apply {
            currentFragment?.let { hide(it) }
            show(fragment)
            commit()
        }

        currentFragment = fragment

        bottomNav.visibility = when (fragment) {
            alertDetailFragment, deviceDetailFragment, baseStationDetailFragment,
            connectionSettingsFragment, aboutFragment -> View.GONE
            else -> View.VISIBLE
        }
    }

    fun showAlertDetail() {
        showFragment(alertDetailFragment)
    }

    fun showDeviceDetail() {
        showFragment(deviceDetailFragment)
    }

    fun showBaseStationDetail() {
        showFragment(baseStationDetailFragment)
    }

    fun goBack() {
        android.util.Log.e("MainActivity", "goBack() CALLED!", Exception("Stack trace"))

        when (currentFragment) {
            alertDetailFragment -> showFragment(alertsFragment)
            aboutFragment -> showFragment(settingsFragment)
            deviceDetailFragment, baseStationDetailFragment -> showFragment(devicesFragment)
            connectionSettingsFragment -> showFragment(settingsFragment)
        }
    }

    private fun setupBackPressedHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (currentFragment) {
                    alertDetailFragment -> {
                        showFragment(alertsFragment)
                        bottomNav.selectedItemId = R.id.alertsFragment
                    }
                    aboutFragment -> {
                        showFragment(settingsFragment)
                        bottomNav.selectedItemId = R.id.settingsFragment
                    }
                    deviceDetailFragment, baseStationDetailFragment -> {
                        showFragment(devicesFragment)
                        bottomNav.selectedItemId = R.id.devicesFragment
                    }
                    connectionSettingsFragment -> {
                        showFragment(settingsFragment)
                        bottomNav.selectedItemId = R.id.settingsFragment
                    }
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), PERMISSION_REQUEST_CODE)
        } else {
            startServices()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PERMISSION_REQUEST_CODE) {
            var notificationGranted = true

            permissions.forEachIndexed { index, permission ->
                if (permission == Manifest.permission.POST_NOTIFICATIONS) {
                    notificationGranted = grantResults[index] == PackageManager.PERMISSION_GRANTED
                }
            }

            if (!notificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PreferencesManager.setNotificationsEnabled(this, false)
            }

            startServices()
        }
    }

    private fun startServices() {
        // Uygulamada bağlantıyı başlat (servis yoksa bile)
        if (!PreferencesManager.isBackgroundServiceEnabled(this)) {
            ConnectionManager.start(this)
        }

        // Servisi başlat
        startMonitoringService()
    }



    override fun onDestroy() {
        super.onDestroy()


        if (!PreferencesManager.isBackgroundServiceEnabled(this)) {
            ConnectionManager.stop()
        }
    }
}