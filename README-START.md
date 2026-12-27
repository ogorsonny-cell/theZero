# THE ZERO — przygotowanie pliku do Modrinth App

To archiwum zawiera **projekt źródłowy**, a nie gotowy plik moda. Nie dodawaj tego ZIP-a do listy Mods w Modrinth App.

## Najłatwiejsza metoda: zbuduj JAR przez GitHub Actions

1. Rozpakuj ZIP na komputerze.
2. Utwórz puste repozytorium na GitHubie.
3. Wgraj do repozytorium całą zawartość folderu `thezero` — razem z ukrytym folderem `.github` i plikiem `gradlew`.
4. Po zatwierdzeniu plików otwórz kartę **Actions** w repozytorium.
5. Otwórz uruchomione zadanie **Build THE ZERO mod**. Poczekaj na zielony status.
6. Na dole strony zadania, w sekcji **Artifacts**, pobierz `THE-ZERO-1.0.0-NeoForge-26.4.1` i rozpakuj pobrany plik.
7. Otrzymasz `thezero-1.0.0.jar`. Ten plik dodaj w Modrinth App do zawartości instancji jako moda.

Workflow sam instaluje JDK 25 na serwerze GitHuba, uruchamia Gradle i sprawdza, czy plik JAR zawiera metadane NeoForge oraz główną klasę moda.

## Wymagana instancja

- Minecraft: **26.4.1**
- Modloader: **NeoForge 26.4.1.4-beta lub nowszy z linii 26.4.1**
- Java: **25**

## Budowanie lokalnie w Windows

W folderze z `gradlew.bat` uruchom terminal i wpisz:

```bat
gradlew.bat --no-daemon clean build
```

Wymagany jest JDK 25. Gotowy plik pojawi się jako `build\libs\thezero-1.0.0.jar`.

## Przywołanie bossa

Po instalacji moda, w świecie z włączonymi komendami, wpisz:

```mcfunction
/summon thezero:the_zero
```

Jajo przyzywające:

```mcfunction
/give @s thezero:the_zero_spawn_egg
```

## Gdy budowanie nie przejdzie

W repozytorium otwórz **Actions → nieudane zadanie → Build mod JAR** i skopiuj pełny komunikat błędu. Sam fakt, że projekt został przesłany, nie potwierdza jeszcze, że kod się kompiluje.
