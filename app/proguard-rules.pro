# No rules: Vulcan reflects only on android.* / Samsung classes (R8 never renames those), has no XML
# layouts, and persists no class names, so the AGP defaults are enough. Full mode also strips the
# Kotlin metadata it can prove unused.

# HMS Core Health Kit & AppGallery Connect
-ignorewarnings
-keepattributes *Annotation*,Exceptions,InnerClasses,Signature,SourceFile,LineNumberTable
-keep class com.huawei.hms.** { *; }
-keep class com.huawei.hmf.** { *; }
-keep class com.huawei.agconnect.** { *; }
-dontwarn com.huawei.hms.**
-dontwarn com.huawei.hmf.**
-dontwarn com.huawei.agconnect.**
