# Keep SQLCipher native bindings intact
-keep class net.zetetic.database.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keepattributes *Annotation*

# Keep Room generated database classes
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Tink / EncryptedSharedPreferences internals
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-keep class com.google.crypto.tink.** { *; }

# Keep ML Kit bundled text recognition classes
-keep class com.google.mlkit.vision.text.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }

# Keep Widget & BroadcastReceivers
-keep class com.cardnest.vault.widget.** { *; }
-keep class com.cardnest.vault.worker.** { *; }

# Ignore benign optional Play Services / ML Kit / unused Tink KeysDownloader warnings
-dontwarn com.google.android.gms.**
-dontwarn com.google.api.client.**
-dontwarn org.joda.time.**
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
