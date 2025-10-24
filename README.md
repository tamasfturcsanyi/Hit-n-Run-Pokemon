# Hit & Run: Pokémon
by Turcsányi Tamás

A **Hit & Run: Pokémon** egy 3D-s autós játék.  
A játék sandbox típusú, tetszőlegesen lehet fel-alá vezetni a városban.  
A város, ami véletlenszerűen generált, Pokémonoknak ad otthont.  
Ha áthajtunk rajtuk, meghalnak. A játék számon tartja, hányat találtunk el.

---

## Controls

- **H:**
    - Kiírja a help ablakot

- **C:**
    - Váltás kameraállások között. Számokkal lehet váltani

- **M:**
    - Váltás shaderek között. Számokkal lehet váltani
  
- **K:**
  - Kirajzolja a tengelyt és a sugarat, ami körül forog az autó

- **Nyilak:**
    - Fel: gáz
    - Le: gáz hátramenetben
    - Jobb / Bal: a kormány elfordítása jobbra vagy balra

- **SPACE:**
    - Megakadályozza, hogy a kormány visszatérjen középállásba

- **Camera mozgatás Free módban** (mint az 5. laborban)
    - WASD: irányok
    - E / Q: magasság
    - Egér (lenyomva): lookAt
    - Shift: gyorsabb kameramozgás

---

## Features

### Írjon egy 3D autóverseny-játékot
Legyen egy irányítható avatar és egy pálya.  
Minden elem legyen textúrázott és árnyalt.  
A következő listából 3 elemet tartalmazzon a játék:

---

- **Heli:**
    - A kamera egy helikopter-szerű, fizikailag szimulált (de meg nem jelenített) objektumhoz legyen kötve.  
      A kamerát rugószerű erő és forgatónyomaték tartsa az avatar fölött-mögött, és az avatar felé fordulva.  
      Az erők és forgatónyomatékok lehetnek viszonylag nagyok, kellő lendület- és perdületcsillapítás mellett.  
      1-es (default) kamera mód, váltás: **C + szám**

---

- **Flipper:**
    - Legyenek statikus objektumok a pálya szélén, amik ütközés esetén plusz energiával rúgnak vissza.  
      Henger vagy gömb ütközőgeometriák elegendőek.  
      Az épületek, fák, parkoló autók mind flipperként lökik el az autót, nagyobb sebességgel.  
      A Pokémonoknak is van ütközési gömbjük (collisionSphere), de nem hatnak az autóra, csak a gázolást érzékelik.

---

- **Kormány:**
    - Legyenek az avataron kerekek, amik egyrészt forognak a haladásnak megfelelően,  
      másrészt vannak köztük kormányozhatók, amik a függőleges tengely körül ki tudnak fordulni.  
      Törekedtem a kormánymű valósághű szimulációjára.  
      A kerekek egy pont körül forognak, merőlegeseik egy pontban metszik egymást.
