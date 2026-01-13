# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in E:\studio-sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

#################### KCT SDK BEGIN #################################################################

-dontwarn com.cqkct.**
-dontwarn com.kct.bluetooth.**
-keep,allowshrinking class com.cqkct.** { *; }
-keep,allowshrinking class com.kct.bluetooth.** { *; }
-keep public class com.kct.bluetooth.pkt.** {
    <init>(...);
}
-keep,allowshrinking class com.goodix.ble.** { *; }
-keep,allowshrinking class com.example.otalib.** { *; }
-keep,allowshrinking class com.hs.jni.** { *; }

# MTK
-dontwarn com.mediatek.**
-keep,allowshrinking  class com.mediatek.** { *; }

# joda
-dontwarn org.joda.time.**
-keep,allowshrinking  class org.joda.time.** { *; }

#################### SDK END #######################################################################












#-keepattributes SourceFile,LineNumberTable


-dontwarn java.nio.file.*
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okio.**


-keepclassmembers class * extends org.greenrobot.greendao.AbstractDao {
public static java.lang.String TABLENAME;
}
-keep class **$Properties { *; }

## If you DO use SQLCipher:
-keep class org.greenrobot.greendao.database.SqlCipherEncryptedHelper { *; }
-dontwarn org.greenrobot.greendao.database.**

# If you do NOT use SQLCipher:
-dontwarn net.sqlcipher.database.**
# If you do NOT use RxJava:
-dontwarn rx.**



-keepattributes *Annotation*
-keepclassmembers class * {
    @org.greenrobot.eventbus.Subscribe <methods>;
}
-keep enum org.greenrobot.eventbus.ThreadMode { *; }

# And if you use AsyncExecutor:
-keepclassmembers class * extends org.greenrobot.eventbus.util.ThrowableFailureEvent {
    <init>(java.lang.Throwable);
}

