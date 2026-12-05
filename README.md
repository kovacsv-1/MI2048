# MI2048 – 2048 Android Alkalmazás

A **MI2048** egy natív Androidos 2048 játék, amely a *Szoftverfejlesztes MI támogatással* tantárgy keretében készült el. Az első működő verzió **Android Studio Gemini 3.6 Flash** támogatással készült. A tesztbizonyítékok és a dokumentáció kiegészítése innentől **Cursor / Grok Build** eszközzel készült.

---

## Főbb Funkciók
1. **Felhasználókezelés**: Regisztráció és bejelentkezés helyi Room adatbázisban tárolt, SHA-256-tal hash-elt jelszavakkal. Hibás bemenetek és duplikált felhasználónevek kezelése hibaüzenetekkel.
2. **Vendég Mód & Állapotmegőrzés**: Játék lehetőség regisztráció nélkül. Háttérbe tételkor (Home) a félbehagyott vendég játszma megmarad. Kijelentkezéskor és az app tényleges bezárásakor törlődik.
3. **2048 Játéklogika Engine**: 4x4-es tábla, swipe gesztus érzékelés, összevonási szabályok (szigorú `2+2+2+2 -> 4+4` szabály), pontszámítás, véletlenszerű csempegenerálás (90% 2, 10% 4), játék vége detektálás. Érvénytelen swipe esetén a tábla nem változik.
4. **Csempecsúszási & Kombinálódási Animációk**: Jetpack Compose `animateDpAsState` (150 ms tween) eltolással mindkét összeadódó csempe elcsúszik a célpozícióra `(row, col)`, majd fúziós animációval adja át a helyét az új csempének.
5. **Automatikus Állapotmentés (Perzisztencia)**: Bejelentkezett felhasználó esetén minden érvényes lépés után automatikus mentés a Room adatbázisba. Újraindításkor a legutóbb elmentett játékállapot töltődik be.
6. **Toplista (Leaderboard)**: Játék vége után bejelentkezett felhasználó pontszáma mentésre kerül. A toplista megtekinthető csökkenő sorrendben.

---

## Indítási és Fordítási Útmutató (Build & Run)

### Előfeltételek
- Android Studio Ladybug / ME 2026.1 vagy újabb
- JDK 17
- Android SDK 35/37

### Alkalmazás fordítása parancssorból
```bash
# Debug APK fordítása
./gradlew assembleDebug
```

### Tesztek futtatása
```bash
# Javított kód unit tesztjei (21 teszt, a szándékosan hibás összevonás nincs benne)
./gradlew :app:testDebugUnitTest

# Szándékosan hibás összevonás: elvárt [4, 4, 0, 0], kapott [8, 0, 0, 0], a teszt elbukik
./gradlew :app:testDebugUnitTest -PrunFlawed --tests szofverfejlesztes.mi2048.game.FlawedMergeRuleTest
```

A két futás rögzített eredménye: [`test-results/osszevonasi-szabaly.md`](test-results/osszevonasi-szabaly.md).

---

## Dokumentációk
- Specifikáció: [`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`](SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md)
- Kóddokumentáció: [`DOKUMENTACIO.md`](DOKUMENTACIO.md)
- AI Ágens Útmutató: [`AGENTS.md`](AGENTS.md)
- MI Használat és Fejlesztési Folyamat: [`AI_DEVELOPMENT.md`](AI_DEVELOPMENT.md)
