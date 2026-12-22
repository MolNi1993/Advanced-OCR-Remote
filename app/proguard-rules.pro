# OkHttp: wahlweise genutzte Sicherheitsanbieter fehlen auf Android
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Lesbare Fehlernamen im Verbindungsprotokoll
-keepnames class * extends java.lang.Throwable
