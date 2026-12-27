# THE ZERO – NeoForge, Minecraft 26.4.1

## Budowanie
1. Zainstaluj JDK 25.
2. W folderze projektu: `gradlew.bat build` (Windows) lub `./gradlew build` (Linux/macOS). Pierwsze budowanie pobiera Minecrafta.
3. Gotowy mod: `build/libs/thezero-1.0.0.jar`. Skopiuj go do folderu `mods` (NeoForge 26.4.1.4-beta lub nowszy).
Szybki test bez instalacji: `gradlew.bat runClient`.

## Przywołanie
Poziom trudności inny niż Pokojowy, włączone komendy:
`/summon thezero:the_zero`
lub jajo przyzywające (zakładka jaj w trybie kreatywnym): `/give @s thezero:the_zero_spawn_egg`
Do walki przełącz się na `/gamemode survival`. Usunięcie bossa: `/kill @e[type=thezero:the_zero]`

## Lista testów
- Pojawienie: 3 s efektów, napis, pasek bossa, muzyka
- Rozkaz (czerwony krąg wokół Ciebie): schowaj się za ścianą
- Piorun (krąg na ziemi): wybiegnij z kręgu
- Przywołanie: 4 zombie i 2 szkielety
- Zniknięcie: po teleporcie odskocz
- Faza 2 przy 150 HP: czerwony pasek, fala co 5 s, nowa muzyka
- Śmierć: 3 s efektów, 3 gwiazdy netheru, doświadczenie

## Gdy coś nie działa
Wyślij cały tekst błędu z konsoli albo plik `logs/latest.log`.
