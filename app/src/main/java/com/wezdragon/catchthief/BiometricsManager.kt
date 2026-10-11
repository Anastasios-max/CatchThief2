package com.wezdragon.catchthief

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.util.Log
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

    val authenticationCallback: BiometricPrompt.AuthenticationCallback by lazy {
        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                Log.d(TAG, "Επιτυχής ταυτοποίηση.")

                // 1. Ενεργοποίηση ασφαλούς πρόσβασης (Grace Period)
                SecurityState.grantAccess()

                // 2. Αίτημα στο Android για παράκαμψη/ξεκλείδωμα του Keyguard
                attachedActivity?.let { act ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val keyguardManager = act.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        keyguardManager?.requestDismissKeyguard(act, object : KeyguardManager.KeyguardDismissCallback() {
                            override fun onDismissSucceeded() {
                                super.onDismissSucceeded()
                                Log.d(TAG, "Το Keyguard ξεκλείδωσε επιτυχώς.")
                            }

                            override fun onDismissError() {
                                super.onDismissError()
                                Log.e(TAG, "Σφάλμα κατά το ξεκλείδωμα Keyguard.")
                            }

                            override fun onDismissCancelled() {
                                super.onDismissCancelled()
                                Log.w(TAG, "Η παράκαμψη Keyguard ακυρώθηκε.")
                            }
                        })
                    }
                }

                // 3. Εκτέλεση του δικού σου callback
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Log.e(TAG, "Σφάλμα ταυτοποίησης ($errorCode): $errString")
                onError(errorCode, errString)
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Log.w(TAG, "Αποτυχία ταυτοποίησης.")
            }
        }
    }

    fun authenticate(activity: FragmentActivity) {
        this.attachedActivity = activity

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Ταυτοποίηση Χρήστη")
            .setSubtitle("Επιβεβαιώστε την ταυτότητά σας για πρόσβαση")
            .setNegativeButtonText("Ακύρωση")
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, authenticationCallback)
        biometricPrompt.authenticate(promptInfo)
    }
}