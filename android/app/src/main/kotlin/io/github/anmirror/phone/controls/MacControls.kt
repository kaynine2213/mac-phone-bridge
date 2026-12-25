package io.github.anmirror.phone.controls

/** Modifier bits of `input.keycode` (SPEC 23), the same values as feature:input's KeyModifiers. */
internal object Mods {
    const val SHIFT = 1
    const val CONTROL = 2
    const val OPTION = 4
    const val COMMAND = 8
    const val FN = 16
}

/**
 * One button of the Mac controls screen: a macOS virtual key code with modifier bits. [icon] is
 * SVG path data on a 24 × 24 grid. [custom] buttons were added on the phone and can be deleted.
 */
data class ControlButton(
    val id: String,
    val name: String,
    val code: Int,
    val modifiers: Int,
    val icon: String,
    val custom: Boolean = false,
    val on: Boolean = true,
)

/** The buttons for one kind of app on the Mac. */
data class AppControls(val name: String, val buttons: List<ControlButton>)

object MacControls {
    /** What a button added on the phone shows. */
    const val CUSTOM_ICON = "M4 6h16v12H4zM8 10h.01M12 10h.01M16 10h.01M8 14h8"

    val volumeDown = ControlButton("volume_down", "Volume down", 103, 0, "M4 9.500h3.500L12 5.500v13l-4.500-4H4zM16 12h5")
    val mute = ControlButton("mute", "Mute", 109, 0, "M4 9.500h3.500L12 5.500v13l-4.500-4H4zM16 9.500l5 5M21 9.500l-5 5")
    val volumeUp = ControlButton("volume_up", "Volume up", 111, 0, "M4 9.500h3.500L12 5.500v13l-4.500-4H4zM16 12h5M18.500 9.500v5")
    val previous = ControlButton("previous", "Previous track", 98, 0, "M19 6l-8 6 8 6zM8 6v12")
    val playPause = ControlButton("play_pause", "Play or pause", 100, 0, "M5 6l7 6-7 6zM16 6v12M20 6v12")
    val next = ControlButton("next", "Next track", 101, 0, "M5 6l8 6-8 6zM16 6v12")

    /** Every built-in shortcut, in its first order. The last ones start switched off. */
    val builtIn: List<ControlButton> = listOf(
        ControlButton("mission_control", "Mission Control", 99, 0, "M3 5h8v6H3zM13 5h8v4h-8zM13 12h8v7h-8zM3 14h8v5H3z"),
        ControlButton("desktop_left", "Desktop left", 123, Mods.CONTROL, "M4 5h16v11H4zM9 20h6M13.500 8l-3 2.500 3 2.500"),
        ControlButton("desktop_right", "Desktop right", 124, Mods.CONTROL, "M4 5h16v11H4zM9 20h6M10.500 8l3 2.500-3 2.500"),
        ControlButton("notifications", "Notifications", 45, Mods.FN, "M6 16v-5a6 6 0 0 1 12 0v5l1.500 2h-15zM10 21h4"),
        ControlButton(
            "screenshot", "Screenshot", 21, Mods.COMMAND or Mods.SHIFT,
            "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M9 12h6M12 9v6",
        ),
        ControlButton("show_desktop", "Show desktop", 103, Mods.FN, "M4 5h16v11H4zM9 20h6M8 12.500h8"),
        ControlButton("switch_app", "Last app", 48, Mods.COMMAND, "M4 8h13M14 5l3 3-3 3M20 16H7M10 13l-3 3 3 3"),
        ControlButton("lock", "Lock Mac", 12, Mods.CONTROL or Mods.COMMAND, "M6 11h12v9H6zM8.500 11V8a3.500 3.500 0 0 1 7 0v3"),
        ControlButton("app_windows", "App windows", 125, Mods.CONTROL, "M3 7h12v10H3zM8 7V4h13v10h-6", on = false),
        ControlButton("full_screen", "Full screen", 3, Mods.CONTROL or Mods.COMMAND, "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5", on = false),
        ControlButton("close_window", "Close window", 13, Mods.COMMAND, "M4 5h16v14H4zM9.500 9.500l5 5M14.500 9.500l-5 5", on = false),
        ControlButton("brightness_down", "Dimmer", 122, 0, "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 4v1M12 19v1M4 12h1M19 12h1", on = false),
        ControlButton(
            "brightness_up", "Brighter", 120, 0,
            "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2", on = false,
        ),
    )

    /** Shortcuts of the app in front. The phone can't see which one that is yet, so the user picks. */
    val apps: List<AppControls> = listOf(
        AppControls(
            "Browser",
            listOf(
                plain("Reopen tab", 17, Mods.COMMAND or Mods.SHIFT),
                plain("Previous tab", 48, Mods.CONTROL or Mods.SHIFT),
                plain("Next tab", 48, Mods.CONTROL),
            ),
        ),
        AppControls(
            "Slides",
            listOf(plain("Previous", 123, 0), plain("Next", 124, 0), plain("Black screen", 11, 0)),
        ),
        AppControls(
            "Video",
            listOf(plain("Back 10s", 38, 0), plain("Full screen", 3, 0), plain("Skip 10s", 37, 0)),
        ),
        AppControls(
            "Zoom",
            listOf(
                plain("Mute mic", 0, Mods.COMMAND or Mods.SHIFT),
                plain("Camera", 9, Mods.COMMAND or Mods.SHIFT),
                plain("Leave", 13, Mods.COMMAND),
            ),
        ),
    )

    private fun plain(name: String, code: Int, modifiers: Int) = ControlButton(name, name, code, modifiers, "")

    /** Keys a new button can press, by what is printed on them (US layout) to macOS key code. */
    val keys: Map<String, Int> = buildMap {
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toList().zip(
            listOf(0, 11, 8, 2, 14, 3, 5, 4, 34, 38, 40, 37, 46, 45, 31, 35, 12, 15, 1, 17, 32, 9, 13, 7, 16, 6),
        ).forEach { (c, k) -> put(c.toString(), k) }
        "0123456789".toList().zip(listOf(29, 18, 19, 20, 21, 23, 22, 26, 28, 25)).forEach { (c, k) -> put(c.toString(), k) }
        putAll(
            mapOf(
                "SPACE" to 49, "RETURN" to 36, "ENTER" to 36, "TAB" to 48, "ESC" to 53, "DELETE" to 51,
                "LEFT" to 123, "RIGHT" to 124, "DOWN" to 125, "UP" to 126,
                "," to 43, "." to 47, "/" to 44, ";" to 41, "'" to 39, "[" to 33, "]" to 30, "-" to 27, "=" to 24, "`" to 50, "\\" to 42,
            ),
        )
    }

    /** The key code for what the user typed as the key, or null. */
    fun keyCode(typed: String): Int? = keys[typed.trim().uppercase()]

    /** A new button, or null when the name is blank or the key is unknown. */
    fun custom(id: String, name: String, key: String, modifiers: Int): ControlButton? {
        val code = keyCode(key) ?: return null
        val clean = name.replace(SEPARATOR, ' ').replace('\n', ' ').trim().take(MAX_NAME)
        if (clean.isEmpty()) return null
        return ControlButton(id, clean, code, modifiers and ALL_MODIFIERS, CUSTOM_ICON, custom = true)
    }

    /** One line per button: `id|on` for a built-in, `id|on|code|modifiers|name` for a custom one. */
    fun encode(buttons: List<ControlButton>): String = buttons.joinToString("\n") { b ->
        val on = if (b.on) "1" else "0"
        if (b.custom) listOf(b.id, on, b.code, b.modifiers, b.name).joinToString("|") else "${b.id}|$on"
    }

    /**
     * The saved order and switches. Lines that make no sense are dropped; a built-in the saved
     * text doesn't know (added by an update) goes to the end, as it is by default.
     */
    fun decode(saved: String?): List<ControlButton> {
        if (saved.isNullOrEmpty()) return builtIn
        val known = builtIn.associateBy { it.id }
        val out = LinkedHashMap<String, ControlButton>()
        for (line in saved.split("\n")) {
            val parts = line.split(SEPARATOR, limit = 5)
            if (parts.size < 2) continue
            val on = parts[1] == "1"
            val base = known[parts[0]]
            if (base != null) {
                out[base.id] = base.copy(on = on)
            } else if (parts.size == 5) {
                val code = parts[2].toIntOrNull()?.takeIf { it in 0..127 } ?: continue
                val modifiers = parts[3].toIntOrNull()?.takeIf { it in 0..ALL_MODIFIERS } ?: continue
                if (parts[4].isBlank()) continue
                out[parts[0]] = ControlButton(parts[0], parts[4], code, modifiers, CUSTOM_ICON, custom = true, on = on)
            }
        }
        for (b in builtIn) if (b.id !in out) out[b.id] = b
        return out.values.toList()
    }

    /** [buttons] with the one at [index] moved up ([by] −1) or down (+1); unchanged at the ends. */
    fun move(buttons: List<ControlButton>, index: Int, by: Int): List<ControlButton> {
        val to = index + by
        if (index !in buttons.indices || to !in buttons.indices) return buttons
        return buttons.toMutableList().apply { add(to, removeAt(index)) }
    }

    private const val SEPARATOR = '|'
    private const val MAX_NAME = 24
    private const val ALL_MODIFIERS = 31
}
