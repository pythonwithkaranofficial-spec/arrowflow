package com.example.util

data class MotivationContent(
    val threeWordMotto: String,
    val inspirationalSubtext: String
)

object MotivationalEngine {

    private val ACTION_VERBS = listOf(
        "UNSTOPPABLE", "FEARLESS", "PEAK", "SUPREME", "BRILLIANT",
        "DYNAMIC", "FLAWLESS", "ULTIMATE", "RELENTLESS", "MASTERFUL",
        "DOMINANT", "PRECISION", "SHARP", "ELEVATED", "POWERFUL",
        "INVICTUS", "LIMITLESS", "TACTICAL", "STRATEGIC", "VICTORIOUS"
    )

    private val ATTRIBUTES = listOf(
        "MIND", "LOGIC", "FOCUS", "BRAIN", "VISION",
        "INTELLECT", "FLOW", "DRIVE", "FORCE", "REASONING",
        "SPEED", "CLARITY", "AGILITY", "TACTICS", "ENERGY",
        "SPIRIT", "GENIUS", "REFLEXES", "MASTERY", "INSIGHT"
    )

    private val NOUNS = listOf(
        "POWER", "GENIUS", "MASTERY", "SURGE", "CONQUEST",
        "TRIUMPH", "DOMINANCE", "LEADERSHIP", "WARRIOR", "CHAMPION",
        "VICTORY", "PRECISION", "EXCELLENCE", "EFFICIENCY", "MOMENTUM",
        "IMPACT", "BREAKTHROUGH", "SUPERIORITY", "INNOVATION", "ACHIEVEMENT"
    )

    // Hand-crafted curated 3-word power phrases for key milestone levels
    private val SIGNATURE_PHRASES = mapOf(
        1 to "IGNITE YOUR MIND",
        2 to "FAST SHARP THINKING",
        3 to "CLEAN LOGIC FLOW",
        4 to "SWIFT MIND REFLEXES",
        5 to "RISING PUZZLE GENIUS",
        6 to "MASTERING THE TACTICS",
        10 to "PURE LOGIC SURGE",
        18 to "FEARLESS MAZE CONQUEROR",
        25 to "SHARP SPATIAL VISION",
        35 to "DEAD HARD DOMINANCE",
        50 to "QUARTER CENTURY MASTER",
        75 to "PEAK COGNITIVE POWER",
        100 to "CENTURY PUZZLE LEGEND",
        150 to "SUPREME LOGIC FORCE",
        200 to "UNSTOPPABLE MASTER MIND",
        245 to "NEAR PEAK PERFECTION",
        248 to "DEAD HARD CHAMPION",
        250 to "ULTIMATE PUZZLE GOD"
    )

    fun getMotivation(
        levelId: Int,
        starsEarned: Int,
        movesTaken: Int,
        parMoves: Int
    ): MotivationContent {
        // Deterministically compute unique 3-word motto for each of the 250 levels
        val threeWord = SIGNATURE_PHRASES[levelId] ?: run {
            val vIndex = (levelId * 7 + 3) % ACTION_VERBS.size
            val aIndex = (levelId * 13 + 5) % ATTRIBUTES.size
            val nIndex = (levelId * 19 + 11) % NOUNS.size
            "${ACTION_VERBS[vIndex]} ${ATTRIBUTES[aIndex]} ${NOUNS[nIndex]}"
        }

        // Generate tailored dynamic motivational line
        val subtext = when {
            levelId == 250 -> "Grand finale conquered! You have completed all 250 labyrinths with supreme mastery!"
            levelId == 1 -> "Awesome start! Your journey through 250 spatial mazes begins now. Keep moving!"
            starsEarned == 3 && movesTaken <= parMoves -> {
                val praises = listOf(
                    "Flawless calculation! Your move efficiency is operating at absolute peak performance.",
                    "Pristine execution! You solved this grid with zero wasted moves. Keep up this unstoppable flow!",
                    "Magnificent strategy! Clear paths, perfect sequence, and top-tier puzzle mastery.",
                    "Surgical precision! You unlocked the optimum escape path effortlessly. On to the next!",
                    "Brilliant insight! Your spatial reasoning is sharpening with every completed level."
                )
                praises[(levelId * 3) % praises.size]
            }
            starsEarned == 2 -> {
                val praises = listOf(
                    "Great tactical thinking! Push your path efficiency slightly further on the next board!",
                    "Smooth solve! Your pattern recognition is rapidly advancing. Keep this winning momentum!",
                    "Well played! Channel your focus and aim for the 3-star benchmark on the upcoming grid!",
                    "Solid progress! Each escape unlocks greater mental agility and speed. Keep going!"
                )
                praises[(levelId * 5) % praises.size]
            }
            else -> {
                val praises = listOf(
                    "Tenacious victory! You powered through tricky obstacles and claimed the win. Keep climbing!",
                    "Resilient thinking! Overcoming tough bottlenecks proves your problem-solving grit.",
                    "Victory secured! Every challenging labyrinth makes your cognitive reflexes sharper."
                )
                praises[(levelId * 2) % praises.size]
            }
        }

        return MotivationContent(
            threeWordMotto = threeWord,
            inspirationalSubtext = subtext
        )
    }
}
