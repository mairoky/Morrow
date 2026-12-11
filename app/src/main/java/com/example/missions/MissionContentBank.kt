package com.example.missions

import androidx.compose.ui.graphics.Color
import com.example.model.MissionDifficulty
import com.example.ui.theme.ColorMatchAmber
import com.example.ui.theme.ColorMatchCharcoal
import com.example.ui.theme.ColorMatchCobalt
import com.example.ui.theme.ColorMatchCrimson
import com.example.ui.theme.ColorMatchEmerald
import com.example.ui.theme.ColorMatchViolet
import kotlin.random.Random

data class MathPrompt(
    val expression: String,
    val answer: Int,
    val choices: List<Int>
)

data class VocabPrompt(
    val word: String,
    val partOfSpeech: String,
    val correctDefinition: String,
    val distractors: List<String>
)

data class QuizPrompt(
    val question: String,
    val correctAnswer: String,
    val options: List<String>,
    val note: String
)

data class HueOption(
    val name: String,
    val color: Color
)

object MissionContentBank {

    fun generateMathPrompts(difficulty: MissionDifficulty): List<MathPrompt> {
        val count = when (difficulty) {
            MissionDifficulty.EASY -> 3
            MissionDifficulty.MEDIUM -> 4
            MissionDifficulty.HARD -> 5
        }
        return List(count) {
            val (expr, ans) = when (difficulty) {
                MissionDifficulty.EASY -> {
                    val a = Random.nextInt(6, 22)
                    val b = Random.nextInt(3, 15)
                    if (Random.nextBoolean()) "$a + $b" to (a + b)
                    else {
                        val hi = maxOf(a, b) + 4
                        val lo = minOf(a, b)
                        "$hi − $lo" to (hi - lo)
                    }
                }
                MissionDifficulty.MEDIUM -> {
                    when (Random.nextInt(3)) {
                        0 -> {
                            val a = Random.nextInt(18, 54)
                            val b = Random.nextInt(12, 38)
                            "$a + $b" to (a + b)
                        }
                        1 -> {
                            val a = Random.nextInt(4, 12)
                            val b = Random.nextInt(3, 9)
                            "$a × $b" to (a * b)
                        }
                        else -> {
                            val a = Random.nextInt(35, 75)
                            val b = Random.nextInt(12, 34)
                            "$a − $b" to (a - b)
                        }
                    }
                }
                MissionDifficulty.HARD -> {
                    val a = Random.nextInt(6, 14)
                    val b = Random.nextInt(4, 11)
                    val c = Random.nextInt(5, 25)
                    if (Random.nextBoolean()) "($a × $b) + $c" to (a * b + c)
                    else "($a × $b) − $c" to (a * b - c)
                }
            }
            val wrongs = mutableSetOf<Int>()
            while (wrongs.size < 3) {
                val delta = listOf(-10, -6, -4, -3, -2, -1, 1, 2, 3, 4, 6, 10).random()
                val candidate = ans + delta
                if (candidate != ans && candidate >= 0) wrongs.add(candidate)
            }
            MathPrompt(expr, ans, (wrongs + ans).shuffled())
        }
    }

    val easyWords: List<Pair<String, String>> = listOf(
        "BREW" to "Steep hot coffee or tea",
        "TOAST" to "Crisp browned bread for breakfast",
        "RAIN" to "Drops falling from gray clouds",
        "WIND" to "Moving air outside your window",
        "BOOK" to "Bound pages to read",
        "DESK" to "Table where you work or study",
        "LAMP" to "Fixture that lights up a room",
        "SALT" to "Mineral crystal used in cooking",
        "MINT" to "Cool green herb in tea or gum",
        "PEAK" to "Highest point of a mountain",
        "WAVE" to "Rolling crest on the ocean",
        "TIDE" to "Daily rise and fall of the sea",
        "PINE" to "Evergreen tree with needles",
        "IRON" to "Strong metal or clothes presser",
        "GOLD" to "Precious yellow metal",
        "SAND" to "Fine grains along a beach",
        "BOAT" to "Small vessel on the water",
        "ROAD" to "Paved path for cars and bikes",
        "PARK" to "Green open space in a town",
        "CLOCK" to "Device that tracks the hours",
        "NOTES" to "Short written reminders",
        "TRAIN" to "Rail cars carrying passengers",
        "APPLE" to "Crisp red or green orchard fruit",
        "CLOUD" to "White floating puff in the sky"
    )

    val mediumWords: List<Pair<String, String>> = listOf(
        "COMPASS" to "Magnetic tool that points north",
        "LANTERN" to "Portable enclosed light",
        "HARBOR" to "Sheltered port for ships",
        "KITCHEN" to "Room where meals are cooked",
        "JOURNEY" to "Long trip from one place to another",
        "WEATHER" to "Rain, sun, wind, or snow outside",
        "ORCHARD" to "Field planted with fruit trees",
        "LIBRARY" to "Quiet building filled with books",
        "POCKET" to "Small pouch sewn into clothing",
        "BRIDGE" to "Structure spanning a river or road",
        "MARKET" to "Busy place to buy fresh produce",
        "TICKET" to "Pass for a concert or train ride",
        "GARDEN" to "Plot for growing flowers or herbs",
        "WINDOW" to "Glass opening in a wall",
        "JOURNAL" to "Notebook for daily entries",
        "BICYCLE" to "Two-wheeled pedal ride",
        "CANYON" to "Deep valley carved by a river",
        "PLANET" to "Large world orbiting a star",
        "GUITAR" to "Six-string musical instrument",
        "CAPTAIN" to "Person in command of a ship",
        "BLANKET" to "Warm woven cover on a bed",
        "FEATHER" to "Light plume from a bird",
        "VALLEY" to "Low stretch of land between hills",
        "CABINET" to "Cupboard with shelves or drawers"
    )

    val hardWords: List<Pair<String, String>> = listOf(
        "CALENDAR" to "Chart showing days, weeks, and months",
        "UMBRELLA" to "Folding canopy held in the rain",
        "ELEVATOR" to "Lift carrying people between floors",
        "BACKPACK" to "Bag worn over both shoulders",
        "KEYBOARD" to "Row of keys for typing or music",
        "NOTEBOOK" to "Pad of lined sheets bound together",
        "PASSPORT" to "Official booklet for foreign travel",
        "CLOCKWORK" to "Precise mechanical gear system",
        "MOUNTAIN" to "Towering peak rising above the land",
        "HEADPHONES" to "Audio gear worn over the ears",
        "ESPRESSO" to "Strong concentrated coffee shot",
        "FESTIVAL" to "Public celebration with food and music",
        "LIGHTHOUSE" to "Coastal tower guiding ships at night",
        "DISCOVERY" to "Finding something new for the first time",
        "ARCHITECT" to "Person who designs buildings",
        "WATERFALL" to "River plunging over a steep cliff",
        "TELESCOPE" to "Instrument for viewing distant stars",
        "WORKSHOP" to "Space for building and repairing things",
        "BLUEPRINT" to "Detailed technical plan for a project",
        "AVALANCHE" to "Sudden rush of snow down a slope",
        "SYMPHONY" to "Long musical work for full orchestra",
        "PENINSULA" to "Land surrounded by water on three sides",
        "LABYRINTH" to "Complex network of winding paths",
        "PENDULUM" to "Hanging weight swinging back and forth"
    )

    fun pickWordScrambles(difficulty: MissionDifficulty): List<Pair<String, String>> {
        val pool = when (difficulty) {
            MissionDifficulty.EASY -> easyWords
            MissionDifficulty.MEDIUM -> mediumWords
            MissionDifficulty.HARD -> hardWords
        }
        val count = if (difficulty == MissionDifficulty.HARD) 3 else 2
        return pool.shuffled().take(count)
    }

    fun scrambleWord(word: String): String {
        val chars = word.toCharArray().toMutableList()
        repeat(10) {
            chars.shuffle()
            val candidate = chars.joinToString("")
            if (candidate != word) return candidate
        }
        return word.reversed()
    }

    val vocabBank: List<VocabPrompt> = listOf(
        VocabPrompt(
            word = "Pragmatic",
            partOfSpeech = "adjective",
            correctDefinition = "Focused on practical results rather than abstract theory",
            distractors = listOf(
                "Easily startled by sudden sounds",
                "Decorated with bright gold leaf",
                "Relating to ancient ocean tides"
            )
        ),
        VocabPrompt(
            word = "Candid",
            partOfSpeech = "adjective",
            correctDefinition = "Truthful, direct, and open in speech",
            distractors = listOf(
                "Sweetened with melted sugar",
                "Hidden behind a heavy curtain",
                "Moving slowly through traffic"
            )
        ),
        VocabPrompt(
            word = "Tenacious",
            partOfSpeech = "adjective",
            correctDefinition = "Determined and unwilling to give up easily",
            distractors = listOf(
                "Fragile like thin glass",
                "Temporary and quickly forgotten",
                "Measured in ten-year periods"
            )
        ),
        VocabPrompt(
            word = "Concise",
            partOfSpeech = "adjective",
            correctDefinition = "Giving clear information in just a few words",
            distractors = listOf(
                "Cut into uneven circular slices",
                "Repeated loudly across a hall",
                "Written in an ancient alphabet"
            )
        ),
        VocabPrompt(
            word = "Catalyst",
            partOfSpeech = "noun",
            correctDefinition = "Something that sparks or speeds up a major change",
            distractors = listOf(
                "A printed index at the back of a book",
                "A small stone bridge over a creek",
                "A tool used to tune wooden violins"
            )
        ),
        VocabPrompt(
            word = "Ephemeral",
            partOfSpeech = "adjective",
            correctDefinition = "Lasting for only a brief period of time",
            distractors = listOf(
                "Carved permanently into granite",
                "Measured in miles per hour",
                "Heavy and difficult to carry"
            )
        ),
        VocabPrompt(
            word = "Dexterous",
            partOfSpeech = "adjective",
            correctDefinition = "Skillful and nimble with the hands or mind",
            distractors = listOf(
                "Stubbornly resistant to advice",
                "Covered in thick winter frost",
                "Located strictly on the left side"
            )
        ),
        VocabPrompt(
            word = "Lucid",
            partOfSpeech = "adjective",
            correctDefinition = "Clear-headed and easy to understand",
            distractors = listOf(
                "Half-asleep and groggy",
                "Obscured by dense mountain fog",
                "Refusing to change a schedule"
            )
        ),
        VocabPrompt(
            word = "Bolster",
            partOfSpeech = "verb",
            correctDefinition = "To strengthen or support something",
            distractors = listOf(
                "To fold paper into tiny squares",
                "To cancel a meeting at the last minute",
                "To boil water past the rim"
            )
        ),
        VocabPrompt(
            word = "Meticulous",
            partOfSpeech = "adjective",
            correctDefinition = "Showing great care and attention to small details",
            distractors = listOf(
                "Made entirely of brushed steel",
                "Completed in a careless rush",
                "Spoken in a booming voice"
            )
        ),
        VocabPrompt(
            word = "Ubiquitous",
            partOfSpeech = "adjective",
            correctDefinition = "Found or seeming to appear everywhere",
            distractors = listOf(
                "Rarely seen outside deep caves",
                "Divided into four equal quarters",
                "Unclear in meaning or tone"
            )
        ),
        VocabPrompt(
            word = "Alacrity",
            partOfSpeech = "noun",
            correctDefinition = "Brisk, eager readiness to act",
            distractors = listOf(
                "Reluctance to get out of bed",
                "Sharp bitterness in dark coffee",
                "A sudden drop in air pressure"
            )
        ),
        VocabPrompt(
            word = "Resilient",
            partOfSpeech = "adjective",
            correctDefinition = "Able to bounce back quickly after difficulty",
            distractors = listOf(
                "Brittle and quick to snap",
                "Silent during nighttime hours",
                "Unable to retain heat"
            )
        ),
        VocabPrompt(
            word = "Astute",
            partOfSpeech = "adjective",
            correctDefinition = "Quick to notice and judge situations accurately",
            distractors = listOf(
                "Slightly tilted off balance",
                "Unfamiliar with local customs",
                "Overly formal in dress"
            )
        ),
        VocabPrompt(
            word = "Frugal",
            partOfSpeech = "adjective",
            correctDefinition = "Careful and economical with money or resources",
            distractors = listOf(
                "Grown on tropical fruit vines",
                "Extravagant and wasteful",
                "Prone to sudden arguments"
            )
        ),
        VocabPrompt(
            word = "Versatile",
            partOfSpeech = "adjective",
            correctDefinition = "Able to adapt to many different tasks or uses",
            distractors = listOf(
                "Written strictly in rhyming lines",
                "Fixed to a single narrow purpose",
                "Tilted vertically against a wall"
            )
        ),
        VocabPrompt(
            word = "Gregarious",
            partOfSpeech = "adjective",
            correctDefinition = "Sociable and fond of being around other people",
            distractors = listOf(
                "Preferring total isolation",
                "Rough and grainy to the touch",
                "Scheduled once every decade"
            )
        ),
        VocabPrompt(
            word = "Tangible",
            partOfSpeech = "adjective",
            correctDefinition = "Real and concrete enough to touch or measure",
            distractors = listOf(
                "Twisted into stubborn knots",
                "Impossible to verify or prove",
                "Tasting sharply of citrus"
            )
        ),
        VocabPrompt(
            word = "Scrutinize",
            partOfSpeech = "verb",
            correctDefinition = "To inspect or examine something very closely",
            distractors = listOf(
                "To skim past without reading",
                "To tighten metal screws by hand",
                "To sketch a rough outline"
            )
        ),
        VocabPrompt(
            word = "Amicable",
            partOfSpeech = "adjective",
            correctDefinition = "Friendly and cooperative without hostility",
            distractors = listOf(
                "Impossible to reach by train",
                "Strongly acidic in flavor",
                "Built to withstand earthquakes"
            )
        ),
        VocabPrompt(
            word = "Novice",
            partOfSpeech = "noun",
            correctDefinition = "Someone new to a skill or activity",
            distractors = listOf(
                "A veteran judge with decades of service",
                "A small bell rung at noon",
                "A rare edition of a map"
            )
        ),
        VocabPrompt(
            word = "Lethargic",
            partOfSpeech = "adjective",
            correctDefinition = "Sluggish and lacking energy or alertness",
            distractors = listOf(
                "Bound in stitched leather",
                "Overflowing with nervous energy",
                "Spoken with sharp precision"
            )
        ),
        VocabPrompt(
            word = "Mitigate",
            partOfSpeech = "verb",
            correctDefinition = "To make something less severe or painful",
            distractors = listOf(
                "To travel south for winter",
                "To double the cost of a repair",
                "To argue aggressively in court"
            )
        ),
        VocabPrompt(
            word = "Vigilant",
            partOfSpeech = "adjective",
            correctDefinition = "Keeping careful watch for possible trouble",
            distractors = listOf(
                "Distracted by daydreaming",
                "Bright purple in color",
                "Overgrown with climbing vines"
            )
        ),
        VocabPrompt(
            word = "Equanimity",
            partOfSpeech = "noun",
            correctDefinition = "Even-tempered composure under pressure",
            distractors = listOf(
                "A sudden burst of loud applause",
                "Equal distance between two towns",
                "A mathematical rounding error"
            )
        ),
        VocabPrompt(
            word = "Plausible",
            partOfSpeech = "adjective",
            correctDefinition = "Reasonable and believable on the surface",
            distractors = listOf(
                "Worthy of a standing ovation",
                "Flexible like soft rubber",
                "Clearly impossible to happen"
            )
        ),
        VocabPrompt(
            word = "Diligent",
            partOfSpeech = "adjective",
            correctDefinition = "Steady, thorough, and hardworking",
            distractors = listOf(
                "Mixed with too much water",
                "Quick to abandon a project",
                "Slightly delayed in arrival"
            )
        ),
        VocabPrompt(
            word = "Fathom",
            partOfSpeech = "verb",
            correctDefinition = "To understand something after careful thought",
            distractors = listOf(
                "To weave wool into thick yarn",
                "To hide footprints in fresh snow",
                "To signal a ship with flags"
            )
        ),
        VocabPrompt(
            word = "Cogent",
            partOfSpeech = "adjective",
            correctDefinition = "Clear, logical, and convincing",
            distractors = listOf(
                "Interlocking like machine gears",
                "Confusing and full of tangents",
                "Stored in a cold basement"
            )
        ),
        VocabPrompt(
            word = "Terse",
            partOfSpeech = "adjective",
            correctDefinition = "Brief and to the point, sometimes abrupt",
            distractors = listOf(
                "Wandering through long stories",
                "Stretched tightly like a rope",
                "Polished to a mirror shine"
            )
        ),
        VocabPrompt(
            word = "Innate",
            partOfSpeech = "adjective",
            correctDefinition = "Natural and present from birth",
            distractors = listOf(
                "Learned strictly in a classroom",
                "Out of date by several years",
                "Stored inside a locked vault"
            )
        ),
        VocabPrompt(
            word = "Brevity",
            partOfSpeech = "noun",
            correctDefinition = "Shortness in duration or use of words",
            distractors = listOf(
                "Courage during a difficult climb",
                "The force pulling objects downward",
                "A lively musical tempo"
            )
        )
    )

    val quizBank: List<QuizPrompt> = listOf(
        QuizPrompt(
            question = "Which hormone rises naturally around waking time to boost alertness?",
            correctAnswer = "Cortisol",
            options = listOf("Cortisol", "Melatonin", "Insulin", "Keratin"),
            note = "Getting bright outdoor light soon after waking reinforces this signal."
        ),
        QuizPrompt(
            question = "About how long does light take to travel from the Sun to Earth?",
            correctAnswer = "8 minutes",
            options = listOf("8 minutes", "8 seconds", "45 minutes", "2 hours"),
            note = "Light covers the 150 million km distance in roughly 8 minutes and 20 seconds."
        ),
        QuizPrompt(
            question = "Which human sense connects directly to memory areas without passing through the thalamus first?",
            correctAnswer = "Smell",
            options = listOf("Smell", "Sight", "Hearing", "Touch"),
            note = "That is why familiar scents like coffee or rain can trigger instant memories."
        ),
        QuizPrompt(
            question = "Roughly what percentage of the human brain is made of water?",
            correctAnswer = "About 75%",
            options = listOf("About 75%", "About 25%", "About 45%", "About 95%"),
            note = "Even mild overnight dehydration can make you feel sluggish."
        ),
        QuizPrompt(
            question = "Which planet rotates so slowly that one day there is longer than its year?",
            correctAnswer = "Venus",
            options = listOf("Venus", "Mars", "Mercury", "Saturn"),
            note = "Venus takes 243 Earth days to spin once, but only 225 days to orbit the Sun."
        ),
        QuizPrompt(
            question = "How long is one typical human sleep cycle?",
            correctAnswer = "90 minutes",
            options = listOf("90 minutes", "30 minutes", "150 minutes", "210 minutes"),
            note = "Most adults go through four to six cycles per night."
        ),
        QuizPrompt(
            question = "Which chemical element has the symbol 'K' on the periodic table?",
            correctAnswer = "Potassium",
            options = listOf("Potassium", "Krypton", "Cobalt", "Phosphorus"),
            note = "The symbol K comes from 'kalium', the Neo-Latin name for potash."
        ),
        QuizPrompt(
            question = "What is the largest desert on Earth by total area?",
            correctAnswer = "Antarctica",
            options = listOf("Antarctica", "Sahara", "Gobi", "Arabian"),
            note = "Deserts are defined by low precipitation, making icy Antarctica the largest."
        ),
        QuizPrompt(
            question = "How many bones are in a typical adult human skeleton?",
            correctAnswer = "206",
            options = listOf("206", "156", "248", "312"),
            note = "Babies are born with around 270 bones, many of which fuse as you grow."
        ),
        QuizPrompt(
            question = "Which country has the longest coastline in the world?",
            correctAnswer = "Canada",
            options = listOf("Canada", "Australia", "Indonesia", "Russia"),
            note = "Canada's coastline stretches over 202,000 km across three oceans."
        ),
        QuizPrompt(
            question = "What gas makes up about 78% of Earth's atmosphere?",
            correctAnswer = "Nitrogen",
            options = listOf("Nitrogen", "Oxygen", "Carbon dioxide", "Argon"),
            note = "Oxygen makes up roughly 21%, while nitrogen accounts for nearly all the rest."
        ),
        QuizPrompt(
            question = "Which organ uses roughly 20% of the body's energy despite being only 2% of its weight?",
            correctAnswer = "Brain",
            options = listOf("Brain", "Heart", "Liver", "Lungs"),
            note = "Your brain stays metabolically active even while you sleep."
        ),
        QuizPrompt(
            question = "In standard musical notation, how many lines make up a staff?",
            correctAnswer = "5",
            options = listOf("5", "4", "6", "8"),
            note = "Notes sit on those 5 horizontal lines and the 4 spaces between them."
        ),
        QuizPrompt(
            question = "Which ocean is the deepest on Earth?",
            correctAnswer = "Pacific Ocean",
            options = listOf("Pacific Ocean", "Atlantic Ocean", "Indian Ocean", "Southern Ocean"),
            note = "The Mariana Trench in the Pacific drops nearly 11 kilometers below sea level."
        ),
        QuizPrompt(
            question = "At what temperature are Celsius and Fahrenheit exactly equal?",
            correctAnswer = "-40 degrees",
            options = listOf("-40 degrees", "0 degrees", "-18 degrees", "32 degrees"),
            note = "Both scales cross at -40 before diverging in either direction."
        ),
        QuizPrompt(
            question = "Which metal is liquid at standard room temperature?",
            correctAnswer = "Mercury",
            options = listOf("Mercury", "Aluminum", "Zinc", "Nickel"),
            note = "Mercury melts at -38.8°C, which is why it was long used in thermometers."
        ),
        QuizPrompt(
            question = "How many time zones does Russia span?",
            correctAnswer = "11",
            options = listOf("11", "6", "8", "14"),
            note = "When it is morning in Moscow, evening is already underway in Vladivostok."
        ),
        QuizPrompt(
            question = "Which vitamin does human skin produce when exposed to sunlight?",
            correctAnswer = "Vitamin D",
            options = listOf("Vitamin D", "Vitamin C", "Vitamin B12", "Vitamin K"),
            note = "UVB rays trigger vitamin D synthesis in the skin."
        ),
        QuizPrompt(
            question = "What is the hardest naturally occurring mineral on the Mohs scale?",
            correctAnswer = "Diamond",
            options = listOf("Diamond", "Quartz", "Topaz", "Corundum"),
            note = "Diamond scores a 10 on the Mohs hardness scale."
        ),
        QuizPrompt(
            question = "Which blood cells carry oxygen from the lungs to the rest of the body?",
            correctAnswer = "Red blood cells",
            options = listOf("Red blood cells", "White blood cells", "Platelets", "Plasma cells"),
            note = "Hemoglobin inside red blood cells binds oxygen and gives blood its red color."
        ),
        QuizPrompt(
            question = "What is the capital city of Australia?",
            correctAnswer = "Canberra",
            options = listOf("Canberra", "Sydney", "Melbourne", "Brisbane"),
            note = "Canberra was purpose-built in 1913 as a compromise between Sydney and Melbourne."
        ),
        QuizPrompt(
            question = "Which animal has three hearts and blue blood?",
            correctAnswer = "Octopus",
            options = listOf("Octopus", "Dolphin", "Sea turtle", "Manta ray"),
            note = "Copper-based hemocyanin makes octopus blood blue and works well in cold water."
        ),
        QuizPrompt(
            question = "Roughly how fast does sound travel through dry air at room temperature?",
            correctAnswer = "343 meters per second",
            options = listOf("343 meters per second", "120 meters per second", "1,500 meters per second", "3,000 meters per second"),
            note = "That works out to roughly 1 kilometer every 3 seconds—handy for timing thunder."
        ),
        QuizPrompt(
            question = "Which planet in our solar system has the most known moons?",
            correctAnswer = "Saturn",
            options = listOf("Saturn", "Jupiter", "Uranus", "Neptune"),
            note = "Saturn leads the solar system with well over 140 confirmed moons."
        ),
        QuizPrompt(
            question = "What part of a plant performs most photosynthesis?",
            correctAnswer = "Leaves",
            options = listOf("Leaves", "Roots", "Bark", "Seeds"),
            note = "Chlorophyll inside leaf cells absorbs sunlight to turn CO2 and water into sugar."
        ),
        QuizPrompt(
            question = "How many degrees are in the interior angles of any triangle?",
            correctAnswer = "180 degrees",
            options = listOf("180 degrees", "90 degrees", "270 degrees", "360 degrees"),
            note = "On a flat plane, every triangle's three angles always sum to 180°."
        ),
        QuizPrompt(
            question = "Which instrument measures atmospheric air pressure?",
            correctAnswer = "Barometer",
            options = listOf("Barometer", "Anemometer", "Hygrometer", "Seismograph"),
            note = "A dropping barometer often signals an approaching storm front."
        ),
        QuizPrompt(
            question = "Which river flows through Cairo, Egypt?",
            correctAnswer = "Nile",
            options = listOf("Nile", "Tigris", "Danube", "Zambezi"),
            note = "The Nile runs north for over 6,600 km into the Mediterranean Sea."
        )
    )

    val hueOptions: List<HueOption> = listOf(
        HueOption("Crimson", ColorMatchCrimson),
        HueOption("Cobalt", ColorMatchCobalt),
        HueOption("Amber", ColorMatchAmber),
        HueOption("Emerald", ColorMatchEmerald),
        HueOption("Violet", ColorMatchViolet),
        HueOption("Charcoal", ColorMatchCharcoal)
    )

    val intentionSuggestions: List<String> = listOf(
        "Finish my biggest task before lunch",
        "Stay off social feeds for the first hour",
        "Get outside for a 20-minute walk",
        "Clear my inbox before noon",
        "Drink water and take real breaks today"
    )

    fun pickVocabPrompts(difficulty: MissionDifficulty): List<VocabPrompt> {
        val count = when (difficulty) {
            MissionDifficulty.EASY -> 2
            MissionDifficulty.MEDIUM -> 3
            MissionDifficulty.HARD -> 4
        }
        return vocabBank.shuffled().take(count)
    }

    fun pickQuizPrompts(difficulty: MissionDifficulty): List<QuizPrompt> {
        val count = when (difficulty) {
            MissionDifficulty.EASY -> 2
            MissionDifficulty.MEDIUM -> 3
            MissionDifficulty.HARD -> 4
        }
        return quizBank.shuffled().take(count)
    }
}
