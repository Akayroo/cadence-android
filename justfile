set quiet

default:
    @just --list

check:
    ./gradlew check --console=plain --quiet

test:
    ./gradlew test --console=plain --quiet

build:
    ./gradlew assembleDebug --console=plain --quiet

clean:
    ./gradlew clean --console=plain --quiet
