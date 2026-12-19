# ProGuard / R8 Rules for The Dialer

# 1. Preserve Source file and Line numbers for readable stack traces in crash logs
-dontobfuscate
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# 2. Kotlinx Serialization & Gson
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,allowobfuscation @kotlinx.serialization.Serializable class *
-keepclassmembers @kotlinx.serialization.Serializable class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.modiprincekr.thedialer.modal.** { *; }
-keepclassmembers class com.modiprincekr.thedialer.modal.** { *; }
-keep class com.modiprincekr.thedialer.controller.util.BackupManager** { *; }
-keepclassmembers class com.modiprincekr.thedialer.controller.util.BackupManager** { *; }
-keep class com.modiprincekr.thedialer.controller.util.BinnedConversation** { *; }
-keep class com.modiprincekr.thedialer.controller.util.SmsBinRepository** { *; }
-keep class com.modiprincekr.thedialer.controller.util.ScheduledSmsManager** { *; }
-keep class com.modiprincekr.thedialer.controller.util.SmsCache** { *; }
-keep class com.google.gson.** { *; }

# 3. Koin Dependency Injection
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class com.modiprincekr.thedialer.controller.**ViewModel { *; }
-keep class com.modiprincekr.thedialer.controller.util.PreferenceManager { *; }
-keep class com.modiprincekr.thedialer.controller.util.PcBluetoothSyncManager { *; }
-keep class io.insertkoin.** { *; }
-keep class * extends org.koin.core.module.Module { *; }
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# 4. Compose Destinations
-keep class * implements com.ramcosta.composedestinations.** { *; }
-keep interface com.ramcosta.composedestinations.** { *; }
-keep @com.ramcosta.composedestinations.annotation.** class * { *; }
-keep class com.ramcosta.composedestinations.** { *; }
-keep class **.destinations.** { *; }
-keep class **.NavGraphs { *; }
-keep class com.modiprincekr.thedialer.view.theme.**TransitionStyle { *; }

# 5. Telecom, Call Recording, Shizuku, Root & Network Switcher
-keep class com.coolappstore.evercallrecorder.** { *; }
-keep interface com.coolappstore.evercallrecorder.by.svhp.IShellService { *; }
-keep class com.coolappstore.evercallrecorder.by.svhp.IShellService$** { *; }
-keep interface com.coolappstore.evercallrecorder.by.svhp.ILogCallback { *; }
-keep class com.coolappstore.evercallrecorder.by.svhp.ILogCallback$** { *; }
-keep class com.coolappstore.evercallrecorder.by.svhp.services.ShellService { *; }
-keep class com.coolappstore.evercallrecorder.by.svhp.services.recording.** { *; }
-keep class com.coolappstore.everdialer.** { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppVideoAudioRecorder { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppCallBubbleService { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppCallBubbleService$** { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppVideoRecordPromptActivity { *; }
-keep class com.modiprincekr.thedialer.controller.ShizukuPcmStream { *; }
-keep class com.modiprincekr.thedialer.controller.VideoRecordingOutput { *; }
-keep class com.modiprincekr.thedialer.controller.ServiceLifecycleOwner { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppCallListenerService { *; }
-keep class com.modiprincekr.thedialer.controller.WhatsAppCallAccessibilityService { *; }
-keep class com.supernova.networkswitch.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class com.topjohnwu.superuser.** { *; }
-keepclassmembers class * extends android.os.Binder { *; }
-keep class * implements android.os.Parcelable { *; }
-keep public class * extends android.telecom.InCallService { *; }
-keep public class * extends android.telecom.ConnectionService { *; }
-keep public class * extends android.app.Service { *; }
-keep public class * extends android.content.BroadcastReceiver { *; }
-keep public class * extends android.service.notification.NotificationListenerService { *; }
-keep public class * extends android.service.quicksettings.TileService { *; }

# 6. Third Party Libraries & Hidden APIs
-keep class coil.** { *; }
-dontwarn coil.**
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class com.google.zxing.** { *; }
-keep class com.mikepenz.aboutlibraries.** { *; }
-keep class com.google.i18n.phonenumbers.** { *; }
-dontwarn androidx.biometric.**
-dontwarn kotlinx.coroutines.**
-dontwarn android.os.ServiceManager
-dontwarn com.android.internal.**
-dontwarn android.telephony.**
-dontwarn rikka.shizuku.**
-dontwarn com.topjohnwu.superuser.**
-dontwarn com.mikepenz.aboutlibraries.**
-dontwarn org.bouncycastle.**

# 7. Ghost Mode Shizuku UserService
-keep class com.modiprincekr.thedialer.ghost.shell.UserService { *; }
-keepclassmembers class com.modiprincekr.thedialer.ghost.shell.UserService {
    public <init>(...);
}
-keep interface com.modiprincekr.thedialer.ghost.shell.IUserService { *; }
-keep class com.modiprincekr.thedialer.ghost.shell.IUserService$** { *; }

# Keep AndroidX WorkManager & RoomDatabase _Impl constructors under R8 fullMode
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class **_Impl {
    public <init>(...);
}
-dontwarn androidx.work.**

# 8. Cactus Offline AI JNI Bridge & Callbacks (Phase 1)
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.modiprincekr.thedialer.ai.** { *; }
-keepclassmembers class com.modiprincekr.thedialer.ai.** { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
