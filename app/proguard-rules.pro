# Add project specific ProGuard rules here.
-keep class com.freedom.vpn.data.model.** { *; }
-keep class com.freedom.vpn.data.db.entities.** { *; }
-keepclassmembers class * extends android.net.VpnService { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
