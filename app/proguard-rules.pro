# NathanWorkspace R8 rules.
# Gson membaca/menulis dua model ini lewat refleksi (bookmark Web, riwayat unduhan,
# dan file cadangan pengaturan). Nama field harus tetap sama supaya data lama dan
# file cadangan versi sebelumnya tetap terbaca.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.nathan.workspace.data.WebBookmark { *; }
-keep class com.nathan.workspace.data.DownloadHistoryEntry { *; }
-keep class com.nathan.workspace.api.WorkflowInputInfo { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
