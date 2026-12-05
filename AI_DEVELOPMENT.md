# AZ MI HASZNÁLATÁNAK ÉS A FEJLESZTÉS FOLYAMATÁNAK DOKUMENTÁCIÓJA

**Alkalmazás**: MI2048 (2048 Android App)  
**Felhasznált MI Modell**: Gemini 3.6 Flash, majd Cursor / Grok Build (Grok 4.7 Medium)
**Mérföldkő**: 1. Beadandó - Első működő verzió + Kétfázisú Időzített Animációk & Vendég Állapotmegőrzés  

Az 1–6. döntési eset Android Studio alatt, Gemini 3.6 Flash modellel készült. A 7–13. eset és a módszer korlátai innentől Cursor / Grok Build eszközzel készültek, Android Studio Gemini helyett.

A döntési esetek a készítés sorrendjét őrzik. Az aktuális szabályok a 13. eset után, az „Aktuális működés” szakaszban vannak.

---

## 1. Az MI Használatának Összefoglalása Fejlesztési Fázisok Szerint

A fejlesztési folyamat során a **Gemini 3.6 Flash** modellt használtuk hat fő fejlesztési fázisban:

### A) Követelményelemzés és Specifikáció Fázis
- **Cél**: A tantárgyi elvárások (`Hazi_feladat_kovetelmenyek.pdf`) és a 2048 játék specifikációjának (`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`) tisztázása.
- **MI szerepe**: A követelmények elemzése a "backend / perzisztencia" kérdésben. Az MI segített megerősíteni, hogy mobilalkalmazás esetén a Room helyi adatbázis entitásokkal és DAO-kkal megfelel az "arányosan komplex" kivételnek, így külön Node/Spring backend szerver nélkül is teljesíthetők a követelmények.
- **Eredmény**: 8 számozott, jól ellenőrizhető elfogadási feltétel megfogalmazása (normál működés, határesetek, hibás bemenet kezelése).

### B) Implementációs Fázis
- **Cél**: A natív Kotlin kód elrendezése, Room entitások, 2048 összevonási algoritmus, Jetpack Compose felület és Swipe gesztuskezelés megvalósítása.
- **MI szerepe**: 
  - A 2048 sorösszevonási szabályának pontos algoritmizálása (egy lépésben egy csempe csak egyszer vonható össze: `2+2+2+2 -> 4+4`, nem `8`).
  - Lépésenkénti automatikus mentési logika megtervezése `StateFlow` és Room DAO segítségével.
  - Jetpack Compose Swipe érzékelés megvalósítása `pointerInput` és `detectDragGestures` használatával.

### C) UI Animációs Fázis (Csempecsúszás & Ugrásmentes Összevonás)
- **Cél**: A csempék hirtelen ugrása helyett folytonos elcsúszási és összevonási animációk megvalósítása.
- **MI szerepe**: `TileData` adatosztály és egyedi csempeazonosító (`id: Long`) tervezése a `GameEngine`-ben.

### D) Kétfázisú Időzített Animációk (1. Csúszás -> 2. Eltűnés & Megjelenés)
- **Cél**: Garantálni, hogy eltoláskor az összevonandó csempék (pl. két [2]-es csempe) láthatóan beletolódnak a fúzió helyére (1. fázis: 0-150 ms), és az új összevont [4]-es csempevalamint az új véletlen csempe csak a csúszás befejeződése után (2. fázis: 150 ms után) jelenik meg.
- **MI szerepe**: Kétfázisú `isRevealed` állapotvezérlés és `LaunchedEffect` késleltetési architektúra kifejlesztése Compose-ban.

### E) Vendég Mód Állapotmegőrzés (Home gomb / Háttérbe helyezés)
- **Cél**: Biztosítani, hogy amennyiben a felhasználó Vendég módban nyomja meg a Home gombot (alkalmazás hátterezése `onPause`/`onStop`), a félbehagyott játéka ne vesszen el.
- **MI szerepe**: `GuestPreferences` megtervezése `SharedPreferences` alapon, valamint a `MainViewModel` automatikus mentési és betöltési folyamatainak kiterjesztése vendég játéknál.

### F) Tesztelési és Hibafeltárási Fázis
- **Cél**: Automatisált unit tesztek és szándékosan hibás kódváltozat tesztelése a beadási követelményeknek megfelelően.
- **MI szerepe**:
  - Unit tesztesetek generálása az összes elfogadási feltételre.
  - A szándékosan hibás összevonó algoritmus (dupla összevonást engedő hibás logika) elkészítése a tesztelési bizonyítékhoz.

---

## 2. Részletes Döntési Esetek

### 1. Döntési Eset: Adatarchitektúra és Perzisztencia Választás (Követelményelemzés)
- **Probléma**: A tantárgyi követelmények alapján tisztázni kellett, hogy a 2048 játékhoz szükséges-e külön REST backend szerver, vagy a mobilalkalmazás önmagában Room adatbázissal teljesíti az arányos komplexitást.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**: 
  - *Kontextus*: `Hazi_feladat_kovetelmenyek.pdf` Technológia fejezete.
  - *Prompt*: *"Elemzed a tantárgyi követelményeket! Szükséges-e külön REST API backend a 2048 játékhoz, vagy a Room adatbázis elegendő arányosan komplex perzisztenciaként a mobil appban?"*
- **Kapott Javaslat**: A Room adatbázis használata entitásokkal (`UserEntity`, `GameStateEntity`, `LeaderboardEntity`) teljesen elegendő, amennyiben az alkalmazás tartalmazza a jelszó hash-elést, a lépésenkénti automatikus mentést/betöltést és a toplista kezelést.
- **Saját Döntés és Indoklás**: Elfogadva. A Room-alapú helyi perzisztencia tiszta, függetlenül futtatható és tesztelhető architektúrát eredményez, elkerülve a felesleges hálózati overhead-et.
- **Ellenőrző Kód / Bizonyíték**: [`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`](SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md) (Architektúra fejezet) és [`AppDatabase.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/AppDatabase.kt).

---

### 2. Döntési Eset: Szigorú 2048 Összevonási Algoritmus (`2+2+2+2 -> 4+4`) (Implementáció)
- **Probléma**: A 2048 játék alapvető szabálya, hogy egy lépésben egy csempe legfeljebb egyszer vonható össze. Például a `[2, 2, 2, 2]` sorból balra mozdításkor `[4, 4, 0, 0]` keletkezhet, és NEM vonható össze közvetlenül `[8, 0, 0, 0]` értékre egyetlen lépésben.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**:
  - *Prompt*: *"Írj egy Kotlin függvényt egy Int listára, ami megvalósítja a 2048 sorösszevonási logikáját, úgy hogy egy elem egy lépésben csak egyszer vonható össze! Vadd vissza a keletkezett pontszámot is!"*
- **Kapott Javaslat**: A nem-nulla elemeken végighaladó ciklus, ami egyezés esetén `i += 2`-vel ugrik a következő nem összevont elemre.
- **Saját Döntés és Indoklás**: Elfogadva. A kapott javaslat pontosan megakadályozza a láncolt összevonást egy lépésen belül. Beépítettük a `GameEngine.kt` `mergeLine` metódusába.
- **Ellenőrző Kód / Teszt**: [`GameEngine.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/GameEngine.kt) (`mergeLine` metódus) és [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt) (`testSingleMergeRulePerStep`). A hibás változat külön futásának bizonyítékát a 7. döntési eset és a [`test-results/osszevonasi-szabaly.md`](test-results/osszevonasi-szabaly.md) rögzíti.

---

### 3. Döntési Eset: Érvénytelen Gesztusok Kiszűrése és Mentési Állapot Kezelése (Tesztelés & Debug)
- **Probléma**: Ha a játékos olyan irányba swipe-ol, ahol egyetlen csempe sem tud elmozdulni vagy összevonódni, nem szabad új csempét generálni, és nem szabad feleslegesen adatbázis mentést végezni.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**:
  - *Prompt*: *"Hogyan detektáljuk tisztán, hogy történt-e érvényes elmozdulás a táblán, és hogyan biztosítsuk, hogy érvénytelen lépésre ne szülessen új csempe és ne fusson le a Room mentés?"*
- **Kapott Javaslat**: Az eltolási művelet után az új táblaállapot összehasonlítása a régi táblaállapittal (`newBoard != board`).
- **Saját Döntés és Indoklás**: Elfogadva. Ezzel a megoldással elkerültük a felesleges I/O műveleteket és a szabálytalan csempegenerálást.
- **Ellenőrző Kód / Teszt**: [`GameEngine.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/GameEngine.kt) (`move` metódus) és [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt) (`testInvalidSwipeDoesNotChangeBoardOrSpawnTile`).

---

### 4. Döntési Eset: Ugrásmentes Összevonási Animáció és Renderelési Sorrend (UI Animáció)
- **Probléma**: Összevonáskor az új összevont csempe kitakarta a célhelyre elcsúszó forráscsempéket, emiatt úgy tűnt, mintha az animáció átugrotta volna a csúszást.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**:
  - *Prompt*: *"Hogyan biztosítsuk Jetpack Compose-ban, hogy összevonáskor mindkét forráscsempe elcsúszzon a célpozícióra anélkül, hogy az új összevont csempe kitakarná őket az animáció alatt?"*
- **Kapott Javaslat**: Válaszuk szét az `activeTiles` listát forráscsempékre (`!isMerged`) és összevont csempékre (`isMerged`).
- **Saját Döntés és Indoklás**: Elfogadva. A szétválasztás megszünteti a takarási hibát.
- **Ellenőrző Kód / Teszt**: [`GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt).

---

### 5. Döntési Eset: Vendég Mód Állapotmegőrzés Hátterezéskor (Home Gomb)
- **Probléma**: Vendég módban az alkalmazás háttérbe helyezésekor (Home gomb megnyomása) a félbehagyott játékállapot ne vesszen el.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**:
  - *Prompt*: *"Hogyan biztosítsuk a vendég mód játékállapotának megőrzését SharedPreferences segítségével az alkalmazás háttérbe kerülésekor?"*
- **Kapott Javaslat**: Létrehozunk egy `GuestPreferences` segédosztályt `SharedPreferences` alapon, amibe a `MainViewModel` automatikusan kimenti minden érvényes vendég lépést.
- **Saját Döntés és Indoklás**: Elfogadva a háttérbe tétel idejére. A kijelentkezés és a tényleges bezárás később kikerült ebből a mentésből, lásd a 10. döntési esetet.
- **Ellenőrző Kód / Teszt**: [`GuestPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/GuestPreferences.kt) és [`MainViewModel.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt).

---

### 6. Döntési Eset: Kétfázisú Időzített Animációk (1. Csúszás -> 2. Eltűnés & Új elemek felbukkanása)
- **Probléma**: Az új generált csempe (pl. [2]) a swipe pillanatában megjelent az üres helyén, így a csúszó csempék áthaladtak rajta eltolás közben. Emellett az összeadódó csempéknek először át kell csúszniuk a fúzió helyére, és csak a csúszás végén jelenhet meg az új összevont csempe.
- **Eszköz / Modell**: Gemini 3.6 Flash
- **Kontextus & Utasítás**:
  - *Prompt*: *"Hogyan valósítsunk meg kétfázisú animációt Compose-ban, ahol a csúszás alatt (0-150 ms) az új és összevont csempék rejtve maradnak, és csak a csúszás befejeztével (150 ms delay után) bukkannak fel?"*
- **Kapott Javaslat**:
  1. Használjunk egy `isRevealed` állapotváltozót, amely `activeTiles` frissülésekor `false`-ra vált, majd `LaunchedEffect`-ben `delay(150)` után `true`-ra vált.
  2. Amíg `!isRevealed`, addig a csúszó forráscsempék láthatóak (`alpha = 1.0f`), miközben az új/összevont csempék rejtve vannak (`alpha = 0.0f`).
  3. Amint `isRevealed` `true` lesz, a forráscsempék eltűnnek, és az új/összevont csempék felbukkannak (`scale` és `alpha` animációval).
- **Saját Döntés és Indoklás**: Elfogadva, majd a kipróbálás után szűkítve. Az `isRevealed` egy képkockával később váltott, és a motor a csúszás előtt eldobta a két forráscsempét, ezért az összevont érték azonnal megjelent. A javítást a 9. döntési eset írja.
- **Ellenőrző Kód / Teszt**: [`GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt), a lezárás a 9. esetben.

---

### 7. Döntési Eset: A hibás összevonás tesztje bukjon el, a hibás belépés pedig legyen letesztelve (Ellenőrzés)
- **Probléma**: A szándékosan hibás összevonó tesztje azt állította, hogy `[2, 2, 2, 2]` eredménye `[8, 0, 0, 0]`, ezért a futás zöld maradt. Az üres név, a foglalt név és a rossz jelszó elutasítása nem volt automatikus teszttel védve.
- **Eszköz / Modell**: Cursor / Grok Build (Android Studio Gemini helyett, ettől a kiegészítéstől).
- **Kontextus & Utasítás**:
  - *Kontextus*: [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt), [`MainViewModel.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt), a kiadott feladat tesztelési mondata (a teszt a hibás változaton elbukik, a javítottan átmegy, mindkét futás megmarad).
  - *Prompt*: A hibás összevonás tesztje maradjon elbukó a hibás kódon. Az üres név, a foglalt név és a rossz jelszó legyen letesztelve. Legyen dokumentálva, hogy innentől Cursor / Grok Build eszközt használtam az Android Studio Gemini helyett.
- **Kapott Javaslat**: Ugyanaz az elvárt sor (`[4, 4, 0, 0]`) kerüljön a hibás és a javított motor elé. A hibás futás külön paranccsal menjen, és a bukás szövege maradjon meg. A regisztráció és a belépés döntése közös `AuthRules` függvény legyen, és a ViewModel csak elfogadott döntésnél szúrjon be felhasználót.
- **Saját Döntés és Indoklás**: Elfogadva. A korábbi, zöldre írt hibás teszt nem igazolta a szabályt, csak a hibát rögzítette. A napi tesztfutás a javított kódot futtatja, a `-PrunFlawed` kapcsoló a bukó esetet.
- **Ellenőrző Kód / Teszt**: [`FlawedMergeRuleTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/FlawedMergeRuleTest.kt), [`AuthRules.kt`](app/src/main/java/szofverfejlesztes/mi2048/auth/AuthRules.kt), [`AuthValidationTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/AuthValidationTest.kt), [`test-results/osszevonasi-szabaly.md`](test-results/osszevonasi-szabaly.md).

---

### 8. Döntési Eset: Háttérből visszatérve ne a főmenü nyíljon meg
- **Probléma**: Az app elhagyása bezárás nélkül (Home, majd visszalépés) a főmenüre dobott, pedig a játszma még élt.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`MainActivity.kt`](app/src/main/java/szofverfejlesztes/mi2048/MainActivity.kt) `startDestination = "auth"`, a [`MainViewModel`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt) induláskor mindig új táblát kevert, munkamenet nem volt elmentve.
  - *Prompt*: Kilépés az appból, de annak nem bezárása, visszadob a főmenübe.
- **Kapott Javaslat**: A bejelentkezett felhasználó azonosítója vagy a vendég jelző kerüljön `SharedPreferences`-be. Induláskor ez töltődjön vissza, és a navigáció csak utána épüljön fel, játék közben a `game` képernyőről. Az activity `singleTask` legyen, hogy az indítóikon a meglévő példányt hozza elő.
- **Saját Döntés és Indoklás**: Elfogadva. A bejelentkezett tábla továbbra is a Roomból jön. A vendég tábla csak a feladat életében marad meg; a kijelentkezés és a tényleges bezárás a 10. eset szerint törli.
- **Ellenőrző Kód / Teszt**: [`SessionPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/SessionPreferences.kt), [`MainActivity.kt`](app/src/main/java/szofverfejlesztes/mi2048/MainActivity.kt) (`RestoredAppNav`), [`MainViewModel.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt) (`restoreSession`). Kézi ellenőrzés: Home, majd visszalépés ugyanarra a táblára visz.

---

### 9. Döntési Eset: Előbb csússzon minden csempe, utána jelenjen meg az új és az összevont érték
- **Probléma**: Az új csempe a csúszás alatt bukkant fel. Összevonáskor a két régi csempe eltűnt, az új érték megjelent, és csak utána csúsztak a többiek.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`AGENTS.md`](AGENTS.md) animációs szabálya, [`GameEngine.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/GameEngine.kt) `spawnRandomTile` a lépés végén `cleanEffectiveTiles`-szal kidobta a forráscsempéket és levette az `isMerged` jelzőt. A [`GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt) `LaunchedEffect(activeTiles)` csak a következő képkockán rejtette az újakat.
  - *Prompt*: Az új csempék a csúszáskor jelennek meg, nem utána. Összevonáskor mindkét csempe tűnjön a célmezőre a többivel együtt, és csak a csúszás után cserélődjön az összevont értékre.
- **Kapott Javaslat**: A két forráscsempe maradjon a célmezőn a csúszás 150 ms-áig, az összevont és a véletlen új csempe pedig legyen rejtve. A rejtés ugyanabban az állapotban kapcsoljon be, mint a lépés (`Playfield.animating`), ne egy későbbi effektusban. Az idő lejártával `finishMoveAnimation` dobja el a forrásokat, és csak akkor jelenjen meg az új érték. Csúszás alatt új húzás ne induljon.
- **Saját Döntés és Indoklás**: Elfogadva. A 6. eset javaslata a felületen elrejtette volna az új csempét, de a motor addigra már törölte a két csúszó forrást, így nem volt mit odacsúsztatni.
- **Ellenőrző Kód / Teszt**: [`GameEngine.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/GameEngine.kt) (`finishMoveAnimation`), [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt) (`testMergeKeepsSourcesUntilAnimationFinishes`), [`GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt). A unit teszt igazolja, hogy a csúszás lezárásáig két `2`-es és egy rejtett `4`-es van a célmezőn.

---

### 10. Döntési Eset: Vendég játszma törlése kijelentkezéskor és tényleges bezáráskor
- **Probléma**: A 8. eset munkamenet-visszaállítása a vendég táblát kijelentkezés és az app eltávolítása után is visszahozta volna.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`AGENTS.md`](AGENTS.md) vendég-élettartam szabálya, [`GuestPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/GuestPreferences.kt), [`SessionPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/SessionPreferences.kt), a 8. eset visszaállítása.
  - *Prompt*: A vendég játékát nem kell elmenteni kijelentkezéskor és az app tényleges bezárásakor.
- **Kapott Javaslat**: Vendég kijelentkezésekor törlődjön a vendég tábla és a vendég munkamenet. Tényleges bezáráskor (`onDestroy`, `isFinishing`, és nem képernyőforgatás) ugyanez történjen. A Home nem fejezi be az activityt, ezért a háttérben a játszma megmarad. A bejelentkezett játékos Room-mentését ez ne érintse. A törlés `commit()` legyen, hogy egy függőben lévő `apply()` ne írja vissza a táblát.
- **Saját Döntés és Indoklás**: Elfogadva. Így a 5. eset csak a háttérbe tételre vonatkozik, a kijelentkezés és a bezárás üres főmenüt hagy.
- **Ellenőrző Kód / Teszt**: [`MainViewModel.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt) (`logout`), [`MainActivity.kt`](app/src/main/java/szofverfejlesztes/mi2048/MainActivity.kt) (`onDestroy`). Kézi ellenőrzés: vendégként bezárás vagy kijelentkezés után az új indítás a főmenü, Home után pedig a félbehagyott tábla.

---

### 11. Döntési Eset: A specifikáció, a hiányzó tesztek és az ágensútmutató igazítása a kódhoz
- **Probléma**: A vendég játszma élettartama a kódban és a `README`-ben már a 10. eset szerint élt, a specifikáció viszont még azt írta, hogy vendégnél nincs mentés. A 4. feltétel animáció utáni regressziója, az elutasított regisztráció beszúrása és a mentett tábla új motorba töltése nem volt külön teszt. Az `AGENTS.md` a régi architektúrát írta.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`](SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md) (legfeljebb 4000 karakter), [`AGENTS.md`](AGENTS.md), [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt), [`AuthValidationTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/AuthValidationTest.kt).
  - *Prompt*: Az emulátoros viselkedés jó. A többit javítsd: a specifikáció vendégmondata, a regressziós teszt, az 5. és 7. feltétel szorosabb tesztje, az `AGENTS.md`, és hogy a 9–10. eset ezt a fájlt használja kontextusként.
- **Kapott Javaslat**: A specifikáció vendégszabálya egyezzen a kóddal, a terjedelem maradjon 4000 karakter alatt. Új unit teszt: animáció után a `[2, 2, 2, 2]` két 4-es és 8 pont, nem 8-as csempe; elutasításkor a felhasználók száma nem nő; a kiírt tábla egy új `GameEngine`-ben ugyanaz. Az `AGENTS.md` írja a csúszás lezárását, a munkamenetet és a vendégtörlést.
- **Saját Döntés és Indoklás**: Elfogadva. Új játékszabály nem kellett, csak a leírást és a bizonyítékot kellett a már működő kódhoz igazítani. A specifikáció akkor 3935 karakter volt. A követelményidézet rövidítése után a végleges szöveg 3917 karakter, tehát 4000 alatt marad.
- **Ellenőrző Kód / Teszt**: [`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`](SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md), [`AGENTS.md`](AGENTS.md), `testSingleMergeSurvivesAnimationCommit`, `testCriterion5RejectsDoNotInsertUser`, `testSavedStateReloadsInNewEngine`. Futás ekkor: `./gradlew :app:testDebugUnitTest`, 17 teszt. A későbbi swipe-tesztekkel a napi futás 21 teszt, a szándékosan hibás összevonás nélkül.

---

### 12. Döntési Eset: Átlós húzás, Room-újraindítás és állandó ágensszabály
- **Probléma**: A 6. feltétel példája szerint az átlós húzás nem változtathat a táblán, a gesztus viszont a nagyobbik tengely irányába lépett. A 7. feltétel tesztje nem zárta be és nem nyitotta újra a Room adatbázist. Az ágensnek csak az `AGENTS.md` állt rendelkezésére.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt) gesztuskezelése, [`RoomDatabaseTest.kt`](app/src/androidTest/java/szofverfejlesztes/mi2048/RoomDatabaseTest.kt), [`AGENTS.md`](AGENTS.md), a [`.cursor/rules/mi2048.mdc`](.cursor/rules/mi2048.mdc) szabály, amely ezeket a kötéseket minden munkamenetre előírja.
  - *Prompt*: Tedd meg a javításokat: az átló ne legyen lépés, a mentett állapot egy lezárt és újra megnyitott Room adatbázisból jöjjön vissza, legyen projektbeli ágensszabály, naplózd, és commitold.
- **Kapott Javaslat**: A `SwipeResolver` adjon `null`-t, ha mindkét tengely a küszöb fölött van. A Room-teszt fájlos adatbázist írjon, zárja be, majd új kapcsolattal olvassa vissza. A `.cursor/rules/mi2048.mdc` mindig érvényes szabályként hivatkozzon az `AGENTS.md`-re.
- **Saját Döntés és Indoklás**: A Room-újranyitás és a szabályfájl elfogadva. A kétküszöbös átló csak az első változat volt: egy hosszú, tengelyhez közeli húzásnál a rövidebb tengely is gyakran átlépi a 60 pontot, ezért a játék eldobta a lépést. Ezt a 13. eset cseréli szög alapú döntésre. A lezárás és újranyitás közelebb van az app újraindításához, mint az ugyanabban a memóriabeli adatbázisban olvasó kör.
- **Ellenőrző Kód / Teszt**: [`SwipeResolverTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/SwipeResolverTest.kt) (`testDiagonalSwipeIsRejected`), [`GameEngineTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/GameEngineTest.kt) (`testValidMoveSpawnsNewTile`, a lépés kötelező), [`RoomDatabaseTest.kt`](app/src/androidTest/java/szofverfejlesztes/mi2048/RoomDatabaseTest.kt) (`testGameStateSurvivesDatabaseReopen`: felhasználó, mentés, adatbázis lezárása és újranyitása, majd a belépéskor használt táblabeolvasás). A unit teszt ekkor 20 volt, a szándékosan hibás összevonás nélkül. Az instrumented futáshoz emulátor kell. [`.cursor/rules/mi2048.mdc`](.cursor/rules/mi2048.mdc).

---

### 13. Döntési Eset: Az átló a mozgás szöge, nem két külön távolságküszöb
- **Probléma**: A 12. eset kétküszöbös szabálya a hosszú, de nem átlós húzást is eldobta. Ha a húzás 200 pont vízszintes és 80 pont függőleges, mindkét tengely a 60 pont fölött van, a szög viszont csak körülbelül 22 fok, tehát a játékos nem átlót húzott.
- **Eszköz / Modell**: Cursor / Grok Build
- **Kontextus & Utasítás**:
  - *Kontextus*: [`SwipeResolver.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/SwipeResolver.kt), [`SwipeResolverTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/SwipeResolverTest.kt), [`AGENTS.md`](AGENTS.md), [`.cursor/rules/mi2048.mdc`](.cursor/rules/mi2048.mdc).
  - *Prompt*: A nem átlós, csak nem teljesen ortogonális húzás is el van utasítva, és ez hosszabb húzásnál nagyon gyakran előfordul. Az átló a mozgás szöge alapján legyen meghatározva, ne két minimumtávolság alapján.
- **Kapott Javaslat**: A teljes út legyen a rövid húzás szűrője. A vízszintestől mért szög 30 fok alatt vízszintes irány, 60 fok fölött függőleges irány, 30 és 60 fok között átló, tehát `null`. Egy 200×80-as húzás így jobbra lép, egy 45 fokos húzás nem.
- **Saját Döntés és Indoklás**: Elfogadva. A 12. eset kétküszöbös mondata ezzel érvényét veszti. A 6. elfogadási feltétel példája, az átló, továbbra sem lépés, a tengelyhez közeli hosszú húzás viszont igen.
- **Ellenőrző Kód / Teszt**: [`SwipeResolver.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/SwipeResolver.kt) (`atan2`, `PI / 6`), [`SwipeResolverTest.kt`](app/src/test/java/szofverfejlesztes/mi2048/game/SwipeResolverTest.kt) (`testLongNearlyHorizontalSwipeIsAccepted`, `testDiagonalSwipeIsRejected`). A napi unit teszt 21 teszt, a `FlawedMergeRuleTest` nélkül.

---

## Aktuális működés

Ez a szakasz a kód jelenlegi szabálya. A fenti esetek közül a későbbi szűkíti a korábbit.

- **Összevonás.** Egy lépésben egy csempe egyszer vonható össze: `[2, 2, 2, 2]` balra `[4, 4, 0, 0]`, 8 pont. A szándékosan hibás motor `[8, 0, 0, 0]`-t ad, és a `FlawedMergeRuleTest` ezen elbukik. Parancsa: `./gradlew :app:testDebugUnitTest -PrunFlawed --tests szofverfejlesztes.mi2048.game.FlawedMergeRuleTest`.
- **Csúszás.** A forráscsempék 150 ms alatt a célmezőre csúsznak. Az összevont érték és az új csempe addig rejtett. Utána a `finishMoveAnimation` cseréli a forrásokat az összevont értékre.
- **Húzás.** A `SwipeResolver` a teljes út hosszát és a vízszintestől mért szöget nézi. 30 fokon belül vízszintes, 60 fok fölött függőleges, közte átló, és a tábla nem változik. A túl rövid húzás sem lépés.
- **Bejelentkezett játékos.** Minden érvényes lépés a Roomba kerül. Újraindításkor a munkamenet és a mentett tábla töltődik vissza.
- **Vendég.** Home után a játszma megmarad. Kijelentkezéskor és az app tényleges bezárásakor törlődik, toplistára nem kerül.
- **Specifikáció.** [`SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md`](SzoftverfejlesztesMIvel-Specifikacio-F07YSM.md), 3917 karakter.

---

## 3. A módszer korlátai

Az MI javaslatot ad, a futás és a specifikáció ellenőrzése a hallgatónál marad.

- A modell nem futtatja a tesztet, amíg azt külön meg nem indítják. A 2. döntési eset hibás változata emiatt sokáig zöld tesztként élt: az elvárt érték a hibás kimenet volt, nem a 2048 szabály.
- A JVM unit teszt a tiszta játékszabályt és a beléptetési döntést igazolja. A swipe-küszöb, a 150 ms-os animáció és a Room valódi eszközön vagy emulátoron ellenőrizendő; a `testDebugUnitTest` ezt nem helyettesíti.
- A prompt könnyen a specifikáción túl visz. A vendég `SharedPreferences` mentése ilyen többlet volt, amíg a specifikáció azt írta, hogy vendégnél nincs mentés. A 10. és 11. eset a háttér idejére szűkítette, és ugyanezt írta vissza a specifikációba.
- Az eszközváltás nem változtat a felelősségen. Az 1–6. eset Gemini 3.6 Flash, a 7–13. eset Cursor / Grok Build. A 12. eset kétküszöbös átlója játék közben hamis elutasítást okozott, a 13. eset ezért szögre cserélte. A védés magyarázati részében egyik eszköz sem használható, a kódot a hallgatónak kell tudnia végigvezetni.

### Két munkamódszer ugyanarra a csúszásra

A 6. eset (Android Studio, Gemini) a felületen oldotta meg: `LaunchedEffect` 150 ms után kapcsolta láthatóra az új csempét. A motor addigra törölte a két forráscsempét, ezért az összevont érték a csúszás előtt megjelent, és nem volt mit a célmezőre vinni.

A 9. eset (Cursor / Grok Build) a motort hagyta meg forrásnak: a két csempe azonosítója és célkoordinátája a 150 ms végéig bent marad, a rejtés a lépéssel egy `Playfield` állapotban kapcsol. Ezt a `testMergeKeepsSourcesUntilAnimationFinishes` és a `testSingleMergeSurvivesAnimationCommit` unit teszt nézi; a képernyőn az emulátor. A felületi késleltetés önmagában nem elég, ha a modell már a végállapotot adja.

---

## 4. Követelmények és Pontozási Rendszer Megfelelőségi Audit (1. Beadási Mérföldkő)

A kiadott `Hazi_feladat_kovetelmenyek.pdf` követelményei alapján a 2. Mérföldkő ("Első működő verzió") szempontjai:

| Követelmény Szempont | Státusz | Bizonyíték / Implementáció |
| :--- | :--- | :--- |
| **Fő használati folyamat forráskódja** | TELJESÍTVE | Regisztráció, bejelentkezés, vendég mód a háttér idejére, 2048 játék kétfázisú animációkkal, auto-mentés Room-ban, toplista. |
| **Indítási és fordítási útmutató** | TELJESÍTVE | [`README.md`](README.md) tartalmazza a fordítási (`./gradlew assembleDebug`) és tesztfuttatási lépéseket. |
| **Alaptesztek & Hibás változat bemutatása** | TELJESÍTVE | 21 unit teszt a napi futásban (`./gradlew :app:testDebugUnitTest`), a `FlawedMergeRuleTest` nélkül. Benne az átló szög szerinti elutasítása, a hosszú, tengelyhez közeli húzás elfogadása és a 4. feltétel regressziója. A 7. feltétel a Room lezárása és újranyitása (`testGameStateSurvivesDatabaseReopen`). A hibás összevonás külön futása elbukik: `expected:<[4, 4, 0, 0]> but was:<[8, 0, 0, 0]>`. Lásd [`test-results/osszevonasi-szabaly.md`](test-results/osszevonasi-szabaly.md). |
| **MI használat dokumentációja & AI elemek** | TELJESÍTVE | [`AGENTS.md`](AGENTS.md), [`.cursor/rules/mi2048.mdc`](.cursor/rules/mi2048.mdc), [`AI_DEVELOPMENT.md`](AI_DEVELOPMENT.md). 1–6. eset: Android Studio Gemini 3.6 Flash. 7–13. eset és a módszer korlátai: Cursor / Grok Build. |
