# Aiream ProGuard / R8 kurallari

# Media3 / ExoPlayer HLS & ICY reflection guvenligi
-keep class androidx.media3.exoplayer.hls.** { *; }
-keep class androidx.media3.extractor.metadata.icy.** { *; }
-keep class androidx.media3.datasource.okhttp.** { *; }
-dontwarn androidx.media3.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature, InnerClasses, EnclosingMethod

# DataStore
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
  <fields>;
}

# Enum guvenligi
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Satir numaralari (hata ayiklama)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
