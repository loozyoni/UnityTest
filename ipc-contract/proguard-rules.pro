# Library proguard rules. The contract surface must remain reflectively usable
# across process boundaries; we keep all public types.
-keep class com.example.news.ipc.** { *; }
-keep interface com.example.news.ipc.** { *; }
