# Homework4MathTree - Szabályrendszer és Kifejezésnyelv Dokumentáció

Ez a dokumentum bemutatja a **Homework4MathTree** alkalmazásban értelmezhető összes szabálytípust, szintaktikai szerkezetet és akciót példákkal illusztrálva.

---

## Tartalomjegyzék
1. [Alapvető Szabálystruktúra](#1-alapvető-szabálystruktúra)
2. [Feltételek (Conditions) Felépítése](#2-feltételek-conditions-felépítése)
   - [2.1 Összehasonlítások és Típusok](#21-összehasonlítások-és-típusok)
   - [2.2 Logikai Műveletek és Tagadás](#22-logikai-műveletek-és-tagadás)
   - [2.3 Matematikai Műveletek és Függvények](#23-matematikai-műveletek-és-függvények)
   - [2.4 Objektum Tulajdonságok Vizsgálata (Pontozott Elérés)](#24-objektum-tulajdonságok-vizsgálata-pontozott-elérés)
   - [2.5 Listák és Változó Alapú Indexelés a Feltételekben](#25-listák-és-változó-alapú-indexelés-a-feltételekben)
3. [Szabály Akciók (Következmények a `then` után)](#3-szabály-akciók-következmények-a-then-után)
   - [3.1 Értékadás Változóba (Assignment)](#31-értékadás-változóba-assignment)
   - [3.2 Értékadás Beágyazott Objektum Tulajdonságba](#32-értékadás-beágyazott-objektum-tulajdonságba)
   - [3.3 Szabálycsoport Meghívása / Fókuszváltás (Invoke / Focus)](#33-szabálycsoport-meghívása--fókuszváltás-invoke--focus)
   - [3.4 Időzítő Vezérlése (Start / Stop Timer)](#34-időzítő-vezérlése-start--stop-timer)
   - [3.5 Objektum Példányosítása (Create Object)](#35-objektum-példányosítása-create-object)
   - [3.6 Objektum Törlése (Delete Object)](#36-objektum-törlése-delete-object)
   - [3.7 Lista Példányosítása (Create List / ArrayList)](#37-lista-példányosítása-create-list--arraylist)
   - [3.8 Listakezelő Műveletek és Változó Alapú Indexelés](#38-listakezelő-műveletek-és-változó-alapú-indexelés)
   - [3.9 Toaster Üzenet Megjelenítése (Make a Toaster Message)](#39-toaster-üzenet-megjelenítése-make-a-toaster-message)
4. [Több Akciós (Multi-Action) Szabályok](#4-több-akciós-multi-action-szabályok)
5. [Szabály Láncolás (Forward Chaining) és Időzítők](#5-szabály-láncolás-forward-chaining-és-időzítők)

---

## 1. Alapvető Szabálystruktúra

A szabályok két fő szintaktikai formát követhetnek:

### A) Feltételes szabály (`if ... then ...`)
Akkor hajtódik végre, ha a megadott logikai feltétel értéke igaz (`true`).
```text
if <feltétel> then <akció1> [then <akció2> ...]
```
*Példa:*
```text
if temp > 25 then start timer Klíma Időzítő
```

### B) Feltétel nélküli szabály (`unconditionally ...`)
Feltétel nélkül végrehajtandó szabály. Nem indul el az általános szabályfuttatáskor, kizárólag akkor értékelődik ki, amikor fókusz érkezik a címkéjére (pl. inicializáló `init` szabályok).
```text
unconditionally <akció1> [then <akció2> ...]
```
*Példa:*
```text
unconditionally create list kosar then conclude that i = 0
```

---

## 2. Feltételek (Conditions) Felépítése

### 2.1 Összehasonlítások és Típusok
A feltételekben számok, szövegek és logikai értékek hasonlíthatók össze a következő relációkkal:
* Egyenlőség: `==`
* Nem egyenlő: `!=`
* Kisebb, nagyobb: `<`, `>`
* Kisebb vagy egyenlő, nagyobb vagy egyenlő: `<=`, `>=`

*Példák:*
```text
// Számok összehasonlítása
if x1 <= 10 then conclude that x1 = x1 + 2

// Szöveges értékek összehasonlítása
if status == "aktív" then invoke Klíma rules
if alma1.szín != "piros" then conclude that alma1.szín = "piros"

// Logikai értékek vizsgálata (igaz / hamis / true / false)
if isHot == true then invoke Klíma rules
if autoMode == hamis then conclude that autoMode = igaz
```

---

### 2.2 Logikai Műveletek és Tagadás
Több részfeltétel összekapcsolható logikai operátorokkal:
* Logikai ÉS: `and` vagy `&&`
* Logikai VAGY: `or` vagy `||`
* Tagadás: `not` vagy `!`

*Példák:*
```text
// Logikai ÉS
if temp > 25 and humidity > 60 then start timer Klíma Időzítő
if x >= 0 && x <= 100 then conclude that validRange = true

// Logikai VAGY
if temp > 30 or isEmergency == true then invoke Vészhelyzet rules
if status == "hiba" || status == "leállítva" then conclude that systemReady = false

// Tagadás
if not isRunning then start timer Klíma Időzítő
if !(temp <= 20) then conclude that alert = "Meleg van"
```

---

### 2.3 Matematikai Műveletek és Függvények
A feltételekben tetszőleges matematikai kifejezések, műveleti sorrend, zárójelezés és beépített függvények használhatók:
* Alapműveletek: `+`, `-`, `*`, `/`
* Hatványozás és gyökvonás: `^`, `√`, `sqrt()`
* Trigonometria: `sin()`, `cos()`, `tan()`, `cot()` (fok vagy radián módban)
* Konstansok: `pi`, `π`, `e`

*Példák:*
```text
// Hatványozás és gyökvonás
if sqrt(a ^ 2 + b ^ 2) > 10 then conclude that tavolsagNagy = true
if 3 √ 27 == 3 then conclude that matekOk = true

// Trigonometria
if sin(szog) > 0.5 then conclude that irany = "felfele"

// Számítás a feltétel mindkét oldalán
if 2 * x + 5 < y / 2 then conclude that x = x + 1
```

---

### 2.4 Objektum Tulajdonságok Vizsgálata (Pontozott Elérés)
Az összetett objektumok (és beágyazott objektumok) mezői ponttal (`.`) érhetők el a kifejezésekben:

*Példák:*
```text
// Lokális munkaterület objektumának elérése
if zöldAlmafa.almák.szín == "zöld" then conclude that zöldAlmafa.almák.szín = "piros"
if zöldAlmafa.almák.súly >= 150 then conclude that erett = true

// Teljes munkaterület-útvonalas elérés (Workspace.Objektum.Tulajdonság)
if Fő_Munkaterület.zöldAlmafa.almák.szín == "piros" then invoke Szüret rules
```

---

### 2.5 Listák és Változó Alapú Indexelés a Feltételekben
Az `ArrayList` típusú objektumok elemei, tulajdonságai és állapota közvetlenül vizsgálhatók a feltételekben:

#### A) Indexelés konstans számmal és **változóval / kifejezéssel**:
```text
// 1. Konstans indexelés
if kosar[0] == "alma" then conclude that elsoAlma = true

// 2. VÁLTOZÓ ALAPÚ INDEXELÉS (pl. az 'i' változó értéke határozza meg az elemet)
if kosar[i] == "alma" then set kosar[i] = "pirosAlma"

// 3. Tetszőleges kifejezés indexként
if kosar[i + 1] == "körte" then conclude that kovetkezoKorte = true
if szamok[idx * 2] > 100 then invoke NagySzam rules
if kosar[kosar.size - 1] == "szilva" then conclude that utolsoSzilva = true

// 4. Listában tárolt objektum tulajdonságára való hivatkozás (index: konstans, változó, kifejezés, vagy objektum tulajdonsága!)
if kosar[0].szin == "piros" then invoke PirosAlma rules
if kosar[i].szin == "zold" then set kosar[i].szin = "erettZold"
if kosar[alma1.idx].szin == "piros" then conclude that kosar[alma1.idx].szin = "sarga"
if kosar[alma1.idx + 1].suly > 150 then set kosar[alma1.idx + 1].erett = true
```

#### B) Lista mérete, hossza és üressége:
```text
// .size / .length vagy size() / length()
if kosar.size >= 5 then invoke TeleKosar rules
if length(szamok) == 0 then add 1 to szamok

// .isEmpty vagy isEmpty()
if kosar.isEmpty then add "első_elem" to kosar
if isEmpty(kosar) == false then conclude that vanElem = true
```

#### C) Tartalmazás vizsgálat (`contains`):
```text
if kosar contains "alma" then remove "alma" from kosar
if not (kosar contains "szilva") then add "szilva" to kosar
if contains(szamok, 42) then conclude that megvanAVallomas = true
```

#### D) Keresés és egyéb beépített lekérdezések:
```text
if indexOf(kosar, "alma") == 0 then conclude that almaAzElso = true
if first(kosar) == "alma" then conclude that kezdoElem = "alma"
if last(kosar) == "szilva" then conclude that zaroElem = "szilva"
```

---

## 3. Szabály Akciók (Következmények a `then` után)

Egy szabály feltételének teljesülésekor végrehajtható akciók részletes listája:

### 3.1 Értékadás Változóba (Assignment)
Új értéket rendel egy meglévő vagy új munkaterület-változóhoz.
* Kulcsszóval: `conclude that <változó> = <kifejezés>`
* Egyszerűen: `<változó> = <kifejezés>`

*Példák:*
```text
// Konstans értékadás
if isHot == true then conclude that status = "Hűtés_szükséges"

// Kifejezés kiértékelése és mentése
if temp > 25 then conclude that deltaTemp = temp - 25

// Változó önmagára hivatkozása (növelés, csökkentés)
if x1 <= 10 then conclude that x1 = x1 + 2

// Rövid forma conclude that nélkül
if x < 5 then x = x + 1
```

---

### 3.2 Értékadás Beágyazott Objektum Tulajdonságba
Egy objektum vagy beágyazott objektum mezőjének felülírása pontozott elérési útvonallal.

*Példák:*
```text
if zöldAlmafa.almák.szín == "zöld" then conclude that zöldAlmafa.almák.szín = "piros"
if erett == true then conclude that zöldAlmafa.almák.súly = zöldAlmafa.almák.súly + 20
```

---

### 3.3 Szabálycsoport Meghívása / Fókuszváltás (Invoke / Focus)
Az adott címkével (label) ellátott szabályokat azonnal beteszi a feldolgozási sorba (Process Queue), beleértve a feltétel nélküli inicializáló szabályokat is.
* `invoke <címke> rules`
* `focus on <címke>`

*Példák:*
```text
if isHot == true then invoke Klíma rules
if status == "indítás" then invoke init rules
if hibaKod > 0 then focus on Riasztás
```

---

### 3.4 Időzítő Vezérlése (Start / Stop Timer)
Elindítja vagy leállítja a megadott nevű időzítőt (`Timer`), amely periodikusan beütemezi a célcímkéhez tartozó szabályokat.
* Indítás: `start timer <időzítőNév>` (vagy `start <időzítőNév>`)
* Leállítás: `stop timer <időzítőNév>` (vagy `stop <időzítőNév>`)

*Példák:*
```text
// Időzítő elindítása
if temp > 25 then start timer Klíma Időzítő

// Időzítő leállítása
if temp <= 20 then stop timer Klíma Időzítő
```

---

### 3.5 Objektum Példányosítása (Create Object)
Létrehoz egy új objektumpéldányt a megadott osztálydefinícióból (`ClassDef`).
* Változóba: `create object from <Osztály> into variable <változóNév>`
* Tulajdonságba: `create object from <Osztály> into property <objektum.tulajdonság>`

*Példák:*
```text
// Példányosítás önálló objektumként (változóba)
unconditionally create object from Alma into variable alma1
if x > 10 then create object from Alma into variable alma2

// Példányosítás beágyazott tulajdonságként (pl. fán lévő alma)
if x < 5 then create object from Alma into property zöldAlmafa.almák
```

---

### 3.6 Objektum Törlése (Delete Object)
Töröl egy meglévő objektumpéldányt a munkaterületről vagy törli egy objektum tulajdonsághivatkozását. Ha a törölt objektum szerepel bármelyik listában (`ArrayList`), a rendszer automatikusan eltávolítja a hivatkozásait a listákból is.
* Kulcsszó formák:
  * `delete object <cél>` (vagy `delete object variable <cél>`, `delete object property <cél>`)
  * `delete <cél>` vagy `destroy object <cél>` vagy `destroy <cél>` vagy `remove object <cél>`
  * Magyar kulcsszavak: `töröld az objektumot <cél>` vagy `töröld <cél>`

*Példák:*
```text
// Önálló munkaterületi objektumpéldány törlése
if alma1.súly > 200 then delete object alma1

// Beágyazott objektumtulajdonság hivatkozásának törlése
if zöldAlmafa.almák != null then delete object zöldAlmafa.almák

// Szinonimák használata
if status == "lejárt" then destroy object munkamenet1
if elem.érvényes == false then töröld az objektumot elem
```

---

### 3.7 Lista Példányosítása (Create List / ArrayList)
Létrehoz egy új, megnevezett dinamikus listát (`ArrayList` típusú objektumot).
* Rövid forma: `create list <listaNév>` vagy `create arraylist <listaNév>`
* Általános forma: `create object from ArrayList into variable <listaNév>`

*Példák:*
```text
// Inicializáláskor lista létrehozása
unconditionally create list kosar
unconditionally create list szamok

// Feltételhez kötött lista létrehozás
if kosarLetezik == false then create list kosar
```

---

### 3.8 Listakezelő Műveletek és Változó Alapú Indexelés

#### A) Elem hozzáfűzése a lista végéhez (`add to`)
```text
add <kifejezés> to <listaNév>
add <kifejezés> to list <listaNév>
```
*Példák:*
```text
if kosar.size < 5 then add "alma" to kosar
if x > 0 then add (x * 2) to list szamok
unconditionally add 10 to szamok then add 20 to szamok
```

#### B) Elem beszúrása adott indexre (`insert into ... at ...`)
**Az index tetszőleges kifejezés és változóhivatkozás is lehet!**
```text
insert <kifejezés> into <listaNév> at <indexKifejezés>
insert <kifejezés> into list <listaNév> at <indexKifejezés>
```
*Példák:*
```text
// Beszúrás konstans indexre (lista elejére)
if true then insert "narancs" into kosar at 0

// BESZÚRÁS VÁLTOZÓ ALAPJÁN (az 'i' változó pozíciójára)
if i >= 0 then insert "körte" into kosar at i

// Beszúrás számított kifejezés indexre
if idx < kosar.size then insert (x + 1) into list szamok at idx + 1
```

#### C) Elem felülírása adott indexen (`set [...] = ...` vagy `conclude that [...] = ...`)
**Az index tetszőleges kifejezés, változóhivatkozás vagy objektum tulajdonság is lehet! Listában tárolt objektum tulajdonsága is módosítható!**
```text
set <listaNév>[<indexKifejezés>] = <kifejezés>
set <listaNév>[<indexKifejezés>].<tulajdonságNév> = <kifejezés>
conclude that <listaNév>[<indexKifejezés>] = <kifejezés>
conclude that <listaNév>[<indexKifejezés>].<tulajdonságNév> = <kifejezés>
```
*Példák:*
```text
// Konstans indexen lévő elem módosítása
if kosar.size > 0 then set kosar[0] = "szilva"

// MÓDOSÍTÁS VÁLTOZÓ INDEXELÉSSEL (a kosár 'i'-edik elemének felülírása)
if kosar[i] == "alma" then set kosar[i] = "pirosAlma"

// Listában lévő objektum tulajdonságának módosítása változó indexeléssel
if kosar[i].szin == "zold" then set kosar[i].szin = "erettZold"

// Listában lévő objektum tulajdonságának módosítása objektum tulajdonsága általi indexeléssel
if kosar[alma1.idx].szin == "piros" then conclude that kosar[alma1.idx].szin = "sarga"

// Módosítás számított indexkifejezéssel conclude that szintaxissal
if idx > 0 then conclude that szamok[idx + 1] = x * 10
```

#### D) Elem törlése érték szerint (`remove ... from ...`)
```text
remove <kifejezés> from <listaNév>
remove <kifejezés> from list <listaNév>
```
*Példák:*
```text
if kosar contains "alma" then remove "alma" from kosar
if x == 0 then remove 0 from list szamok
```

#### E) Elem törlése index alapján (`remove at ... from ...`)
**Az index tetszőleges kifejezés és változóhivatkozás is lehet!**
```text
remove at <indexKifejezés> from <listaNév>
remove at <indexKifejezés> from list <listaNév>
```
*Példák:*
```text
// Első elem törlése konstans indexszel
if kosar.size > 0 then remove at 0 from kosar

// TÖRLÉS VÁLTOZÓ INDEXELÉSSEL (az 'i'-edik elem törlése)
if i < kosar.size then remove at i from kosar

// Utolsó elem törlése számított kifejezéssel
if kosar.size > 0 then remove at (kosar.size - 1) from list kosar
```

#### F) Lista kiürítése (`clear`)
```text
clear <listaNév>
clear list <listaNév>
```
*Példák:*
```text
if kosar.size > 10 then clear kosar
if status == "reset" then clear list szamok
```

---

### 3.9 Toaster Üzenet Megjelenítése (Make a Toaster Message)
Egy Toast (toaster) értesítési üzenetet jelenít meg a képernyőn hosszú időintervallummal (`Toast.LENGTH_LONG`), egy megadott karakterlánc konstans vagy kiértékelt kifejezés alapján.
* `make a toaster message <szöveg_konstans_vagy_kifejezés>`

*Példák:*
```text
if x < 10 then make a toaster message "Figyelmeztetés: x kisebb mint 10!"
if temp > 30 then make a toaster message "Túlmelegedés: " + temp + " °C"
```

Legenerált Android kód:
```kotlin
Toast.makeText(context, text, Toast.LENGTH_LONG).show();
```

---

## 4. Több Akciós (Multi-Action) Szabályok

Egyetlen szabály feltételének teljesülésekor több akció is végrehajtható sorrendben, a `then` kulcsszóval elválasztva. Az akciók egymás után, szekvenciálisan futnak le.

### Példa 1: Változó növelése, időzítő indítása és állapotfrissítés
```text
if temp < 20 then conclude that x = x + 1 then start timer Klíma Időzítő then conclude that status = "Klíma elindítva"
```

### Példa 2: Objektum példányosítása és tulajdonságának inicializálása
```text
unconditionally create object from Alma into variable alma2 then conclude that alma2.szín = "piros" then conclude that alma2.súly = 160
```

### Példa 3: Lista létrehozása, feltöltése és változó alapú módosítása
```text
unconditionally create list kosar then add "alma" to kosar then add "körte" to kosar then conclude that i = 0 then set kosar[i] = "szilva"
```

### Példa 4: Ciklusszerű feldolgozás és láncolás listán
```text
if i < kosar.size and kosar[i] == "zöldAlma" then set kosar[i] = "érettAlma" then conclude that i = i + 1
```

---

## 5. Szabály Láncolás (Forward Chaining) és Időzítők

### A) Láncolás működése (Forward Chaining)
Ha egy szabály fejlécében engedélyezve van a láncolás (`mayCauseChaining = true`):
1. Amikor a szabály módosítja egy változó, objektum-tulajdonság vagy lista értékét (pl. `x1`, `zöldAlmafa.almák.szín`, `kosar[i]`),
2. A rendszer automatikusan megkeresi az összes olyan aktív szabályt, amelynek feltétele hivatkozik erre a célra (pl. `x1 <= 10` vagy `kosar[i] == "alma"`),
3. És azonnal beütemezi őket a **Process Queue**-ba kiértékelésre.

*Példa láncolt számlálóra:*
```text
// 1. Kezdőérték beállítása (init címke alatt):
unconditionally conclude that x1 = 2

// 2. Láncolt szabály: x1 módosulása újraindítja a szabályt, amíg el nem éri a 10-et:
if x1 <= 10 then conclude that x1 = x1 + 2
```

### B) Időzítővel ütemezett szabályciklus
```text
// 1. Riasztási szabály a Klíma időzítő elindítására:
if temp > 25 then start timer Klíma Időzítő

// 2. A Klíma időzítő által periodikusan futtatott szabály:
if temp > 20 then conclude that temp = temp - 1

// 3. Leállítási szabály, amikor a hőmérséklet normalizálódik:
if temp <= 20 then stop timer Klíma Időzítő
```
