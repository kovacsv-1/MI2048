# Egy lépéses összevonás: hibás és javított futás

Ugyanaz az elvárt eredmény mindkét futásban: `[2, 2, 2, 2]` → `[4, 4, 0, 0]`.

## Javított motor

Parancs:

```text
./gradlew :app:testDebugUnitTest
```

Eredmény (2026-12-05): BUILD SUCCESSFUL. 13 teszt, 0 hiba. A `FlawedMergeRuleTest` ebből a futásból ki van hagyva. A szabályt a `GameEngineTest.testSingleMergeRulePerStep` és a `testFixedEnginePassesSingleMergeRule` ellenőrzi, mindkettő átment.

## Szándékosan hibás motor

Parancs:

```text
./gradlew :app:testDebugUnitTest -PrunFlawed --tests szofverfejlesztes.mi2048.game.FlawedMergeRuleTest
```

Eredmény (2026-12-05): 1 teszt, 1 hiba. BUILD FAILED.

```text
FlawedMergeRuleTest > testFlawedEngineFailsSingleMergeRule FAILED
java.lang.AssertionError: expected:<[4, 4, 0, 0]> but was:<[8, 0, 0, 0]>
    at FlawedMergeRuleTest.kt:20
```

A hibás algoritmus egy lépésben láncoltan összevon, ezért a teszt elbukik. A javított `GameEngine.mergeLine` ugyanezen a bemeneten `[4, 4, 0, 0]`-t ad, 8 ponttal.
