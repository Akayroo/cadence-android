package com.cadence.app.core.model

enum class SessionStatus {
    PLANNED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
}

enum class SessionType {
    STRENGTH,
    HYPERTROPHY,
    RUNNING,
    SWIMMING,
    CYCLING,
    ENDURANCE,
    SPORT,
    HYBRID,
    RECOVERY,
}

enum class SetType {
    NORMAL,
    WARMUP,
    FAILURE,
    DROP_SET,
    AMRAP,
}
