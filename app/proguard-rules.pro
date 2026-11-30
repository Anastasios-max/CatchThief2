# Βασικά Android components (Activities, Services, Receivers, Accessibility, DeviceAdmin)
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.app.admin.DeviceAdminReceiver

# Διατήρηση κλάσεων, μοντέλων και μελών της εφαρμογής
-keep class com.wezdragon.catchthief.** { *; }
-keepclassmembers class com.wezdragon.catchthief.** {
    public <init>(...);
}

# JavaMail / AndroidMail & Activation (αποφυγή warnings και απώλειας κλάσεων)
-dontwarn javax.activation.**
-dontwarn javax.mail.**
-dontwarn com.sun.mail.**
-keep class javax.mail.** { *; }
-keep class com.sun.mail.** { *; }
-keep class javax.activation.** { *; }

# Google APIs / OkHttp / Glide ασφαλής διατήρηση
-dontwarn com.google.api.client.**
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
