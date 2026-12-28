package dev.claralivia.launcher.home

/** An app the launcher knows how to open by name, from the bottom row or by voice. */
enum class KnownApp(val packageName: String, val label: String?, val icon: String, val voiceName: String) {
    MAPS("com.google.android.apps.maps", "Mapas", "maps", "maps"),
    WAZE("com.waze", "Waze", "waze", "waze"),
    YOUTUBE("com.google.android.youtube", "YouTube", "youtube", "youtube"),
    CARPLAY("com.zjinnova.zlink", "CarPlay", "zlink", "carplay"),
    RADIO("com.hcn.autoradio", "Rádio", "radio", "radio"),
    PLAYER("com.hy320.musica", null, "music", "musica"),
    BLUETOOTH("com.autochips.bluetooth", null, "bluetooth", "bluetooth"),
    SETTINGS("com.android.settings", null, "settings", "settings"),
}
