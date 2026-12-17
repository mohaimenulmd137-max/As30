package com.example.domain.model

import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.domain.engine.SpeedRampEngine
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.NotoSerifBengaliFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.util.UUID

enum class AspectRatioPreset(val label: String, val ratio: Float, val width4k: Int, val height4k: Int) {
    PORTRAIT_9_16("9:16", 9f / 16f, 2160, 3840),
    LANDSCAPE_16_9("16:9", 16f / 9f, 3840, 2160),
    SQUARE_1_1("1:1", 1f, 2160, 2160)
}

enum class PreviewResolution(val label: String, val shortEdge: Int) {
    P720("720p", 720),
    P1080("1080p", 1080),
    QHD1440("1440p", 1440),
    UHD4K("4K", 2160)
}

enum class ExportFps(val fps: Int, val label: String) {
    FPS24(24, "24 fps"),
    FPS25(25, "25 fps"),
    FPS30(30, "30 fps"),
    FPS50(50, "50 fps"),
    FPS60(60, "60 fps")
}

enum class TrackType(val labelBn: String, val labelEn: String, val defaultOrder: Int) {
    TEXT("টেক্সট", "Text", 0),
    GRAPHICS("গ্রাফিক্স/চার্ট", "Charts & GFX", 1),
    VFX("ভিএফএক্স", "VFX", 2),
    ADJUSTMENT("অ্যাডজাস্ট", "Adjust", 3),
    VIDEO("ভিডিও / ছবি", "Video", 4),
    VOICEOVER("ভয়েসওভার", "Voice", 5),
    MUSIC("মিউজিক/SFX", "Music", 6)
}

data class TrackLayerState(
    val trackType: TrackType,
    val order: Int = trackType.defaultOrder,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false
)

enum class KeyframeEasing(val label: String) {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In Out"),
    CUBIC_BEZIER("Cubic Bezier"),
    CUSTOM_CURVE("Custom Curve"),
    SPRING("Spring"),
    HOLD("Hold")
}

data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeOffsetMs: Long,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val blurRadius: Float = 0f,
    val easing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT,
    val customBezier: List<Float> = listOf(0.25f, 0.1f, 0.25f, 1.0f)
)

enum class AnimationCategory(val labelBn: String, val labelEn: String) {
    IN("ইন (In)", "In"),
    OUT("আউট (Out)", "Out"),
    LOOP("লুপ (Loop)", "Loop")
}

enum class AnimationCategoryTab(val labelBn: String, val labelEn: String) {
    ALL("সব", "All"),
    IN("ইন", "In"),
    OUT("আউট", "Out"),
    LOOP("লুপ", "Loop"),
    TEXT("টেক্সট", "Text"),
    IMAGE("ইমেজ", "Image"),
    VIDEO("ভিডিও", "Video"),
    CUSTOM("কাস্টম", "Custom")
}

enum class AnimationMediaScope { TEXT, IMAGE, VIDEO, ALL }

enum class AnimationDirection(val labelBn: String, val labelEn: String) {
    CENTER("সেন্টার", "Center"),
    LEFT("বাম", "Left"),
    RIGHT("ডান", "Right"),
    TOP("উপর", "Top"),
    BOTTOM("নিচ", "Bottom"),
    FORWARD("সামনে", "Forward"),
    BACKWARD("পিছনে", "Backward")
}

enum class AnimationEasingType(val label: String) {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In Out"),
    CUBIC_BEZIER("Cubic Bezier"),
    CUSTOM_CURVE("Custom Curve")
}

data class AnimationSlotConfig(
    val animationId: String,
    val enabled: Boolean = true,
    val durationMs: Long = 700L,
    val delayMs: Long = 0L,
    val speed: Float = 1.0f,
    val intensity: Float = 1.0f,
    val direction: AnimationDirection = AnimationDirection.CENTER,
    val repeatCount: Int = 1,
    val startOffsetMs: Long = 0L,
    val endOffsetMs: Long = 0L,
    val easing: AnimationEasingType = AnimationEasingType.EASE_OUT,
    val bezierX1: Float = 0.25f,
    val bezierY1: Float = 0.1f,
    val bezierX2: Float = 0.25f,
    val bezierY2: Float = 1.0f
)

data class ClipAnimationProfile(
    val inSlot: AnimationSlotConfig = AnimationSlotConfig(animationId = "in_fade", enabled = true),
    val loopSlot: AnimationSlotConfig = AnimationSlotConfig(animationId = "loop_none", enabled = false, durationMs = 2000L, repeatCount = 0),
    val outSlot: AnimationSlotConfig = AnimationSlotConfig(animationId = "out_fade", enabled = true),
    val blurRadius: Float = 0f,
    val shadowStrength: Float = 0f,
    val skewX: Float = 0f,
    val skewY: Float = 0f,
    val perspective: Float = 0f,
    val anchorX: Float = 0.5f,
    val anchorY: Float = 0.5f
)

data class UserAnimationPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val profile: ClipAnimationProfile,
    val createdAt: Long = System.currentTimeMillis()
)

data class MotionAnimationSpec(
    val id: String,
    val name: String,
    val nameBn: String,
    val category: AnimationCategory,
    val scope: AnimationMediaScope = AnimationMediaScope.ALL
)

enum class BorderShapeStyle(val labelBn: String, val labelEn: String) {
    NONE("বর্ডার নেই", "None"),
    RECT_SOLID("সলিড ফ্রেম", "Solid Frame"),
    ROUNDED_CINEMA("রাউন্ডেড সিনেমা", "Rounded Cinema"),
    DOUBLE_FRAME("ডাবল বর্ডার", "Double Frame"),
    TECH_BRACKETS("স্ক্যানার কর্নার", "Tech Brackets"),
    CHAMFERED_OCTAGON("অক্টাগন কাট", "Octagon Cut"),
    DIAMOND_FRAME("ডায়মন্ড শেপ", "Diamond Frame"),
    HEXAGON_FRAME("ষড়ভুজ শেপ", "Hexagon Frame"),
    CIRCLE_PORTRAIT("বৃত্তাকার ফ্রেম", "Circle Frame"),
    NEON_DASHED("নিয়ন ড্যাশড", "Neon Dashed")
}

data class BorderConfig(
    val style: BorderShapeStyle = BorderShapeStyle.NONE,
    val thicknessDp: Float = 4f,
    val colorHex: Long = 0xFFFFB300,
    val secondaryColorHex: Long = 0xFF00E5FF,
    val glowRadius: Float = 8f,
    val cornerRadiusDp: Float = 16f,
    val insetPercent: Float = 0.03f
)

enum class CropAspectPreset(val labelBn: String, val labelEn: String, val aspectRatio: Float?) {
    FREE("ফ্রি ক্রপ", "Free", null),
    RATIO_16_9("16:9", "16:9", 16f / 9f),
    RATIO_9_16("9:16", "9:16", 9f / 16f),
    RATIO_1_1("1:1", "1:1", 1f),
    RATIO_4_5("4:5", "4:5", 4f / 5f),
    RATIO_4_3("4:3", "4:3", 4f / 3f),
    RATIO_21_9("21:9", "21:9", 21f / 9f)
}

data class CropConfig(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val aspectPreset: CropAspectPreset = CropAspectPreset.FREE,
    val fillFrame: Boolean = false
) {
    val isActive: Boolean
        get() = left > 0.002f || top > 0.002f || right < 0.998f || bottom < 0.998f

    fun normalized(): CropConfig {
        val l = left.coerceIn(0f, 0.90f)
        val t = top.coerceIn(0f, 0.90f)
        val r = right.coerceIn((l + 0.10f).coerceAtMost(1f), 1f)
        val b = bottom.coerceIn((t + 0.10f).coerceAtMost(1f), 1f)
        return copy(left = l, top = t, right = r, bottom = b)
    }
}

enum class SfxCategory(val label: String) {
    WHOOSH("Whoosh"),
    POP("Pop & UI"),
    IMPACT("Impact"),
    TYPING("Typing"),
    CINEMA("Cinema"),
    GLITCH("Glitch")
}

enum class SynthWaveform { SINE, TRIANGLE, SQUARE, NOISE_BURST, SWEEP_DOWN, SWEEP_UP }

data class SfxPreset(
    val id: String,
    val name: String,
    val nameBn: String,
    val category: SfxCategory,
    val durationMs: Int,
    val freqStartHz: Float,
    val freqEndHz: Float,
    val waveform: SynthWaveform,
    val noiseMix: Float = 0.1f
)

data class LumetriColorGrade(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f,
    val glow: Float = 0f,
    val blurRadius: Float = 0f,
    val vignette: Float = 0.12f,
    val chromaKeyEnabled: Boolean = false,
    val chromaKeyStrength: Float = 0.45f,
    val masterCurve: List<Float> = listOf(0f, 0.25f, 0.5f, 0.75f, 1f),
    val redCurve: List<Float> = listOf(0f, 0.25f, 0.5f, 0.75f, 1f),
    val greenCurve: List<Float> = listOf(0f, 0.25f, 0.5f, 0.75f, 1f),
    val blueCurve: List<Float> = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
)

enum class VfxEffectType(val labelBn: String, val labelEn: String) {
    NONE("VFX নেই", "None"),
    FILM_GRAIN("৩৫মিমি ফিল্ম গ্রেইন", "35mm Film Grain"),
    ANAMORPHIC_FLARE("অ্যানামরফিক ফ্লেয়ার", "Anamorphic Flare"),
    CHROMATIC_ABERRATION("RGB ক্রোম্যাটিক স্প্লিট", "Chromatic RGB"),
    GLITCH_TEAR("সাইবার গ্লিচ টিয়ার", "Glitch Tear"),
    CINEMA_RAIN("সিনেমাটিক বৃষ্টি", "Cinema Rain"),
    EMBERS_SPARK("ফায়ার এমবার পার্টিকেল", "Fire Embers"),
    CAMERA_SHAKE("হলিউড ক্যামেরা শেক", "Action Shake"),
    LIGHT_LEAK("ভিন্টেজ লাইট লিক", "Light Leak"),
    LETTERBOX_239("২.৩৯:১ হলিউড বার", "2.39:1 Cinema Bars"),
    VOLUMETRIC_GOD_RAYS("ভলিউমেট্রিক গড-রে", "God Rays"),
    GOLD_DUST_BOKEH("সিনেমা গোল্ড বোকেহ", "Cinema Bokeh"),
    DREAMY_HALATION("ড্রিমি হ্যালো গ্লো", "Cinema Halation")
}

data class VfxConfig(
    val effectType: VfxEffectType = VfxEffectType.NONE,
    val intensity: Float = 0.65f,
    val speed: Float = 1.0f
)

enum class TransitionType(val labelBn: String, val labelEn: String) {
    NONE("নেই", "None"),
    CROSS_DISSOLVE("ক্রস ডিজলভ", "Cross Dissolve"),
    WHIP_PAN("হুইপ প্যান", "Whip Pan"),
    ZOOM_THROUGH("জুম থ্রু", "Zoom Through"),
    GLITCH_CUT("গ্লিচ কাট", "Glitch Cut"),
    FILM_BURN("ফিল্ম বার্ন", "Film Burn"),
    IRIS_WIPE("আইরিস ওয়াইপ", "Iris Wipe"),
    SLIDE_WARP("স্লাইড ওয়ার্প", "Slide Warp"),
    LUMA_DISSOLVE("লুমা ডিজলভ", "Luma Dissolve"),
    SPIN_FLASH("স্পিন ফ্ল্যাশ", "Spin Flash")
}

data class SpeedPoint(
    val normalizedTime: Float,
    val speed: Float
)

data class SpeedRampProfile(
    val presetName: String = "Normal (1.0x)",
    val points: List<SpeedPoint> = listOf(
        SpeedPoint(0f, 1f),
        SpeedPoint(0.5f, 1f),
        SpeedPoint(1f, 1f)
    )
)

enum class MaskShape(val label: String, val labelBn: String) {
    NONE("None", "মাস্ক নেই"),
    LINEAR_TOP("Linear Top", "লিনিয়ার টপ"),
    LINEAR_SPLIT("Split Wipe", "স্প্লিট"),
    RADIAL_SPOTLIGHT("Radial Circle", "রেডিয়াল ফোকাস"),
    CINEMA_BARS("2.39:1 Bars", "সিনেমা বার"),
    FREEHAND_DIAMOND("Diamond Focus", "ডায়মন্ড মাস্ক")
}

enum class GeometricShape(val labelBn: String, val labelEn: String) {
    ROUNDED_RECT("রাউন্ডেড", "Rounded"),
    CIRCLE("বৃত্ত", "Circle"),
    HEXAGON("ষড়ভুজ", "Hexagon"),
    DIAMOND("ডায়মন্ড", "Diamond"),
    TRIANGLE("ত্রিভুজ", "Triangle"),
    SHIELD("ঢাল", "Shield"),
    STAR("তারকা", "Star"),
    DIAGONAL_SLASH("তির্যক কাট", "Slash")
}

enum class BlendModeOption(val label: String) {
    NORMAL("Normal"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    MULTIPLY("Multiply"),
    PLUS_ADD("Add / Glow")
}

data class MaskConfig(
    val shape: MaskShape = MaskShape.NONE,
    val feather: Float = 0.15f,
    val scale: Float = 0.75f,
    val inverted: Boolean = false
)

// 60-Bar Customizable Comparison Chart
data class ChartBarItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: Float,
    val colorHex: Long
)

enum class ChartPaletteTheme(val labelBn: String, val labelEn: String, val colors: List<Long>) {
    DEFAULT_MIX("মাল্টি-সিনেমা", "Multi Cinema", listOf(0xFF00E5FF, 0xFFFFB300, 0xFF2CE59B, 0xFFA77BFF, 0xFFFF4D6D, 0xFF38BDF8)),
    DOC_GOLD("ডকুমেন্টারি গোল্ড", "Doc Gold", listOf(0xFFFFD54F, 0xFFFFB300, 0xFFFF8F00, 0xFFFDE047, 0xFFF59E0B, 0xFFD97706)),
    CYBER_CYAN("সাইবার নিয়ন", "Cyber Cyan", listOf(0xFF00E5FF, 0xFF38BDF8, 0xFF818CF8, 0xFFA77BFF, 0xFF22D3EE, 0xFF0EA5E9)),
    CRIMSON_ALERT("ইনভেস্টিগেটিভ রেড", "Crimson Alert", listOf(0xFFFF4D6D, 0xFFFB7185, 0xFFF43F5E, 0xFFFF7A00, 0xFFEF4444, 0xFFE11D48)),
    EMERALD_GROWTH("গ্রোথ গ্রিন", "Emerald Growth", listOf(0xFF2CE59B, 0xFF34D399, 0xFF10B981, 0xFF4ADE80, 0xFF00E5FF, 0xFF22C55E))
}

enum class ChartVisualStyle(val labelBn: String, val labelEn: String) {
    HORIZONTAL_BAR("হরাইজন্টাল বার", "Horizontal Bar"),
    VERTICAL_BAR("ভার্টিক্যাল কলাম", "Vertical Bar"),
    PIE_CIRCLE("গোল পাই চার্ট", "Pie Chart"),
    DONUT_RING("ডোনাট রিং চার্ট", "Donut Ring"),
    LINE_GRAPH("দাগ / লাইন গ্রাফ", "Line Graph"),
    AREA_WAVE("ওয়েভ / এরিয়া গ্রাফ", "Area Wave"),
    RADAR_WEB("স্পাইডার / রেডার গ্রাফ", "Radar Web")
}

data class ComparisonChartConfig(
    val title: String = "তুলনামূলক ডেটা চার্ট",
    val unitSuffix: String = "%",
    val barCount: Int = 0, // 0..100 items customizable from zero
    val chartStyle: ChartVisualStyle = ChartVisualStyle.HORIZONTAL_BAR,
    val isHorizontal: Boolean = true,
    val sortDescending: Boolean = true,
    val animateGrowth: Boolean = true,
    val paletteTheme: ChartPaletteTheme = ChartPaletteTheme.DEFAULT_MIX,
    val bars: List<ChartBarItem> = emptyList()
)

// Legacy optional data structure retained strictly for backward project DB migration safety
data class ComparisonSlot(
    val id: String = UUID.randomUUID().toString(),
    val caption: String,
    val shape: GeometricShape = GeometricShape.ROUNDED_RECT,
    val borderColorHex: Long = 0xFF00E5FF,
    val mediaSource: MediaSource? = null
)

data class ComparisonGridConfig(
    val title: String = "তুলনামূলক বিশ্লেষণ",
    val slotCount: Int = 3,
    val spacingDp: Float = 8f,
    val slots: List<ComparisonSlot> = emptyList()
)

// Investigative Documentary Desktop-Grade Tools & 28 Broadcast Styles
enum class InvestigativeToolType(val labelBn: String, val labelEn: String) {
    NONE("সাধারণ", "Standard"),
    EVIDENCE_HIGHLIGHTER("নথি মার্কার হাইলাইট", "Evidence Highlighter"),
    NEWSPAPER_LOUPE("সংবাদপত্র + ম্যাগনিফায়ার", "Cutout & Loupe"),
    REDACTION_CENSOR("গোপনীয় ব্লার / সেন্সর", "Redaction Censor"),
    MAP_RADAR_ROUTE("ম্যাপ রাডার ও রুট", "Map Route & Radar"),
    STAT_YEAR_COUNTER("সাল / সংখ্যা কাউন্টার", "Stat / Year Counter")
}

enum class InvestigativeStyleCategory(val labelBn: String, val labelEn: String) {
    ALL("সব (২৮)", "All (28)"),
    DOCUMENTS("নথি ও ফরেনসিক", "Docs & Forensic"),
    REDACTION("সেন্সর ও গোপন", "Redaction"),
    NEWS_CYBER("সংবাদ ও সাইবার", "News & Cyber"),
    FINANCE_RECON("অর্থ ও নজরদারি", "Finance & Recon"),
    STATS_MAP("স্ট্যাট ও ম্যাপ", "Stats & Map")
}

enum class InvestigativeDocStyle(
    val labelBn: String,
    val labelEn: String,
    val category: InvestigativeStyleCategory,
    val mappedToolType: InvestigativeToolType,
    val defaultBadge: String,
    val defaultAccentHex: Long,
    val defaultHeadlineBn: String,
    val defaultBodyBn: String,
    val defaultCitationBn: String,
    val supportsCounter: Boolean = false
) {
    // 1..6 Documents & Forensics
    CLASSIFIED_DOSSIER(
        "গোপন ফাইল ডসিয়ার", "Classified Dossier",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "TOP SECRET", 0xFFFFB300,
        "গোপন ফাইল নং-৪০২", "তদন্তে পাওয়া মূল তথ্য ও নথির অংশ এখানে হাইলাইট হবে", "আর্কাইভ সূত্র · ফাইল #৪০২"
    ),
    NEWSPAPER_CLIPPING_VINTAGE(
        "সংবাদপত্র আর্কাইভ + লুপ", "Vintage Press Loupe",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.NEWSPAPER_LOUPE,
        "ARCHIVE PRESS", 0xFFD97706,
        "দৈনিক সংবাদ আর্কাইভ · ১৯৭৪", "ঐতিহাসিক প্রতিবেদন: অজানা সত্য উন্মোচিত হলো অনুসন্ধানী জরিপে", "আর্কাইভ পেপার · পৃষ্ঠা ১"
    ),
    CRIME_EVIDENCE_TAG(
        "ক্রাইম এভিডেন্স ট্যাগ", "Crime Evidence Tag",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "EVIDENCE #A9", 0xFFFACC15,
        "অপরাধ স্থলের আলামত", "ফরেনসিক পরীক্ষায় সংগৃহীত প্রমাণের বিবরণ ও সময়সূচি", "ক্রাইম ল্যাব · এক্সিবিট এ-৯"
    ),
    COURT_VERDICT_EXHIBIT(
        "আদালতের এক্সিবিট নথি", "Court Verdict Exhibit",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "COURT EXHIBIT", 0xFFEAB308,
        "বিচারিক নথি · রায় সংকলন", "শুনানির বিবরণী ও আদালতের পর্যবেক্ষণকৃত অংশ", "হাইকোর্ট নথি · কেস #১৮৪"
    ),
    AUTOPSY_FORENSIC_SLATE(
        "ফরেনসিক ও ল্যাব রিপোর্ট", "Forensic Lab Slate",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "LAB VERIFIED", 0xFF2CE59B,
        "ফরেনসিক বিশ্লেষণ রিপোর্ট", "ডিএনএ, ডিজিটাল ছাপ ও রাসায়নিক পরীক্ষার চূড়ান্ত ফল", "ল্যাবরেটরি রিপোর্ট · ডিএনএ-৭"
    ),
    DECLASSIFIED_MEMO(
        "ফাঁস হওয়া সরকারি মেমো", "Declassified Memo",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.NEWSPAPER_LOUPE,
        "DECLASSIFIED", 0xFF38BDF8,
        "গোপনীয় দাপ্তরিক মেমো", "অবমুক্ত হওয়া অভ্যন্তরীণ বার্তা ও নীতিগত সিদ্ধান্তের সারাংশ", "রাষ্ট্রীয় আর্কাইভ · মেমো-১২"
    ),

    // 7..10 Redaction & Leak
    BLACK_BAR_REDACTION(
        "সিনেমাটিক ব্ল্যাক-বার সেন্সর", "Black-Bar Redaction",
        InvestigativeStyleCategory.REDACTION, InvestigativeToolType.REDACTION_CENSOR,
        "REDACTED", 0xFFFF4D6D,
        "পরিচয় গোপন রাখা হয়েছে", "আইনি নিরাপত্তার স্বার্থে সংশ্লিষ্ট নাম ও ঠিকানা ঢেকে দেওয়া হলো", "গোপনীয়তা ধারা · সেকশন ৪"
    ),
    GLITCH_IDENTITY_SCRAMBLE(
        "গ্লিচ আইডেন্টিটি মাস্ক", "Glitch Identity Mask",
        InvestigativeStyleCategory.REDACTION, InvestigativeToolType.REDACTION_CENSOR,
        "HIDDEN ID", 0xFF00E5FF,
        "অজ্ঞাতনামা সূত্র · ডসিয়ার", "ডিজিটাল গ্লিচ ফিল্টারে গোপন সোর্সের পরিচয় সুরক্ষিত", "অ্যানোনিমাস সোর্স · ভেরিফায়েড"
    ),
    PIXEL_MOSAIC_BLUR(
        "পিক্সেল মোজাইক ব্লার", "Pixel Mosaic Blur",
        InvestigativeStyleCategory.REDACTION, InvestigativeToolType.REDACTION_CENSOR,
        "BLURRED PROOF", 0xFFF59E0B,
        "সংবেদনশীল প্রমাণ আচ্ছাদিত", "পিক্সেল মোজাইক লেয়ারের মাধ্যমে স্পর্শকাতর তথ্য আড়াল", "প্রাইভেসি শিল্ড · লেভেল ৩"
    ),
    WHISTLEBLOWER_ENCRYPTED(
        "এনক্রিপ্টেড হুইসেলব্লোয়ার", "Whistleblower Vault",
        InvestigativeStyleCategory.REDACTION, InvestigativeToolType.REDACTION_CENSOR,
        "PGP ENCRYPTED", 0xFF10B981,
        "এনক্রিপ্টেড সূত্রের জবানবন্দি", "গোপন ভল্ট থেকে ডিক্রিপ্ট করা গুরুত্বপূর্ণ তথ্য", "এনক্রিপশন কী · SHA-256"
    ),

    // 11..15 News & Digital Cyber Leaks
    BREAKING_NEWS_TICKER(
        "ব্রেকিং নিউজ ফ্ল্যাশ কার্ড", "Breaking News Card",
        InvestigativeStyleCategory.NEWS_CYBER, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "LIVE · BREAKING", 0xFFEF4444,
        "ব্রেকিং অনুসন্ধান · বিশেষ প্রতিবেদন", "সরাসরি সংগৃহীত নতুন তথ্য ও সরেজমিন প্রতিবেদন", "নিউজ ডেস্ক · লাইভ আপডেট"
    ),
    LEAKED_CHAT_MESSAGE(
        "ফাঁস হওয়া চ্যাট মেসেজ", "Leaked Chat Evidence",
        InvestigativeStyleCategory.NEWS_CYBER, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "LEAKED CHAT", 0xFF22C55E,
        "গোপন কথোপকথন লগ", "\"অপারেশন আজ রাতেই সম্পন্ন হবে — সমস্ত ফাইল সরিয়ে ফেলো\"", "চ্যাট ফরেনসিক · রাত ১১:৪২"
    ),
    TERMINAL_CYBER_BREACH(
        "সাইবার হ্যাক টার্মিনাল", "Cyber Breach Terminal",
        InvestigativeStyleCategory.NEWS_CYBER, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "ROOT BREACH", 0xFF00E5FF,
        "সার্ভার লগ ও ডেটা ফাঁস", "অবৈধ অনুপ্রবেশের IP ট্রেস ও ডিক্রিপ্টেড পেলোড বিশ্লেষণ", "সাইবার সিকিউরিটি লগ · পোর্ট ৪৪৩"
    ),
    SOCIAL_POST_EVIDENCE(
        "সোশ্যাল মিডিয়া আর্কাইভ", "Social Post Archive",
        InvestigativeStyleCategory.NEWS_CYBER, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "ARCHIVED POST", 0xFF3B82F6,
        "@investigative_archive · ভেরিফায়েড", "মুছে ফেলা পোস্টের টাইমস্ট্যাম্পসহ সংরক্ষিত স্ক্রিনশট প্রমাণ", "ওসিন্ট আর্কাইভ · ২০২৫"
    ),
    CCTV_SURVEILLANCE_HUD(
        "সিসিটিভি নজরদারি ফুটেজ", "CCTV Surveillance HUD",
        InvestigativeStyleCategory.NEWS_CYBER, InvestigativeToolType.NEWSPAPER_LOUPE,
        "REC ● CAM-04", 0xFFEF4444,
        "নজরদারি ক্যামেরা · রাত ০২:১৪", "সন্দেহভাজনের গতিবিধি ও সময়সীমা ফ্রেম-বাই-ফ্রেম চিহ্নিত", "সিসিটিভি সার্ভার · গেট-০৪"
    ),

    // 16..20 Finance, Crime Trail & Reconnaissance
    MONEY_TRAIL_LEDGER(
        "অর্থপাচার ও ব্যাংক লেজার", "Money Trail Ledger",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.STAT_YEAR_COUNTER,
        "AUDIT TRAIL", 0xFF10B981,
        "অবৈধ অর্থ স্থানান্তর ট্র্যাক", "শেল কোম্পানির মাধ্যমে পাচার হওয়া অর্থের হিসাব", "অডিট ব্যুরো · অফশোর অ্যাকাউন্ট",
        supportsCounter = true
    ),
    BIOMETRIC_TARGET_RETICLE(
        "বায়োমেট্রিক টার্গেট রাডার", "Biometric Target",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.NEWSPAPER_LOUPE,
        "MATCH 98%", 0xFF00E5FF,
        "ফেসিয়াল ও বায়োমেট্রিক ম্যাচ", "ডাটাবেসের সাথে সন্দেহভাজনের মুখাবয়ব ও ছাপ যাচাই সম্পন্ন", "বায়োমেট্রিক স্ক্যান · আইডি-৭৭"
    ),
    PASSPORT_BORDER_ENTRY(
        "পাসপোর্ট ও বর্ডার এন্ট্রি", "Passport & Border",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "IMMIGRATION", 0xFF60A5FA,
        "ইমিগ্রেশন প্রস্থান রেকর্ড", "আন্তর্জাতিক বন্দর দিয়ে পারাপার ও ভ্রমণের সময়সূচি", "বর্ডার কন্ট্রোল · ফ্লাইট BG-201"
    ),
    PHONE_CALL_CDR_LOG(
        "কল রেকর্ড (CDR) ট্র্যাক", "Call Record (CDR)",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "CDR TRACE", 0xFFA855F7,
        "মোবাইল টাওয়ার ও কল লগ", "ঘটনার সময়কার লোকেশন সেল ও কল ডিউরেশন বিশ্লেষণ", "টেলিকম ট্র্যাক · টাওয়ার বিটিএস-০৯"
    ),
    SATELLITE_RECON_SLATE(
        "স্যাটেলাইট ও ড্রোন ফ্রেম", "Satellite Recon HUD",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.NEWSPAPER_LOUPE,
        "SAT-RECON 4K", 0xFF00E5FF,
        "কৃত্রিম উপগ্রহ পর্যবেক্ষণ", "উচ্চ-রেজুলেশন স্যাটেলাইট ইমেজ ও স্থাপনার পরিবর্তন", "কক্ষপথ ট্র্যাক · ২৩.৮১° N"
    ),

    // 21..28 Stats, History, Audio & Map Pro
    VOX_GLASS_STAT_CARD(
        "ভক্স (Vox) গ্লাস স্ট্যাট কার্ড", "Vox Glass Stat Card",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.STAT_YEAR_COUNTER,
        "KEY METRIC", 0xFFFFB300,
        "ঐতিহাসিক ও পরিসংখ্যানগত লাফ", "সময়কাল বা সংখ্যার সূচকীয় পরিবর্তন এক নজরে", "ডেটা জার্নালিজম · ভক্স স্টাইল",
        supportsCounter = true
    ),
    HISTORICAL_CHRONICLE_SCROLL(
        "ঐতিহাসিক ক্রনিকল প্লেট", "Historical Chronicle",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.STAT_YEAR_COUNTER,
        "CHRONICLE", 0xFFD97706,
        "ইতিহাসের কালপঞ্জি", "গুরুত্বপূর্ণ ঐতিহাসিক যুগ ও সাল পরিক্রমা", "ইতিহাস আর্কাইভ · খণ্ড-৩",
        supportsCounter = true
    ),
    FLIGHT_BLACKBOX_TELEMETRY(
        "ব্ল্যাকবক্স ও ফ্লাইট টেলিমেট্রি", "Flight Blackbox",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.STAT_YEAR_COUNTER,
        "FDR TELEMETRY", 0xFFF97316,
        "ব্ল্যাকবক্স ফ্লাইট ডেটা", "উচ্চতা, গতি ও ককপিট শেষ মুহূর্তের সিগন্যাল লগ", "অ্যাভিয়েশন লগ · ৩৫,০০০ ফিট",
        supportsCounter = true
    ),
    POLL_SURVEY_THERMOMETER(
        "জরিপ ও শতাংশ মিটার", "Poll Survey Meter",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.STAT_YEAR_COUNTER,
        "SURVEY %", 0xFF06B6D4,
        "জনমত ও তদন্ত জরিপ", "নমুনা বিশ্লেষণে প্রাপ্ত চূড়ান্ত শতাংশ হার", "জাতীয় জরিপ · নমুনা ১০,০০০+",
        supportsCounter = true
    ),
    INTERROGATION_AUDIO_CARD(
        "জবানবন্দি অডিও ওয়েভ", "Interrogation Audio",
        InvestigativeStyleCategory.DOCUMENTS, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "TAPE #07", 0xFFF43F5E,
        "গোপন অডিও রেকর্ডিং প্রতিলিপি", "\"সাক্ষীর সরাসরি জবানবন্দিতে পুরো পরিকল্পনার বিবরণ\"", "অডিও টেপ · ০৪:১৮ মিনিট"
    ),
    CHAPTER_DOSSIER_TITLE(
        "সিনেমা চ্যাপ্টার কার্ড", "Cinema Chapter Card",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "CHAPTER 01", 0xFFFFB300,
        "পর্ব ০১: নেপথ্যের অধ্যায়", "অনুসন্ধানী প্রামাণ্যচিত্রের মূল সূচনা ও প্রেক্ষাপট", "প্রামাণ্যচিত্র সিরিজ"
    ),
    SATELLITE_MAP_RADAR_PRO(
        "অ্যাডভান্সড ম্যাপ রাডার প্রো", "Map Radar Pro",
        InvestigativeStyleCategory.STATS_MAP, InvestigativeToolType.MAP_RADAR_ROUTE,
        "RADAR ACTIVE", 0xFF00E5FF,
        "অপারেশন রুট ও রাডার ট্র্যাক", "কৌশলগত পথ ও দূরত্বের সরাসরি ভৌগোলিক অ্যানিমেশন", "জিপিএস টেলিমেট্রি"
    ),
    BIO_PROFILE_SUSPECT_CARD(
        "সন্দেহভাজন প্রোফাইল কার্ড", "Suspect Profile Card",
        InvestigativeStyleCategory.FINANCE_RECON, InvestigativeToolType.EVIDENCE_HIGHLIGHTER,
        "PERSON OF INTEREST", 0xFFF472B6,
        "প্রধান চরিত্র / সন্দেহভাজন ডসিয়ার", "পরিচিতি, ভূমিকা এবং মামলার সাথে সরাসরি যোগসূত্র", "প্রোফাইল আইডি · POI-01"
    );

    companion object {
        fun defaultForTool(toolType: InvestigativeToolType): InvestigativeDocStyle = when (toolType) {
            InvestigativeToolType.EVIDENCE_HIGHLIGHTER -> CLASSIFIED_DOSSIER
            InvestigativeToolType.NEWSPAPER_LOUPE -> NEWSPAPER_CLIPPING_VINTAGE
            InvestigativeToolType.REDACTION_CENSOR -> BLACK_BAR_REDACTION
            InvestigativeToolType.MAP_RADAR_ROUTE -> SATELLITE_MAP_RADAR_PRO
            InvestigativeToolType.STAT_YEAR_COUNTER -> VOX_GLASS_STAT_CARD
            InvestigativeToolType.NONE -> CLASSIFIED_DOSSIER
        }
    }
}

enum class MapRadarStyle(
    val labelBn: String,
    val labelEn: String,
    val bgHex: Long,
    val gridHex: Long,
    val routeHex: Long,
    val markerHex: Long
) {
    TACTICAL_DARK("ট্যাকটিক্যাল রাডার", "Tactical Radar", 0xDD08101C, 0xFF00E5FF, 0xFFFFB300, 0xFF00E5FF),
    SATELLITE_GRID("স্যাটেলাইট স্লেট", "Satellite Grid", 0xDD0D1614, 0xFF2CE59B, 0xFF2CE59B, 0xFFFFD54F),
    HIGHWAY_AMBER("আর্কাইভ অ্যাম্বার", "Archive Amber", 0xDD171109, 0xFFFFB300, 0xFFFF7A00, 0xFFFDE047),
    MARITIME_NAVAL("মেরিটাইম নেভি", "Maritime Naval", 0xDD061326, 0xFF38BDF8, 0xFFF472B6, 0xFF00E5FF)
}

data class InvestigativeDocConfig(
    val toolType: InvestigativeToolType = InvestigativeToolType.NONE,
    val stylePreset: InvestigativeDocStyle = InvestigativeDocStyle.CLASSIFIED_DOSSIER,
    val badgeTag: String = "TOP SECRET",
    val sourceCitation: String = "আর্কাইভ সূত্র · ফাইল #৪০২",
    val headline: String = "গোপন নথি · ১৯৭১",
    val bodyText: String = "তদন্তে পাওয়া মূল তথ্য এখানে হাইলাইট হবে",
    val pointALabel: String = "ঢাকা",
    val pointBLabel: String = "কলকাতা",
    val pointAX: Float = 0.22f,
    val pointAY: Float = 0.68f,
    val pointBX: Float = 0.78f,
    val pointBY: Float = 0.34f,
    val pointCLabel: String = "",
    val pointCX: Float = 0.50f,
    val pointCY: Float = 0.24f,
    val useWaypointC: Boolean = false,
    val distanceLabel: String = "২৬৫ কি.মি.",
    val mapStyle: MapRadarStyle = MapRadarStyle.TACTICAL_DARK,
    val counterStart: Int = 1971,
    val counterEnd: Int = 2026,
    val counterPrefix: String = "",
    val counterSuffix: String = "",
    val accentHex: Long = 0xFFFFB300
)

enum class StudioFontOption(
    val id: String,
    val displayName: String,
    val previewSample: String,
    val family: FontFamily,
    val fontResId: Int
) {
    HIND_SILIGURI(
        "hind_siliguri",
        "হিন্দ শিলিগুড়ি · Pro Sans",
        "বাংলা ডকুমেন্টারি",
        HindSiliguriFamily,
        R.font.hind_siliguri
    ),
    NOTO_SANS_BENGALI(
        "noto_sans_bengali",
        "নোটো স্যান্স বাংলা · Clean",
        "যুক্তবর্ণ নিখুঁত",
        NotoSansBengaliFamily,
        R.font.noto_sans_bengali
    ),
    NOTO_SERIF_BENGALI(
        "noto_serif_bengali",
        "নোটো সেরিফ বাংলা · Editorial",
        "ঐতিহাসিক শিরোনাম",
        NotoSerifBengaliFamily,
        R.font.noto_serif_bengali
    ),
    SPACE_GROTESK(
        "space_grotesk",
        "Space Grotesk · Motion",
        "MODERN STUDIO",
        SpaceGroteskFamily,
        R.font.space_grotesk
    ),
    PLAYFAIR_DISPLAY(
        "playfair_display",
        "Playfair Display · Cinema",
        "Cinema Title",
        PlayfairDisplayFamily,
        R.font.playfair_display
    ),
    JETBRAINS_MONO(
        "jetbrains_mono",
        "JetBrains Mono · Tech",
        "TIMECODE 24FPS",
        JetBrainsMonoFamily,
        R.font.jetbrains_mono
    )
}

enum class LowerThirdTemplate(val label: String, val labelBn: String) {
    NONE("Standard Text", "সাধারণ টেক্সট"),
    DOCUMENTARY_DATE_CARD("Historical Date Card", "ঐতিহাসিক সাল কার্ড"),
    NEWS_LOWER_THIRD("Documentary Lower Third", "ডকুমেন্টারি লোয়ার থার্ড"),
    CINEMA_CHAPTER("Chapter Slate", "চ্যাপ্টার টাইটেল"),
    MINIMAL_CAPTION("Glass Pill Caption", "গ্লাস ক্যাপশন")
}

enum class StudioTextAlign(val labelBn: String, val labelEn: String) {
    LEFT("বামে", "Left"),
    CENTER("মাঝে", "Center"),
    RIGHT("ডানে", "Right")
}

enum class TextLiveEffect(val labelBn: String, val labelEn: String) {
    NONE("সাধারণ", "Static"),
    SHIMMER_SWEEP("সোনা শিমার", "Gold Shimmer"),
    NEON_FLICKER("নিয়ন ফ্লিকার", "Neon Flicker"),
    GLITCH_RGB("RGB গ্লিচ", "RGB Glitch"),
    WAVE_BOUNCE("ওয়েভ বাউন্স", "Wave Bounce"),
    TYPEWRITER_CURSOR("টাইপরাইটার", "Typewriter"),
    SHADOW_3D_POP("৩ডি পপ", "3D Pop"),
    PULSE_GLOW("পালস গ্লো", "Pulse Glow")
}

data class TextStylePreset(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val fontId: String,
    val textColorHex: Long,
    val accentColorHex: Long,
    val useGradient: Boolean = false,
    val gradientStartHex: Long = 0xFF00E5FF,
    val gradientEndHex: Long = 0xFFFFB300,
    val strokeColorHex: Long = 0xFF000000,
    val strokeWidthPx: Float = 0f,
    val shadowRadius: Float = 6f,
    val shadowColorHex: Long = 0xCC000000,
    val letterSpacingSp: Float = 0f,
    val backgroundPill: Boolean = false,
    val pillColorHex: Long = 0xDC0D111C,
    val lowerThirdTemplate: LowerThirdTemplate = LowerThirdTemplate.NONE,
    val liveEffect: TextLiveEffect = TextLiveEffect.NONE
)

data class TextLayerConfig(
    val text: String = "নতুন ডকুমেন্টারি টাইটেল",
    val subtitle: String = "১৭৫৭ · ঐতিহাসিক আর্কাইভ",
    val fontId: String = StudioFontOption.HIND_SILIGURI.id,
    val fontSizeSp: Float = 26f,
    val textColorHex: Long = 0xFFF3F6FC,
    val accentColorHex: Long = 0xFFFFB300,
    val karaokeHighlight: Boolean = false,
    val backgroundPill: Boolean = false,
    val lowerThirdTemplate: LowerThirdTemplate = LowerThirdTemplate.NONE,
    val stylePresetId: String = "style_clean",
    val useGradient: Boolean = false,
    val gradientStartHex: Long = 0xFF00E5FF,
    val gradientEndHex: Long = 0xFFFFB300,
    val strokeColorHex: Long = 0xFF000000,
    val strokeWidthPx: Float = 0f,
    val shadowRadius: Float = 6f,
    val shadowColorHex: Long = 0xCC000000,
    val letterSpacingSp: Float = 0f,
    val lineHeightMult: Float = 1.22f,
    val textAlign: StudioTextAlign = StudioTextAlign.CENTER,
    val pillColorHex: Long = 0xDC0D111C,
    val pillCornerDp: Float = 10f,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val liveEffect: TextLiveEffect = TextLiveEffect.NONE
)

data class AudioConfig(
    val volume: Float = 1.0f,
    val fadeInMs: Long = 300L,
    val fadeOutMs: Long = 400L,
    val autoDuckingEnabled: Boolean = true,
    val duckingFloor: Float = 0.22f,
    val noiseReductionEnabled: Boolean = false,
    val audioPath: String? = null,
    val waveformSeed: Int = 7,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val pan: Float = 0f
)

data class MediaSource(
    val uriString: String? = null,
    val drawableName: String? = null,
    val isVideo: Boolean = false,
    val label: String = "Media Clip",
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0
)

data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val trackType: TrackType,
    val laneIndex: Int = 0,
    val title: String,
    val startMs: Long,
    val durationMs: Long,
    val sourceDurationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val keyframes: List<Keyframe> = emptyList(),
    val inAnimationId: String = "in_fade",
    val outAnimationId: String = "out_fade",
    val loopAnimationId: String = "loop_none",
    val animationProfile: ClipAnimationProfile = ClipAnimationProfile(),
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionOut: TransitionType = TransitionType.NONE,
    val transitionInDurationMs: Long = 650L,
    val transitionOutDurationMs: Long = 650L,
    val lockedSfxId: String? = null,
    val colorGrade: LumetriColorGrade = LumetriColorGrade(),
    val vfxConfig: VfxConfig? = null,
    val speedRamp: SpeedRampProfile = SpeedRampProfile(),
    val maskConfig: MaskConfig = MaskConfig(),
    val borderConfig: BorderConfig = BorderConfig(),
    val cropConfig: CropConfig = CropConfig(),
    val blendMode: BlendModeOption = BlendModeOption.NORMAL,
    val textConfig: TextLayerConfig? = null,
    val chartConfig: ComparisonChartConfig? = null,
    val comparisonGrid: ComparisonGridConfig? = null,
    val investigativeConfig: InvestigativeDocConfig? = null,
    val mapConfig: com.example.domain.map.UniversalMapConfig? = null,
    val audioConfig: AudioConfig = AudioConfig(),
    val mediaSource: MediaSource? = null
) {
    val endMs: Long get() = startMs + durationMs

    val trimEndMs: Long
        get() {
            val safeTrimStart = trimStartMs.coerceAtLeast(0L)
            val span = SpeedRampEngine.computeRemappedVideoTimeMs(
                profile = speedRamp,
                localMs = durationMs,
                clipDurationMs = durationMs,
                baseSpeed = playbackSpeed
            )
            val rawEnd = safeTrimStart + span
            return if (sourceDurationMs > 0L) {
                rawEnd.coerceIn(safeTrimStart.coerceAtMost(sourceDurationMs), sourceDurationMs)
            } else {
                rawEnd
            }
        }

    fun isActiveAt(playheadMs: Long, totalDurationMs: Long = Long.MAX_VALUE): Boolean {
        if (durationMs <= 0L) return false
        if (playheadMs >= startMs && playheadMs < endMs) return true
        return playheadMs == endMs && endMs >= totalDurationMs
    }

    fun computeSourcePositionMs(playheadMs: Long, loopWithinSource: Boolean = false): Long {
        val localMs = (playheadMs - startMs).coerceIn(0L, durationMs.coerceAtLeast(0L))
        val remappedMs = SpeedRampEngine.computeRemappedVideoTimeMs(
            profile = speedRamp,
            localMs = localMs,
            clipDurationMs = durationMs,
            baseSpeed = playbackSpeed
        )
        val rawSourceMs = (trimStartMs.coerceAtLeast(0L) + remappedMs).coerceAtLeast(0L)
        if (sourceDurationMs <= 0L) return rawSourceMs
        return if (loopWithinSource) {
            rawSourceMs % sourceDurationMs
        } else {
            rawSourceMs.coerceIn(0L, (sourceDurationMs - 1L).coerceAtLeast(0L))
        }
    }
}

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val previewResolution: PreviewResolution = PreviewResolution.P1080,
    val thumbnailDrawable: String = "img_tpl_documentary",
    val totalDurationMs: Long = 15_000L,
    val lastEditedAt: Long = System.currentTimeMillis(),
    val masterVolume: Float = 1.0f,
    val videoTrackPreviewOn: Boolean = true,
    val editModeOn: Boolean = true,
    val showSafeZoneGuides: Boolean = true,
    val trackLayers: List<TrackLayerState> = TrackType.entries.map { TrackLayerState(it) },
    val clips: List<TimelineClip> = emptyList()
)
