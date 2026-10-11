package com.wezdragon.catchthief

object SecurityState {
    // Αν είναι true, το service ΔΕΝ μπλοκάρει τίποτα (νόμιμος χρήστης)
    @Volatile
    var isUserAuthenticated: Boolean = false

    // Χρονική σήμανση τελευταίας επιτυχούς ταυτοποίησης
    private var lastAuthTimestamp: Long = 0L
    private const val AUTH_GRACE_PERIOD_MS = 10_000L // 10 δευτερόλεπτα ελευθερία

    fun grantAccess() {
        isUserAuthenticated = true
        lastAuthTimestamp = System.currentTimeMillis()
    }

    fun isAccessGranted(): Boolean {
        if (!isUserAuthenticated) return false
        // Αυτόματη επαναφορά ασφάλειας μετά από 10 δευτερόλεπτα
        if (System.currentTimeMillis() - lastAuthTimestamp > AUTH_GRACE_PERIOD_MS) {
            isUserAuthenticated = false
            return false
        }
        return true
    }
}
