package com.manish.edgelightning.ui

class NamedPalette(val name: String, val colors: List<Int>)

private fun pal(name: String, vararg v: Long) = NamedPalette(name, v.map { it.toInt() })

val PRESET_PALETTES = listOf(
    pal("Neon Sunset", 0xFFE8714AL, 0xFFC8456BL, 0xFF7A4FB0L),
    pal("Cyber", 0xFF4FC3D9L, 0xFFD96AB4L, 0xFF7C6BD6L),
    pal("Ocean", 0xFF2E86ABL, 0xFF1F5F8BL, 0xFF5CC8B8L),
    pal("Aurora", 0xFF5FD6A0L, 0xFF4FB8D6L, 0xFF4A62C9L, 0xFF8A5BB8L),
    pal("Fire", 0xFFD9453BL, 0xFFE8742CL, 0xFFEFC04AL),
    pal("Candy", 0xFFE69AB4L, 0xFFB69DE0L, 0xFF8CCBE6L),
    pal("Mint", 0xFF5FD9AEL, 0xFF4FB5D6L),
    pal("Galaxy", 0xFF263A8FL, 0xFF6A4FC9L, 0xFFB35FC4L, 0xFF4FB8D6L),
    pal("Lava", 0xFF9E2A24L, 0xFFE0502CL, 0xFFF0B03CL),
    pal("Sakura", 0xFFF0BFCBL, 0xFFE58AA8L, 0xFFFBEAEEL),
    pal("Gold", 0xFFE8C25AL, 0xFFD98A2BL),
    pal("Ice", 0xFFE6F4F6L, 0xFF9AD0DCL, 0xFF4F86D6L),
    pal("Toxic", 0xFF9CD14AL, 0xFFC5D957L, 0xFF4FC98AL),
    pal("Retro", 0xFFD94F8EL, 0xFF4FC9BCL, 0xFFEBC84AL),
    pal("Sunrise", 0xFFE8675FL, 0xFFF0B87AL),
    pal("Gaming", 0xFFD94545L, 0xFF55B86AL, 0xFF4F6FD6L)
)
