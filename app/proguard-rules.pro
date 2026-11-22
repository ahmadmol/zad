# Add project specific ProGuard / R8 rules.

-keep class com.batoulapps.adhan.** { *; }
-keep class com.batoulapps.adhan2.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Media3 / Quran audio
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context,androidx.work.WorkerParameters);
}

# Manifest-instantiated components
-keep class com.example.feature.quran.service.QuranAudioService { *; }
-keep class com.example.feature.prayer.worker.PrayerNotificationReceiver { *; }
-keep class com.example.feature.prayer.worker.PrayerSystemReconciliationReceiver { *; }
-keep class com.example.mol.MainActivity { *; }
-keep class com.example.mol.IhsanApp { *; }
-keep class com.example.mol.BarakahApp { *; }

# ViewModels / Koin constructor injection
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class com.example.feature.** { <init>(...); }
-keep class com.example.mol.di.** { *; }

# Kotlin Serialization (if used by feature models)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.example.feature.**$$serializer { *; }
-keepclassmembers class com.example.feature.** {
    *** Companion;
}

# >>> ihsan-r8-hardening (script_1_finalize_project) >>>
# Room instantiates the generated <Database>_Impl reflectively from Room.databaseBuilder().
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Dao interface *
-keepclassmembers @androidx.room.Entity class * { <fields>; }

# Media3 session services are declared in the manifest and bound through SessionToken.
-keep class * extends androidx.media3.session.MediaSessionService { <init>(); }

# Koin definitions use constructor references (no reflection). Keeping class names readable
# in Koin errors makes production crash reports actionable.
-keepnames class * extends androidx.lifecycle.ViewModel

# kotlinx.serialization - official rules for @Serializable classes and objects.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> { static <1>$Companion Companion; }
-if @kotlinx.serialization.Serializable class ** { static **$* *; }
-keepclassmembers class <2>$<3> { kotlinx.serialization.KSerializer serializer(...); }
-if @kotlinx.serialization.Serializable class ** { public static ** INSTANCE; }
-keepclassmembers class <1> { public static <1> INSTANCE; kotlinx.serialization.KSerializer serializer(...); }

# Readable stack traces in Play Console (upload mapping.txt with every release).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
# <<< ihsan-r8-hardening <<<
