# Daylo keeps no reflection of its own: Koin (pure DSL), Room and kotlinx-serialization need no reflective bindings,
# and the libraries bring their own rules. Add rules here only for a crash seen in a release build.

# AGP 9 enables android.r8.strictFullModeForKeepRules=true, which strips default constructors
# from legacy transitive consumer keep rules that omit member specifications (pulled in by Glance).
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.work.InputMerger {
    <init>();
}
-keep public class * extends androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keep class * implements androidx.versionedparcelable.VersionedParcelable {
    <init>();
}
