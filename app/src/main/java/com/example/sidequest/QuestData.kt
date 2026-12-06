package com.example.sidequest

// AI-assisted: ChatGPT, AI-039 / P039. Goal: integrated offline catalogue and filtering.
data class Quest(val id: String, val name: String, val categories: List<String>, val people: List<String>, val minutes: Int, val cost: String, val description: String, val maps: String = "")
object QuestData {
    val categories = listOf("Food", "Entertainment", "Fitness", "Outdoors", "Shopping", "Relaxing", "Social", "Educational", "Adventure")
    private val all = listOf("Solo", "Duo", "Group")
    private val together = listOf("Duo", "Group")
    val quests = listOf(
        Quest("1", "Coffee shop", listOf("Food", "Relaxing"), all, 45, "$5–15", "Try a new cafe and enjoy a drink.", "coffee shops near me"),
        Quest("2", "Bowling night", listOf("Entertainment", "Social"), together, 90, "$15–40", "Challenge your friends to a few rounds of bowling.", "bowling near me"),
        Quest("3", "Nature hike", listOf("Outdoors", "Adventure", "Fitness"), all, 180, "$0–15", "Explore a local trail at a comfortable pace.", "hiking trails near me"),
        Quest("4", "Read a book", listOf("Relaxing", "Educational"), listOf("Solo"), 30, "$0–20", "Find a quiet spot and read a chapter."),
        Quest("5", "Movie night", listOf("Entertainment", "Relaxing"), all, 120, "$0–25", "Pick a film you have never seen.", "movie theatres near me"),
        Quest("6", "Try a restaurant", listOf("Food", "Social"), all, 90, "$15–40", "Explore a new cuisine.", "restaurants near me"),
        Quest("7", "Photography walk", listOf("Outdoors", "Adventure"), all, 45, "$0", "Take photos of interesting details in your neighbourhood."),
        Quest("8", "Gym workout", listOf("Fitness"), all, 60, "$0–20", "Complete a comfortable workout.", "gyms near me"),
        Quest("9", "Thrift store hunt", listOf("Shopping", "Adventure"), all, 90, "$0–30", "Look for an unusual second-hand find.", "thrift stores near me"),
        Quest("10", "Visit a museum", listOf("Educational", "Entertainment"), all, 120, "$0–30", "Explore an exhibit and learn something new.", "museums near me"),
        Quest("11", "Karaoke", listOf("Entertainment", "Social"), together, 120, "$10–35", "Sing your favourite songs with friends.", "karaoke near me"),
        Quest("12", "Park picnic", listOf("Outdoors", "Food", "Social"), all, 90, "$5–20", "Pack snacks and relax outside.", "parks near me"),
        Quest("13", "Yoga break", listOf("Fitness", "Relaxing"), all, 30, "$0", "Try a gentle stretching session."),
        Quest("14", "Window shopping", listOf("Shopping"), all, 45, "$0", "Browse a shopping district without a spending goal.", "shopping centres near me"),
        Quest("15", "Learn a recipe", listOf("Food", "Educational"), all, 60, "$5–20", "Cook a dish you have never tried."),
        Quest("16", "Board games", listOf("Social", "Entertainment"), together, 90, "$0–15", "Choose a board game and play together."),
        Quest("17", "Bike ride", listOf("Fitness", "Outdoors", "Adventure"), all, 120, "$0–25", "Ride a safe local cycling route.", "cycling trails near me"),
        Quest("18", "Library visit", listOf("Educational", "Relaxing"), all, 45, "$0", "Browse books or discover a new subject.", "libraries near me"),
        Quest("19", "Arcade", listOf("Entertainment", "Adventure"), all, 60, "$10–25", "Try a few arcade games.", "arcades near me"),
        Quest("20", "Explore a new neighbourhood", listOf("Adventure", "Outdoors", "Shopping"), all, 120, "$0–20", "Walk somewhere unfamiliar and discover local shops.")
    )
    fun eligible(person: String, cats: Set<String>, max: Int): List<Quest> = quests.filter { (person == "Any" || person in it.people) && (cats.isEmpty() || it.categories.any { c -> c in cats }) && it.minutes <= max }
    fun pick(pool: List<Quest>, previous: String?): Quest? = (if (pool.size > 1) pool.filter { it.id != previous } else pool).randomOrNull()
}
