package com.wereign.karteria.data

enum class BodyRegion(val displayName: String) {
    ChestAndBack("Chest and back"),
    Shoulders("Shoulders"),
    Arms("Arms"),
    Core("Core"),
    Legs("Legs"),
}

/** The fixed list of muscles. Exercises are saved with each muscle's [key], so never change a key. */
enum class Muscle(val key: String, val displayName: String, val region: BodyRegion) {
    Chest("chest", "Chest", BodyRegion.ChestAndBack),
    Lats("lats", "Lats", BodyRegion.ChestAndBack),
    UpperBack("upper_back", "Upper back", BodyRegion.ChestAndBack),
    Traps("traps", "Traps", BodyRegion.ChestAndBack),
    LowerBack("lower_back", "Lower back", BodyRegion.ChestAndBack),
    FrontDelts("front_delts", "Front delts", BodyRegion.Shoulders),
    SideDelts("side_delts", "Side delts", BodyRegion.Shoulders),
    RearDelts("rear_delts", "Rear delts", BodyRegion.Shoulders),
    Biceps("biceps", "Biceps", BodyRegion.Arms),
    Triceps("triceps", "Triceps", BodyRegion.Arms),
    Forearms("forearms", "Forearms", BodyRegion.Arms),
    Abs("abs", "Abs", BodyRegion.Core),
    Obliques("obliques", "Obliques", BodyRegion.Core),
    Glutes("glutes", "Glutes", BodyRegion.Legs),
    Quads("quads", "Quads", BodyRegion.Legs),
    Hamstrings("hamstrings", "Hamstrings", BodyRegion.Legs),
    Adductors("adductors", "Adductors", BodyRegion.Legs),
    Abductors("abductors", "Abductors", BodyRegion.Legs),
    Calves("calves", "Calves", BodyRegion.Legs),
    Tibialis("tibialis", "Tibialis", BodyRegion.Legs);

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String): Muscle = requireNotNull(byKey[key]) { "Unknown muscle: $key" }
    }
}
