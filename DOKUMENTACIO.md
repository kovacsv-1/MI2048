# MI2048 kóddokumentáció

A dokumentum a Kotlin forrás fájljait, az osztályok mezőit és a metódusok viselkedését írja le. A Room által generált DAO-implementációk nincsenek a forrásban: a viselkedést az interfész annotációi adják.

Minden metódusnál ugyanez a sorrend szerepel: paraméterek, visszatérés, mellékhatás, viselkedés.

---

## Fájllista

| Fájl | Felelősség |
| --- | --- |
| [`MainActivity.kt`](app/src/main/java/szofverfejlesztes/mi2048/MainActivity.kt) | Activity, téma, navigáció, vendégtörlés az app bezárásakor |
| [`ui/MainViewModel.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/MainViewModel.kt) | Állapot, belépés, lépés, mentés |
| [`ui/AuthScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/AuthScreen.kt) | Bejelentkezés, regisztráció, vendég gomb |
| [`ui/GameScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/GameScreen.kt) | Tábla, húzás, csúszás, játék vége párbeszéd |
| [`ui/LeaderboardScreen.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/LeaderboardScreen.kt) | Toplista megjelenítése |
| [`ui/theme/Theme.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/theme/Theme.kt) | Material 3 téma |
| [`ui/theme/Color.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/theme/Color.kt) | Téma színei |
| [`ui/theme/Type.kt`](app/src/main/java/szofverfejlesztes/mi2048/ui/theme/Type.kt) | Tipográfia |
| [`game/GameEngine.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/GameEngine.kt) | 2048 szabály, csempeazonosítók, animációs állapot |
| [`game/SwipeResolver.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/SwipeResolver.kt) | Húzásból irány vagy elutasítás |
| [`game/Direction.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/Direction.kt) | Négy irány |
| [`game/TileData.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/TileData.kt) | Egy csempe adatai |
| [`game/MoveResult.kt`](app/src/main/java/szofverfejlesztes/mi2048/game/MoveResult.kt) | Egy lépés eredménye |
| [`auth/AuthRules.kt`](app/src/main/java/szofverfejlesztes/mi2048/auth/AuthRules.kt) | Regisztráció és belépés döntése, adatbázis nélkül |
| [`data/AppDatabase.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/AppDatabase.kt) | Room adatbázis |
| [`data/UserEntity.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/UserEntity.kt) | Felhasználó sor |
| [`data/UserDao.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/UserDao.kt) | Felhasználó írása és olvasása |
| [`data/GameStateEntity.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/GameStateEntity.kt) | Mentett játszma sor |
| [`data/GameStateDao.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/GameStateDao.kt) | Játszma írása, olvasása, törlése |
| [`data/LeaderboardEntity.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/LeaderboardEntity.kt) | Toplista sor |
| [`data/LeaderboardDao.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/LeaderboardDao.kt) | Toplista írása és rendezett olvasása |
| [`data/PasswordHasher.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/PasswordHasher.kt) | SHA-256 hex hash |
| [`data/SessionPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/SessionPreferences.kt) | Ki van belépve |
| [`data/GuestPreferences.kt`](app/src/main/java/szofverfejlesztes/mi2048/data/GuestPreferences.kt) | Vendég játszma a háttérbe tétel idejére |

---

## Belépés és navigáció

### `MainActivity.kt`

#### `MainActivity`

Az activity `launchMode` értéke a manifestben `singleTask`. Home nem hív `onDestroy`-t. A swipe-away és a befejező Back igen.

`onCreate(savedInstanceState: Bundle?)`

- Paraméter: a rendszer által visszaadott mentett activity-állapot. A kód nem olvassa.
- Visszatérés: `Unit`.
- Mellékhatás: élre rajzolás, Compose tartalom, `_2048Theme`, `Scaffold`, `MainAppNavHost`.
- Viselkedés: az ablak a rendszer sávok alá nyúlik, a játék a téma belsejében indul.

`onDestroy()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: ha az activity tényleg befejeződik és nem konfigurációváltás miatt, és a munkamenet vendég, törli a `session_prefs` és a `guest_prefs` tartalmát.
- Viselkedés: a bejelentkezett felhasználó Room-mentése érintetlen marad. A háttérbe tétel nem töröl vendégjátszmát, mert az activity nem fejeződik be.

#### `MainAppNavHost(modifier, viewModel)`

- Paraméterek: `modifier` alapból üres. `viewModel` a Compose `viewModel()` gyárából jön, activity-hatókörű.
- Visszatérés: Compose tartalom.
- Mellékhatás: gyűjti a `sessionReady` állapotot.
- Viselkedés: amíg a munkamenet nincs helyreállítva, üres `Box` látszik. Utána a `RestoredAppNav` kapja a vezérlést.

#### `RestoredAppNav(viewModel, modifier)`

- Paraméterek: a már kész `MainViewModel`, és a külső margó.
- Visszatérés: `NavHost`.
- Mellékhatás: egyszer megjegyzi a kezdő útvonalat. Ha van felhasználó vagy vendég, `"game"`, különben `"auth"`.
- Viselkedés: három útvonal.
  - `"auth"`: `AuthScreen`. Siker után `"game"`, az auth kikerül a visszaveremből.
  - `"game"`: `GameScreen`. A toplista új útvonal. A kijelentkezés `"auth"`-ra megy, és kiveszi a `"game"`-et.
  - `"leaderboard"`: `LeaderboardScreen`. A vissza a `navigateUp`.

---

## Állapot

### `ui/MainViewModel.kt`

#### `Playfield`

Egy publikált pillanat. A mezők együtt változnak, hogy az új csempe és az `animating` jelző ne külön állapotban érkezzen.

| Mező | Típus | Jelentés |
| --- | --- | --- |
| `tiles` | `List<TileData>` | A képernyőn lévő csempék, alapból üres |
| `score` | `Int` | Pont, alapból 0 |
| `isGameOver` | `Boolean` | Nincs üres mező és nincs szomszédos azonos érték |
| `animating` | `Boolean` | A 150 ms-os csúszás még tart |

#### `MainViewModel`

Konstruktor: `application: Application`. Ebből nyílik az adatbázis és a két preferences.

| Mező | Láthatóság | Jelentés |
| --- | --- | --- |
| `db`, `userDao`, `gameStateDao`, `leaderboardDao` | privát | A `mi2048_database` elérése |
| `guestPrefs`, `sessionPrefs` | privát | Vendégtábla és munkamenet |
| `gameEngine` | publikus | A játékszabály. A UI a `Playfield` flow-t olvassa, nem ezt |
| `sessionReady` | publikus `StateFlow<Boolean>` | `true`, ha a `restoreSession` lefutott |
| `playfield` | publikus `StateFlow<Playfield>` | A képernyő egyetlen játékállapota |
| `currentUser` | publikus `StateFlow<UserEntity?>` | Belépett felhasználó, különben `null` |
| `isGuest` | publikus `StateFlow<Boolean>` | Vendég munkamenet |
| `board` | publikus `StateFlow<List<Int>>` | 16 elemű tábla, a `playfield` másolata |
| `activeTiles` | publikus `StateFlow<List<TileData>>` | A `playfield.tiles` másolata |
| `score` | publikus `StateFlow<Int>` | A `playfield.score` másolata |
| `isGameOver` | publikus `StateFlow<Boolean>` | A `playfield.isGameOver` másolata |
| `errorMessage` | publikus `StateFlow<String?>` | Auth hiba, sikernél `null` |
| `topScores` | publikus `StateFlow<List<LeaderboardEntity>>` | Legfeljebb 50 sor, pont szerint csökkenő, azonos pontnál kisebb `id` előbb. 5 másodpercig él az utolsó feliratkozó után |

Az `init` a `viewModelScope`-on meghívja a `restoreSession`-t, majd `sessionReady` értéke `true` lesz.

`restoreSession()`

- Paraméter: nincs. Felfüggesztő, privát.
- Visszatérés: `Unit`.
- Mellékhatás: felhasználót, vendégjelzőt, motort és a publikált állapotot állítja. Hiányzó felhasználónál törli a munkamenetet.
- Viselkedés: mentett `userId` esetén betölti a usert és a Room-játszmát. Ha a user már nincs meg, tiszta játék indul. Vendégjelző esetén a vendégtábla töltődik. Ha egyik sincs, új játék indul, mentés nélkül.

`publish(animating: Boolean)`

- Paraméter: a csúszás tart-e.
- Visszatérés: `Unit`. Privát.
- Mellékhatás: a motor aktuális tábláját, csempéit, pontját és játékvége jelzőjét kimásolja az összes kapcsolódó `StateFlow`-ba.
- Viselkedés: egy lépés UI-állapota egy értékadással megy ki.

`clearErrorMessage()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: `errorMessage` értéke `null`.
- Viselkedés: a fülváltás és a szövegmező gépelése hívja.

`register(usernameInput: String, passwordInput: String, onSuccess: () -> Unit)`

- Paraméterek: nyers név és jelszó, mindkettő `trim` után megy tovább. `onSuccess` a navigáció.
- Visszatérés: `Unit`. A munka a `viewModelScope`-on fut.
- Mellékhatás: elutasításkor csak a hibaüzenet változik, felhasználó nem jön létre. Elfogadáskor beszúr egy `UserEntity`-t, beállítja a munkamenetet, új játékot indít, és elmenti azt a Roomba. Utána hívja az `onSuccess`-t.
- Viselkedés: az `AuthRules.decideRegistration` dönt. A foglaltságot a `getUserByUsername` adja. Üres név, üres jelszó és foglalt név nem szúr sort.

`login(usernameInput: String, passwordInput: String, onSuccess: () -> Unit)`

- Paraméterek: nyers név és jelszó, siker callback.
- Visszatérés: `Unit`. A munka a `viewModelScope`-on fut.
- Mellékhatás: elutasításkor hibaüzenet, belépés nincs. Elfogadáskor a user, a munkamenet és a mentett játszma töltődik, majd `onSuccess`.
- Viselkedés: üres névnél nem kérdez adatbázist. A jelszót az `AuthRules.decideLogin` hasonlítja a tárolt hashhez.

`continueAsGuest(onSuccess: () -> Unit)`

- Paraméter: siker callback.
- Visszatérés: `Unit`. Szinkron.
- Mellékhatás: `currentUser` null, `isGuest` igaz, hibaüzenet törlődik, a munkamenet vendég lesz. Ha van érvényes 16 elemű vendégtábla, azt tölti, különben új játékot ment.
- Viselkedés: a callback a betöltés után fut, a hívó a játék képernyőre navigál.

`logout()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: vendég esetén törli a `guest_prefs`-et. Mindig törli a munkamenetet, nullázza a usert és a vendégjelzőt, új játékot publikál animáció nélkül.
- Viselkedés: a bejelentkezett játékos Room-sora megmarad, a következő belépés azt tölti vissza. A kijelentkezés nem ír toplistát.

`move(direction: Direction)`

- Paraméter: `LEFT`, `RIGHT`, `UP` vagy `DOWN`.
- Visszatérés: `Unit`.
- Mellékhatás: animáció közben semmit nem csinál. Különben meghívja a motort. Ha a lépés érvényes, `animating` igaz, menti az állapotot, és játék végekor bejelentkezett usernél toplistasort ír. Érvénytelen lépésnél a motor állapota publikálódik, mentés nélkül.
- Viselkedés: a húzás végét a `GameScreen` hívja, csak ha a `SwipeResolver` irányt adott.

`finishMoveAnimation()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: ha nincs animáció, kilép. Különben a motor eldobja a forráscsempéket, törli az `isNew` és `isMerged` jelzőket, és a publikált állapotban `animating` hamis.
- Viselkedés: a `GameScreen` 150 ms késleltetés után hívja.

`restartGame()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: a motor két új csempével indul, a jelzők tiszták, animáció nincs. Az új állapot mentődik: usernek Roomba, vendégnek preferencesbe.
- Viselkedés: az „Új játék” gomb és a játék vége párbeszéd hívja.

`loadSavedUserGame(userId: Int)`

- Paraméter: a belépett user elsődleges kulcsa. Privát, felfüggesztő.
- Visszatérés: `Unit`.
- Mellékhatás: 16 elemű, vesszővel tagolt tábla esetén `loadGame`. Hibás vagy hiányzó mentésnél új játék, és azt azonnal elmenti.
- Viselkedés: a számok `toIntOrNull` szűrésen mennek át, ugyanazzal a formátummal, ahogy a mentés írja.

`loadSavedGuestGame()`

- Paraméter: nincs. Privát.
- Visszatérés: `Unit`.
- Mellékhatás: érvényes mentésnél betölti a táblát, a pontot és a játékvége jelzőt. Különben új játékot indít és elment.
- Viselkedés: a `has_guest_game` jelző és a 16 elemű tábla együtt kell.

`saveCurrentGameState()`

- Paraméter: nincs. Privát.
- Visszatérés: `Unit`.
- Mellékhatás: belépett usernél `GameStateEntity` íródik a Roomba, `userId` ütközéskor csere. Vendégnél a preferences frissül, `commit` hívással. Ha egyik sem, nem ír semmit.
- Viselkedés: a tábla `joinToString(",")`. A Room-írás külön coroutine.

`saveLeaderboardEntry(userId: Int, username: String, score: Int)`

- Paraméterek: a user kulcsa, a megjelenő név, a végső pont. Privát.
- Visszatérés: `Unit`.
- Mellékhatás: új `LeaderboardEntity` sort szúr, időbélyeggel. Nem írja felül a korábbi eredményt.
- Viselkedés: csak érvényes lépés után, ha a user be van lépve és a motor szerint vége a játéknak. Vendég nem kerül fel.

---

## Képernyők

### `ui/AuthScreen.kt`

#### `AuthScreen(viewModel, onAuthSuccess)`

- Paraméterek: a közös `MainViewModel`, és a sikeres belépés navigációja.
- Visszatérés: Compose tartalom.
- Helyi állapot: `isRegisterMode` alapból hamis, `username` és `password` üres. Ezek a composable-ben élnek, nem a ViewModelben.
- Mellékhatás: a fül és a gépelés törli a hibaüzenetet. A fő gomb `register` vagy `login`. A körvonalas gomb `continueAsGuest`.
- Viselkedés: a jelszó mező maszkolt. A hiba a `errorMessage` flow-ból jön, üresen nem látszik.

### `ui/GameScreen.kt`

#### `GameScreen(viewModel, onNavigateToLeaderboard, onLogout)`

- Paraméterek: ViewModel, toplista navigáció, kijelentkezés navigáció.
- Visszatérés: Compose tartalom.
- Helyi állapot: `offsetX` és `offsetY`, a húzás összegzett elmozdulása. `dragThreshold` konstans, 60. `SLIDE_MILLIS` 150.
- Mellékhatás: ha `playfield.animating` igazzá válik, 150 ms után `finishMoveAnimation`. A húzás végén a `SwipeResolver` irányt adhat, és akkor `move` hívódik. A végén és megszakításkor az eltolás nullázódik. „Új játék” a `restartGame`. „Kijelentkezés” előbb `logout`, utána a navigáció.
- Viselkedés: a fejléc a pontot, vendégnél a „Vendég mód” szöveget, különben a nevet mutatja. A tábla 4×4 háttércella. A csempék `key(tile.id)` alatt csúsznak a cél `row` és `col` felé. Animáció közben az `isMerged` és `isNew` csempe alfa értéke 0 és a mérete 0,6, a többiek csúsznak. A játék vége párbeszéd csak akkor jelenik meg, ha `isGameOver` igaz és az animáció már véget ért. A párbeszéd nem zárható a háttérre koppintva.

#### `AnimatedTileView(tile, modifier)`

- Paraméterek: a csempe és a pozíciót, méretet, alfát hordozó modifier.
- Visszatérés: egy színes doboz, benne a szám, ha az érték pozitív.
- Mellékhatás: nincs állapotírás.
- Viselkedés: a betűméret 100 alatt 28 sp, 1000 alatt 22 sp, felette 18 sp.

#### `getTileColors(value: Int): Pair<Color, Color>`

- Paraméter: a csempe értéke.
- Visszatérés: háttérszín és szövegszín.
- Mellékhatás: nincs.
- Viselkedés: a 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024 és 2048 rögzített színpár. 2048 fölött sötét háttér és világos szöveg. Minden más érték a rács színét kapja.

### `ui/LeaderboardScreen.kt`

#### `LeaderboardScreen(viewModel, onBackToGame)`

- Paraméterek: ViewModel, vissza navigáció.
- Visszatérés: Compose tartalom.
- Mellékhatás: olvassa a `topScores` flow-t. A gomb hívja az `onBackToGame`-et.
- Viselkedés: üres lista esetén a „Még nincs bejegyzés a toplistán.” szöveg látszik. Különben sorszám, név, `yyyy.MM.dd HH:mm` idő és pont. Az első sor a primary container színt kapja.

#### `rememberDateFormat(): SimpleDateFormat`

- Paraméter: nincs.
- Visszatérés: `yyyy.MM.dd HH:mm` formázó, a készülék locale-jával.
- Mellékhatás: nincs. A függvény neve `remember`, de nem hívja a Compose `remember`-t, minden kompozíción új formázó készül.
- Viselkedés: a toplista időbélyegének kiírására szolgál.

### `ui/theme/Theme.kt`, `Color.kt`, `Type.kt`

`_2048Theme(darkTheme, dynamicColor, content)`

- Paraméterek: `darkTheme` a rendszer témája, `dynamicColor` alapból igaz, `content` a képernyő.
- Visszatérés: `MaterialTheme`.
- Mellékhatás: Android 12-től dinamikus színsémát vesz a kontextusból. Régebbi rendszeren a `DarkColorScheme` vagy a `LightColorScheme` megy.
- Viselkedés: a tipográfia a `Typography`. A `Color.kt` a lila, szürkéslila és rózsaszín Material párokat tartja. A `Type.kt` a `bodyLarge` stílust állítja, 16 sp.

---

## Játékszabály

### `game/Direction.kt`

`enum class Direction`: `UP`, `DOWN`, `LEFT`, `RIGHT`. Metódusa nincs. A képernyő lefelé pozitív `dy`, ezért a pozitív függőleges húzás `DOWN`.

### `game/TileData.kt`

| Mező | Típus | Jelentés |
| --- | --- | --- |
| `id` | `Long` | Stabil Compose-kulcs. Új csempe és összevont csempe új azonosítót kap |
| `value` | `Int` | 2 hatványa |
| `row`, `col` | `Int` | 0 és 3 közötti célcella |
| `isMerged` | `Boolean` | Igaz az összevont értéken, amíg az animáció tart. Alapból hamis |
| `isNew` | `Boolean` | Igaz a lépés utáni véletlen csempén, amíg az animáció tart. Alapból hamis |

### `game/MoveResult.kt`

| Mező | Jelentés |
| --- | --- |
| `moved` | A tábla változott |
| `scoreGained` | A lépésben szerzett pont, érvénytelen lépésnél 0 |
| `newTileSpawned` | Új csempe került üres mezőre |

### `game/SwipeResolver.kt`

`object SwipeResolver`. Privát konstans: `AXIS_LIMIT_RADIANS = PI / 6`, tehát 30 fok.

`resolve(dx: Float, dy: Float, threshold: Float): Direction?`

- Paraméterek: a húzás vízszintes és függőleges összege pixelben, és a minimális úthossz. A képernyő 60-at ad.
- Visszatérés: `LEFT`, `RIGHT`, `UP`, `DOWN`, vagy `null`.
- Mellékhatás: nincs.
- Viselkedés: ha a teljes út hossza, a `hypot`, nem nagyobb a küszöbnél, `null`. A szög a vízszintestől mért `atan2`. 30 fok alatt a `dx` előjele ad jobbot vagy balt. 60 fok fölött a `dy` előjele ad lefelé vagy felfelé. 30 és 60 fok között átló, `null`. Egy 200×80-as húzás körülbelül 22 fok, tehát vízszintes lépés. Egy 45 fokos húzás nem lépés.

### `game/GameEngine.kt`

Konstruktor: `random: Random = Random.Default`. A tesztek ide injektálhatnak rögzített véletlent. A mező privát.

| Mező | Láthatóság | Jelentés |
| --- | --- | --- |
| `board` | publikus olvasás, privát írás | 16 egész, sorfolytonos. 0 az üres mező |
| `activeTiles` | publikus olvasás, privát írás | A látható és a még elrejtendő csempék |
| `score` | publikus olvasás, privát írás | Összpont |
| `isGameOver` | publikus olvasás, privát írás | Nincs további lépés |
| `nextTileId` | privát | A következő csempeazonosító, 1-től indul |

`resetGame()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: üres tábla, 0 pont, nincs játék vége, az azonosító 1-ről indul. Két véletlen csempe születik, majd mindkettő `isNew` és `isMerged` jelzője hamis lesz.
- Viselkedés: a nyitó tábla nem animál. A két csempe értéke külön-külön 90% eséllyel 2, 10% eséllyel 4.

`loadGame(savedBoard: List<Int>, savedScore: Int, savedIsGameOver: Boolean)`

- Paraméterek: 16 elemű tábla, pont, és a mentett játékvége jelző.
- Visszatérés: `Unit`.
- Mellékhatás: felülírja a táblát, a pontot és a csempéket. Az azonosítók 1-től újra kiosztódnak, sorfolytonosan, csak a pozitív mezőkre.
- Viselkedés: nem 16 elemnél `IllegalArgumentException`, szövege `Board size must be exactly 16`. A játék vége igaz, ha a mentés igaz, vagy a tábla maga már végállapot. A betöltött csempék nem újak és nem összevontak.

`spawnRandomTile(): Boolean`

- Paraméter: nincs.
- Visszatérés: `true`, ha került csempe üres mezőre, különben `false`.
- Mellékhatás: új `TileData` kerül a lista végére, `isNew` igaz. A `board` a tényleges csempékből frissül. A meglévő `isMerged` jelzőket nem törli.
- Viselkedés: az üres indexek közül a `random` választ. A lépés közben hívva a forráscsempék még a listán maradnak, a képernyő az új csempét a csúszás végéig rejti.

`finishMoveAnimation()`

- Paraméter: nincs.
- Visszatérés: `Unit`.
- Mellékhatás: cellánként egy csempe marad, minden `isNew` és `isMerged` hamis, a `board` ehhez igazodik.
- Viselkedés: egy mezőn az `isMerged` csempe, vagy a nagyobb azonosítójú csempe nyer. Az összevonás forrásai így eltűnnek, az összevont érték marad.

`move(direction: Direction): MoveResult`

- Paraméter: irány.
- Visszatérés: `MoveResult`.
- Mellékhatás: játék vége alatt a mezők nem változnak, az eredmény `moved = false`. Érvényes lépésnél a csempék a célcellára kerülnek, a pont nő, új csempe próbál születni, és a játékvége újraszámolódik. Érvénytelen lépésnél a tábla és a pont marad, új csempe nincs, a játékvége jelző akkor is frissül.
- Viselkedés: a négy sor vagy oszlop a haladás irányában rendezve megy végig. Két azonos szomszédos érték egy mezőre csúszik: mindkét forrás a célcellán marad `isMerged = false` értékkel, és egy új, `isMerged = true` csempe kapja az összevont értéket. A mutató kettőt lép, ezért `[2, 2, 2, 2]` balra két 4-es, 8 pont, nem egy 8-as. A `board` az összevont értéket mutatja már a csúszás alatt is, mert a szinkron a cella nyertes csempéjét írja ki. A források a `finishMoveAnimation`-ig a csempelistán maradnak.

`mergeLine(line: List<Int>): Pair<List<Int>, Int>`

- Paraméter: négy egész egy sorban vagy oszlopban, a haladás irányában.
- Visszatérés: a négy elemű eredmény és a szerzett pont.
- Mellékhatás: a motor mezőit nem írja. A `move` nem ezt hívja, a teszt és a szabályellenőrzés igen.
- Viselkedés: a nullák kiesnek, azonos szomszédok egyszer összevonódnak, a mutató kettőt lép, a sor 4 hosszra töltődik nullákkal.

`checkGameOver(): Boolean`

- Paraméter: nincs.
- Visszatérés: `true`, ha a 16 mező tele van, és nincs vízszintes vagy függőleges szomszédos azonos érték.
- Mellékhatás: a mezőket nem írja. A `move` és a `loadGame` a saját `isGameOver` mezőjébe másolja az eredményt.
- Viselkedés: üres mezőnél azonnal `false`. Átlós egyezés nem számít lépésnek.

Privát segédek, mind mellékhatás nélkül, kivéve a táblaszinkront:

- `cleanEffectiveTiles(tiles)`: cellánként egy csempe. Üres cellára bármely csempe bekerül. Ha már van csempe, az új akkor írja felül, ha `isMerged`, vagy nagyobb az azonosítója.
- `syncBoardFromActiveTiles()`: 16 nullából álló tömböt tölt a tényleges csempék értékével, és ezt adja a `board`-nak.
- `getTilesInLine(tiles, lineIdx, direction)`: egy sort vagy oszlopot ad, a haladás felé rendezve. Jobbra és lefelé a koordináta csökkenő.
- `processLineMove(tilesInLine, lineIdx, direction)`: hármas eredmény, a célcsempék, a sor pontja és az, hogy mozdult-e valami. A célpozíció 0-tól nő.
- `getCoordinates(lineIdx, targetPos, direction)`: balra `(lineIdx, targetPos)`, jobbra `(lineIdx, 3 - targetPos)`, fel `(targetPos, lineIdx)`, le `(3 - targetPos, lineIdx)`.

---

## Belépési szabály

### `auth/AuthRules.kt`

#### `AuthAttempt`

- `Reject(message: String)`: a felhasználónak szóló hiba.
- `Accept(username: String, passwordHash: String)`: a már trimmelt név és a SHA-256 hash.

#### `AuthRules`

Konstans üzenetek: `EMPTY_USERNAME`, `EMPTY_PASSWORD`, `USERNAME_TAKEN`, `BAD_CREDENTIALS`.

`decideRegistration(username: String, password: String, usernameTaken: Boolean): AuthAttempt`

- Paraméterek: nyers név, nyers jelszó, és hogy a trimmelt név foglalt-e. A foglaltságot a hívó nézi meg.
- Visszatérés: `Reject` vagy `Accept`.
- Mellékhatás: hash számítás az elfogadáskor. Adatbázist nem ír.
- Viselkedés: üres név, üres jelszó, majd foglalt név, ebben a sorrendben. A név és a jelszó `trim` után számít.

`decideLogin(username: String, password: String, storedPasswordHash: String?): AuthAttempt`

- Paraméterek: nyers név, nyers jelszó, a tárolt hash vagy `null`, ha nincs ilyen user.
- Visszatérés: `Reject` vagy `Accept`.
- Mellékhatás: hash számítás. Felhasználót nem hoz létre és nem módosít.
- Viselkedés: üres mező külön üzenet. Hiányzó user és rossz jelszó ugyanaz a `BAD_CREDENTIALS` szöveg.

`applyRegistration(users: Map<String, String>, username: String, password: String): Pair<Map<String, String>, String?>`

- Paraméterek: név és hash térkép, nyers név, nyers jelszó. A teszt használja, a ViewModel nem.
- Visszatérés: az új térkép, és `null` hiba elfogadáskor. Elutasításkor az eredeti térkép és a hibaüzenet.
- Mellékhatás: a bemeneti térképet nem módosítja, elfogadáskor új térképet ad vissza.
- Viselkedés: a foglaltság a trimmelt név kulcsa.

`applyLogin(users: Map<String, String>, username: String, password: String): String?`

- Paraméterek: név és hash térkép, nyers név, nyers jelszó.
- Visszatérés: hibaüzenet, vagy `null`, ha a belépés rendben.
- Mellékhatás: a térképet nem írja.
- Viselkedés: a tárolt hash a trimmelt név alatt keresett érték.

---

## Adat

### `data/AppDatabase.kt`

Absztrakt `RoomDatabase`, 1-es verzió, sémaexport nélkül. Entitások: `UserEntity`, `GameStateEntity`, `LeaderboardEntity`.

`userDao()`, `gameStateDao()`, `leaderboardDao()`

- Paraméter: nincs.
- Visszatérés: a Room által készített DAO.
- Mellékhatás: nincs, a műveletek a DAO-n vannak.

`getDatabase(context: Context): AppDatabase`

- Paraméter: bármely kontextus. A builder az `applicationContext`-et használja.
- Visszatérés: a folyamat egyetlen `mi2048_database` példánya.
- Mellékhatás: első híváskor létrehozza és a `INSTANCE`-ba teszi. A mező `@Volatile`, a létrehozás `synchronized`.
- Viselkedés: a ViewModel ezt hívja. Az instrumentált újranyitás teszt nem ezt, hanem kétszer saját `Room.databaseBuilder`-t, `restart_check` néven, hogy a lezárás és újranyitás látszódjon.

### `data/UserEntity.kt`

Tábla: `users`. A `username` egyedi index.

| Mező | Jelentés |
| --- | --- |
| `userId` | Automatikus elsődleges kulcs, beszúráskor 0 |
| `username` | Trimmelt név |
| `passwordHash` | SHA-256, kisbetűs hex, 64 karakter |
| `createdAt` | Létrehozáskor `System.currentTimeMillis()` |

### `data/UserDao.kt`

`insertUser(user: UserEntity): Long`

- Visszatérés: a beszúrt sor azonosítója.
- Mellékhatás: új sor. `OnConflictStrategy.ABORT`, az egyedi név ütközése nem cserél sort.
- Viselkedés: a ViewModel a long értéket `Int` user azonosítóvá alakítja.

`getUserByUsername(username: String): UserEntity?`

- Visszatérés: az első találat, vagy `null`.
- Mellékhatás: nincs.
- Viselkedés: `SELECT * FROM users WHERE username = :username LIMIT 1`.

`getUserById(userId: Int): UserEntity?`

- Visszatérés: a sor, vagy `null`.
- Mellékhatás: nincs.
- Viselkedés: a munkamenet helyreállítása ezzel keresi meg a usert.

### `data/GameStateEntity.kt`

Tábla: `game_state`. Egy usernek egy sora van, a `userId` az elsődleges kulcs.

| Mező | Jelentés |
| --- | --- |
| `userId` | A `users.userId` |
| `boardState` | 16 egész, vesszővel tagolva |
| `score` | Mentett pont |
| `isGameOver` | Mentett végállapot |
| `updatedAt` | A példány létrehozásakor aktuális idő |

### `data/GameStateDao.kt`

`saveGameState(gameState: GameStateEntity)`

- Visszatérés: `Unit`.
- Mellékhatás: beszúr, vagy ugyanazon `userId` sorát kicseréli.
- Viselkedés: minden érvényes lépés és az új játék ezt hívja bejelentkezett usernél.

`getGameState(userId: Int): GameStateEntity?`

- Visszatérés: a sor, vagy `null`.
- Mellékhatás: nincs.

`deleteGameState(userId: Int)`

- Visszatérés: `Unit`.
- Mellékhatás: törli a user sorát.
- Viselkedés: a ViewModel nem hívja. Az instrumentált teszt a törlés után `null`-t vár.

### `data/LeaderboardEntity.kt`

Tábla: `leaderboard`.

| Mező | Jelentés |
| --- | --- |
| `id` | Automatikus kulcs. Azonos pontnál a kisebb `id` van előbb |
| `userId` | A játékos |
| `username` | A toplistán látható név |
| `score` | A játék végekor elért pont |
| `timestamp` | Alapból a létrehozás ideje |

### `data/LeaderboardDao.kt`

`insertScore(entry: LeaderboardEntity): Long`

- Visszatérés: az új sor azonosítója.
- Mellékhatás: mindig új sort szúr. Ugyanazon user korábbi eredménye megmarad.
- Viselkedés: nincs ütközési stratégia, az `id` automatikus.

`getTopScores(limit: Int = 50): Flow<List<LeaderboardEntity>>`

- Paraméter: felső korlát, a ViewModel 50-et ad.
- Visszatérés: folyam, ami a tábla változásakor új listát ad.
- Mellékhatás: nincs írás.
- Viselkedés: `ORDER BY score DESC, id ASC`.

`getTopScoresList(limit: Int = 50): List<LeaderboardEntity>`

- Paraméter: felső korlát.
- Visszatérés: egy pillanatkép. Felfüggesztő.
- Mellékhatás: nincs írás.
- Viselkedés: ugyanaz a rendezés. Az instrumentált teszt ezt hívja.

### `data/PasswordHasher.kt`

`hashPassword(password: String): String`

- Paraméter: a már trimmelt jelszó.
- Visszatérés: 64 karakteres kisbetűs hex SHA-256.
- Mellékhatás: nincs. A nyers jelszó nem tárolódik.
- Viselkedés: UTF-8 bájtok mennek a `MessageDigest`-be. Ugyanaz a szöveg ugyanazt a hash-t adja, két különböző szöveg a teszt szerint különbözőt.

### `data/SessionPreferences.kt`

Fájl: `session_prefs`, `MODE_PRIVATE`. Kulcsok: `user_id`, `guest`. A hiányzó user értéke `-1`.

| Metódus | Paraméter | Visszatérés | Mellékhatás | Viselkedés |
| --- | --- | --- | --- | --- |
| `userId` | nincs | `Int?` | nincs | `-1` esetén `null` |
| `isGuest` | nincs | `Boolean` | nincs | A `guest` kulcs, alapból hamis |
| `setUser` | `userId: Int` | `Unit` | `commit` | Elmenti a kulcsot, a vendégjelzőt hamisra teszi |
| `setGuest` | nincs | `Unit` | `commit` | Törli a user kulcsot, a vendégjelző igaz |
| `clear` | nincs | `Unit` | `commit` | Törli a user kulcsot, a vendégjelző hamis |

### `data/GuestPreferences.kt`

Fájl: `guest_prefs`, `MODE_PRIVATE`. Kulcsok: `guest_board`, `guest_score`, `guest_is_game_over`, `has_guest_game`.

`saveGuestGameState(boardStr: String, score: Int, isGameOver: Boolean)`

- Visszatérés: `Unit`.
- Mellékhatás: mind a négy kulcsot írja, `commit` hívással, tehát a hívás visszatérésekor a lemezre került.
- Viselkedés: a `has_guest_game` igaz lesz.

`getGuestBoard(): String?`, `getGuestScore(): Int`, `getGuestIsGameOver(): Boolean`, `hasSavedGuestGame(): Boolean`

- Mellékhatás: nincs.
- Viselkedés: hiányzó tábla `null`, hiányzó pont 0, hiányzó játékvége hamis, hiányzó jelző hamis.

`clearGuestGameState()`

- Visszatérés: `Unit`.
- Mellékhatás: a teljes `guest_prefs` fájlt üríti, `commit` hívással.
- Viselkedés: kijelentkezés vendégként, és az activity tényleges bezárása hívja.

---

## Tesztek

A napi `./gradlew :app:testDebugUnitTest` a `FlawedMergeRuleTest` osztályt kihagyja. A többi teszt mellékhatása az állítás: a motor, a hash és a döntés tiszta függvényein fut, fájlt nem ír.

| Fájl | Mit bizonyít |
| --- | --- |
| `ExampleUnitTest` | `2 + 2` egyenlő 4-gyel. Sablon teszt |
| `AuthValidationTest` | A hash stabil és különböző jelszóra különböző. Üres név, foglalt név és rossz jelszó nem növeli a usertérképet, és nem jelent belépést |
| `GameEngineTest` | Összevonás, pont, egyetlen összevonás lépésenként, érvénytelen lépés nem dob új csempét, érvényes lépés pontosan egy új 2-est vagy 4-est dob, a források az animáció végéig megmaradnak, a lezárás után `[2,2,2,2]`-ből két 4-es marad, a kiírt tábla egy új motorban ugyanaz |
| `SwipeResolverTest` | Az átló és a rövid húzás `null`. A tengelyirányú húzás irányt ad. A 200×80 és a −200×80 jobbra és balra lép |
| `FlawedMergeRuleTest` | A belső `FlawedGameEngine.mergeLineFlawed` láncban von össze, `[2,2,2,2]`-ből `[8,0,0,0]` lesz. Az elvárt érték `[4,4,0,0]`, ezért a teszt elbukik. Parancs: `./gradlew :app:testDebugUnitTest -PrunFlawed --tests szofverfejlesztes.mi2048.game.FlawedMergeRuleTest` |
| `ExampleInstrumentedTest` | A csomagnév `szofverfejlesztes.mi2048`. Sablon teszt, eszközön fut |
| `RoomDatabaseTest` | Eszközön fut. User beszúrása és visszaolvasása. Játszma mentése, olvasása, törlése. Toplista: nagyobb pont előbb, azonos pontnál kisebb `id` előbb. `testGameStateSurvivesDatabaseReopen`: fájlos adatbázis, lezárás, új kapcsolat, user és tábla, majd `GameEngine.loadGame` |

A `FlawedGameEngine` privát belső osztály, egy metódussal. `mergeLineFlawed(line: List<Int>): List<Int>` addig von össze, amíg egy menetben történt csere. Mellékhatása csak a helyi lista. A játék motorja nem hívja.
