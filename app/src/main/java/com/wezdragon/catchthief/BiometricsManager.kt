package com.wezdragon.catchthief

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.util.concurrent.Executor

class BiometricsManager(
    private val context: Context,
    private val onSuccess: () -> Unit,
    private val onError: (Int, CharSequence) -> Unit
) {

    private val TAG = "CyberShield_Biometrics"
    private var attachedActivity: FragmentActivity? = null

    val executor: Executor by lazy {
        ContextCompat.getMainExecutor(context)
    }

    private val authenticationCallback: BiometricPrompt.AuthenticationCallback by lazy {
        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                Log.d(TAG, "🟢 Επιτυχής βιομετρική ταυτοποίηση.")
                SecurityState.grantAccess()
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Log.e(TAG, "❌ Σφάλμα ταυτοποίησης ($errorCode): $errString")
                onError(errorCode, errString)
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Log.w(TAG, "⚠️ Αποτυχία αναγνώρισης βιομετρικού στοιχείου.")
            }
        }
    }

    fun authenticate(activity: FragmentActivity) {
        this.attachedActivity = activity
        val biometricManager = BiometricManager.from(context)
        
        // Προσθήκη BIOMETRIC_WEAK για να πιάσει το Face ID της Samsung
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or 
            BiometricManager.Authenticators.BIOMETRIC_WEAK or 
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or 
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }

        val canAuthenticate = biometricManager.canAuthenticate(authenticators)

        if (canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS) {
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Ταυτοποίηση Ιδιοκτήτη")
                .setSubtitle("Χρησιμοποιήστε Δακτυλικό Αποτύπωμα, Αναγνώριση Προσώπου ή PIN")
                .setAllowedAuthenticators(authenticators)
                .build()

            val biometricPrompt = BiometricPrompt(activity, executor, authenticationCallback)
            
            try {
                biometricPrompt.authenticate(promptInfo)
            } catch (e: Exception) {
                onError(-1, "Εσωτερικό σφάλμα βιομετρικών")
            }
        } else {
            onError(canAuthenticate, "Η ταυτοποίηση δεν είναι διαθέσιμη")
        }
    }
}
