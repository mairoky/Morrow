package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.IdentityAchieverAccent
import com.example.ui.theme.IdentityAchieverAccentDark
import com.example.ui.theme.IdentityActiveAccent
import com.example.ui.theme.IdentityActiveAccentDark
import com.example.ui.theme.IdentityLearnerAccent
import com.example.ui.theme.IdentityLearnerAccentDark
import com.example.ui.theme.IdentityMindfulAccent
import com.example.ui.theme.IdentityMindfulAccentDark
import java.util.Calendar
import java.util.Locale

enum class MorningIdentity(
    val displayName: String,
    val subtitle: String,
    val description: String,
    val accentColor: Color,
    val darkAccentColor: Color,
    val recommendedMissions: List<MissionType>,
    val defaultComboId: String,
    val starterRoutine: List<Pair<String, Int>>
) {
    MINDFUL(
        displayName = "Steady & Grounded",
        subtitle = "Breathing & Focus",
        description = "Start without rushing using paced breathing and a quick daily priority.",
        accentColor = IdentityMindfulAccent,
        darkAccentColor = IdentityMindfulAccentDark,
        recommendedMissions = listOf(MissionType.GUIDED_BREATHING, MissionType.DAILY_INTENTION, MissionType.COLOR_MATCH),
        defaultComboId = "serene_start",
        starterRoutine = listOf(
            "Drink a glass of water" to 2,
            "Open the curtains for daylight" to 2,
            "Write down today's top priority" to 3,
            "Spend 5 minutes away from feeds" to 5
        )
    ),
    ACTIVE(
        displayName = "Up & Moving",
        subtitle = "Steps & Energy",
        description = "Get your feet on the floor right away with movement and quick reflexes.",
        accentColor = IdentityActiveAccent,
        darkAccentColor = IdentityActiveAccentDark,
        recommendedMissions = listOf(MissionType.STEP_WALK, MissionType.SHAKE_WAKE, MissionType.REACTION_TAP),
        defaultComboId = "energized_rise",
        starterRoutine = listOf(
            "Drink a full glass of cold water" to 2,
            "Walk around the room & open curtains" to 3,
            "5-minute stretch or mobility warm-up" to 5,
            "Lay out workout clothes or shoes" to 3
        )
    ),
    LEARNER(
        displayName = "Curious Mind",
        subtitle = "Words & Trivia",
        description = "Wake up your brain with a fresh word, quick trivia, or a short word puzzle.",
        accentColor = IdentityLearnerAccent,
        darkAccentColor = IdentityLearnerAccentDark,
        recommendedMissions = listOf(MissionType.VOCAB_CHALLENGE, MissionType.KNOWLEDGE_QUIZ, MissionType.WORD_SCRAMBLE),
        defaultComboId = "scholar_spark",
        starterRoutine = listOf(
            "Read 5 pages of a book or article" to 10,
            "Make coffee or tea" to 5,
            "Review notes or flashcards" to 5,
            "Jot down one topic to explore today" to 2
        )
    ),
    ACHIEVER(
        displayName = "Sharp Start",
        subtitle = "Math & Priorities",
        description = "Snap out of grogginess fast with mental math and lock in your main task.",
        accentColor = IdentityAchieverAccent,
        darkAccentColor = IdentityAchieverAccentDark,
        recommendedMissions = listOf(MissionType.MATH_SOLVE, MissionType.MEMORY_SEQUENCE, MissionType.DAILY_INTENTION),
        defaultComboId = "productive_morning",
        starterRoutine = listOf(
            "Make the bed" to 2,
            "Pick today's #1 task" to 3,
            "Fill water bottle & clear desk" to 3,
            "Start first 15-minute focus block" to 15
        )
    );

    companion object {
        fun fromName(name: String): MorningIdentity =
            entries.firstOrNull { it.name == name } ?: MINDFUL
    }
}

enum class MissionCategory(
    val displayName: String,
    val tagline: String
) {
    BRAIN_ACTIVATION("Brain", "Quick math, memory, and word puzzles"),
    GET_OUT_OF_BED("Movement", "Shake, walk, scan a QR code, or match a room photo"),
    MINDFULNESS("Focus", "Paced breathing and setting a daily goal"),
    LEARNING("Learning", "Vocabulary and general-knowledge trivia"),
    FUN_CREATIVITY("Reflex & Color", "Fast visual matching and tap timing");

    companion object {
        fun fromName(name: String): MissionCategory =
            entries.firstOrNull { it.name == name } ?: BRAIN_ACTIVATION
    }
}

enum class MissionDifficulty(
    val displayName: String,
    val baseXp: Int,
    val summary: String
) {
    EASY("Easy", 35, "Quick and straightforward"),
    MEDIUM("Standard", 55, "A solid challenge to wake you up"),
    HARD("Tough", 80, "Built for heavy sleepers");

    companion object {
        fun fromName(name: String): MissionDifficulty =
            entries.firstOrNull { it.name == name } ?: EASY
    }
}

enum class MissionType(
    val title: String,
    val shortDescription: String,
    val category: MissionCategory,
    val estimatedSeconds: Int
) {
    MATH_SOLVE(
        title = "Mental Math",
        shortDescription = "Solve quick arithmetic problems to turn off the alarm.",
        category = MissionCategory.BRAIN_ACTIVATION,
        estimatedSeconds = 30
    ),
    MEMORY_SEQUENCE(
        title = "Memory Grid",
        shortDescription = "Watch the tiles light up and repeat the pattern.",
        category = MissionCategory.BRAIN_ACTIVATION,
        estimatedSeconds = 35
    ),
    WORD_SCRAMBLE(
        title = "Word Scramble",
        shortDescription = "Unscramble everyday words using a short hint.",
        category = MissionCategory.BRAIN_ACTIVATION,
        estimatedSeconds = 35
    ),
    SHAKE_WAKE(
        title = "Shake to Wake",
        shortDescription = "Shake your phone steadily until the ring fills up.",
        category = MissionCategory.GET_OUT_OF_BED,
        estimatedSeconds = 20
    ),
    STEP_WALK(
        title = "Step Counter",
        shortDescription = "Get out of bed and walk a set number of steps.",
        category = MissionCategory.GET_OUT_OF_BED,
        estimatedSeconds = 40
    ),
    QR_SCAN(
        title = "QR & Barcode Scan",
        shortDescription = "Walk to another room and scan your saved QR code or barcode.",
        category = MissionCategory.GET_OUT_OF_BED,
        estimatedSeconds = 35
    ),
    PHOTO_MATCH(
        title = "Photo Spot Match",
        shortDescription = "Stand at your saved spot and take a matching morning photo.",
        category = MissionCategory.GET_OUT_OF_BED,
        estimatedSeconds = 40
    ),
    GUIDED_BREATHING(
        title = "Paced Breathing",
        shortDescription = "Complete timed 4-2-4 breathing rounds before dismissing.",
        category = MissionCategory.MINDFULNESS,
        estimatedSeconds = 30
    ),
    DAILY_INTENTION(
        title = "Daily Priority",
        shortDescription = "Write down one thing you want to finish today.",
        category = MissionCategory.MINDFULNESS,
        estimatedSeconds = 25
    ),
    VOCAB_CHALLENGE(
        title = "Vocabulary",
        shortDescription = "Pick the right definition for each featured word.",
        category = MissionCategory.LEARNING,
        estimatedSeconds = 35
    ),
    KNOWLEDGE_QUIZ(
        title = "Quick Trivia",
        shortDescription = "Answer science, history, geography, and everyday trivia.",
        category = MissionCategory.LEARNING,
        estimatedSeconds = 35
    ),
    COLOR_MATCH(
        title = "Color Match",
        shortDescription = "Tap the color swatch that matches the written word.",
        category = MissionCategory.FUN_CREATIVITY,
        estimatedSeconds = 25
    ),
    REACTION_TAP(
        title = "Quick Reflex",
        shortDescription = "Wait for the target to light up, then tap right away.",
        category = MissionCategory.FUN_CREATIVITY,
        estimatedSeconds = 25
    );

    companion object {
        fun fromName(name: String): MissionType =
            entries.firstOrNull { it.name == name } ?: GUIDED_BREATHING
    }
}

data class MissionCombo(
    val id: String,
    val title: String,
    val subtitle: String,
    val steps: List<MissionType>,
    val bonusXp: Int,
    val recommendedIdentity: MorningIdentity
)

object MissionCombos {
    val all: List<MissionCombo> = listOf(
        MissionCombo(
            id = "productive_morning",
            title = "Focus Launch",
            subtitle = "Solve math, walk a few steps, and set today's priority.",
            steps = listOf(MissionType.MATH_SOLVE, MissionType.STEP_WALK, MissionType.DAILY_INTENTION),
            bonusXp = 100,
            recommendedIdentity = MorningIdentity.ACHIEVER
        ),
        MissionCombo(
            id = "serene_start",
            title = "Easy Start",
            subtitle = "Take a few paced breaths, then pick one goal for the day.",
            steps = listOf(MissionType.GUIDED_BREATHING, MissionType.DAILY_INTENTION),
            bonusXp = 80,
            recommendedIdentity = MorningIdentity.MINDFUL
        ),
        MissionCombo(
            id = "scholar_spark",
            title = "Brain Warm-Up",
            subtitle = "Match a new word and answer a quick trivia question.",
            steps = listOf(MissionType.VOCAB_CHALLENGE, MissionType.KNOWLEDGE_QUIZ),
            bonusXp = 90,
            recommendedIdentity = MorningIdentity.LEARNER
        ),
        MissionCombo(
            id = "energized_rise",
            title = "Out of Bed Fast",
            subtitle = "Shake awake, then test your reaction speed.",
            steps = listOf(MissionType.SHAKE_WAKE, MissionType.REACTION_TAP),
            bonusXp = 85,
            recommendedIdentity = MorningIdentity.ACTIVE
        ),
        MissionCombo(
            id = "room_escape",
            title = "Leave the Bedroom",
            subtitle = "Scan your hallway or bathroom code, then lock in today's priority.",
            steps = listOf(MissionType.QR_SCAN, MissionType.DAILY_INTENTION),
            bonusXp = 95,
            recommendedIdentity = MorningIdentity.ACTIVE
        )
    )

    fun findById(id: String?): MissionCombo? = all.firstOrNull { it.id == id }
}

enum class WakeAudioMode(
    val displayName: String,
    val description: String
) {
    DIGITAL_BEEP("Digital Beep", "Crisp double-pulse digital bedside alarm tone"),
    MORNING_CHIME("Sunrise Chime", "Warm melodic chimes that ease you awake"),
    GENTLE_FADE("Gentle Fade", "Soft harmonic tones building gradually over 25s"),
    ENERGIZE("Pulse Wake", "Bright rhythmic synth pulses for heavy sleepers");

    companion object {
        fun fromName(name: String): WakeAudioMode =
            entries.firstOrNull { it.name == name } ?: DIGITAL_BEEP
    }
}

fun formatRelativeAlarmDay(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val targetCal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
    val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
    val dayDiff = if (sameYear) {
        targetCal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)
    } else {
        val startOfNow = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfTarget = (targetCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        ((startOfTarget.timeInMillis - startOfNow.timeInMillis) / 86_400_000L).toInt()
    }
    return when (dayDiff) {
        0 -> "Today"
        1 -> "Tomorrow"
        else -> targetCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault()) ?: "Upcoming"
    }
}

object WeekDayMask {
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6

    const val WEEKDAYS = MON or TUE or WED or THU or FRI
    const val WEEKENDS = SAT or SUN
    const val EVERY_DAY = WEEKDAYS or WEEKENDS

    val orderedDays: List<Pair<Int, String>> = listOf(
        MON to "M",
        TUE to "T",
        WED to "W",
        THU to "T",
        FRI to "F",
        SAT to "S",
        SUN to "S"
    )

    val fullNames: List<Pair<Int, String>> = listOf(
        MON to "Mon",
        TUE to "Tue",
        WED to "Wed",
        THU to "Thu",
        FRI to "Fri",
        SAT to "Sat",
        SUN to "Sun"
    )

    fun isDaySelected(mask: Int, dayBit: Int): Boolean = (mask and dayBit) != 0

    fun toggleDay(mask: Int, dayBit: Int): Int = mask xor dayBit

    fun calendarDayToBit(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> MON
        Calendar.TUESDAY -> TUE
        Calendar.WEDNESDAY -> WED
        Calendar.THURSDAY -> THU
        Calendar.FRIDAY -> FRI
        Calendar.SATURDAY -> SAT
        Calendar.SUNDAY -> SUN
        else -> MON
    }

    fun formatSummary(mask: Int): String = when (mask) {
        0 -> "One-time"
        EVERY_DAY -> "Every day"
        WEEKDAYS -> "Weekdays"
        WEEKENDS -> "Weekends"
        else -> fullNames.filter { isDaySelected(mask, it.first) }.joinToString(", ") { it.second }
    }
}

fun formatTime12Hour(hour: Int, minute: Int): Pair<String, String> {
    val amPm = if (hour < 12) "AM" else "PM"
    val hour12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%d:%02d", hour12, minute) to amPm
}
