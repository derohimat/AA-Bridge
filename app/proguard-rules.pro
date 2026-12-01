# R8 rules for release builds. AndroidX libraries ship their own consumer
# rules, and manifest components (activities, the service, the FileProvider)
# are kept by AAPT, so this file only covers the app's own code.

# Shrink and optimize, but keep names. Testers send the diagnostic log and
# crash marker, which embed class names (e.javaClass.simpleName) and stack
# traces; obfuscated names would make those unreadable without archiving a
# mapping.txt for every release.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# Android Auto protocol: hand-written protobuf encoding/decoding, framing,
# the TLS channel (SSLEngine over AA frames) and the head-unit identity.
# Field numbers and message layouts are wire contracts with the phone's
# Android Auto, so keep this package exactly as written rather than letting
# R8 inline, merge or strip members whose effects are only visible on a car.
-keep class dev.caraalink.aa.** { *; }
