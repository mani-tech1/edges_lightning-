package com.manish.edgelightning.model

enum class EdgeEffect(val label: String, val blurb: String) {
    RAINBOW_FLOW("Rainbow Flow", "Full spectrum flowing around the edge"),
    COLOR_ROTATION("Color Rotation", "Your first colour rotates through the hue wheel"),
    GRADIENT_FLOW("Gradient Flow", "Your gradient slides along its angle"),
    BREATHING("Breathing", "Slow, smooth fade in and out"),
    PULSE("Pulse", "Double heartbeat flash"),
    WAVE("Wave", "Brightness waves travelling around the edge"),
    RUNNING_LIGHT("Running Light", "One bright light with a short trail"),
    CHASING_LIGHT("Chasing Light", "Evenly spaced blocks chasing each other"),
    SCANNER("Scanner", "A band sweeping up and down the screen"),
    METEOR("Meteor", "Two fast meteors with sharp tails"),
    COMET("Comet", "Slow comet with a long colour-shifting tail"),
    SPARKLE("Sparkle", "Random bright sparks"),
    TWINKLE("Twinkle", "Soft, independent twinkling lights"),
    FLASH("Flash", "Colour flashes, a new colour each time"),
    STROBE("Strobe", "Rapid alternating blocks (flashing)"),
    FLICKER("Flicker", "Irregular candle-like flicker"),
    COLOR_SHIFT("Color Shift", "Hold, then cross-fade between your colours"),
    DUAL_WAVE("Dual Wave", "Two waves travelling in opposite directions"),
    AURORA("Aurora", "Northern-lights curtains"),
    LIQUID("Liquid", "Thick, flowing liquid colour"),
    FIRE("Fire", "Flames rising from the bottom edge"),
    OCEAN("Ocean", "Rolling blue waves with foam"),
    PLASMA("Plasma", "Classic plasma colour field"),
    RAINBOW_CHASE("Rainbow Chase", "Rainbow blocks chasing around the edge"),
    ROTATING_GRADIENT("Rotating Gradient", "Your gradient spinning around the screen"),
    DUAL_SCANNER("Dual Scanner", "Horizontal and vertical scanners"),
    CENTER_PULSE("Center Pulse", "Pulses spreading from the middle of each edge"),
    RANDOM_RGB("Random RGB", "Random colours cross-fading block by block"),
    NEON_GLOW_PULSE("Neon Glow Pulse", "Neon colour with a pulsing glow"),
    COLORFUL_PARTICLES("Colorful Particles", "Coloured particles orbiting the edge");

    val isFlashing: Boolean get() = this == STROBE || this == FLASH || this == FLICKER
}

enum class EdgeStyle(val label: String, val blurb: String) {
    CLASSIC("Classic", "Single line using the effect's own colours"),
    GRADIENT("Gradient", "Your gradient colours, animated by the effect"),
    RAINBOW("Rainbow", "Full rainbow colours, animated by the effect"),
    NEON("Neon", "Bright white core with a strong coloured glow"),
    DOUBLE_LINE("Double Line", "Two thin parallel lines"),
    TRIPLE_LINE("Triple Line", "Three thin parallel lines"),
    DOTTED("Dotted", "Round dots instead of a solid line"),
    DASHED("Dashed", "Long dashes instead of a solid line"),
    THIN_BORDER("Thin Border", "Hairline border, subtle glow"),
    THICK_BORDER("Thick Border", "Very bold border"),
    ROUNDED_CORNER("Rounded Corner", "Forces generously rounded corners"),
    SHARP_CORNER("Sharp Corner", "Forces square corners"),
    INNER_GLOW("Inner Glow", "Glow spreads toward the screen centre"),
    OUTER_GLOW("Outer Glow", "Glow spreads toward the screen edge"),
    DUAL_TONE("Dual Tone", "Two colours split across a slowly rotating line"),
    MULTI_LAYER_GLOW("Multi-layer Glow", "Seven soft glow layers"),
    SPECTRUM("Spectrum", "Equalizer-style bars in spectrum colours"),
    AURORA("Aurora", "Aurora colours on the border"),
    LIQUID_GRADIENT("Liquid Gradient", "Gradient that wobbles like liquid"),
    RGB_GAMING("RGB Gaming", "Three fast RGB lines, gaming-keyboard style")
}
