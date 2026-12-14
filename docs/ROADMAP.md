# Cadence — Feuille de Route Incrémentale (`ROADMAP.md`)

> Ce document découpe le développement de **Cadence** en **10 jalons verticaux** (du Jalon 0 au Jalon 9) alignés sur la [SPEC.md](./SPEC.md).
> Chaque jalon produit une application **qui compile, passe les tests et peut être utilisée sur téléphone**.

---

## Règle d’or — Definition of Done (commune à tous les jalons)

Un jalon n’est validé que lorsque les 4 critères suivants sont respectés :
1. **`./gradlew assembleDebug`** compile sans erreur.
2. **`./gradlew testDebugUnitTest`** passe à 100 % sur toute la logique métier existante et nouvelle.
3. **Propreté & Zéro code mort** : aucune table, DAO ou écran d’un jalon futur n’est créé en avance ; aucune chaîne UI n’est codée en dur hors `strings.xml` ; aucune régression sur les jalons déjà livrés.
4. **Migrations Room vérifiées** : dès que la version du schéma Room évolue après le Jalon 1, une migration explicite est fournie avec export du schéma dans `app/schemas/` et testée via `MigrationTestHelper`.

---

## Jalon 0 — Socle Android compilable
- **Objectif** : Mettre en place l’environnement de compilation et une base projet propre, saine et sans dépendances Play Services.
- **Périmètre fonctionnel** :
  - Installation légère sans `sudo` dans `~/Android` : **JDK 21 portable** (Eclipse Temurin dans `~/Android/jdk-21`) + **Android SDK** (`cmdline-tools`, `platform-tools`, `platforms;android-35`, `build-tools;35.0.0` dans `~/Android/Sdk`) et configuration de `local.properties`.
  - Structure Gradle Kotlin DSL (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`) avec KSP, Kotlin 2.x et toolchain JDK 21.
  - Configuration Hilt, Room (`exportSchema = true`), DataStore Preferences, Navigation Compose type-safe (`@Serializable`), Material 3 sombre par défaut (et thème clair optionnel).
  - Manifeste sécurisé : `android:allowBackup="false"`, `data_extraction_rules.xml` vide, **0 permission `INTERNET`**.
  - Coquille UI fonctionnelle : navigation entre onglets provisoires (**Accueil**, **Entraînement**, **Progression**) + accès **Paramètres** et squelette `strings.xml` en français.
  - Squelette packages : `core`, `data`, `domain`, `ui`.
- **Composants créés** : `CadenceApplication`, `MainActivity`, `CadenceDatabase` (`AppMetadataEntity`, `AppMetadataDao`, export schéma Room v1), `UserPreferencesRepository` (DataStore), `CadenceTheme`, `AppNavHost`.
- **Tests unitaires attendus** : tests de base `core` (formatage unités `kg`/`lbs`, formatage des allures `PaceUnit` : `min/km`, `min/100m`, `min/500m`, `km/h`, conversion dates `LocalDate` / `Instant`).
- **Livrable testable** : APK installable affichant le shell Material 3 sombre et la navigation.

---

## Jalon 1 — Bibliothèque d’exercices, Matériel & Seed (~60 exercices FR)
- **Objectif** : Disposer d’un catalogue complet, filtrable et extensible d’exercices multi-sport et de matériel.
- **Périmètre fonctionnel** :
  - Modèle multi-sport complet (`ExerciseTrackingType`, `WeightEntryMode`, `PaceUnit`) et relations muscles secondaires / matériel alternatif (`alternativeGroup`).
  - Import idempotent au premier lancement de `assets/default_exercises.json` (~60 exercices fondamentaux multi-sport en français : musculation fonte/haltères/machines/poids du corps, gainage, course/fractionné, natation, vélo, rameur) + jeu de matériel par défaut.
  - Écran Bibliothèque : recherche instantanée, filtres par muscle principal, matériel disponible, type de mouvement, type de suivi et difficulté.
  - Fiche détaillée d’exercice (instructions, erreurs courantes, variantes, progressions, médias locaux via Coil / `coil-gif` / lecteur local).
  - CRUD complet d’exercices personnalisés (avec copie locale des médias choisis par SAF dans `filesDir/media/`) + archivage.
  - Gestion du matériel disponible (`Equipment`) + Import/Export JSON de la bibliothèque d’exercices via SAF.
- **Entités & Composants** : `EquipmentEntity`, `ExerciseEntity`, `ExerciseSecondaryMuscleCrossRef`, `ExerciseEquipmentCrossRef`, DAOs, `ExerciseRepository`, `SeedDatabaseCallback`, `ExerciseJsonSerializer`.
- **Tests unitaires attendus** :
  - Filtrage multicritères et recherche d’exercices ;
  - Validation import/export JSON d’exercices (cas valides, doublons, JSON malformé géré sans crash) ;
  - Cohérence du fichier `default_exercises.json` (unicité IDs, champs requis valides).
- **Livrable testable** : consultation, création, édition, archivage et import/export d’exercices avec médias locaux.

---

## Jalon 2 — Séance active (MVP utilisable en salle) & Historique
- **Objectif** : Rendre l’application **réellement utilisable en salle de sport** dès ce jalon.
- **Périmètre fonctionnel** :
  - Démarrer une séance libre à vide, vue scrollable unique à sections d’exercices repliables, ajouter/réordonner/**passer (skip)**/**remplacer par un exercice similaire** (même muscle principal) des exercices, créer ou dissocier des supersets (`supersetGroupId`).
  - Saisie ultra-rapide en `< 3` interactions : pré-remplissage depuis la dernière séance valide, rappel discret *« Préc. : … »*, validation en 1 tap, steppers rapides (`±2.5 kg` configurable, `±1 rep`), pavé numérique compact intégré, duplication de la dernière série en 1 tap, saisie fluide adaptée aux 7 `ExerciseTrackingType` (séances continues et fractionnées en course/natation/vélo/rameur avec calcul d’allure automatique via `PaceUnit`, et mode par haltère `2 × X kg`).
  - Calculateur de disques intégré à la saisie de charge (barre 20 kg + disques `1,25 / 2,5 / 5 / 10 / 15 / 20 kg` par défaut) + option `Keep Screen On`.
  - **Persistance immédiate** en Room à chaque série (`status = IN_PROGRESS`) et bandeau de reprise après *process death* / redémarrage.
  - **Timer de repos fiable** : `ForegroundService` basé sur `SystemClock.elapsedRealtime()`, **démarrage automatique à la validation d’une série**, barre de contrôle ancrée en bas + notification persistante (`+30s`, `Passer`), vibration + signal sonore en audio ducking.
  - Enregistrement RPE, type de série (`NORMAL`, `WARMUP`, `FAILURE`, `DROP_SET`, `AMRAP`), échec, notes, RPE global / pré-fatigue de séance et check-in quotidien rapide (sommeil, énergie, stress, douleurs, eau).
  - Écran Historique des séances + fiche détail (édition/suppression sécurisée).
- **Entités & Composants** : `WorkoutSessionEntity`, `ExerciseLogEntity`, `SetLogEntity`, `DailyCheckInEntity`, DAOs, `WorkoutRepository`, `RestTimerService`, `PlateCalculatorUseCase`, `ActiveWorkoutViewModel`, `HistoryViewModel`.
- **Tests unitaires attendus** :
  - `PlateCalculatorUseCase` (barre 20 kg / 15 kg / configurable, disques limités, restes) ;
  - Calculs de poids effectif (`PER_DUMBBELL_BILATERAL`, `WEIGHTED_BODYWEIGHT`, `ASSISTED_BODYWEIGHT`) ;
  - Machine à états du timer (calcul temps restant via horloge monotone, `+30s`, pause/skip).
- **Livrable testable** : enchaîner une vraie séance en salle avec chronomètre en arrière-plan et consulter son historique.

---

## Jalon 3 — Routines & Accueil entraînement
- **Objectif** : Structurer ses programmes hebdomadaires et lancer la séance du jour en un tap.
- **Périmètre fonctionnel** :
  - Création/édition d’une routine (objectif, fréquence, durée cible, matériel, notes) et de ses jours/séances (`RoutineDay`).
  - Ajout d’exercices cibles (séries, plage de reps ou durée/distance, charge cible optionnelle, RPE cible, repos, supersets), réordonnancement.
  - Duplication d’une routine, archivage, sélection d’une routine active.
  - Démarrer une séance directement depuis un jour de routine (pré-remplissage des exercices, séries cibles et dernière perf connue).
  - Écran **Accueil** (v1 entraînement) : séance suggérée du jour selon la routine active, résumé hebdomadaire (séances faites / objectif), rappel check-in du jour, rappels locaux optionnels via WorkManager si activés.
- **Entités & Composants** : `RoutineEntity`, `RoutineEquipmentCrossRef`, `RoutineDayEntity`, `RoutineExerciseEntity`, DAOs, `RoutineRepository`, `HomeViewModel`, `RoutinesViewModel`.
- **Tests unitaires attendus** :
  - Duplication profonde d’une routine (nouveaux UUIDs conservant ordre, cibles et supersets) ;
  - Sélection de la prochaine séance suggérée de la routine active ;
  - Migration Room v1 → v2 testée avec `MigrationTestHelper` (si le schéma évolue).
- **Livrable testable** : gérer un programme complet (ex. PPL ou Half-Body) et lancer chaque séance depuis l’Accueil.

---

## Jalon 4 — Progression, PR automatiques & Suivi corporel
- **Objectif** : Transformer les données saisies en indicateurs de progression fiables et lisibles.
- **Périmètre fonctionnel** :
  - Calcul du **1RM estimé** (Epley et Brzycki, gestion explicite des séries longues et du poids du corps lesté/assisté).
  - Calcul du volume total (tonnage et séries effectives) par séance, semaine et groupe musculaire (`+1.0` principal, `+0.5` secondaire).
  - Détection et enregistrement automatique des **Records Personnels** (`PersonalRecordEntity`), avec recalcul propre en cas d’édition ou suppression de série/séance.
  - **Détection de stagnation** : e1RM et volume plats sur `>= 3` séances consécutives à RPE comparable (hors échauffements et deload).
  - Suivi des mesures corporelles (`BodyMetricEntity` : poids, tour de taille, bras, poitrine, cuisse, mollet) + calcul du poids lissé (**moyenne glissante 7 j / 14 j + EWMA**).
  - Écran **Progression** avec graphiques **Vico** (e1RM, charge max, reps, volume hebdo, poids brut vs EWMA) et historique par exercice.
- **Entités & Composants** : `PersonalRecordEntity`, `BodyMetricEntity`, `OneRmCalculator`, `VolumeCalculator`, `PersonalRecordEvaluator`, `StagnationDetector`, `WeightTrendCalculator`, `ProgressViewModel`.
- **Tests unitaires attendus** :
  - Formules Epley & Brzycki + bornes limites (`reps = 1`, `reps > 12`, poids du corps lesté/assisté) ;
  - Volume par muscle (pondération `1.0` / `0.5`, exclusion `WARMUP`, doublement `PER_DUMBBELL_BILATERAL`) ;
  - Détection PR et non-régression lors d’édition/suppression ;
  - Détection stagnation (vrai plateau vs baisse de RPE vs deload) ;
  - Moyennes glissantes 7 j / 14 j et EWMA (`alpha = 0.12`).
- **Livrable testable** : visualiser ses courbes de progression, ses records et son poids lissé sur téléphone.

---

## Extension Garmin (priorisée juste après le Jalon 4)
- **Objectif** : Enrichir Cadence avec les séances cardio/natation et les données de récupération issues d’une montre Garmin, sans cloud tiers.
- **Périmètre fonctionnel** :
  - **Import `.FIT` / `.GPX` via SAF (100 % offline)** : parser local des activités Garmin (course, natation, vélo, dénivelé, FC moyenne/max, allure) avec déduplication via `externalSource` / `externalId`.
  - **Lecteur Health Connect (Android 14+ opt-in)** : lecture locale sur autorisation des séances, sommeil, fréquence cardiaque au repos et pas synchronisés par Garmin Connect.
- **Tests unitaires attendus** : parsing `.FIT`/`.GPX`, mappage vers `WorkoutSessionEntity`/`SetLogEntity`, et déduplication d’imports répétés.

---

## Jalon 5 — Sauvegarde complète, Export CSV & Paramètres
- **Objectif** : Garantir la portabilité totale des données et la personnalisation terrain.
- **Périmètre fonctionnel** :
  - Export complet JSON versionné (`exportSchemaVersion`) vers un dossier ou fichier choisi via **SAF**.
  - Import JSON via SAF avec écran de prévisualisation et choix explicite `REPLACE_ALL` (sauvegarde locale automatique préalable) ou `MERGE_BY_UUID` (`updatedAt`).
  - Sauvegarde manuelle rapide dans un dossier SAF mémorisé.
  - Export CSV dédié (`workout_sets.csv`, `body_metrics.csv`).
  - Écran **Paramètres** complet : unités (`kg` / `lbs`), pas d’incrément rapide, configuration barre & jeu de disques, thème sombre/clair, `Keep Screen On`, configuration timer (son/vibration), rappels WorkManager optionnels.
- **Composants créés** : `FullBackupSerializer`, `BackupImportExportUseCase`, `CsvExporter`, `BackupViewModel`, `SettingsViewModel`.
- **Tests unitaires attendus** :
  - Aller-retour complet (round-trip) Export JSON → Import `REPLACE_ALL` et `MERGE_BY_UUID` ;
  - Résolution de conflits `updatedAt` et rejet propre de fichiers corrompus / versions incompatibles ;
  - Formatage CSV (échappement, séparateurs, décimales, en-têtes) ;
  - Suite `MigrationTestHelper` sur toutes les versions Room existantes.
- **Livrable testable** : sauvegarder l’ensemble de ses données sur stockage externe/PC, réinitialiser l’app et tout restaurer sans perte.

---

## Jalon 6 — Moteur de programmation déterministe
- **Objectif** : Générer ou adapter une séance structurée sur la base de règles explicites, sans IA.
- **Périmètre fonctionnel** :
  - Implémentation de `WorkoutGeneratorEngine` prenant en entrée `WorkoutGenerationRequest` (objectif, fréquence, durée dispo, matériel dispo, groupes ciblés, fatigue, historique récent, contraintes/douleurs).
  - Application des 5 règles : compatibilité matériel/contraintes, récupération 48 h, budget temps (~3 min/série poly, ~2 min/série iso), ordonnancement polyarticulaire → isolation, modulation volume/RPE selon fatigue + double progression.
  - Génération de justifications lisibles et concises (`DecisionReason`) pour chaque choix.
  - Écran **Générateur de séance** : prévisualisation détaillée, possibilité de lancer la séance immédiatement ou de l’enregistrer dans une routine.
- **Composants créés** : `WorkoutGeneratorEngine`, `WorkoutGenerationModels`, `GenerateWorkoutUseCase`, `WorkoutGeneratorViewModel`.
- **Tests unitaires attendus** :
  - Respect strict du matériel disponible (incluant `alternativeGroup`) ;
  - Respect du budget temps (ex. séance 45 min haut du corps haltères + banc) ;
  - Évitement d’un muscle sollicité dans les 48 dernières heures ;
  - Réduction de volume/intensité en cas de fatigue élevée (`>= 4/5`) ;
  - Présence et cohérence des justifications pour chaque item généré.
- **Livrable testable** : demander une séance ciblée et obtenir un plan cohérent prêt à exécuter en 1 tap.

---

## Jalon 7 — Nutrition MVP *(phase ultérieure, non prioritaire)*
- **Objectif** : Introduire le suivi alimentaire, les objectifs et la saisie rapide des repas sans alourdir l’écran.
- **Périmètre fonctionnel** :
  - Activation du 4e onglet **Nutrition**.
  - Base alimentaire personnelle (`FoodEntity` + `FoodServingEntity`), aliments favoris/récents, correction manuelle des macros/calories et indicateur `isVerifiedByUser`.
  - Journal alimentaire du jour : ajout rapide, duplication d’un repas précédent en 1 geste, **Repas types** (`MealTemplate`), hydratation du jour (`DailyCheckInEntity.waterMl`), snapshots immuables sur `MealItemEntity`.
  - Interface centrée sur **kcal / protéines / glucides / lipides / fibres / eau** (micronutriments repliés par défaut) + rappel discret que les valeurs sont des estimations.
  - Objectifs nutritionnels configurables manuellement (`NutritionGoalEntity`) + enrichissement de l’écran **Accueil** (restants du jour en un coup d’œil).
- **Entités & Composants** : `FoodEntity`, `FoodServingEntity`, `MealEntity`, `MealItemEntity`, `MealTemplateEntity`, `MealTemplateItemEntity`, `NutritionGoalEntity`, DAOs, `NutritionCalculator`, `NutritionRepository`, écrans Nutrition MVP.
- **Tests unitaires attendus** :
  - Conversion portions → base (`g`, `ml`, `densityGramsPerMl`, `FoodServing`) ;
  - Calcul calories/macros/fibres d’un repas et total quotidien ;
  - Invariance historique (modifier `FoodEntity` ne change pas les `MealItemEntity` passés) ;
  - Migration Room vers la version intégrant le bloc Nutrition testée avec `MigrationTestHelper`.
- **Livrable testable** : suivre ses repas quotidiens, ses macros, son eau et ses objectifs en parallèle de l’entraînement.

---

## Jalon 8 — Recettes, Scanner offline, Open Food Facts & Lien Entraînement-Nutrition
- **Objectif** : Transformer Cadence en véritable système de décision reliant alimentation, poids et performance.
- **Périmètre fonctionnel** :
  - **Recettes** (`RecipeEntity` + `RecipeIngredientEntity`) avec calcul automatique des valeurs totales et par portion.
  - **Import / Export alimentaire** : JSON/CSV complets, fusion de doublons, et **lookup Open Food Facts opt-in** sur action manuelle explicite (ajout de `INTERNET` limité aux requêtes utilisateur).
  - **Scanner code-barres 100 % offline** : CameraX + ZXing (sans Google Play Services).
  - **Objectifs intelligents & TDEE adaptatif** : écarts 7 / 14 / 30 j, calcul du **TDEE empirique adaptatif** sur 14–28 j à partir du poids lissé EWMA et des apports (avec suggestion soumise à validation manuelle, jamais auto-appliquée).
  - **Lien Entraînement-Nutrition & Analyses de tendance (7 / 14 / 30 / 90 j)** : détection auto des jours training/cardio/repos, répartition calorique/glucidique différenciée optionnelle, apports péri-entraînement, alertes composites sur tendances (`>= 14` j et `>= 70 %` de couverture).
  - Extension du backup JSON complet (Jalon 5) et ajout des exports CSV `nutrition_daily.csv` et `foods.csv`.
- **Entités & Composants** : `RecipeEntity`, `RecipeIngredientEntity`, `AdaptiveTdeeCalculator`, `TrainingNutritionAnalyzer`, `BarcodeScannerScreen`, `OpenFoodFactsClient`, extension `FullBackupSerializer` + `CsvExporter`.
- **Tests unitaires attendus** :
  - Calculs recettes (multi-ingrédients, par portion) ;
  - Calcul TDEE adaptatif (cas nominal, seuil minimum de données insuffisant) ;
  - Détection jours training/repos et alertes composites (vrai cas de sous-alimentation + baisse perf vs données insuffisantes) ;
  - Extension backup JSON/CSV et migration Room testées.
- **Livrable testable** : scanner un produit, créer ses recettes, suivre son TDEE réel et corréler apports/poids/force.

---

## Jalon 9 — Couche IA optionnelle (`ai` — Prédiction & Progression)
- **Objectif** : Ajouter une assistance prédictive (estimation des charges/reps cibles) sous garde-fous stricts, sans chatbot.
- **Périmètre fonctionnel** :
  - Contrat `AiAssistant` + `NoAiAssistant` activé par défaut.
  - `CloudApiAiAssistant` (opt-in avec clé API utilisateur, ex. Gemini API / modèle gratuit ou inclus) et option `RemoteLocalAiAssistant` (Ollama / `llama.cpp` LAN).
  - Cas d’usage autorisés : prédire les charges/répétitions suggérées à partir de l’historique récent et de la fatigue, suggérer une variante selon matériel, résumer des tendances simples.
  - Garde-fous stricts : lecture seule sur la base (toute action passe par validation utilisateur explicite), aucun diagnostic médical/trouble alimentaire.
- **Tests unitaires attendus** :
  - Tests du routage `NoAiAssistant` / `CloudApiAiAssistant` (parsing, timeouts et gestion hors-ligne sans crash) ;
  - Tests des garde-fous (aucune mutation sans confirmation, filtrage/validation des sorties).
- **Livrable testable** : activer la prédiction IA dans les paramètres pour recevoir des suggestions de charge calibrées sur l’historique.
