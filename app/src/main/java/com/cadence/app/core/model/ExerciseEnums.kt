package com.cadence.app.core.model

enum class MuscleGroup {
    CHEST,
    UPPER_BACK,
    LATS,
    LOWER_BACK,
    FRONT_DELTS,
    SIDE_DELTS,
    REAR_DELTS,
    BICEPS,
    TRICEPS,
    FOREARMS,
    ABS,
    OBLIQUES,
    QUADS,
    HAMSTRINGS,
    GLUTES,
    CALVES,
    ADDUCTORS,
    FULL_BODY,
    CARDIO,
}

enum class MovementPattern {
    HORIZONTAL_PUSH,
    VERTICAL_PUSH,
    HORIZONTAL_PULL,
    VERTICAL_PULL,
    SQUAT,
    HINGE,
    CARRY,
    CORE,
    ISOLATION,
    CONDITIONING,
}

enum class ExerciseTrackingType {
    WEIGHT_REPS,
    BODYWEIGHT_REPS,
    WEIGHTED_BODYWEIGHT,
    ASSISTED_BODYWEIGHT,
    TIME,
    DISTANCE_TIME,
    WEIGHT_DISTANCE,
}

enum class WeightEntryMode {
    TOTAL_LOAD,
    PER_DUMBBELL_BILATERAL,
    UNILATERAL_PER_SIDE,
}

enum class PulleyRatio {
    SINGLE_1_TO_1,
    DOUBLE_2_TO_1,
}

enum class DifficultyLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
}

enum class MediaType {
    NONE,
    IMAGE,
    GIF,
    VIDEO,
}

enum class EquipmentCategory {
    BARBELL,
    DUMBBELL,
    MACHINE,
    BODYWEIGHT,
    KETTLEBELL,
    CABLE,
    BAND,
    CARDIO,
    SWIM,
    OTHER,
}
