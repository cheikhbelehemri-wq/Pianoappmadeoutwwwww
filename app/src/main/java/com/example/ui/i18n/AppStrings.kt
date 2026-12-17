package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import com.example.audio.MicErrorReason
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Song

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val layoutDirection: LayoutDirection
) {
    AR("ar", "العربية", LayoutDirection.Rtl),
    EN("en", "English", LayoutDirection.Ltr),
    NL("nl", "Nederlands", LayoutDirection.Ltr);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}

@Immutable
data class AppStrings(
    val language: AppLanguage,
    val appTitle: String,
    val appSubtitle: String,
    val repertoireLabel: String,
    val searchHint: String,
    val filterAll: String,
    val difficultyBeginner: String,
    val difficultyIntermediate: String,
    val difficultyAdvanced: String,
    val addSong: String,
    val editSong: String,
    val deleteSong: String,
    val importJson: String,
    val exportJson: String,
    val importMidi: String,
    val importMidiFromFile: String,
    val stepsCount: (Int) -> String,
    val durationSeconds: (Int) -> String,
    val durationMinutes: (Int, Int) -> String,
    val emptyLibraryTitle: String,
    val emptyLibrarySubtitle: String,
    val languageLabel: String,
    val toggleTheme: String,

    // Song Setup
    val back: String,
    val favorite: String,
    val modeLearn: String,
    val modeFreeplay: String,
    val bestScoreLabel: String,
    val leftHand: String,
    val rightHand: String,
    val handActive: String,
    val handOff: String,
    val handUnavailable: String,
    val continueToPlay: String,

    // Song Editor & JSON
    val songTitleLabel: String,
    val songComposerLabel: String,
    val songDifficultyLabel: String,
    val songBpmLabel: String,
    val notesSequenceLabel: String,
    val validStepsCount: (Int) -> String,
    val invalidTokensPrefix: (String) -> String,
    val miniPianoTitle: String,
    val chordBuilderMode: String,
    val chooseChordNotes: String,
    val commitChord: String,
    val backspaceNote: String,
    val clearNotes: String,
    val saveSong: String,
    val cancel: String,
    val jsonDialogTitle: String,
    val importFromFile: String,
    val exportToFile: String,
    val pasteJsonLabel: String,
    val importTextAction: String,
    val copyJsonAction: String,
    val copiedToClipboard: String,
    val importedSongsCount: (Int) -> String,
    val importedMidiSuccess: (String, Int) -> String,
    val importedMidiError: String,
    val songSavedMsg: (String) -> String,
    val songDeletedMsg: (String) -> String,
    val unknownComposerLabel: String,
    val customComposerLabel: String,
    val midiImportComposerLabel: String,

    // Practice Screen
    val micOn: String,
    val micOff: String,
    val previewMode: String,
    val demoMode: String,
    val showLabels: String,
    val hideLabels: String,
    val prevNote: String,
    val skipNote: String,
    val restartSong: String,
    val keyAlignment: String,
    val tempoLabel: String,
    val orientationToggle: String,
    val audioSettings: String,
    val moreTools: String,
    val micUnavailableTitle: String,
    val micUnavailableBody: String,
    val micErrorInitFailed: String,
    val micErrorNotFound: String,
    val micErrorStartFailed: String,
    val enableDemoNow: String,
    val grantPermission: String,
    val scrubStep: (Int, Int) -> String,
    val scrollKeyboardLeft: String,
    val scrollKeyboardRight: String,

    // Feedback
    val feedbackMatched: (String) -> String,
    val feedbackMismatch: (String, String) -> String,
    val feedbackPreviewPlaying: String,
    val feedbackPreviewDone: String,
    val feedbackDemoEnabled: String,
    val feedbackJumpedTo: (Int, Int) -> String,
    val feedbackListeningHint: String,

    // Audio Settings
    val vuMeterLabel: String,
    val noiseGateLabel: String,
    val confidenceLabel: String,
    val centsToleranceLabel: String,
    val calibrateRoom: String,
    val calibratingRoom: String,
    val calibrateNeedMic: String,
    val calibrateDone: (Int) -> String,

    // Summary
    val summaryTitle: String,
    val summaryAccuracy: String,
    val summaryTime: String,
    val summaryMistakes: String,
    val replaySong: String,
    val backToLibrary: String,

    // First-launch Language Onboarding & Interactive Walkthrough
    val onboardingTitle: String,
    val onboardingSubtitle: String,
    val onboardingContinue: String,
    val replayTour: String,
    val tourNext: String,
    val tourDone: String,
    val tourSkip: String,
    val tourTapHint: String,
    val tourStepCounter: (Int, Int) -> String,

    val libTourImportTitle: String,
    val libTourImportBody: String,
    val libTourAddTitle: String,
    val libTourAddBody: String,
    val libTourSearchTitle: String,
    val libTourSearchBody: String,
    val libTourSongTitle: String,
    val libTourSongBody: String,

    val practiceTourMicTitle: String,
    val practiceTourMicBody: String,
    val practiceTourPreviewTitle: String,
    val practiceTourPreviewBody: String,
    val practiceTourDemoTitle: String,
    val practiceTourDemoBody: String,
    val practiceTourToolsTitle: String,
    val practiceTourToolsBody: String
) {
    fun difficultyLabel(level: DifficultyLevel): String = when (level) {
        DifficultyLevel.BEGINNER -> difficultyBeginner
        DifficultyLevel.INTERMEDIATE -> difficultyIntermediate
        DifficultyLevel.ADVANCED -> difficultyAdvanced
    }

    fun micErrorMessage(reason: MicErrorReason): String = when (reason) {
        MicErrorReason.INIT_FAILED -> micErrorInitFailed
        MicErrorReason.NOT_FOUND -> micErrorNotFound
        MicErrorReason.START_FAILED -> micErrorStartFailed
    }

    fun localizedSongTitle(song: Song): String {
        val raw = song.title.trim()
        return when (raw) {
            "سلم دو الكبير (C Major)", "C Major Scale", "C-groot toonladder" -> when (language) {
                AppLanguage.AR -> "سلم دو الكبير (C Major)"
                AppLanguage.EN -> "C Major Scale"
                AppLanguage.NL -> "C-groot toonladder"
            }
            "تآلفات البوب (C - G - Am - F)", "Pop Chords (C - G - Am - F)", "Popakkoorden (C - G - Am - F)" -> when (language) {
                AppLanguage.AR -> "تآلفات البوب (C - G - Am - F)"
                AppLanguage.EN -> "Pop Chords (C - G - Am - F)"
                AppLanguage.NL -> "Popakkoorden (C - G - Am - F)"
            }
            else -> raw
        }
    }

    fun localizedSongComposer(song: Song): String {
        val raw = song.composer.trim()
        return when (raw) {
            "تمرين أساسي", "Foundational Exercise", "Basisoefening" -> when (language) {
                AppLanguage.AR -> "تمرين أساسي"
                AppLanguage.EN -> "Foundational Exercise"
                AppLanguage.NL -> "Basisoefening"
            }
            "لحن كلاسيكي شعبي", "Traditional Melody", "Traditionele melodie" -> when (language) {
                AppLanguage.AR -> "لحن كلاسيكي شعبي"
                AppLanguage.EN -> "Traditional Melody"
                AppLanguage.NL -> "Traditionele melodie"
            }
            "تدريب الأكوردات واليدين", "Two-Hand Chord Practice", "Akkoorden & tweehandig spel" -> when (language) {
                AppLanguage.AR -> "تدريب الأكوردات واليدين"
                AppLanguage.EN -> "Two-Hand Chord Practice"
                AppLanguage.NL -> "Akkoorden & tweehandig spel"
            }
            "MIDI Import", "استيراد MIDI", "MIDI-import" -> midiImportComposerLabel
            "Custom", "مقطوعة مخصصة", "Eigen stuk" -> customComposerLabel
            "غير معروف", "Unknown", "Onbekend" -> unknownComposerLabel
            else -> raw
        }
    }
}

val ArabicStrings = AppStrings(
    language = AppLanguage.AR,
    appTitle = "مدرّب البيانو",
    appSubtitle = "تدريب ذكي عبر الميكروفون",
    repertoireLabel = "المقطوعات",
    searchHint = "ابحث بالاسم أو المؤلف…",
    filterAll = "الكل",
    difficultyBeginner = "مبتدئ",
    difficultyIntermediate = "متوسط",
    difficultyAdvanced = "متقدم",
    addSong = "إضافة",
    editSong = "تعديل المقطوعة",
    deleteSong = "حذف",
    importJson = "استيراد JSON",
    exportJson = "تصدير JSON",
    importMidi = "استيراد MIDI",
    importMidiFromFile = "استيراد ملف MIDI (.mid)",
    stepsCount = { "$it خطوة" },
    durationSeconds = { "$it ث" },
    durationMinutes = { m, s -> "$m د $s ث" },
    emptyLibraryTitle = "لا توجد مقطوعات مطابقة",
    emptyLibrarySubtitle = "جرّب كلمة بحث أخرى أو أضف مقطوعتك الخاصة",
    languageLabel = "اللغة",
    toggleTheme = "تبديل المظهر",

    back = "عودة",
    favorite = "مفضلة",
    modeLearn = "تعلّم",
    modeFreeplay = "عزف حر",
    bestScoreLabel = "أعلى نتيجة",
    leftHand = "اليد اليسرى",
    rightHand = "اليد اليمنى",
    handActive = "مفعّلة",
    handOff = "متوقفة",
    handUnavailable = "غير متوفرة",
    continueToPlay = "ابدأ العزف",

    songTitleLabel = "اسم المقطوعة",
    songComposerLabel = "المؤلف / الفنان",
    songDifficultyLabel = "المستوى",
    songBpmLabel = "السرعة (BPM)",
    notesSequenceLabel = "النوتات (مثال: C4 D4 [L:C3|R:E4,G4])",
    validStepsCount = { "الخطوات الصالحة: $it" },
    invalidTokensPrefix = { "رموز غير صالحة: $it" },
    miniPianoTitle = "أو انقر على المفاتيح للإضافة:",
    chordBuilderMode = "بناء أكورد",
    chooseChordNotes = "اختر نغمات الأكورد…",
    commitChord = "إضافة الأكورد",
    backspaceNote = "تراجع",
    clearNotes = "مسح",
    saveSong = "حفظ",
    cancel = "إلغاء",
    jsonDialogTitle = "استيراد وتصدير JSON",
    importFromFile = "فتح ملف",
    exportToFile = "حفظ ملف",
    pasteJsonLabel = "أو الصق نص JSON:",
    importTextAction = "استيراد",
    copyJsonAction = "نسخ JSON",
    copiedToClipboard = "تم النسخ إلى الحافظة",
    importedSongsCount = { "تم استيراد $it مقطوعة" },
    importedMidiSuccess = { title, steps -> "تم استيراد \"$title\" ($steps خطوة)" },
    importedMidiError = "تعذر قراءة ملف MIDI؛ تأكد أنه ملف .mid صالح",
    songSavedMsg = { "تم حفظ \"$it\"" },
    songDeletedMsg = { "تم حذف \"$it\"" },
    unknownComposerLabel = "غير معروف",
    customComposerLabel = "مقطوعة مخصصة",
    midiImportComposerLabel = "استيراد MIDI",

    micOn = "الميكروفون يعمل",
    micOff = "تشغيل الميكروفون",
    previewMode = "استماع",
    demoMode = "محاكاة",
    showLabels = "إظهار الأسماء",
    hideLabels = "إخفاء الأسماء",
    prevNote = "السابق",
    skipNote = "تخطي",
    restartSong = "إعادة",
    keyAlignment = "عرض المفاتيح",
    tempoLabel = "السرعة",
    orientationToggle = "الوضع الأفقي",
    audioSettings = "إعدادات الصوت",
    moreTools = "أدوات",
    micUnavailableTitle = "الميكروفون غير متاح",
    micUnavailableBody = "فعّل إذن الميكروفون أو استخدم وضع المحاكاة للعزف باللمس.",
    micErrorInitFailed = "تعذر تهيئة الميكروفون على هذا الجهاز.",
    micErrorNotFound = "لم يتم العثور على ميكروفون متاح حالياً.",
    micErrorStartFailed = "تعذر بدء التسجيل من الميكروفون.",
    enableDemoNow = "تشغيل المحاكاة",
    grantPermission = "طلب الإذن",
    scrubStep = { cur, total -> "الخطوة $cur / $total" },
    scrollKeyboardLeft = "تمرير لوحة المفاتيح يساراً",
    scrollKeyboardRight = "تمرير لوحة المفاتيح يميناً",

    feedbackMatched = { "أحسنت · $it" },
    feedbackMismatch = { heard, req -> "سمعت $heard · المطلوب $req" },
    feedbackPreviewPlaying = "تشغيل اللحن المرجعي…",
    feedbackPreviewDone = "انتهى الاستماع — دورك الآن",
    feedbackDemoEnabled = "وضع المحاكاة نشط",
    feedbackJumpedTo = { cur, total -> "الخطوة $cur / $total" },
    feedbackListeningHint = "اعزف النوتة المضاءة على البيانو",

    vuMeterLabel = "مستوى الصوت (VU)",
    noiseGateLabel = "عتبة الضوضاء",
    confidenceLabel = "دقة التردد",
    centsToleranceLabel = "تسامح النغمة (Cents)",
    calibrateRoom = "معايرة الغرفة تلقائياً",
    calibratingRoom = "جاري قياس الغرفة…",
    calibrateNeedMic = "شغّل الميكروفون أولاً لإجراء المعايرة",
    calibrateDone = { "تم ضبط العتبة على $it dB" },

    summaryTitle = "أحسنت! أكملت المقطوعة",
    summaryAccuracy = "الدقة",
    summaryTime = "الوقت",
    summaryMistakes = "الأخطاء",
    replaySong = "إعادة العزف",
    backToLibrary = "المكتبة",

    onboardingTitle = "اختر لغة التطبيق",
    onboardingSubtitle = "يمكنك تغيير اللغة لاحقاً في أي وقت من أعلى المكتبة",
    onboardingContinue = "متابعة",
    replayTour = "إعادة عرض الدليل",
    tourNext = "التالي",
    tourDone = "فهمت",
    tourSkip = "تخطي",
    tourTapHint = "اضغط على الزر المضاء أو اختر التالي",
    tourStepCounter = { cur, total -> "$cur / $total" },

    libTourImportTitle = "استيراد المقطوعات",
    libTourImportBody = "استورد ملفات MIDI (.mid) الجاهزة أو ملفات JSON مباشرة إلى مكتبتك.",
    libTourAddTitle = "أضف مقطوعتك",
    libTourAddBody = "أنشئ تمريناً جديداً بكتابة النوتات أو بالنقر على لوحة البيانو المصغّرة.",
    libTourSearchTitle = "البحث والمستويات",
    libTourSearchBody = "صفِّ المقطوعات بسرعة حسب الاسم أو المستوى (مبتدئ، متوسط، متقدم).",
    libTourSongTitle = "ابدأ التمرين",
    libTourSongBody = "اضغط على أي مقطوعة لاختيار اليد اليسرى أو اليمنى ثم بدء العزف.",

    practiceTourMicTitle = "الاستماع للبيانو الحقيقي",
    practiceTourMicBody = "فعّل الميكروفون ليتحقق التطبيق من كل نغمة تعزفها على البيانو الفعلي.",
    practiceTourPreviewTitle = "سماع اللحن المرجعي",
    practiceTourPreviewBody = "استمع إلى عزف اللحن بالكامل قبل أن تبدأ تقليده.",
    practiceTourDemoTitle = "وضع المحاكاة",
    practiceTourDemoBody = "جرّب العزف باللمس على الشاشة أو بكيبورد الحاسوب دون الحاجة إلى ميكروفون.",
    practiceTourToolsTitle = "أدوات الضبط والمعايرة",
    practiceTourToolsBody = "افتح قائمة الأدوات لتكبير المفاتيح، تغيير السرعة، ومعايرة حساسية الغرفة."
)

val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    appTitle = "Piano Coach",
    appSubtitle = "Real-time acoustic piano trainer",
    repertoireLabel = "Repertoire",
    searchHint = "Search by title or composer…",
    filterAll = "All",
    difficultyBeginner = "Beginner",
    difficultyIntermediate = "Intermediate",
    difficultyAdvanced = "Advanced",
    addSong = "Add",
    editSong = "Edit Piece",
    deleteSong = "Delete",
    importJson = "Import JSON",
    exportJson = "Export JSON",
    importMidi = "Import MIDI",
    importMidiFromFile = "Import MIDI file (.mid)",
    stepsCount = { "$it steps" },
    durationSeconds = { "${it}s" },
    durationMinutes = { m, s -> "${m}m ${s}s" },
    emptyLibraryTitle = "No matching pieces",
    emptyLibrarySubtitle = "Try another search or add your own piece",
    languageLabel = "Language",
    toggleTheme = "Switch Theme",

    back = "Back",
    favorite = "Favorite",
    modeLearn = "Learn",
    modeFreeplay = "Freeplay",
    bestScoreLabel = "Best score",
    leftHand = "Left Hand",
    rightHand = "Right Hand",
    handActive = "On",
    handOff = "Off",
    handUnavailable = "N/A",
    continueToPlay = "Continue",

    songTitleLabel = "Piece Title",
    songComposerLabel = "Composer / Artist",
    songDifficultyLabel = "Difficulty",
    songBpmLabel = "Tempo (BPM)",
    notesSequenceLabel = "Notes (e.g. C4 D4 [L:C3|R:E4,G4])",
    validStepsCount = { "Valid steps: $it" },
    invalidTokensPrefix = { "Invalid tokens: $it" },
    miniPianoTitle = "Or tap keys below to build sequence:",
    chordBuilderMode = "Chord mode",
    chooseChordNotes = "Tap chord notes…",
    commitChord = "Add Chord",
    backspaceNote = "Undo",
    clearNotes = "Clear",
    saveSong = "Save",
    cancel = "Cancel",
    jsonDialogTitle = "Import & Export JSON",
    importFromFile = "Open File",
    exportToFile = "Save File",
    pasteJsonLabel = "Or paste JSON:",
    importTextAction = "Import",
    copyJsonAction = "Copy JSON",
    copiedToClipboard = "Copied to clipboard",
    importedSongsCount = { "Imported $it pieces" },
    importedMidiSuccess = { title, steps -> "Imported \"$title\" ($steps steps)" },
    importedMidiError = "Could not read MIDI file; please select a valid .mid file",
    songSavedMsg = { "Saved \"$it\"" },
    songDeletedMsg = { "Deleted \"$it\"" },
    unknownComposerLabel = "Unknown",
    customComposerLabel = "Custom Piece",
    midiImportComposerLabel = "MIDI Import",

    micOn = "Mic Active",
    micOff = "Enable Mic",
    previewMode = "Preview",
    demoMode = "Demo",
    showLabels = "Show Labels",
    hideLabels = "Hide Labels",
    prevNote = "Back",
    skipNote = "Skip",
    restartSong = "Restart",
    keyAlignment = "Key Width",
    tempoLabel = "Tempo",
    orientationToggle = "Landscape Lock",
    audioSettings = "Audio Settings",
    moreTools = "Tools",
    micUnavailableTitle = "Microphone Unavailable",
    micUnavailableBody = "Grant mic permission or switch to Demo mode to play by touch.",
    micErrorInitFailed = "Could not initialize the microphone on this device.",
    micErrorNotFound = "No available microphone found.",
    micErrorStartFailed = "Could not start microphone recording.",
    enableDemoNow = "Use Demo Mode",
    grantPermission = "Grant Mic",
    scrubStep = { cur, total -> "Step $cur / $total" },
    scrollKeyboardLeft = "Scroll keyboard left",
    scrollKeyboardRight = "Scroll keyboard right",

    feedbackMatched = { "Nice · $it" },
    feedbackMismatch = { heard, req -> "Heard $heard · Need $req" },
    feedbackPreviewPlaying = "Playing reference melody…",
    feedbackPreviewDone = "Preview finished — your turn",
    feedbackDemoEnabled = "Demo mode active",
    feedbackJumpedTo = { cur, total -> "Step $cur / $total" },
    feedbackListeningHint = "Play the highlighted note",

    vuMeterLabel = "Input Level (VU)",
    noiseGateLabel = "Noise Gate",
    confidenceLabel = "Pitch Confidence",
    centsToleranceLabel = "Tuning Tolerance (Cents)",
    calibrateRoom = "Auto-Calibrate Room",
    calibratingRoom = "Listening to room…",
    calibrateNeedMic = "Enable the microphone first to calibrate",
    calibrateDone = { "Noise gate set to $it dB" },

    summaryTitle = "Piece Complete",
    summaryAccuracy = "Accuracy",
    summaryTime = "Time",
    summaryMistakes = "Mistakes",
    replaySong = "Play Again",
    backToLibrary = "Library",

    onboardingTitle = "Choose your language",
    onboardingSubtitle = "You can change this anytime from the top of the library",
    onboardingContinue = "Continue",
    replayTour = "Replay Guide",
    tourNext = "Next",
    tourDone = "Got it",
    tourSkip = "Skip",
    tourTapHint = "Tap the highlighted button or Next",
    tourStepCounter = { cur, total -> "$cur / $total" },

    libTourImportTitle = "Import Pieces",
    libTourImportBody = "Bring in ready-made MIDI (.mid) files or JSON collections directly.",
    libTourAddTitle = "Create a Piece",
    libTourAddBody = "Write notes or tap the mini piano keyboard to compose your own exercise.",
    libTourSearchTitle = "Search & Filter",
    libTourSearchBody = "Quickly filter pieces by title, composer, or difficulty level.",
    libTourSongTitle = "Open & Practice",
    libTourSongBody = "Tap any piece to choose Left or Right hand and begin playing.",

    practiceTourMicTitle = "Live Microphone",
    practiceTourMicBody = "Turn on the mic so the trainer listens to your acoustic piano in real time.",
    practiceTourPreviewTitle = "Hear Reference",
    practiceTourPreviewBody = "Play the piece with the built-in synth first to hear the timing and melody.",
    practiceTourDemoTitle = "Touch Demo Mode",
    practiceTourDemoBody = "Tap keys on screen or use a computer keyboard to practice without a mic.",
    practiceTourToolsTitle = "Tools & Calibration",
    practiceTourToolsBody = "Adjust key width, tempo, labels, or calibrate room noise sensitivity here."
)

val DutchStrings = AppStrings(
    language = AppLanguage.NL,
    appTitle = "Piano Coach",
    appSubtitle = "Interactieve pianotrainer via microfoon",
    repertoireLabel = "Repertoire",
    searchHint = "Zoek op titel of componist…",
    filterAll = "Alles",
    difficultyBeginner = "Beginner",
    difficultyIntermediate = "Gemiddeld",
    difficultyAdvanced = "Gevorderd",
    addSong = "Toevoegen",
    editSong = "Stuk bewerken",
    deleteSong = "Verwijderen",
    importJson = "JSON importeren",
    exportJson = "JSON exporteren",
    importMidi = "MIDI importeren",
    importMidiFromFile = "MIDI-bestand importeren (.mid)",
    stepsCount = { "$it stappen" },
    durationSeconds = { "${it}s" },
    durationMinutes = { m, s -> "${m}m ${s}s" },
    emptyLibraryTitle = "Geen overeenkomende stukken",
    emptyLibrarySubtitle = "Pas je zoekopdracht aan of voeg zelf een stuk toe",
    languageLabel = "Taal",
    toggleTheme = "Thema wisselen",

    back = "Terug",
    favorite = "Favoriet",
    modeLearn = "Leren",
    modeFreeplay = "Vrij spelen",
    bestScoreLabel = "Beste score",
    leftHand = "Linkerhand",
    rightHand = "Rechterhand",
    handActive = "Aan",
    handOff = "Uit",
    handUnavailable = "N.v.t.",
    continueToPlay = "Doorgaan",

    songTitleLabel = "Titel van het stuk",
    songComposerLabel = "Componist / Artiest",
    songDifficultyLabel = "Niveau",
    songBpmLabel = "Tempo (BPM)",
    notesSequenceLabel = "Noten (bijv. C4 D4 [L:C3|R:E4,G4])",
    validStepsCount = { "Geldige stappen: $it" },
    invalidTokensPrefix = { "Ongeldige noten: $it" },
    miniPianoTitle = "Of tik op de toetsen hieronder:",
    chordBuilderMode = "Akkoordmodus",
    chooseChordNotes = "Kies akkoordnoten…",
    commitChord = "Akkoord toevoegen",
    backspaceNote = "Ongedaan maken",
    clearNotes = "Wissen",
    saveSong = "Opslaan",
    cancel = "Annuleren",
    jsonDialogTitle = "JSON importeren & exporteren",
    importFromFile = "Bestand openen",
    exportToFile = "Bestand opslaan",
    pasteJsonLabel = "Of plak JSON-tekst:",
    importTextAction = "Importeren",
    copyJsonAction = "JSON kopiëren",
    copiedToClipboard = "Gekopieerd naar klembord",
    importedSongsCount = { "$it stukken geïmporteerd" },
    importedMidiSuccess = { title, steps -> "\"$title\" geïmporteerd ($steps stappen)" },
    importedMidiError = "Kan MIDI-bestand niet lezen; kies een geldig .mid-bestand",
    songSavedMsg = { "\"$it\" opgeslagen" },
    songDeletedMsg = { "\"$it\" verwijderd" },
    unknownComposerLabel = "Onbekend",
    customComposerLabel = "Eigen stuk",
    midiImportComposerLabel = "MIDI-import",

    micOn = "Microfoon aan",
    micOff = "Microfoon aanzetten",
    previewMode = "Voorbeeld",
    demoMode = "Demo",
    showLabels = "Labels tonen",
    hideLabels = "Labels verbergen",
    prevNote = "Vorige",
    skipNote = "Overslaan",
    restartSong = "Opnieuw",
    keyAlignment = "Toetsbreedte",
    tempoLabel = "Tempo",
    orientationToggle = "Liggend scherm",
    audioSettings = "Audio-instellingen",
    moreTools = "Opties",
    micUnavailableTitle = "Microfoon niet beschikbaar",
    micUnavailableBody = "Geef microfoontoegang of schakel Demomodus in om op het scherm te spelen.",
    micErrorInitFailed = "Kan de microfoon op dit apparaat niet initialiseren.",
    micErrorNotFound = "Geen beschikbare microfoon gevonden.",
    micErrorStartFailed = "Kan microfoonopname niet starten.",
    enableDemoNow = "Demomodus starten",
    grantPermission = "Toegang geven",
    scrubStep = { cur, total -> "Stap $cur / $total" },
    scrollKeyboardLeft = "Toetsenbord naar links schuiven",
    scrollKeyboardRight = "Toetsenbord naar rechts schuiven",

    feedbackMatched = { "Goed · $it" },
    feedbackMismatch = { heard, req -> "Gehoord $heard · Nodig $req" },
    feedbackPreviewPlaying = "Voorbeeldmelodie speelt…",
    feedbackPreviewDone = "Voorbeeld klaar — jouw beurt",
    feedbackDemoEnabled = "Demomodus actief",
    feedbackJumpedTo = { cur, total -> "Stap $cur / $total" },
    feedbackListeningHint = "Speel de verlichte noot",

    vuMeterLabel = "Ingangsniveau (VU)",
    noiseGateLabel = "Ruisdrempel",
    confidenceLabel = "Toonzui­verheid",
    centsToleranceLabel = "Stemmingstolerantie (Cents)",
    calibrateRoom = "Kamer automatisch kalibreren",
    calibratingRoom = "Omgevingsgeluid meten…",
    calibrateNeedMic = "Zet eerst de microfoon aan om te kalibreren",
    calibrateDone = { "Ruisdrempel ingesteld op $it dB" },

    summaryTitle = "Stuk voltooid!",
    summaryAccuracy = "Nauwkeurigheid",
    summaryTime = "Tijd",
    summaryMistakes = "Fouten",
    replaySong = "Opnieuw spelen",
    backToLibrary = "Bibliotheek",

    onboardingTitle = "Kies je taal",
    onboardingSubtitle = "Je kunt dit later altijd bovenaan de bibliotheek wijzigen",
    onboardingContinue = "Doorgaan",
    replayTour = "Rondleiding opnieuw tonen",
    tourNext = "Volgende",
    tourDone = "Begrepen",
    tourSkip = "Overslaan",
    tourTapHint = "Tik op de gemarkeerde knop of op Volgende",
    tourStepCounter = { cur, total -> "$cur / $total" },

    libTourImportTitle = "Stukken importeren",
    libTourImportBody = "Importeer direct kant-en-klare MIDI-bestanden (.mid) of JSON-collecties.",
    libTourAddTitle = "Eigen stuk maken",
    libTourAddBody = "Typ noten of tik op het miniklavier om zelf een oefening samen te stellen.",
    libTourSearchTitle = "Zoeken en filteren",
    libTourSearchBody = "Filter snel op titel, componist of niveau (Beginner, Gemiddeld, Gevorderd).",
    libTourSongTitle = "Begin met oefenen",
    libTourSongBody = "Tik op een stuk om linker- of rechterhand te kiezen en direct te starten.",

    practiceTourMicTitle = "Live microfoon",
    practiceTourMicBody = "Zet de microfoon aan zodat de app je echte piano noot voor noot herkent.",
    practiceTourPreviewTitle = "Voorbeeld beluisteren",
    practiceTourPreviewBody = "Beluister eerst de melodie en het tempo voordat je zelf gaat spelen.",
    practiceTourDemoTitle = "Demomodus op scherm",
    practiceTourDemoBody = "Oefen door op het scherm te tikken of met een toetsenbord zonder microfoon.",
    practiceTourToolsTitle = "Instellingen & kalibratie",
    practiceTourToolsBody = "Pas hier de toetsbreedte, het tempo, labels en de ruimteruisdrempel aan."
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.AR -> ArabicStrings
    AppLanguage.EN -> EnglishStrings
    AppLanguage.NL -> DutchStrings
}

val LocalStrings = staticCompositionLocalOf { ArabicStrings }
