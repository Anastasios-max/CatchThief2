package com.wezdragon.catchthief

import android.Manifest
import android.app.StatusBarManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class OnboardingActivity : AppCompatActivity() {

    private lateinit var tvStepIndicator: TextView
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvDescription: TextView
    private lateinit var btnNext: Button

    private lateinit var cardTileSetup: LinearLayout
    private lateinit var btnAutoAddTile: Button

    private var currentStep = 1
    private lateinit var prefs: SecurityPreferences

    // Launcher για τις βασικές άδειες (Κάμερα, Μικρόφωνο, GPS)
    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        requestDeviceAdmin()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        prefs = SecurityPreferences(this)

        tvStepIndicator = findViewById(R.id.tvStepIndicator)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvTitle = findViewById(R.id.tvTitle)
        tvDescription = findViewById(R.id.tvDescription)
        btnNext = findViewById(R.id.btnNext)

        cardTileSetup = findViewById(R.id.cardTileSetup)
        btnAutoAddTile = findViewById(R.id.btnAutoAddTile)

        btnAutoAddTile.setOnClickListener {
            requestAddShieldTile()
        }

        updateStepUI()

        btnNext.setOnClickListener {
            when (currentStep) {
                1 -> {
                    currentStep = 2
                    updateStepUI()
                }
                2 -> {
                    // Ζήτηση αδειών & διαχείρισης συσκευής
                    executeStepTwoAuthorizations()
                }
                3 -> {
                    currentStep = 4
                    updateStepUI()
                }
                4 -> {
                    prefs.onboardingCompleted = true
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }
        }
    }

    private fun executeStepTwoAuthorizations() {
        val permissions = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        permissionsLauncher.launch(permissions.toTypedArray())
    }

    private fun requestDeviceAdmin() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, MyAdminReceiver::class.java)

        if (!dpm.isAdminActive(adminComponent)) {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Απαιτείται για την αποτροπή απενεργοποίησης και προστασία από κλοπή."
                )
            }
            startActivity(intent)
        }

        // Προχώρησε στο Step 3 μετά την ενέργεια
        currentStep = 3
        updateStepUI()
    }

    private fun updateStepUI() {
        when (currentStep) {
            1 -> {
                cardTileSetup.visibility = View.GONE
                tvStepIndicator.text = "PHASE 01 // SYSTEM INITIALIZATION"
                tvStatusBadge.text = "[ AT RISK ]"
                tvStatusBadge.setTextColor(Color.parseColor("#FF1744"))
                tvTitle.text = "CYBERSHIELD CORE DEFENSE"
                tvDescription.text = "Το σύστημα προστασίας είναι ανενεργό. Απαιτείται παραμετροποίηση βασικών πυλώνων ασφαλείας."
                btnNext.text = "INITIALIZE PROTOCOL"
            }
            2 -> {
                cardTileSetup.visibility = View.GONE
                tvStepIndicator.text = "PHASE 02 // HARDWARE THREAT DEFENSE"
                tvStatusBadge.text = "[ ELEVATION REQUIRED ]"
                tvStatusBadge.setTextColor(Color.parseColor("#FFD600"))
                tvTitle.text = "ΕΞΟΥΣΙΟΔΟΤΗΣΗ ΣΥΣΤΗΜΑΤΟΣ"
                tvDescription.text = "Παραχωρήστε δικαιώματα Κάμερας, GPS & Device Admin για ενεργή αποτροπή απενεργοποίησης."
                btnNext.text = "ARM PERMISSIONS"
            }
            3 -> {
                cardTileSetup.visibility = View.VISIBLE
                tvStepIndicator.text = "PHASE 03 // TACTICAL QUICK ACTION"
                tvStatusBadge.text = "[ QUICK ACCESS ]"
                tvStatusBadge.setTextColor(Color.parseColor("#00F2FE"))
                tvTitle.text = "ΠΛΗΚΤΡΟ SHIELD GUARD"
                tvDescription.text = "Τοποθετήστε το πλακίδιο άμεσης επέμβασης στην κουρτίνα γρήγορων ρυθμίσεων για άμεση κάλυψη."

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    btnAutoAddTile.text = "ΑΥΤΟΜΑΤΗ ΠΡΟΣΘΗΚΗ (1-CLICK)"
                } else {
                    btnAutoAddTile.text = "ΤΟΠΟΘΕΤΗΣΑ ΤΟ ΠΛΑΚΙΔΙΟ ✓"
                }

                btnNext.text = "CONTINUE TO FINAL STEP"
            }
            4 -> {
                cardTileSetup.visibility = View.GONE
                tvStepIndicator.text = "PHASE 04 // SYSTEM READY"
                tvStatusBadge.text = "[ PROTECTED ]"
                tvStatusBadge.setTextColor(Color.parseColor("#00E676"))
                tvTitle.text = "ΟΛΑ ΤΑ ΣΥΣΤΗΜΑΤΑ ΕΝΕΡΓΑ"
                tvDescription.text = "Η ασπίδα ασφαλείας είναι πλήρως οπλισμένη. Το τερματικό είναι έτοιμο για επιχειρησιακή χρήση."
                btnNext.text = "ENTER CYBERSHIELD"
            }
        }
    }

    private fun requestAddShieldTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = getSystemService(StatusBarManager::class.java)
            val componentName = ComponentName(this, PanicTileService::class.java)

            statusBarManager?.requestAddTileService(
                componentName,
                "Shield Guard",
                Icon.createWithResource(this, R.drawable.ic_tile_shield),
                ContextCompat.getMainExecutor(this)
            ) { resultCode ->
                when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                        Toast.makeText(this, "🛡️ Το Shield Guard προστέθηκε στην κουρτίνα!", Toast.LENGTH_SHORT).show()
                        btnAutoAddTile.text = "ΕΝΕΡΓΟΠΟΙΗΘΗΚΕ ✓"
                        btnAutoAddTile.isEnabled = false
                    }
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                        Toast.makeText(this, "Το Shield Guard βρίσκεται ήδη στην κουρτίνα.", Toast.LENGTH_SHORT).show()
                        btnAutoAddTile.text = "ΗΔΗ ΕΓΚΑΤΕΣΤΗΜΕΝΟ ✓"
                        btnAutoAddTile.isEnabled = false
                    }
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> {
                        Toast.makeText(this, "Η προσθήκη ακυρώθηκε από τον χρήστη.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            AlertDialog.Builder(this)
                .setTitle("Χειροκίνητη Προσθήκη Shield Guard")
                .setMessage(
                    "1. Σύρετε την κουρτίνα ειδοποιήσεων προς τα κάτω δύο φορές.\n\n" +
                    "2. Πατήστε το εικονίδιο επεξεργασίας (μολύβι ✏️ ή τρεις τελείες ︙).\n\n" +
                    "3. Σύρετε το εικονίδιο 'Shield Guard' στα ενεργά πλακίδια."
                )
                .setPositiveButton("ΤΟ ΚΑΤΑΛΑΒΑ") { _, _ ->
                    btnAutoAddTile.text = "ΕΤΟΙΜΟ ✓"
                }
                .show()
        }
    }
}