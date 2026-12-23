package com.abolfazl.avatarstudio

data class AvatarLook(
    val skinTone: Int = 1,
    val hairColor: Int = 0,
    val eyeColor: Int = 0,
    val outfitColor: Int = 0,
    val hairStyle: Int = 0,
    val outfitStyle: Int = 0,
    val faceShape: Int = 0,
    val bodyWidth: Float = 1.0f,
    val beard: Boolean = false
)

data class ColorOption(val title: String, val argb: Long)
data class AvatarPreset(val title: String, val description: String, val look: AvatarLook)
data class StickWarVariant(val title: String, val assetPath: String)

enum class MotionPreset(val title: String, val archerClip: String) {
    IDLE("ایستادن", "Idle"),
    WALK("راه رفتن", "Walk"),
    RUN("دویدن", "Run"),
    JUMP("پرش", "Jump"),
    DANCE("رقص", "Walk")
}

object AvatarCatalog {
    val skinTones = listOf(
        ColorOption("خیلی روشن", 0xFFFFDCC3),
        ColorOption("روشن", 0xFFE9BD9C),
        ColorOption("گندمی", 0xFFC98E68),
        ColorOption("برنزه", 0xFF9B6548),
        ColorOption("تیره", 0xFF633D32)
    )
    val hairColors = listOf(
        ColorOption("مشکی", 0xFF211B1B),
        ColorOption("قهوه‌ای", 0xFF583725),
        ColorOption("بلوند", 0xFFD8B36A),
        ColorOption("نقره‌ای", 0xFFB9C1CB),
        ColorOption("آبی", 0xFF315EDB),
        ColorOption("قرمز", 0xFF9F342C)
    )
    val eyeColors = listOf(
        ColorOption("قهوه‌ای", 0xFF573624),
        ColorOption("آبی", 0xFF3477C8),
        ColorOption("سبز", 0xFF398A65),
        ColorOption("بنفش", 0xFF8561C7)
    )
    val outfitColors = listOf(
        ColorOption("آبی", 0xFF4169D8),
        ColorOption("قرمز", 0xFFB63D4A),
        ColorOption("سبز", 0xFF398364),
        ColorOption("طلایی", 0xFFC69A42),
        ColorOption("بنفش", 0xFF7651B8),
        ColorOption("ذغالی", 0xFF394553),
        ColorOption("فیروزه‌ای", 0xFF299B9A)
    )
    val hairStyles = listOf("کوتاه", "سیخ", "بلند", "فرفری")
    val outfitStyles = listOf("روزمره", "هودی", "زرهی", "ردای جادوگر")
    val faceShapes = listOf("گرد", "کشیده", "پهن")
    val presets = listOf(
        AvatarPreset("معدنچی", "لباس خاکی و ظاهر ساده",
            AvatarLook(skinTone = 2, hairColor = 1, outfitColor = 3, hairStyle = 0, outfitStyle = 1)),
        AvatarPreset("شمشیرزن", "زره محکم و رنگ ارتش",
            AvatarLook(skinTone = 1, hairColor = 0, eyeColor = 1, outfitColor = 0, hairStyle = 1, outfitStyle = 2)),
        AvatarPreset("کماندار", "لباس سبز و ظاهر چابک",
            AvatarLook(skinTone = 1, hairColor = 2, outfitColor = 2, hairStyle = 2, outfitStyle = 0)),
        AvatarPreset("نیزه‌دار", "زره سنگین و شانه‌های پهن",
            AvatarLook(skinTone = 2, hairColor = 0, outfitColor = 1, hairStyle = 0, outfitStyle = 2, bodyWidth = 1.14f)),
        AvatarPreset("جادوگر", "ردای بنفش و موهای بلند",
            AvatarLook(skinTone = 0, hairColor = 3, eyeColor = 3, outfitColor = 4, hairStyle = 2, outfitStyle = 3)),
        AvatarPreset("غول", "اندام پهن و لباس تیره",
            AvatarLook(skinTone = 3, hairColor = 0, outfitColor = 5, hairStyle = 1, outfitStyle = 2, faceShape = 2, bodyWidth = 1.34f, beard = true))
    )
    val stickWarVariants = listOf(
        StickWarVariant("آبی", "models/StickmanArcher_Blue.glb"),
        StickWarVariant("قرمز", "models/StickmanArcher_Red.glb"),
        StickWarVariant("طلایی", "models/StickmanArcher_Gold.glb"),
        StickWarVariant("سبز", "models/StickmanArcher_Green.glb"),
        StickWarVariant("بنفش", "models/StickmanArcher_Violet.glb")
    )
}