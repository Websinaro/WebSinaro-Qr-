plugins {
    id("com.android.application") version "8.9.1" apply false
    id("com.android.library") version "8.9.1" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.jvm") version "2.1.20" apply false
}

ext {
    set("sdkVersion", "1.0.0")
    set("groupId", "com.websinaro.qr")
    set("compileSdk", 35)
    set("minSdk", 24)
    set("targetSdk", 35)
}
