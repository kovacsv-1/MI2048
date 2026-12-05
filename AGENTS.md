# AI Ágens Útmutató (AGENTS.md) - MI2048

Ez a dokumentum az MI2048 Android-projektben dolgozó mesterséges intelligencia ágensek számára határozza meg a fejlesztési elveket, az architektúrát és a kódszervezési szabályokat. A 9. és 10. döntési eset ezt a fájlt használta kontextusként.

---

## Modellspecifikáció
- **Korábbi mérföldkő**: Android Studio, Gemini 3.6 Flash (1–6. döntési eset az `AI_DEVELOPMENT.md` fájlban).
- **Aktuális eszköz ettől a kiegészítéstől**: Cursor / Grok Build, Android Studio Gemini helyett.
- **Környezet**: Kotlin 2.2.10, Jetpack Compose, Room Database 2.8.5, Gradle 9.4.1.

---

## Architektúra és Architekturális Elvek
1. **MVVM (Model-View-ViewModel)**:
   - **UI Réteg**: Jetpack Compose deklaratív elemek (`AuthScreen`, `GameScreen`, `LeaderboardScreen`). A játékmező a `Playfield` `StateFlow`-ból jön (`tiles`, `score`, `isGameOver`, `animating`).
   - **ViewModel Réteg**: `MainViewModel` felelős az állapotkezelésért, az állapotáramlásokért (`StateFlow`) és a Room műveletek aszinkron elindításáért (`viewModelScope`).
   - **Üzleti Logika & Animációs Tracking (Game Engine)**: `GameEngine` tiszta Kotlin osztály a 2048 játék szabályaival és csempeazonosító tracking-gel (`TileData: id, value, row, col`).
   - **Adatréteg (Room)**: `AppDatabase`, entitások (`UserEntity`, `GameStateEntity`, `LeaderboardEntity`) és DAO-k (`UserDao`, `GameStateDao`, `LeaderboardDao`).

2. **Perzisztencia és Biztonság**:
   - A felhasználói jelszavak csak SHA-256 hash formájában tárolódnak a Room adatbázisban (`PasswordHasher`).
   - Bejelentkezett felhasználónál minden érvényes lépés a Roomba kerül. Induláskor a `SessionPreferences` felhasználója és a mentett tábla töltődik vissza; a navigáció csak `sessionReady` után épül, és ha van munkamenet, a `game` képernyő a kezdő útvonal.
   - Vendégnél a játszma csak a háttérbe tétel idejére marad meg (`GuestPreferences`). Kijelentkezéskor, valamint `onDestroy` alatt ha `isFinishing` és nem képernyőforgatás, a vendég tábla és a vendég munkamenet törlődik. A bejelentkezett Room-mentést ez nem érinti.

3. **UI Animációk (Compose)**:
   - Csempecsúszás: `key(tile.id)` és `animateDpAsState` (150 ms tween). A két összevonandó csempe a célmezőre csúszik, az azonosítójuk megmarad.
   - A `spawnRandomTile` a csúszás vége előtt nem dobhatja el a forráscsempéket, és nem veheti le az `isMerged` jelzőt. Az `isNew` és `isMerged` csempe addig rejtett, amíg a `Playfield.animating` igaz.
   - 150 ms után a `finishMoveAnimation` cseréli a forrásokat az összevont értékre, és ekkor jelenik meg az új csempe. Csúszás alatt új húzás nem indul.
   - Átlós húzás nem lépés: a `SwipeResolver` a mozgás szöge alapján dönt. A tengelytől 30 fokon belül irány, 30 és 60 fok között `null`. A túl rövid húzás a teljes út alapján esik ki.

---

## Kódolási Szabályok Ágenseknek
- **Nyelv**: Kizárólag idiómatikus Kotlin kód írandó.
- **Állapotkezelés**: Compose-ban nem használunk közvetlen mutableState-et üzleti adatokra a composable-ök belsejében; a ViewModel `StateFlow` állapotait kell gyűjteni (`collectAsState()`).
- **Tesztelhetőség**: A `GameEngine` független az Android framework-től és a Compose UI-tól, így gyors JVM Unit tesztekkel futtatható.
- **Hibás összevonás**: a `FlawedMergeRuleTest` csak `-PrunFlawed` mellett fut, és a helyes szabályon el kell buknia. A napi `testDebugUnitTest` a javított motort futtatja.
