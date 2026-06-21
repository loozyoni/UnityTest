# Add project specific ProGuard rules here.
# IPC contract types are reflectively materialized via Parcelable creators.
-keep class com.example.news.ipc.** { *; }
-keep interface com.example.news.ipc.** { *; }
