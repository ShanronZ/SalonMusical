# Keep YouTube player library (uses a WebView + JS bridge)
-keep class com.pierfrancescosoffritti.androidyoutubeplayer.** { *; }

# Firestore model classes are deserialized by reflection — keep their members.
-keepclassmembers class com.shaun.salonmusical.data.model.** {
    <init>();
    <fields>;
}
