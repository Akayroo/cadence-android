# Cadence — Spécification Technique & Produit (`SPEC.md`)

> Document de référence unique pour le développement de **Cadence** (`com.cadence.app`).
> Toute implémentation doit respecter ce document sans introduire de code mort ni de contradictions avec la [ROADMAP.md](./ROADMAP.md).

---

## 1. Vision, Public & Principes

**Cadence** est une application Android native personnelle **multi-sport** (musculation, course à pied, natation, vélo, rameur, sports d’endurance), de nutrition, de composition corporelle et de récupération, conçue comme un **système de décision personnel**.

- **Public cible** : sportif régulier multi-disciplines (musculation, course, natation, etc.), techniquement compétent, intéressé par la performance, la durabilité et le contrôle total de ses données.
- **Usage terrain** : interface sobre, dense, rapide, utilisable à une main en salle de sport, résistante aux coupures réseau et aux fermetures système.
- **Principes non négociables** :
  - **Offline-first** : 100 % des fonctionnalités essentielles fonctionnent sans réseau, sans compte utilisateur, sans abonnement et sans backend cloud.
  - **Room = source de vérité unique** : aucune dépendance à un service tiers ni à l’IA pour la persistance ou la fiabilité des données.
  - **Zéro gadget** : pas de gamification envahissante, pas de publicité, pas de télémétrie, pas de SDK analytique.
  - **Politique réseau & confidentialité pragmatique** :
    - `android:allowBackup="false"` et `data_extraction_rules.xml` vide dans le manifeste (aucune synchronisation silencieuse de la base SQLite vers Google Drive).
    - Aucune permission `INTERNET` requise jusqu’au Jalon 7.
    - À partir du Jalon 8, la permission `INTERNET` est utilisée **uniquement en opt-in sur action manuelle explicite** (recherche produit Open Food Facts à la demande au Jalon 8, connexion à un serveur LAN Ollama / `llama.cpp` au Jalon 9). **Zéro trafic réseau en arrière-plan.**

---

## 2. Stack Technique, Écosystème & Conventions

### 2.1 Configuration Android & Build
- **Langage** : Kotlin 2.x (idiomatique, classes immuables pour les états/modèles métier).
- **SDK** : `minSdk = 26` (Android 8.0), `compileSdk = 35`, `targetSdk = 35`.
- **Build** : Gradle Kotlin DSL (`build.gradle.kts`) avec Version Catalog (`gradle/libs.versions.toml`).
- **Traitement d’annotations** : **KSP uniquement** (KAPT interdit).
- **JDK Toolchain & Android SDK** :
  - Toolchain **JDK 21** installée sans `sudo` dans `~/Android/jdk-21` (Eclipse Temurin OpenJDK 21, le poste ne disposant par défaut que du JRE OpenJDK 25 sans `javac`).
  - **Android SDK** léger installé sans `sudo` dans `~/Android/Sdk` (`cmdline-tools`, `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`), déclaré via `local.properties` (`sdk.dir`) / `ANDROID_HOME`.

### 2.2 Bibliothèques imposées (100 % sans Google Play Services)
L’application doit fonctionner à l’identique sur Android standard et sur des OS dégooglisés (ex. GrapheneOS / LineageOS) :
- **UI** : Jetpack Compose + Material 3 (thème sombre par défaut, thème clair optionnel).
- **Navigation** : Navigation Compose type-safe (`@Serializable` routes).
- **État & Concurrence** : `ViewModel` (architecture UDF `StateFlow` / `Event`), Kotlin Coroutines & `Flow`.
- **Injection de dépendances** : Hilt.
- **Persistance locale** : Room / SQLite avec `exportSchema = true` (schémas exportés dans `app/schemas/`), migrations versionnées dès le départ et testées via `MigrationTestHelper`.
- **Préférences** : DataStore Preferences (unités, incrément de charge, configuration disques, thème, `Keep Screen On`, paramètres optionnels).
- **Tâches différées** : WorkManager uniquement si l’utilisateur active les rappels locaux optionnels.
- **Graphiques** : **Vico** (natif Compose, offline, léger).
- **Médias locaux** : **Coil** (`coil-compose` + `coil-gif`) pour images/GIF locaux ; lecteur vidéo local léger (Media3 ExoPlayer sans module GMS) pour vidéos locales.
- **Scanner code-barres offline** : **CameraX + ZXing** (pas de ML Kit).
- **Fichiers & Sauvegardes** : **SAF** (*Storage Access Framework* : `ACTION_OPEN_DOCUMENT_TREE`, `ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), aucune permission stockage intrusive requise.
- **Tests** : JUnit 4, `kotlinx-coroutines-test`, tests unitaires purs sur la logique métier (`domain`, sérialisation, calculs), tests d’instrumentation/JVM Room pour les migrations.

### 2.3 Architecture & Langue
- **Structure modulaire pragmatique** : démarrage en single-module `:app` avec frontières strictes par packages :
  - `com.cadence.app.core` : utilitaires, constantes, formatage, dates, gestion d’erreurs, types communs ;
  - `com.cadence.app.data` : entités Room, DAO, base de données, migrations, repositories, DataStore, import/export, seed ;
  - `com.cadence.app.domain` : modèles métier, cas d’usage, calculs (1RM, volume, stagnation, EWMA, TDEE), moteur de programmation déterministe ;
  - `com.cadence.app.ui` : écrans Compose, composants réutilisables, ViewModels, thème, navigation ;
  - `com.cadence.app.ai` : couche IA optionnelle isolée (extractible en module Gradle `:ai` séparé au Jalon 9 si MediaPipe LLM est intégré afin de ne pas alourdir l’APK principal).
- **Langue du code vs UI** :
  - Tout le code source (classes, packages, entités, colonnes SQL, enums, tests, commentaires) est écrit en **anglais**.
  - Toute l’interface utilisateur est en **français**, exclusivement via `res/values/strings.xml` (aucune chaîne utilisateur en dur dans le code Kotlin).
- **Règle anti-code mort** : aucune table, aucun DAO, aucun écran ni dépendance d’un jalon ultérieur (ex. Nutrition avant Jalon 7, IA avant Jalon 9) n’est créé par anticipation.
- **Robustesse** : aucune exception métier ou de parsing ne doit faire planter l’application (résultats typés / `Result`, validation stricte à l’import, valeurs par défaut sûres).

---

## 3. Conventions de Données, Unités & Modèle Hybride

### 3.1 Identifiants & Temps
- **Identifiants** : UUID v4 stockés en `String`.
- **Dates calendaires vs horodatages** :
  - `LocalDate` ISO-8601 (`"YYYY-MM-DD"`, sans fuseau horaire) pour tout ce qui appartient à une journée : date de séance, journal alimentaire, pesée, check-in quotidien, plages d’objectifs. Évite tout décalage lors des changements d’heure ou déplacements.
  - `Instant` stocké en epoch milliseconds UTC (`Long`) pour les événements horodatés précis : `startedAt`, `endedAt`, `loggedAt`, `completedAt`, `updatedAt`.

### 3.2 Unités canoniques en base
Toutes les valeurs stockées en base Room utilisent des **unités canoniques fixes** :
- Charge / Poids corporel : `kg` (`Double`)
- Distance : `m` (`Double`)
- Durée : `s` (`Int` ou `Long`)
- Mensurations : `cm` (`Double`)
- Aliments : `g` ou `ml` selon l’unité de référence ; énergie en `kcal` ; macronutriments et fibres en `g` ; sodium/potassium/calcium/fer/magnésium/zinc en `mg` ; vitamine D en `µg` ; eau en `ml`.
- La conversion `kg` ↔ `lbs` est effectuée uniquement dans la couche UI/formatage selon la préférence DataStore (`kg` par défaut).

### 3.3 Modèle multi-sport & saisie haltères
Chaque exercice déclare explicitement ses attributs structurels (`trackingType`, `weightEntryMode`, et `paceUnit` si pertinent) :

#### `ExerciseTrackingType`
1. `WEIGHT_REPS` : fonte, haltères, poulies, machines (charge + répétitions).
2. `BODYWEIGHT_REPS` : poids du corps pur (pompes, tractions strictes, burpees).
3. `WEIGHTED_BODYWEIGHT` : poids du corps lesté (`effectiveWeightKg = bodyWeightSnapshotKg + weightKg`).
4. `ASSISTED_BODYWEIGHT` : poids du corps assisté (`effectiveWeightKg = max(0.0, bodyWeightSnapshotKg - weightKg)`).
5. `TIME` : durée pure (gainage, planche, suspension, isométrie).
6. `DISTANCE_TIME` : distance + durée (course à pied, fractionné, natation, vélo, rameur) avec calcul d’allure/vitesse selon `PaceUnit` (`MIN_PER_KM`, `MIN_PER_100M`, `MIN_PER_500M`, `KM_PER_H`).
7. `WEIGHT_DISTANCE` : charge + distance (+ durée optionnelle : *farmer walk*, marche lestée/sac, *sled*).

#### `WeightEntryMode`
1. `TOTAL_LOAD` : charge totale soulevée (barre, machine, poids ajouté sur ceinture de lest).
2. `PER_DUMBBELL_BILATERAL` : mouvement bilatéral aux haltères (ex. développé couché haltères) — l’utilisateur saisit le poids **d’un seul haltère**. L’UI affiche explicitement `2 × 20 kg`, et le calcul de tonnage/volume utilise `2 × weightKg`.
3. `UNILATERAL_PER_SIDE` : mouvement unilatéral (ex. *Bulgarian split squat*, *row* unilatéral) — saisie par côté ; l’e1RM porte sur la charge par côté et le volume total peut comptabiliser la charge travaillée par série (précisé dans l’UI).

#### `PaceUnit` & Intervalles multi-sport
- `PaceUnit` définit l’unité d’allure ou de vitesse adaptée à chaque discipline :
  - `MIN_PER_KM` : course à pied, marche rapide ;
  - `MIN_PER_100M` : natation ;
  - `MIN_PER_500M` : rameur / ski-erg ;
  - `KM_PER_H` : vélo.
- Les **séances continues** (ex. `10 km` en `48 min`, `1500 m` crawl) et les **séances par intervalles / fractionné** (ex. `10 × 400 m` avec repos `90 s`, `4 × 200 m crawl` avec repos `30 s`) reposent nativement sur `ExerciseLog` + `SetLog` (`DISTANCE_TIME` + `restSeconds`), sans table parallèle.

---

## 4. Modèle de Données Room (Source de vérité sans doublons)

> **Principe anti-redondance** : aucune donnée saisie ou calculée n’est stockée en double entre deux tables. Les résumés journaliers et indicateurs dérivés sont calculés à la volée à partir des données brutes.

### 4.1 Enums principaux
- `MuscleGroup` : `CHEST`, `UPPER_BACK`, `LATS`, `LOWER_BACK`, `FRONT_DELTS`, `SIDE_DELTS`, `REAR_DELTS`, `BICEPS`, `TRICEPS`, `FOREARMS`, `ABS`, `OBLIQUES`, `QUADS`, `HAMSTRINGS`, `GLUTES`, `CALVES`, `ADDUCTORS`, `FULL_BODY`, `CARDIO`.
- `MovementPattern` : `HORIZONTAL_PUSH`, `VERTICAL_PUSH`, `HORIZONTAL_PULL`, `VERTICAL_PULL`, `SQUAT`, `HINGE`, `CARRY`, `CORE`, `ISOLATION`, `CONDITIONING`.
- `DifficultyLevel` : `BEGINNER`, `INTERMEDIATE`, `ADVANCED`.
- `RoutineGoal` : `STRENGTH`, `HYPERTROPHY`, `ENDURANCE`, `MAINTENANCE`, `LIGHT_REHAB`.
- `SessionStatus` : `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.
- `SessionType` : `STRENGTH`, `HYPERTROPHY`, `RUNNING`, `SWIMMING`, `CYCLING`, `ENDURANCE`, `SPORT`, `HYBRID`, `RECOVERY`.
- `PaceUnit` : `MIN_PER_KM`, `MIN_PER_100M`, `MIN_PER_500M`, `KM_PER_H`.
- `SetType` : `NORMAL`, `WARMUP`, `FAILURE`, `DROP_SET`, `AMRAP`.
- `RecordType` : `ESTIMATED_1RM`, `BEST_SET_WEIGHT`, `BEST_VOLUME`, `MAX_REPS`, `BEST_TIME`, `BEST_DISTANCE`, `BEST_PACE`.
- `MealType` : `BREAKFAST`, `LUNCH`, `DINNER`, `SNACK`, `PRE_WORKOUT`, `POST_WORKOUT`.
- `NutritionGoalType` : `BULK`, `MAINTENANCE`, `FAT_LOSS`, `PERFORMANCE`, `RECOMPOSITION`.
- `ValueSource` : `DATABASE`, `ESTIMATED`, `MANUAL_OVERRIDE`.
- `MediaType` : `NONE`, `IMAGE`, `GIF`, `VIDEO`.

### 4.2 Bloc Entraînement, Matériel & Récupération (Jalons 1–6)

1. **`EquipmentEntity`** (`equipment`)
   - `id` (PK), `name`, `category` (`BARBELL`, `DUMBBELL`, `MACHINE`, `BODYWEIGHT`, `KETTLEBELL`, `CABLE`, `BAND`, `CARDIO`, `SWIM`, `OTHER`), `isAvailable`, `notes`, `updatedAt`.
2. **`ExerciseEntity`** (`exercises`)
   - `id` (PK), `name`, `alternativeNames` (liste sérialisée pour recherche), `primaryMuscle: MuscleGroup`, `movementPattern: MovementPattern`, `trackingType: ExerciseTrackingType`, `weightEntryMode: WeightEntryMode`, `paceUnit: PaceUnit?` *(utilisé pour `DISTANCE_TIME` / `WEIGHT_DISTANCE`)*, `difficulty: DifficultyLevel`, `instructions`, `commonMistakes`, `variantsNotes`, `progressionNotes`, `tags`, `mediaPath` (URI/chemin local relatif `filesDir`), `mediaType: MediaType`, `mediaLicense`, `isBuiltIn: Boolean`, `isArchived: Boolean`, `updatedAt`.
3. **`ExerciseSecondaryMuscleCrossRef`** (`exercise_secondary_muscles`)
   - PK composite (`exerciseId`, `muscleGroup`), FK vers `exercises` (`CASCADE`), `weightFactor: Double = 0.5`.
4. **`ExerciseEquipmentCrossRef`** (`exercise_equipment`)
   - PK composite (`exerciseId`, `equipmentId`), FK vers `exercises` et `equipment`, `isRequired: Boolean = true`, `alternativeGroup: Int?` *(permet d’exprimer « barre OU haltères » pour un même mouvement)*.
5. **`RoutineEntity`** (`routines`)
   - `id` (PK), `name`, `goal: RoutineGoal`, `weeklyFrequency: Int`, `estimatedDurationMinutes: Int`, `notes`, `isActive: Boolean`, `isArchived: Boolean`, `updatedAt`.
6. **`RoutineEquipmentCrossRef`** (`routine_equipment`)
   - PK composite (`routineId`, `equipmentId`).
7. **`RoutineDayEntity`** (`routine_days`)
   - `id` (PK), `routineId` (FK `routines` `CASCADE`), `name`, `dayOfWeek: Int?` (1–7 optionnel), `orderIndex: Int`, `notes`.
8. **`RoutineExerciseEntity`** (`routine_exercises`)
   - `id` (PK), `routineDayId` (FK `routine_days` `CASCADE`), `exerciseId` (FK `exercises` `RESTRICT`), `orderIndex: Int`, `supersetGroupId: String?`, `targetSets: Int`, `targetRepsMin: Int?`, `targetRepsMax: Int?`, `targetWeightKg: Double?`, `targetDurationSeconds: Int?`, `targetDistanceMeters: Double?`, `targetRpe: Double?`, `restSeconds: Int`, `notes`.
9. **`WorkoutSessionEntity`** (`workout_sessions`)
   - `id` (PK), `routineId: String?` (FK `SET_NULL`), `routineDayId: String?` (FK `SET_NULL`), `name`, `date: LocalDate`, `startedAt: Instant`, `endedAt: Instant?`, `sessionType: SessionType`, `status: SessionStatus`, `sessionRpe: Double?` (1–10), `preFatigueLevel: Int?` (1–5), `isDeload: Boolean = false`, `notes`, `updatedAt`.
   - *Champs optionnels préparés pour l’extension Garmin / capteurs* : `externalSource: String?`, `externalId: String?`, `avgHeartRate: Int?`, `maxHeartRate: Int?`, `elevationGainMeters: Double?`.
10. **`ExerciseLogEntity`** (`exercise_logs`)
    - `id` (PK), `workoutSessionId` (FK `workout_sessions` `CASCADE`), `exerciseId` (FK `exercises` `RESTRICT`), `orderIndex: Int`, `supersetGroupId: String?`, `notes`.
11. **`SetLogEntity`** (`set_logs`)
    - `id` (PK), `exerciseLogId` (FK `exercise_logs` `CASCADE`), `setNumber: Int`, `setType: SetType` *(par défaut `NORMAL`)*, `reps: Int?`, `weightKg: Double?`, `bodyWeightSnapshotKg: Double?`, `durationSeconds: Int?`, `distanceMeters: Double?`, `rir: Int?` *(0–4 reps en réserve ; `rpe = 10 - rir` dérivé si besoin)*, `restSeconds: Int?`, `isCompleted: Boolean`, `isFailed: Boolean`, `notes`, `completedAt: Instant?`.
12. **`PersonalRecordEntity`** (`personal_records`)
    - `id` (PK), `exerciseId` (FK `exercises` `CASCADE`), `recordType: RecordType`, `value: Double`, `date: LocalDate`, `setLogId: String?` (FK `SET_NULL`), `workoutSessionId: String?` (FK `SET_NULL`).
13. **`BodyMetricEntity`** (`body_metrics`)
    - `id` (PK), `date: LocalDate` (indexé), `weightKg: Double?`, `waistCm: Double?`, `armCm: Double?`, `chestCm: Double?`, `thighCm: Double?`, `calfCm: Double?`, `notes`, `updatedAt`.
14. **`DailyCheckInEntity`** (`daily_check_ins`)
    - `id` (PK), `date: LocalDate` (`UNIQUE`), `sleepHours: Double?`, `sleepQuality: Int?` (1–5), `energyLevel: Int?` (1–5), `stressLevel: Int?` (1–5), `sorenessLevel: Int?` (1–5), `painNotes: String?`, `waterMl: Int = 0`, `notes`, `updatedAt`.
    - *Champ optionnel préparé pour l’extension Garmin / capteurs* : `restingHeartRate: Int?`.
    - *Note* : le sommeil, l’énergie, le stress, les courbatures et l’hydratation vivent ici (pas en double dans `BodyMetricEntity` ni `WorkoutSessionEntity`).
15. **`AppMetadataEntity`** (`app_metadata`)
    - `key` (PK), `value`, `updatedAt: Instant`.
    - Utilisée dès le Jalon 0/1 pour le suivi interne de version du seed, l’état d’initialisation et les métadonnées locales de sauvegarde.

### 4.3 Bloc Nutrition (Jalons 7–8)

15. **`FoodEntity`** (`foods`)
    - `id` (PK), `name`, `brand: String?`, `barcode: String?` (indexé), `source` (`MANUAL`, `CSV_IMPORT`, `JSON_IMPORT`, `OPEN_FOOD_FACTS`, `USER`), `referenceAmount: Double = 100.0`, `referenceUnit` (`GRAM` ou `MILLILITER`), `densityGramsPerMl: Double?`, `kcalPer100: Double`, `proteinPer100: Double`, `carbsPer100: Double`, `fatPer100: Double`, `fiberPer100: Double?`, `sugarsPer100: Double?`, `starchPer100: Double?`, `sodiumMgPer100: Double?`, `potassiumMgPer100: Double?`, `calciumMgPer100: Double?`, `ironMgPer100: Double?`, `magnesiumMgPer100: Double?`, `zincMgPer100: Double?`, `vitaminDUgPer100: Double?`, `isFavorite: Boolean`, `isVerifiedByUser: Boolean`, `isArchived: Boolean`, `notes`, `updatedAt`.
16. **`FoodServingEntity`** (`food_servings`)
    - `id` (PK), `foodId` (FK `foods` `CASCADE`), `label` *(ex. « 1 tranche », « 1 dosette »)*, `quantity: Double`, `unit: String`, `equivalentBaseAmount: Double` *(en `g` ou `ml` selon `FoodEntity.referenceUnit`)*.
17. **`RecipeEntity`** (`recipes`)
    - `id` (PK), `name`, `servingsCount: Double`, `instructions`, `tags`, `isArchived: Boolean`, `updatedAt`.
    - *Note* : les valeurs nutritionnelles d’une recette sont calculées depuis `RecipeIngredientEntity` + `FoodEntity`, jamais stockées en double sur `RecipeEntity`.
18. **`RecipeIngredientEntity`** (`recipe_ingredients`)
    - `id` (PK), `recipeId` (FK `recipes` `CASCADE`), `foodId` (FK `foods` `RESTRICT`), `quantity: Double`, `unit: String`, `baseAmountGramsOrMl: Double`.
19. **`MealEntity`** (`meals`)
    - `id` (PK), `date: LocalDate` (indexé), `mealType: MealType`, `loggedAt: Instant`, `notes`.
20. **`MealItemEntity`** (`meal_items`)
    - `id` (PK), `mealId` (FK `meals` `CASCADE`), `foodId: String?` (FK `SET_NULL`), `recipeId: String?` (FK `SET_NULL`), `displayNameSnapshot: String`, `quantity: Double`, `unit: String`, `baseAmountGramsOrMl: Double`, `kcalSnapshot: Double`, `proteinSnapshot: Double`, `carbsSnapshot: Double`, `fatSnapshot: Double`, `fiberSnapshot: Double`, `microsSnapshotJson: String?`, `valueSource: ValueSource`.
    - **Contrainte d’intégrité** : validation stricte (SQL `CHECK` + DAO) qu’exactement un des deux champs `foodId` / `recipeId` est non nul. Le **snapshot** garantit qu’une modification ultérieure d’un aliment ou d’une recette n’altère jamais l’historique passé.
21. **`MealTemplateEntity`** (`meal_templates`) & **`MealTemplateItemEntity`** (`meal_template_items`)
    - Repas types réutilisables (copie vers `MealEntity` + `MealItemEntity` en un geste).
22. **`NutritionGoalEntity`** (`nutrition_goals`)
    - `id` (PK), `startDate: LocalDate`, `endDate: LocalDate?`, `goalType: NutritionGoalType`, `targetKcal: Int`, `targetProteinG: Int`, `targetCarbsG: Int`, `targetFatG: Int`, `targetFiberG: Int`, `maxSodiumMg: Int?`, `targetWaterMl: Int`, `useTrainingDaySplit: Boolean`, `trainingDayKcalDelta: Int`, `trainingDayCarbsDeltaG: Int`, `isActive: Boolean`, `updatedAt`.

### 4.4 Modèles calculés à la volée (Domain, non persistés)
- `DailyNutritionSummary` : totaux consommés du jour, micronutriments suivis, eau (`DailyCheckInEntity`), poids (`BodyMetricEntity`), écart vs `NutritionGoalEntity` (incluant modulation training/repos si active).
- `TrainingDayNutritionContext` : séances du jour (`WorkoutSessionEntity`), classification (`REST`, `STRENGTH`, `HYPERTROPHY`, `ENDURANCE`, `CARDIO`, `SPORT`), apports pré-séance et post-séance.
- `AdaptiveTdeeEstimate` : TDEE empirique calculé + niveau de couverture des données + intervalle de confiance qualitatif.
- `TrendReport` : moyennes 7 / 14 / 30 / 90 jours et alertes composites.

---

## 5. Règles Métier, Calculs & Moteur Déterministe

Toute la logique ci-dessous réside dans `domain` et est couverte par des **tests unitaires purs** indépendants de l’UI et de Room.

### 5.1 Calculs d’entraînement
- **Poids effectif d’une série** :
  - `WEIGHT_REPS` : `weightKg` (avec multiplicateur `× 2` pour le tonnage si `PER_DUMBBELL_BILATERAL`).
  - `BODYWEIGHT_REPS` : `bodyWeightSnapshotKg` (si renseigné, sinon 0 pour le tonnage et suivi aux reps).
  - `WEIGHTED_BODYWEIGHT` : `(bodyWeightSnapshotKg ?: 0.0) + (weightKg ?: 0.0)`.
  - `ASSISTED_BODYWEIGHT` : `max(0.0, (bodyWeightSnapshotKg ?: 0.0) - (weightKg ?: 0.0))`.
- **1RM estimé (e1RM)** :
  - `reps == 1` → `effectiveWeight`.
  - **Epley** (`reps >= 2`) : `effectiveWeight * (1.0 + reps / 30.0)`.
  - **Brzycki** (`2 <= reps <= 12`) : `effectiveWeight * (36.0 / (37.0 - reps))` ; au-delà de 12 reps, repli explicite sur Epley ou indication de faible précision.
- **Volume** :
  - Seules les séries `isCompleted == true` et `setType != SetType.WARMUP` comptent dans les séries effectives et le tonnage.
  - **Volume hebdomadaire par groupe musculaire** : `+1.0` série effective pour `primaryMuscle`, `+weightFactor` (défaut `+0.5`) pour chaque muscle de `ExerciseSecondaryMuscleCrossRef`.
- **Records personnels (PR)** :
  - Recalculés/mis à jour de manière déterministe lors de la validation, modification ou suppression d’une série/séance pour ne jamais laisser de PR orphelin ou faux.
- **Détection de stagnation** :
  - Évaluée sur un exercice donné hors échauffements et hors séances `isDeload == true`.
  - Stagnation signalée si sur les `>= 3` dernières séances complétées (dans une fenêtre de 6 semaines), **ni le meilleur e1RM ni le volume effectif de l’exercice n’ont progressé** à RPE moyen comparable (`|ΔRPE| <= 1.0`) — en excluant les faux positifs où la charge/reps restent identiques mais le RPE baisse nettement.

### 5.2 Moteur de programmation déterministe (`WorkoutGeneratorEngine`)
- **Deux modes complémentaires** :
  1. **Générateur de programme hebdomadaire** (`N` séances/semaine selon objectif et matériel disponible, enregistrable directement en `Routine`).
  2. **Générateur de séance unique** (séance ponctuelle adaptée au temps dispo, au matériel et à la fatigue).
- **Contrat d’entrée (`WorkoutGenerationRequest`)** :
  - `goal: RoutineGoal`, `availableSessionsPerWeek: Int`, `availableMinutes: Int`, `availableEquipmentIds: Set<String>`, `targetMuscleGroups: Set<MuscleGroup>`, `fatigueLevel: Int` (1–5), `recentHistoryWindowDays: Int`, `excludedExerciseIds / painConstraints`.
- **Contrat de sortie (`GeneratedWorkout`)** :
  - `items: List<GeneratedWorkoutItem>` (exercice, séries, plage de reps, charge suggérée, repos, ordre), `estimatedDurationMinutes: Int`, `decisions: List<DecisionReason>` (justifications structurées et concises en français).
- **5 règles explicites** :
  1. **Filtrage strict** : uniquement les exercices compatibles avec `availableEquipmentIds` (en tenant compte des `alternativeGroup`) et hors contraintes/douleurs.
  2. **Récupération 48 h** : pénaliser ou écarter les exercices dont le `primaryMuscle` a déjà reçu un volume significatif dans les dernières 48 h (sauf séance full-body légère ou explicitement forcé).
  3. **Budget temps** : estimation ~`3 min` par série effective polyarticulaire, ~`2 min` par série isolation (+ ~`5 min` de mise en route), ajustement automatique du nombre de séries/exercices pour tenir dans `availableMinutes`.
  4. **Ordonnancement** : exercices polyarticulaires principaux en début de séance → polyarticulaires secondaires → isolations → gainage / conditioning.
  5. **Modulation volume & fatigue + Double progression** : respect d’une fourchette saine de volume hebdomadaire par muscle ; si `fatigueLevel >= 4/5` (ou sommeil très dégradé dans le dernier `DailyCheckIn`), réduction du volume de **20–30 %** et baisse du RPE cible ; proposition de charge/reps issue de la dernière perf valide selon la règle de double progression.

### 5.3 Calculs Nutrition, Poids lissé & TDEE adaptatif
- **Conversions** : conversion des portions (`FoodServingEntity` ou unités standard `g`/`kg`/`ml`/`L`) vers la base (`g` ou `ml`, avec `densityGramsPerMl` si conversion `g ↔ ml`).
- **Poids lissé** :
  - Moyennes glissantes simples sur **7 jours** et **14 jours**.
  - **EWMA** (*Exponentially Weighted Moving Average*) : $\text{EWMA}_t = \alpha \cdot w_t + (1 - \alpha) \cdot \text{EWMA}_{t-1}$ avec $\alpha = 0.12$ par défaut.
- **TDEE empirique adaptatif** :
  - Calculé sur une fenêtre de **14 à 28 jours** lorsque le seuil minimum est atteint (`>= 10` jours alimentaires valides et `>= 6` pesées sur 14 jours) :
    $$\text{TDEE}_{\text{estimé}} = \overline{\text{kcal}} - \frac{(\text{EWMA}_{\text{fin}} - \text{EWMA}_{\text{début}}) \times 7700}{\Delta \text{jours}}$$
  - Ne modifie **jamais** `NutritionGoalEntity` automatiquement ; peut uniquement afficher une suggestion chiffrée soumise à validation manuelle.
- **Lien Entraînement-Nutrition & Alertes composites** :
  - Détection automatique de la nature du jour (`REST`, `STRENGTH`, `HYPERTROPHY`, `ENDURANCE`, `CARDIO`, `SPORT`) via `WorkoutSessionEntity`.
  - Calcul des apports péri-entraînement (`PRE_WORKOUT`, `POST_WORKOUT` ou fenêtre temporelle autour de `startedAt` / `endedAt`).
  - Les analyses de tendance (7 / 14 / 30 / 90 j) et alertes exigent un seuil minimal de fiabilité (**`>= 14` jours avec `>= 70 %` de jours renseignés**).
  - Alerte composite transparente (ex. : *déficit moyen > 400 kcal/j + baisse du poids lissé + baisse d’e1RM ou hausse du RPE sur 2 semaines*).
- **Mention discrète obligatoire** : l’UI nutrition rappelle sobrement que les valeurs alimentaires et les estimations de dépense énergétique (TDEE) comportent une marge d’incertitude.

---

## 6. Ergonomie Salle de Sport, Timer & Écrans

### 6.1 Saisie rapide pendant l’entraînement (`< 3` interactions)
- **Disposition terrain** : une vue scrollable unique regroupant tous les exercices de la séance sous forme de sections repliables, avec une barre de contrôle du chronomètre ancrée dans le tiers inférieur (usage à une main).
- **Pré-remplissage intelligent** : chaque série d’un exercice est pré-remplie avec les valeurs de la dernière séance correspondante, et affiche un rappel discret en ligne (*« Préc. : 80 kg × 8 @8 »*).
- **Validation en 1 tap & Timer auto** : un tap sur la case de validation enregistre la série (type `NORMAL` par défaut ; pas d’encombrement échauffement) et **démarre automatiquement le chronomètre de repos** (durée par défaut configurable, boutons `+30s` / `Passer` directement accessibles). Le **RIR (0–4 reps en réserve)** est accessible en 1 tap sur la ligne de série.
- **Souplesse en séance & Routine** : possibilité à tout moment de **passer (skip)** un exercice prévu, de le **remplacer en un geste par un exercice similaire** (même groupe musculaire principal / matériel disponible), ou d’**ajouter** un exercice imprévu. Si la séance provient d’une routine et a été modifiée, Cadence laisse la routine d’origine intacte par défaut et **propose en fin de séance de la mettre à jour**.
- **Ajustements sans clavier système** : steppers rapides `-2.5 / +2.5 kg` (pas configurable dans DataStore), `-1 / +1 rep`, et un pavé numérique compact intégré à l’écran évitant au clavier Android de masquer la liste des séries.
- **Duplication & Supersets** : bouton « + Copier dernière série » en 1 tap ; regroupement visuel clair par `supersetGroupId` (alternance fluide entre les exercices liés).
- **Ergonomie à une main** : actions principales ancrées en bas d’écran ; zones tactiles `>= 48 dp` ; option `Keep Screen On` (`FLAG_KEEP_SCREEN_ON`) activable pendant la séance.
- **Calculateur de disques (Plate Calculator)** : accessible en 1 tap sur la charge (barre 20 kg par défaut + disques standard `1,25 / 2,5 / 5 / 10 / 15 / 20 kg`, configurables dans Paramètres → décomposition visuelle par côté).
- **Survie au *process death*** : chaque série créée, modifiée ou cochée est persistée immédiatement dans Room (`WorkoutSession.status = IN_PROGRESS`). Au redémarrage de l’app, un bandeau permanent permet de reprendre la séance exactement où elle s’est arrêtée.

### 6.2 Timer de repos fiable
- Implémenté dans un **`ForegroundService`** dédié (`FOREGROUND_SERVICE_SPECIAL_USE` / `POST_NOTIFICATIONS` sur Android 13+).
- Décompte calculé à partir d’une horloge monotone (`endElapsedRealtime = SystemClock.elapsedRealtime() + durationMs`) : aucune dérive si l’écran est verrouillé ou l’app mise en arrière-plan.
- Notification persistante affichant le temps restant + actions directes **`+30s`** et **`Passer`**.
- Fin de repos : vibration configurable + alerte sonore courte utilisant l’*audio focus ducking* (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) pour ne pas couper la musique en cours.

### 6.3 Bibliothèque initiale & Médias locaux
- **`assets/default_exercises.json`** : ~60 exercices fondamentaux multi-sport rédigés en français : musculation polyarticulaire et isolation (barre, haltères, poulie, machines, poids du corps pur/lesté/assisté), gainage/core, et disciplines d’endurance (course continue, fractionné, natation crawl/brasse/dos/éducatifs, vélo, rameur, corde à sauter, *farmer walk*).
- Import idempotent au premier lancement (`isBuiltIn = true`) sans jamais écraser les exercices créés ou modifiés par l’utilisateur.
- Support d’images, GIF animés (`coil-gif`) et vidéos locales pointées via URI SAF copiée dans le stockage privé de l’application (`filesDir/media/`) pour éviter les pertes de permissions URI.

### 6.4 Architecture des écrans & Navigation
Navigation principale sobre à 4 onglets (l’onglet **Nutrition** est activé au Jalon 7) :
1. **Accueil** : séance du jour (routine active ou séance libre rapide), bandeau de reprise si séance en cours, rappel check-in du jour, résumé hebdomadaire, puis au Jalon 7/8 aperçu nutritionnel en un coup d’œil (`kcal / protéines / glucides / lipides / fibres restantes`, poids du jour, tendance EWMA, alertes).
2. **Entraînement** : lancement séance libre / depuis routine, gestion des **Routines**, **Bibliothèque d’exercices**, **Matériel**, **Générateur déterministe** (Jalon 6), **Historique** des séances.
3. **Nutrition** *(Jalon 7–8)* : Journal alimentaire du jour (macros/fibres/eau en avant, micronutriments repliés par défaut), Ajout rapide (favoris, récents, code-barres offline), Repas types, Recettes, Objectifs nutritionnels, Analyse & lien entraînement-nutrition.
4. **Progression** : Historique par exercice, graphiques Vico (charge, volume, reps, e1RM), PR automatiques, alertes stagnation, suivi mensurations & tendance de poids (EWMA).
5. **Écrans transverses** : **Séance en cours** (plein écran focalisé), **Paramètres**, **Sauvegarde & Export** (JSON/CSV via SAF).

---

## 7. Sauvegarde, Portabilité & Couche IA Optionnelle

### 7.1 Sauvegarde & Portabilité (Jalon 5, étendu Nutrition au Jalon 8)
- **Export JSON complet versionné** : enveloppe racine contenant `exportSchemaVersion`, `exportedAt`, `appVersion`, et l’ensemble des tables sérialisées proprement.
- **Import JSON via SAF** avec prévisualisation (comptage d’éléments + vérification de version) et choix explicite :
  - `REPLACE_ALL` : crée automatiquement une sauvegarde JSON de sécurité horodatée dans le stockage interne avant de remplacer la base.
  - `MERGE_BY_UUID` : fusion sans perte basée sur `id` (UUID) et comparaison de `updatedAt`.
- **Sauvegarde automatique optionnelle** : possibilité de définir un dossier SAF local dans lequel Cadence écrit automatiquement un snapshot JSON après chaque séance terminée (prêt pour Syncthing / Nextcloud / PC).
- **Exports CSV** dédiés (`workout_sets.csv`, `body_metrics.csv`, puis `nutrition_daily.csv`, `foods.csv`), propres pour analyse externe (LibreOffice, Python, Excel).

### 7.2 Couche IA isolée (`ai` — Jalon 9)
- Interface centrale **`AiAssistant`** avec implémentations interchangeables (orientée **prédiction de charges et progression** à partir de l’historique, **sans chatbot embarqué**) :
  - `NoAiAssistant` (activée par défaut : prédictions déterministes uniquement, zéro dépendance) ;
  - `CloudApiAiAssistant` (opt-in via clé API fournie par l’utilisateur, ex. Gemini API / modèle gratuit ou inclus, uniquement sur clic explicite) ;
  - `RemoteLocalAiAssistant` (optionnel : serveur Ollama / `llama.cpp` sur le réseau local) ;
  - `OnDeviceAiAssistant` (optionnel : MediaPipe LLM dans un module `:ai` séparé).
- **Périmètre autorisé** : prédire/suggérer les charges et répétitions cibles de la prochaine séance selon l’historique et la fatigue, suggérer une variante selon le matériel, résumer des tendances simples (entraînement / récupération).
- **Interdictions strictes (garde-fous)** :
  - Jamais source de vérité ;
  - Jamais d’écriture directe en base Room sans confirmation explicite de l’utilisateur ;
  - Jamais de génération de programme en contournant les règles de `WorkoutGeneratorEngine` ;
  - Jamais de diagnostic médical, de blessure ou de trouble alimentaire ;
  - Jamais d’imposition d’un déficit calorique ;
  - Toute estimation nutritionnelle suggérée par IA doit afficher explicitement son niveau d’incertitude et être marquée `ValueSource.ESTIMATED`.

### 7.3 Intégration montre Garmin (extension optionnelle)
Garmin Connect ne fournit pas d’API cloud publique ouverte aux développeurs indépendants (accès réservé aux programmes partenaires B2B). Deux pistes propres, fiables et sans cloud tiers sont prévues pour importer les données d’une montre Garmin :

1. **Health Connect (natif Android 14+ — lecture seule opt-in)** :
   - L’application Garmin Connect synchronise automatiquement en sens unique vers Health Connect sur le téléphone : séances sportives (distance, vitesse/allure, dénivelé, fréquence cardiaque, cadence, coups en natation), durée et phases de sommeil, fréquence cardiaque au repos, pas quotidiens, poids/masse grasse si renseignés.
   - *Limite Garmin connue* : Garmin n’exporte pas vers Health Connect ses métriques propriétaires (*Body Battery*, *HRV Status*, *Training Readiness*, *VO2 Max*).
   - Cadence peut importer ces données localement sur autorisation explicite de l’utilisateur (sans envoi externe), avec déduplication par `externalId`.
   - **Règle de fusion** : crée une séance cardio/endurance automatiquement, sauf si une séance prévue/non terminée du même type existe le même jour (auquel cas Cadence propose de l’y lier).
2. **Import de fichiers `.FIT` / `.GPX` via SAF (100 % offline)** :
   - Import manuel de fichiers d’activités `.FIT` (format binaire natif Garmin) ou `.GPX` exportés depuis Garmin Connect ou copiés en USB depuis la montre.
   - Fonctionne sur tous les appareils (`minSdk 26`), y compris sans Health Connect ni Google Play Services (ex. GrapheneOS).
