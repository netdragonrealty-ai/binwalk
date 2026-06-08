# MANMe ProGuard Rules

# Keep all classes in the app package
-keep class com.manme.** { *; }

# Keep Android classes
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Database classes
-keep class androidx.room.** { *; }

# Keep Serialized classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep GSON classes
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
