package com.example.contactexplorer

enum class ThemeMode(
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val isDark: Boolean
) {
    ROYAL_HAVELI(
        title = "Royal Haveli (Midnight Gold)",
        subtitle = "Deep carved obsidian-indigo with burnished Jaipur gold & peacock jade",
        accentHex = 0xFFD9B25F,
        isDark = true
    ),
    MARBLE_COURTYARD(
        title = "Udaipur Marble (Luxury Light)",
        subtitle = "Warm sunlit ivory marble with royal peacock indigo & antique brass",
        accentHex = 0xFF1E3A5F,
        isDark = false
    ),
    OBSIDIAN_NEON(
        title = "Obsidian Neon",
        subtitle = "Signature dark obsidian with vibrant neon cyan & amber accents",
        accentHex = 0xFF00D2FF,
        isDark = true
    ),
    PITCH_BLACK(
        title = "Pitch Black (AMOLED)",
        subtitle = "Pure #000000 true black for OLED displays & maximum battery efficiency",
        accentHex = 0xFFFFFFFF,
        isDark = true
    ),
    MIDNIGHT_EMERALD(
        title = "Midnight Emerald",
        subtitle = "Deep forest obsidian with cyber emerald & mint highlights",
        accentHex = 0xFF10B981,
        isDark = true
    ),
    SOLAR_AMBER(
        title = "Solar Amber",
        subtitle = "Dark carbon with warm golden amber & sunset honey glow",
        accentHex = 0xFFF59E0B,
        isDark = true
    ),
    CYBER_VIOLET(
        title = "Cyber Violet",
        subtitle = "Deep space violet with electric amethyst & neon magenta aura",
        accentHex = 0xFFA855F7,
        isDark = true
    ),
    CLEAN_LIGHT(
        title = "Clean Light",
        subtitle = "Crisp daylight aesthetic with high-contrast ocean slate",
        accentHex = 0xFF007A99,
        isDark = false
    );

    companion object {
        val DARK: ThemeMode = ROYAL_HAVELI
        val LIGHT: ThemeMode = MARBLE_COURTYARD
        val SYSTEM: ThemeMode = ROYAL_HAVELI

        fun fromString(name: String?): ThemeMode {
            return when (name) {
                "DARK" -> OBSIDIAN_NEON
                "LIGHT" -> CLEAN_LIGHT
                "SYSTEM" -> OBSIDIAN_NEON
                "BLACK" -> PITCH_BLACK
                "PITCH_BLACK" -> PITCH_BLACK
                else -> entries.firstOrNull { it.name == name } ?: ROYAL_HAVELI
            }
        }
    }

    fun toThemePreset(): ThemePreset = ThemePreset.fromThemeMode(this)
}

enum class ThemePreset {
    ROYAL_HAVELI,
    MARBLE_COURTYARD,
    OBSIDIAN,
    PITCH_BLACK,
    EMERALD,
    AMBER,
    VIOLET,
    CLEAN_LIGHT;

    val title: String get() = toThemeMode().title
    val subtitle: String get() = toThemeMode().subtitle
    val accentHex: Long get() = toThemeMode().accentHex
    val isDark: Boolean get() = toThemeMode().isDark

    fun toThemeMode(): ThemeMode = when (this) {
        ROYAL_HAVELI -> ThemeMode.ROYAL_HAVELI
        MARBLE_COURTYARD -> ThemeMode.MARBLE_COURTYARD
        OBSIDIAN -> ThemeMode.OBSIDIAN_NEON
        PITCH_BLACK -> ThemeMode.PITCH_BLACK
        EMERALD -> ThemeMode.MIDNIGHT_EMERALD
        AMBER -> ThemeMode.SOLAR_AMBER
        VIOLET -> ThemeMode.CYBER_VIOLET
        CLEAN_LIGHT -> ThemeMode.CLEAN_LIGHT
    }

    companion object {
        val LIGHT: ThemePreset = CLEAN_LIGHT

        fun fromThemeMode(mode: ThemeMode): ThemePreset = when (mode) {
            ThemeMode.ROYAL_HAVELI -> ROYAL_HAVELI
            ThemeMode.MARBLE_COURTYARD -> MARBLE_COURTYARD
            ThemeMode.OBSIDIAN_NEON -> OBSIDIAN
            ThemeMode.PITCH_BLACK -> PITCH_BLACK
            ThemeMode.MIDNIGHT_EMERALD -> EMERALD
            ThemeMode.SOLAR_AMBER -> AMBER
            ThemeMode.CYBER_VIOLET -> VIOLET
            ThemeMode.CLEAN_LIGHT -> CLEAN_LIGHT
        }
    }
}

enum class FilterMode(val displayName: String) {
    ALL("All Contacts"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    GROUPS("Groups"),
    KEYPAD("Keypad"),
    TOOLS("Tools Hub")
}
