# CineMAnager

## Mozi- és helyfoglalási rendszer

A CineMAnager egy Android operációs rendszerre készített alkalmazás, amely egy kisebb mozi filmadatbázisának, termeinek, vetítéseinek és helyfoglalásainak kezelését teszi lehetővé.

A program célja az adatbázis-kezelési műveletek (CRUD) gyakorlati bemutatása egy hétköznapi felhasználási példán keresztül. Az alkalmazás magyar nyelvű felülettel rendelkezik.

## Fő funkciók

### Filmadatbázis
- Új filmek felvétele az adatbázisba.
- Filmek adatainak megtekintése, módosítása és törlése.
- Keresés a filmek között.
- A film címének, műfajának, játékidejének, korhatárának és főszereplőjének nyilvántartása.

### Mozitermek
- A mozitermek adatainak kezelése.
- A termekhez tartozó férőhelyek nyilvántartása.

### Moziműsor
- Filmek, mozitermek és vetítési időpontok összerendelése.
- A vetítések áttekintése és kezelése.
- Az időpontok ütközésének elkerülése ugyanazon teremben, a film játékidejének és a vetítések közötti takarítási időnek a figyelembevételével.

### Helyfoglalás
- A kiválasztott vetítéshez tartozó ülőhelyek megjelenítése.
- Szabad és foglalt helyek megkülönböztetése.
- Ülőhelyek kiválasztása és foglalása.
- Ugyanazon ülőhely többszöri foglalásának megakadályozása egy adott vetítésen.

### Foglalások
- A rögzített foglalások megtekintése és kezelése.

## Technológiai háttér

- Programozási nyelv: Kotlin
- Felhasználói felület: Android XML layoutok
- Adatbázis: SQLite
- Fejlesztőkörnyezet: Android Studio
- Build rendszer: Gradle

Az alkalmazás az adatokat helyi SQLite-adatbázisban tárolja, így a működéshez nincs szükség külön adatbázis-szerverre.

## Adatbázis felépítése

A program fő adategységei:

| Adategység | Rendeltetés |
| --- | --- |
| Filmek | A filmek alapadatainak nyilvántartása |
| Mozitermek | A mozitermek és férőhelyeik nyilvántartása |
| Vetítések | A filmek, termek és időpontok összekapcsolása |
| Foglalások | A vetítésekhez tartozó helyfoglalások nyilvántartása |

Az adatbázis kezelését a `DatabaseHelper` osztály végzi.

## Futtatás

1. A GitHub-tároló klónozása vagy letöltése.
2. Az Android-projekt megnyitása Android Studióban.
3. A Gradle szinkronizálás megvárása.
4. Android emulátor indítása vagy Android készülék csatlakoztatása.
5. Az alkalmazás indítása a Run gombbal (Shift + F10).

## Használat

1. A filmadatbázisban vegyünk fel filmeket.
2. A mozitermek menüpontban állítsuk be a termeket.
3. A moziműsorban rendeljünk a filmekhez vetítési időpontokat és termeket.
4. A helyfoglalás menüpontban válasszunk vetítést és szabad ülőhelyeket.
5. A foglalások menüpontban tekintsük meg a rögzített foglalásokat.

## Készítő

**Domoszlai László**

- Neptun-kód: UB0WCZ
- Miskolci Egyetem
- Mérnökinformatikus BSc
- Tantárgy: Mobil programozási alapok
- Készítés éve: 2026
- Verzió: 1.0

Az alkalmazás egyetemi beadandó feladatként, oktatási célból készült.
