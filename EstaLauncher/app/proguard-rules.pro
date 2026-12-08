-keep class com.maea0x.estalauncher.** { *; }
-keepclassmembers class com.maea0x.estalauncher.** { *; }

-keep class android.appwidget.** { *; }
-keepclassmembers class * extends android.appwidget.AppWidgetHostView {
    public <init>(...);
}

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
