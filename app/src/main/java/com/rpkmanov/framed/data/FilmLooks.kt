package com.rpkmanov.framed.data

object FilmLooks {
    val natural = FilmLook(
        id = "natural",
        name = "Natural",
        tagline = "True to the scene",
        swatch = listOf(0xFFB8C5D6, 0xFFE8D9C3, 0xFF7C6F64),
        adjustments = PhotoAdjustments(contrast = 0.04f, saturation = 0.04f),
    )

    val all: List<FilmLook> = listOf(
        natural,
        FilmLook(
            id = "warm400",
            name = "Warm 400",
            tagline = "Soft daylight film",
            swatch = listOf(0xFFF2C078, 0xFFE8A06A, 0xFF7A4B3A),
            adjustments = PhotoAdjustments(
                contrast = 0.12f,
                saturation = 0.06f,
                temperature = 0.24f,
                grain = 0.18f,
                vignette = 0.12f,
                halation = 0.22f,
            ),
        ),
        FilmLook(
            id = "golden",
            name = "Golden Hour",
            tagline = "Low sun, warm skin",
            swatch = listOf(0xFFFFC857, 0xFFF08A4B, 0xFF6A3D3D),
            adjustments = PhotoAdjustments(
                exposure = 0.06f,
                contrast = 0.1f,
                saturation = 0.18f,
                temperature = 0.38f,
                grain = 0.12f,
                vignette = 0.14f,
                halation = 0.32f,
            ),
        ),
        FilmLook(
            id = "faded",
            name = "Faded",
            tagline = "Matte, gentle highlights",
            swatch = listOf(0xFFC9BBA8, 0xFFA89887, 0xFF6E6A68),
            adjustments = PhotoAdjustments(
                contrast = -0.18f,
                saturation = -0.22f,
                temperature = 0.08f,
                fade = 0.32f,
                grain = 0.26f,
                vignette = 0.2f,
            ),
        ),
        FilmLook(
            id = "coast",
            name = "Coast",
            tagline = "Cool air, clean tones",
            swatch = listOf(0xFF9CC7D9, 0xFFDBE7E8, 0xFF4D6B78),
            adjustments = PhotoAdjustments(
                contrast = 0.12f,
                saturation = 0.06f,
                temperature = -0.22f,
                grain = 0.08f,
                vignette = 0.1f,
                halation = 0.08f,
            ),
        ),
        FilmLook(
            id = "night",
            name = "Night Bloom",
            tagline = "Moody, neon shadows",
            swatch = listOf(0xFF4059AD, 0xFFE56B9B, 0xFF1B1B2F),
            adjustments = PhotoAdjustments(
                exposure = -0.05f,
                contrast = 0.22f,
                saturation = -0.04f,
                temperature = -0.14f,
                fade = 0.06f,
                grain = 0.36f,
                vignette = 0.36f,
                halation = 0.42f,
            ),
        ),
        FilmLook(
            id = "mono",
            name = "Silver Mono",
            tagline = "Graphic black & white",
            swatch = listOf(0xFFE5E5E5, 0xFF8A8A8A, 0xFF202020),
            adjustments = PhotoAdjustments(
                contrast = 0.26f,
                saturation = -1f,
                fade = 0.06f,
                grain = 0.28f,
                vignette = 0.24f,
            ),
        ),
        FilmLook(
            id = "cinema",
            name = "Cinema",
            tagline = "Deep contrast, quiet color",
            swatch = listOf(0xFF2F4858, 0xFFC08552, 0xFF161B22),
            adjustments = PhotoAdjustments(
                contrast = 0.3f,
                saturation = -0.14f,
                temperature = 0.04f,
                fade = 0.14f,
                grain = 0.2f,
                vignette = 0.3f,
                halation = 0.14f,
            ),
        ),
        FilmLook(
            id = "instant",
            name = "Instant",
            tagline = "Snapshots and soft flash",
            swatch = listOf(0xFFF7D6B5, 0xFFE99E86, 0xFF7D5964),
            adjustments = PhotoAdjustments(
                exposure = 0.08f,
                contrast = -0.08f,
                saturation = 0.2f,
                temperature = 0.12f,
                fade = 0.2f,
                grain = 0.2f,
                vignette = 0.18f,
                halation = 0.24f,
            ),
        ),
        FilmLook(
            id = "editorial",
            name = "Editorial",
            tagline = "Clean, restrained fashion",
            swatch = listOf(0xFFE6DED2, 0xFFAE9C8C, 0xFF3F3B39),
            adjustments = PhotoAdjustments(
                exposure = 0.04f,
                contrast = 0.18f,
                saturation = -0.2f,
                temperature = -0.06f,
                grain = 0.05f,
                vignette = 0.08f,
            ),
        ),
    )

    fun byId(id: String?): FilmLook = all.firstOrNull { it.id == id } ?: natural
}
