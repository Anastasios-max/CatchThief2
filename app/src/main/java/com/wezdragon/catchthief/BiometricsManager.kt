package com.wezdragon.catchthief

import android.content.Context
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

                // Άμεση επιστροφή επιτυχίας χωρίς κλήση requestDismissKeyguard,
                // ώστε να μην ενεργοποιηθεί ποτέ το σύστημα σχεδίασης μοτίβου.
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

        // Αποκλειστικά βιομετρική ταυτοποίηση (Fingerprint / Face ID)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Ταυτοποίηση Χρήστη")
            .setSubtitle("Σαρώστε το δακτυλικό αποτύπωμα ή χρησιμοποιήστε αναγνώριση προσώπου")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .setNegativeButtonText("Άκυρο")
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, authenticationCallback)
        biometricPrompt.authenticate(promptInfo)
    }
}
