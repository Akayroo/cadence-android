package com.cadence.app.ui.model

import androidx.annotation.StringRes
import com.cadence.app.R
import com.cadence.app.core.model.DifficultyLevel
import com.cadence.app.core.model.EquipmentCategory
import com.cadence.app.core.model.ExerciseTrackingType
import com.cadence.app.core.model.MovementPattern
import com.cadence.app.core.model.MuscleGroup
import com.cadence.app.core.model.PaceUnit
import com.cadence.app.core.model.RecordType
import com.cadence.app.core.model.RoutineGoal
import com.cadence.app.core.model.SessionType
import com.cadence.app.core.model.SetType
import com.cadence.app.core.model.WeightEntryMode

@StringRes
fun MuscleGroup.labelRes(): Int = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_chest
    MuscleGroup.UPPER_BACK -> R.string.muscle_upper_back
    MuscleGroup.LATS -> R.string.muscle_lats
    MuscleGroup.LOWER_BACK -> R.string.muscle_lower_back
    MuscleGroup.FRONT_DELTS -> R.string.muscle_front_delts
    MuscleGroup.SIDE_DELTS -> R.string.muscle_side_delts
    MuscleGroup.REAR_DELTS -> R.string.muscle_rear_delts
    MuscleGroup.BICEPS -> R.string.muscle_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_forearms
    MuscleGroup.ABS -> R.string.muscle_abs
    MuscleGroup.OBLIQUES -> R.string.muscle_obliques
    MuscleGroup.QUADS -> R.string.muscle_quads
    MuscleGroup.HAMSTRINGS -> R.string.muscle_hamstrings
    MuscleGroup.GLUTES -> R.string.muscle_glutes
    MuscleGroup.CALVES -> R.string.muscle_calves
    MuscleGroup.ADDUCTORS -> R.string.muscle_adductors
    MuscleGroup.FULL_BODY -> R.string.muscle_full_body
    MuscleGroup.CARDIO -> R.string.muscle_cardio
}

@StringRes
fun MovementPattern.labelRes(): Int = when (this) {
    MovementPattern.HORIZONTAL_PUSH -> R.string.pattern_horizontal_push
    MovementPattern.VERTICAL_PUSH -> R.string.pattern_vertical_push
    MovementPattern.HORIZONTAL_PULL -> R.string.pattern_horizontal_pull
    MovementPattern.VERTICAL_PULL -> R.string.pattern_vertical_pull
    MovementPattern.SQUAT -> R.string.pattern_squat
    MovementPattern.HINGE -> R.string.pattern_hinge
    MovementPattern.CARRY -> R.string.pattern_carry
    MovementPattern.CORE -> R.string.pattern_core
    MovementPattern.ISOLATION -> R.string.pattern_isolation
    MovementPattern.CONDITIONING -> R.string.pattern_conditioning
}

@StringRes
fun ExerciseTrackingType.labelRes(): Int = when (this) {
    ExerciseTrackingType.WEIGHT_REPS -> R.string.tracking_weight_reps
    ExerciseTrackingType.BODYWEIGHT_REPS -> R.string.tracking_bodyweight_reps
    ExerciseTrackingType.WEIGHTED_BODYWEIGHT -> R.string.tracking_weighted_bodyweight
    ExerciseTrackingType.ASSISTED_BODYWEIGHT -> R.string.tracking_assisted_bodyweight
    ExerciseTrackingType.TIME -> R.string.tracking_time
    ExerciseTrackingType.DISTANCE_TIME -> R.string.tracking_distance_time
    ExerciseTrackingType.WEIGHT_DISTANCE -> R.string.tracking_weight_distance
}

@StringRes
fun WeightEntryMode.labelRes(): Int = when (this) {
    WeightEntryMode.TOTAL_LOAD -> R.string.weight_mode_total
    WeightEntryMode.PER_DUMBBELL_BILATERAL -> R.string.weight_mode_per_dumbbell
    WeightEntryMode.UNILATERAL_PER_SIDE -> R.string.weight_mode_unilateral
}

@StringRes
fun PaceUnit.labelRes(): Int = when (this) {
    PaceUnit.MIN_PER_KM -> R.string.pace_min_per_km
    PaceUnit.MIN_PER_100M -> R.string.pace_min_per_100m
    PaceUnit.MIN_PER_500M -> R.string.pace_min_per_500m
    PaceUnit.KM_PER_H -> R.string.pace_km_per_h
}

@StringRes
fun DifficultyLevel.labelRes(): Int = when (this) {
    DifficultyLevel.BEGINNER -> R.string.difficulty_beginner
    DifficultyLevel.INTERMEDIATE -> R.string.difficulty_intermediate
    DifficultyLevel.ADVANCED -> R.string.difficulty_advanced
}

@StringRes
fun EquipmentCategory.labelRes(): Int = when (this) {
    EquipmentCategory.BARBELL -> R.string.equip_cat_barbell
    EquipmentCategory.DUMBBELL -> R.string.equip_cat_dumbbell
    EquipmentCategory.MACHINE -> R.string.equip_cat_machine
    EquipmentCategory.BODYWEIGHT -> R.string.equip_cat_bodyweight
    EquipmentCategory.KETTLEBELL -> R.string.equip_cat_kettlebell
    EquipmentCategory.CABLE -> R.string.equip_cat_cable
    EquipmentCategory.BAND -> R.string.equip_cat_band
    EquipmentCategory.CARDIO -> R.string.equip_cat_cardio
    EquipmentCategory.SWIM -> R.string.equip_cat_swim
    EquipmentCategory.OTHER -> R.string.equip_cat_other
}

@StringRes
fun SetType.labelRes(): Int = when (this) {
    SetType.NORMAL -> R.string.set_type_normal
    SetType.WARMUP -> R.string.set_type_warmup
    SetType.FAILURE -> R.string.set_type_failure
    SetType.DROP_SET -> R.string.set_type_drop_set
    SetType.AMRAP -> R.string.set_type_amrap
}

@StringRes
fun RoutineGoal.labelRes(): Int = when (this) {
    RoutineGoal.STRENGTH -> R.string.routine_goal_strength
    RoutineGoal.HYPERTROPHY -> R.string.routine_goal_hypertrophy
    RoutineGoal.ENDURANCE -> R.string.routine_goal_endurance
    RoutineGoal.MAINTENANCE -> R.string.routine_goal_maintenance
    RoutineGoal.LIGHT_REHAB -> R.string.routine_goal_light_rehab
}

@StringRes
fun RecordType.labelRes(): Int = when (this) {
    RecordType.ESTIMATED_1RM -> R.string.record_e1rm
    RecordType.BEST_SET_WEIGHT -> R.string.record_best_weight
    RecordType.BEST_VOLUME -> R.string.record_best_volume
    RecordType.MAX_REPS -> R.string.record_max_reps
    RecordType.BEST_TIME -> R.string.record_best_time
    RecordType.BEST_DISTANCE -> R.string.record_best_distance
    RecordType.BEST_PACE -> R.string.record_best_pace
}

@StringRes
fun SessionType.labelRes(): Int = when (this) {
    SessionType.STRENGTH -> R.string.session_type_strength
    SessionType.HYPERTROPHY -> R.string.session_type_hypertrophy
    SessionType.RUNNING -> R.string.session_type_running
    SessionType.SWIMMING -> R.string.session_type_swimming
    SessionType.CYCLING -> R.string.session_type_cycling
    SessionType.ENDURANCE -> R.string.session_type_endurance
    SessionType.SPORT -> R.string.session_type_sport
    SessionType.HYBRID -> R.string.session_type_hybrid
    SessionType.RECOVERY -> R.string.session_type_recovery
}
