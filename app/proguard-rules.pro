# Reglas de ofuscación para ShiftMaster.

# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Los BroadcastReceiver y Activities se referencian desde el manifest:
# se conservan los constructores públicos.
-keep public class * extends android.content.BroadcastReceiver { public <init>(...); }
-keep public class * extends android.app.Service { public <init>(...); }
-keep public class * extends android.app.Activity { public <init>(...); }

# Compose
-dontwarn androidx.compose.**

# WorkManager
-keep class androidx.work.** { *; }
