package com.rpkmanov.framed.data

enum class AspectOption(val label: String, val ratio: Float) {
    THREE_FOUR("3:4", 3f / 4f),
    FOUR_FIVE("4:5", 4f / 5f),
    ONE_ONE("1:1", 1f),
    NINE_SIXTEEN("9:16", 9f / 16f),
}

enum class GridStyle(val label: String) {
    NONE("Off"),
    THIRDS("Thirds"),
    GOLDEN("Golden"),
}

enum class CoachingMode(val label: String) {
    FULL("Always"),
    MINIMAL("Minimal"),
    OFF("Off"),
}

enum class ExportQuality(val label: String, val maxDimension: Int) {
    HIGH("High · 2560 px", 2560),
    STANDARD("Standard · 1920 px", 1920),
}

enum class FlashMode(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
}

enum class FrameStyle(val label: String) {
    NONE("None"),
    WHITE("White"),
    BLACK("Black"),
    PAPER("Paper"),
    SPECS("Specs"),
}

data class PhotoAdjustments(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val fade: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val halation: Float = 0f,
) {
    fun clamped(): PhotoAdjustments = PhotoAdjustments(
        exposure = exposure.coerceIn(-1f, 1f),
        contrast = contrast.coerceIn(-1f, 1f),
        saturation = saturation.coerceIn(-1f, 1f),
        temperature = temperature.coerceIn(-1f, 1f),
        tint = tint.coerceIn(-1f, 1f),
        fade = fade.coerceIn(0f, 1f),
        grain = grain.coerceIn(0f, 1f),
        vignette = vignette.coerceIn(0f, 1f),
        halation = halation.coerceIn(0f, 1f),
    )

    fun isDefault(): Boolean = this == DEFAULT

    companion object {
        val DEFAULT = PhotoAdjustments()
    }
}

data class FilmLook(
    val id: String,
    val name: String,
    val tagline: String,
    val swatch: List<Long>,
    val adjustments: PhotoAdjustments,
)

data class PhotoMetadata(
    val lensLabel: String = "26 mm",
    val zoomLabel: String = "1×",
    val exposureEv: Float = 0f,
    val flashUsed: Boolean = false,
    val capturedAt: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val source: String = "camera",
)

data class LibraryItem(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lookId: String,
    val adjustments: PhotoAdjustments,
    val frameStyle: FrameStyle,
    val dateStamp: Boolean,
    val favorite: Boolean,
    val metadata: PhotoMetadata,
)

enum class PoseCategory(val label: String) {
    PORTRAIT("Portrait"),
    STANDING("Standing"),
    SITTING("Sitting"),
    STREET("Street"),
    SELFIE("Selfie"),
}

enum class PoseShape {
    RELAXED,
    HAND_IN_HAIR,
    HAND_ON_HIP,
    ARMS_CROSSED,
    WALK,
    LOOK_BACK,
    POCKETS,
    PEACE,
    PHONE_SELFIE,
    SELFIE_SIDE,
    SIT_CHAIR,
    SIT_STEPS,
    LEAN_WALL,
    SQUAT,
    JUMP,
    TWIRL,
    COUPLE,
    COUPLE_WALK,
    BIKE,
    RAILING,
    WINDOW,
    COFFEE,
    BOOK,
    CAMERA_HOLD,
}

data class Pose(
    val id: String,
    val name: String,
    val category: PoseCategory,
    val shape: PoseShape,
    val mirrored: Boolean = false,
    val cue: String,
    val tip: String,
)

enum class LessonDiagram {
    THIRDS,
    LINES,
    FRAME,
    SPACE,
    SYMMETRY,
    GOLDEN,
    DEPTH,
    LIGHT,
}

data class CompositionLesson(
    val id: String,
    val title: String,
    val kicker: String,
    val summary: String,
    val body: String,
    val drill: String,
    val checks: List<String>,
    val diagram: LessonDiagram,
)
