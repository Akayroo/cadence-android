package com.cadence.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object CadenceMigrations {

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `equipment` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    `is_available` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercises` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `alternative_names` TEXT NOT NULL,
                    `primary_muscle` TEXT NOT NULL,
                    `movement_pattern` TEXT NOT NULL,
                    `tracking_type` TEXT NOT NULL,
                    `weight_entry_mode` TEXT NOT NULL,
                    `pace_unit` TEXT,
                    `difficulty` TEXT NOT NULL,
                    `instructions` TEXT NOT NULL,
                    `common_mistakes` TEXT NOT NULL,
                    `variants_notes` TEXT NOT NULL,
                    `progression_notes` TEXT NOT NULL,
                    `tags` TEXT NOT NULL,
                    `media_path` TEXT,
                    `media_type` TEXT NOT NULL,
                    `media_license` TEXT NOT NULL,
                    `is_built_in` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_secondary_muscles` (
                    `exercise_id` TEXT NOT NULL,
                    `muscle_group` TEXT NOT NULL,
                    `weight_factor` REAL NOT NULL,
                    PRIMARY KEY(`exercise_id`, `muscle_group`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_exercise_secondary_muscles_exercise_id` ON `exercise_secondary_muscles` (`exercise_id`)",
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_equipment` (
                    `exercise_id` TEXT NOT NULL,
                    `equipment_id` TEXT NOT NULL,
                    `is_required` INTEGER NOT NULL,
                    `alternative_group` INTEGER,
                    PRIMARY KEY(`exercise_id`, `equipment_id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`equipment_id`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_exercise_equipment_exercise_id` ON `exercise_equipment` (`exercise_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_exercise_equipment_equipment_id` ON `exercise_equipment` (`equipment_id`)",
            )
        }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `workout_sessions` (
                    `id` TEXT NOT NULL,
                    `routine_id` TEXT,
                    `routine_day_id` TEXT,
                    `name` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `started_at` INTEGER NOT NULL,
                    `ended_at` INTEGER,
                    `session_type` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `session_rpe` REAL,
                    `pre_fatigue_level` INTEGER,
                    `is_deload` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `external_source` TEXT,
                    `external_id` TEXT,
                    `avg_heart_rate` INTEGER,
                    `max_heart_rate` INTEGER,
                    `elevation_gain_meters` REAL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_workout_sessions_date` ON `workout_sessions` (`date`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_workout_sessions_status` ON `workout_sessions` (`status`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_logs` (
                    `id` TEXT NOT NULL,
                    `workout_session_id` TEXT NOT NULL,
                    `exercise_id` TEXT NOT NULL,
                    `order_index` INTEGER NOT NULL,
                    `superset_group_id` TEXT,
                    `is_skipped` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`workout_session_id`) REFERENCES `workout_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_exercise_logs_workout_session_id` ON `exercise_logs` (`workout_session_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_exercise_logs_exercise_id` ON `exercise_logs` (`exercise_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `set_logs` (
                    `id` TEXT NOT NULL,
                    `exercise_log_id` TEXT NOT NULL,
                    `set_number` INTEGER NOT NULL,
                    `set_type` TEXT NOT NULL,
                    `reps` INTEGER,
                    `weight_kg` REAL,
                    `body_weight_snapshot_kg` REAL,
                    `duration_seconds` INTEGER,
                    `distance_meters` REAL,
                    `rir` INTEGER,
                    `rest_seconds` INTEGER,
                    `is_completed` INTEGER NOT NULL,
                    `is_failed` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `completed_at` INTEGER,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`exercise_log_id`) REFERENCES `exercise_logs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_set_logs_exercise_log_id` ON `set_logs` (`exercise_log_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `daily_check_ins` (
                    `id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `sleep_hours` REAL,
                    `sleep_quality` INTEGER,
                    `energy_level` INTEGER,
                    `stress_level` INTEGER,
                    `soreness_level` INTEGER,
                    `pain_notes` TEXT,
                    `water_ml` INTEGER NOT NULL,
                    `resting_heart_rate` INTEGER,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_check_ins_date` ON `daily_check_ins` (`date`)",
            )
        }
    }

    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `routines` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `goal` TEXT NOT NULL,
                    `weekly_frequency` INTEGER NOT NULL,
                    `estimated_duration_minutes` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `is_active` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `routine_equipment` (
                    `routine_id` TEXT NOT NULL,
                    `equipment_id` TEXT NOT NULL,
                    PRIMARY KEY(`routine_id`, `equipment_id`),
                    FOREIGN KEY(`routine_id`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`equipment_id`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_routine_equipment_routine_id` ON `routine_equipment` (`routine_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_routine_equipment_equipment_id` ON `routine_equipment` (`equipment_id`)",
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `routine_days` (
                    `id` TEXT NOT NULL,
                    `routine_id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `day_of_week` INTEGER,
                    `order_index` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`routine_id`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_routine_days_routine_id` ON `routine_days` (`routine_id`)",
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `routine_exercises` (
                    `id` TEXT NOT NULL,
                    `routine_day_id` TEXT NOT NULL,
                    `exercise_id` TEXT NOT NULL,
                    `order_index` INTEGER NOT NULL,
                    `superset_group_id` TEXT,
                    `target_sets` INTEGER NOT NULL,
                    `target_reps_min` INTEGER,
                    `target_reps_max` INTEGER,
                    `target_weight_kg` REAL,
                    `target_duration_seconds` INTEGER,
                    `target_distance_meters` REAL,
                    `target_rir` INTEGER,
                    `rest_seconds` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`routine_day_id`) REFERENCES `routine_days`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_routine_exercises_routine_day_id` ON `routine_exercises` (`routine_day_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_routine_exercises_exercise_id` ON `routine_exercises` (`exercise_id`)",
            )
        }
    }

    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `personal_records` (
                    `id` TEXT NOT NULL,
                    `exercise_id` TEXT NOT NULL,
                    `record_type` TEXT NOT NULL,
                    `value` REAL NOT NULL,
                    `date` TEXT NOT NULL,
                    `set_log_id` TEXT,
                    `workout_session_id` TEXT,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`set_log_id`) REFERENCES `set_logs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`workout_session_id`) REFERENCES `workout_sessions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_personal_records_exercise_id` ON `personal_records` (`exercise_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_personal_records_set_log_id` ON `personal_records` (`set_log_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_personal_records_workout_session_id` ON `personal_records` (`workout_session_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `body_metrics` (
                    `id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `weight_kg` REAL,
                    `waist_cm` REAL,
                    `arm_cm` REAL,
                    `chest_cm` REAL,
                    `thigh_cm` REAL,
                    `calf_cm` REAL,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_body_metrics_date` ON `body_metrics` (`date`)",
            )
        }
    }

    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `foods` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `brand` TEXT,
                    `barcode` TEXT,
                    `source` TEXT NOT NULL,
                    `reference_amount` REAL NOT NULL,
                    `reference_unit` TEXT NOT NULL,
                    `density_grams_per_ml` REAL,
                    `kcal_per_100` REAL NOT NULL,
                    `protein_per_100` REAL NOT NULL,
                    `carbs_per_100` REAL NOT NULL,
                    `fat_per_100` REAL NOT NULL,
                    `fiber_per_100` REAL,
                    `sugars_per_100` REAL,
                    `starch_per_100` REAL,
                    `sodium_mg_per_100` REAL,
                    `potassium_mg_per_100` REAL,
                    `calcium_mg_per_100` REAL,
                    `iron_mg_per_100` REAL,
                    `magnesium_mg_per_100` REAL,
                    `zinc_mg_per_100` REAL,
                    `vitamin_d_ug_per_100` REAL,
                    `is_favorite` INTEGER NOT NULL,
                    `is_verified_by_user` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_foods_barcode` ON `foods` (`barcode`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_foods_name` ON `foods` (`name`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `food_servings` (
                    `id` TEXT NOT NULL,
                    `food_id` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `quantity` REAL NOT NULL,
                    `unit` TEXT NOT NULL,
                    `equivalent_base_amount` REAL NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`food_id`) REFERENCES `foods`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_servings_food_id` ON `food_servings` (`food_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meals` (
                    `id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `meal_type` TEXT NOT NULL,
                    `logged_at` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_meals_date` ON `meals` (`date`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meal_items` (
                    `id` TEXT NOT NULL,
                    `meal_id` TEXT NOT NULL,
                    `food_id` TEXT,
                    `recipe_id` TEXT,
                    `display_name_snapshot` TEXT NOT NULL,
                    `quantity` REAL NOT NULL,
                    `unit` TEXT NOT NULL,
                    `base_amount_grams_or_ml` REAL NOT NULL,
                    `kcal_snapshot` REAL NOT NULL,
                    `protein_snapshot` REAL NOT NULL,
                    `carbs_snapshot` REAL NOT NULL,
                    `fat_snapshot` REAL NOT NULL,
                    `fiber_snapshot` REAL NOT NULL,
                    `micros_snapshot_json` TEXT,
                    `value_source` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`meal_id`) REFERENCES `meals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`food_id`) REFERENCES `foods`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_items_meal_id` ON `meal_items` (`meal_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_items_food_id` ON `meal_items` (`food_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meal_templates` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `default_meal_type` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meal_template_items` (
                    `id` TEXT NOT NULL,
                    `template_id` TEXT NOT NULL,
                    `food_id` TEXT NOT NULL,
                    `quantity` REAL NOT NULL,
                    `unit` TEXT NOT NULL,
                    `base_amount_grams_or_ml` REAL NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`template_id`) REFERENCES `meal_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`food_id`) REFERENCES `foods`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_meal_template_items_template_id` ON `meal_template_items` (`template_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_meal_template_items_food_id` ON `meal_template_items` (`food_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `nutrition_goals` (
                    `id` TEXT NOT NULL,
                    `start_date` TEXT NOT NULL,
                    `end_date` TEXT,
                    `goal_type` TEXT NOT NULL,
                    `target_kcal` INTEGER NOT NULL,
                    `target_protein_g` INTEGER NOT NULL,
                    `target_carbs_g` INTEGER NOT NULL,
                    `target_fat_g` INTEGER NOT NULL,
                    `target_fiber_g` INTEGER NOT NULL,
                    `max_sodium_mg` INTEGER,
                    `target_water_ml` INTEGER NOT NULL,
                    `use_training_day_split` INTEGER NOT NULL,
                    `training_day_kcal_delta` INTEGER NOT NULL,
                    `training_day_carbs_delta_g` INTEGER NOT NULL,
                    `is_active` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
        }
    }

    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recipes` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `servings_count` REAL NOT NULL,
                    `instructions` TEXT NOT NULL,
                    `tags` TEXT NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                    `id` TEXT NOT NULL,
                    `recipe_id` TEXT NOT NULL,
                    `food_id` TEXT NOT NULL,
                    `quantity` REAL NOT NULL,
                    `unit` TEXT NOT NULL,
                    `base_amount_grams_or_ml` REAL NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`recipe_id`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`food_id`) REFERENCES `foods`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipe_id` ON `recipe_ingredients` (`recipe_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_food_id` ON `recipe_ingredients` (`food_id`)",
            )
        }
    }

    val MIGRATION_7_8: Migration = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `exercises` ADD COLUMN `is_favorite` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_8_9: Migration = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `exercises` ADD COLUMN `pinned_note` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_9_10: Migration = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `exercise_logs` ADD COLUMN `weight_entry_mode_override` TEXT")
            db.execSQL("ALTER TABLE `exercise_logs` ADD COLUMN `pulley_ratio` TEXT")
            db.execSQL("ALTER TABLE `exercise_logs` ADD COLUMN `grip_variant` TEXT NOT NULL DEFAULT ''")

            val savedPrLinks = mutableListOf<Pair<String, String>>()
            db.query("SELECT `id`, `set_log_id` FROM `personal_records` WHERE `set_log_id` IS NOT NULL").use { cursor ->
                while (cursor.moveToNext()) {
                    savedPrLinks += cursor.getString(0) to cursor.getString(1)
                }
            }

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `set_logs_new` (
                    `id` TEXT NOT NULL,
                    `exercise_log_id` TEXT NOT NULL,
                    `set_number` INTEGER NOT NULL,
                    `set_type` TEXT NOT NULL,
                    `reps` REAL,
                    `reps_right` REAL,
                    `weight_kg` REAL,
                    `body_weight_snapshot_kg` REAL,
                    `duration_seconds` INTEGER,
                    `distance_meters` REAL,
                    `rir` INTEGER,
                    `rir_right` INTEGER,
                    `rest_seconds` INTEGER,
                    `is_completed` INTEGER NOT NULL,
                    `is_failed` INTEGER NOT NULL,
                    `notes` TEXT NOT NULL,
                    `completed_at` INTEGER,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`exercise_log_id`) REFERENCES `exercise_logs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `set_logs_new` (
                    `id`, `exercise_log_id`, `set_number`, `set_type`,
                    `reps`, `reps_right`, `weight_kg`, `body_weight_snapshot_kg`,
                    `duration_seconds`, `distance_meters`, `rir`, `rir_right`,
                    `rest_seconds`, `is_completed`, `is_failed`, `notes`, `completed_at`
                )
                SELECT
                    `id`, `exercise_log_id`, `set_number`, `set_type`,
                    CAST(`reps` AS REAL), NULL, `weight_kg`, `body_weight_snapshot_kg`,
                    `duration_seconds`, `distance_meters`, `rir`, NULL,
                    `rest_seconds`, `is_completed`, `is_failed`, `notes`, `completed_at`
                FROM `set_logs`
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `set_logs`")
            db.execSQL("ALTER TABLE `set_logs_new` RENAME TO `set_logs`")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_set_logs_exercise_log_id` ON `set_logs` (`exercise_log_id`)",
            )

            for ((prId, setLogId) in savedPrLinks) {
                db.execSQL(
                    "UPDATE `personal_records` SET `set_log_id` = ? WHERE `id` = ?",
                    arrayOf<Any>(setLogId, prId),
                )
            }
        }
    }

    val MIGRATION_10_11: Migration = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `incline_percent` REAL")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `avg_speed_kmh` REAL")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `machine_calories` INTEGER")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `avg_heart_rate` INTEGER")
        }
    }
}
