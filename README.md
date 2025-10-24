# Hit & Run: Pokémon by Turcsányi Tamás 

Hit & Run: Pokémon egy 3D-s autós játék.
A játék Sandbox típusú, tetszőlegesen lehet fel alá vezetni a városban.
A város, ami véletlen generált, Pokémonoknak ad lakóhelyet.
Ha áthajtunk rajtuk meghalnak. A játék számon tartja hányat találtunk meg/el.

## Controls
- H:
  - 
  - Kiírja a help ablakot

- C:
  - 
  - Váltás kamera állások között. Számmokkal lehet váltani

- M:
  -
  - Váltás shaderek között. Számmokkal lehet váltani

- Nyilak:
  - 
  - Fel: Gáz
  - Le: Gáz rükvercben
  - Jobb, Bal: kormány eltekerése jobbra vagy balra

- SPACE:
  - 
  - Megakadályozza a kormány helyre kerülését

- Camera mozgatás Free módban (mint az 5 laborban)
  - 
  - WASD: írányok
  - EQ: magasság
  - Egér (lenyomva): lookat
  - Shift: gyorsabb kamera

## Features
### Írjon egy 3D autóverseny-játékot. Legyen egy irányítható avatar és egy pálya. Minden elem legyen textúrázott és árnyalt. A következő listából 3 elemet tartalmazzon a játék:
    
- 
- Heli:
  - 
    - a kamera egy helikopter-szerű, fizikailag szimulált (de meg nem jelenített) objektumhoz legyen kötve. A kamerát rugószerű erő és forgatónyomaték tartsa az avatar fölött-mögött, és az avatar felé fordulva. Az erők és forgatónyomatékok lehetnek viszonylag nagyok, kellő lendület- és perdületcsillaptás mellett.
    - 1-es (default) kamera mód, válltás: C + szám
- Flipper:
  - 
  - legyenek statikus objektumok a pálya szélén, amik ütközés esetén plusz energiával rúgnak vissza. Henger vagy gömb ütközőgeometriák elegendőek.
  - Az épületek, fák, parkoló autók, mind flipperként lökik el az autót, nagyobb sebességgel
  - A pokémonoknak is van collisionSphere-jük, de nem hatnak az autóra
- Kormány: 
  - 
  - legyenek az avataron kerekek, amik egyrészt forognak a haladásnak megfelelően, másrészt vannak köztük kormányozhatók, amik a függőleges tengely körül ki tudnak fordulni.
  - Törekedtem a kormány mű valósághű szimulációjára
  - A kerekek egy pont körül forognak, merőlegeseik egy pontban metszik egymást