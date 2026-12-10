# CustomTube prototype: no custom ProGuard rules yet.

# Required by NewPipe Extractor's Rhino-based JavaScript parsing.
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
