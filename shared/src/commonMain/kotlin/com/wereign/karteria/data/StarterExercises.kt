package com.wereign.karteria.data

import com.wereign.karteria.data.Equipment.Barbell
import com.wereign.karteria.data.Equipment.Bodyweight
import com.wereign.karteria.data.Equipment.Cable
import com.wereign.karteria.data.Equipment.Dumbbell
import com.wereign.karteria.data.Equipment.Machine
import com.wereign.karteria.data.Muscle.*

/**
 * The exercises a new install starts with.
 *
 * The number gives each one the same ID on every device, so never change or reuse a number. Their
 * last-changed time stays at zero, so when devices sync, any real edit wins over a fresh copy.
 */
internal val starterExercises: List<Exercise> = listOf(
    starter(1, "Bench press", Barbell, listOf(Chest), listOf(FrontDelts, Triceps)),
    starter(2, "Incline dumbbell press", Dumbbell, listOf(Chest, FrontDelts), listOf(Triceps)),
    starter(3, "Lateral raise", Dumbbell, listOf(SideDelts), listOf(Traps)),
    starter(4, "Triceps pushdown", Cable, listOf(Triceps)),
    starter(5, "Pull-up", Bodyweight, listOf(Lats), listOf(Biceps, UpperBack)),
    starter(6, "Barbell row", Barbell, listOf(UpperBack, Lats), listOf(Biceps, RearDelts)),
    starter(7, "Face pull", Cable, listOf(RearDelts), listOf(Traps)),
    starter(8, "Biceps curl", Dumbbell, listOf(Biceps), listOf(Forearms)),
    starter(9, "Back squat", Barbell, listOf(Quads, Glutes), listOf(Hamstrings, LowerBack)),
    starter(10, "Romanian deadlift", Barbell, listOf(Hamstrings), listOf(Glutes, LowerBack)),
    starter(11, "Standing calf raise", Machine, listOf(Calves)),
    starter(12, "Tibialis raise", Bodyweight, listOf(Tibialis)),
    starter(13, "Dumbbell bench press", Dumbbell, listOf(Chest), listOf(FrontDelts, Triceps)),
    starter(14, "Cable fly", Cable, listOf(Chest), listOf(FrontDelts)),
    starter(15, "Push-up", Bodyweight, listOf(Chest), listOf(FrontDelts, Triceps)),
    starter(16, "Dip", Bodyweight, listOf(Chest, Triceps), listOf(FrontDelts)),
    starter(17, "Overhead press", Barbell, listOf(FrontDelts), listOf(SideDelts, Triceps)),
    starter(18, "Dumbbell shoulder press", Dumbbell, listOf(FrontDelts), listOf(SideDelts, Triceps)),
    starter(19, "Reverse fly", Dumbbell, listOf(RearDelts), listOf(UpperBack)),
    starter(20, "Shrug", Dumbbell, listOf(Traps), listOf(Forearms)),
    starter(21, "Lat pulldown", Cable, listOf(Lats), listOf(Biceps, UpperBack)),
    starter(22, "Seated cable row", Cable, listOf(UpperBack, Lats), listOf(Biceps, RearDelts)),
    starter(23, "One-arm dumbbell row", Dumbbell, listOf(Lats, UpperBack), listOf(Biceps, RearDelts)),
    starter(24, "Chin-up", Bodyweight, listOf(Lats, Biceps), listOf(UpperBack)),
    starter(25, "Deadlift", Barbell, listOf(Glutes, Hamstrings, LowerBack), listOf(Quads, Traps, Forearms)),
    starter(26, "Back extension", Bodyweight, listOf(LowerBack), listOf(Glutes, Hamstrings)),
    starter(27, "Front squat", Barbell, listOf(Quads), listOf(Glutes, UpperBack)),
    starter(28, "Leg press", Machine, listOf(Quads, Glutes), listOf(Hamstrings)),
    starter(29, "Leg extension", Machine, listOf(Quads)),
    starter(30, "Leg curl", Machine, listOf(Hamstrings), listOf(Calves)),
    starter(31, "Bulgarian split squat", Dumbbell, listOf(Quads, Glutes), listOf(Hamstrings, Adductors)),
    starter(32, "Hip thrust", Barbell, listOf(Glutes), listOf(Hamstrings)),
    starter(33, "Hip adduction", Machine, listOf(Adductors)),
    starter(34, "Hip abduction", Machine, listOf(Abductors), listOf(Glutes)),
    starter(35, "Seated calf raise", Machine, listOf(Calves)),
    starter(36, "Barbell curl", Barbell, listOf(Biceps), listOf(Forearms)),
    starter(37, "Hammer curl", Dumbbell, listOf(Biceps, Forearms)),
    starter(38, "Wrist curl", Dumbbell, listOf(Forearms)),
    starter(39, "Skull crusher", Barbell, listOf(Triceps)),
    starter(40, "Crunch", Bodyweight, listOf(Abs), listOf(Obliques)),
    starter(41, "Hanging leg raise", Bodyweight, listOf(Abs), listOf(Obliques, Forearms)),
    starter(42, "Cable woodchop", Cable, listOf(Obliques), listOf(Abs)),
)

private fun starter(
    number: Int,
    name: String,
    equipment: Equipment,
    primary: List<Muscle>,
    secondary: List<Muscle> = emptyList(),
) = Exercise(
    name = name,
    equipment = equipment,
    primaryMuscles = primary,
    secondaryMuscles = secondary,
    id = "00000000-0000-4000-8000-${(1000 + number).toString().padStart(12, '0')}",
)
