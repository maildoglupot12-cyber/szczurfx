# Szczur FX (Fabric 1.21.4, mod kliencki)

Klawisz **K** otwiera menu (zakładki: Efekty, Dźwięki, Kosmetyki, Kolor, z podglądem postaci). Ustawienia zapisują się w `config/szczurfx.json`.

- Niebieski animowany piorun przy zabiciu + napis ZABITO na ekranie
- Efekty skoku: kręgi pod nogami, spirala, płomienie, serca, nutki, chmurka, elektryczny krąg
- Efekty krytyka i zabicia: gwiazdki, iskry, totem, dusze, fajerwerki, kolorowy wybuch...
- Dźwięki krytyka i zabicia (14 opcji, dźwięki z gry)
- Kosmetyki: uszy szczura, aureola, korona, ogon szczura, serek na plecach

## Jak dostać plik .jar (bez instalowania czegokolwiek)
1. Załóż darmowe konto na github.com i utwórz nowe repozytorium (np. `szczurfx`).
2. Wgraj do niego całą zawartość tego folderu (Add file -> Upload files; folder `.github` też musi trafić do repo).
3. Wejdź w zakładkę **Actions** -> workflow **build** -> poczekaj ok. 3-5 minut na zielony znaczek.
4. W tym przebiegu na dole, w sekcji **Artifacts**, pobierz **szczurfx-jar** (zip z plikiem .jar w środku).
5. Wrzuć .jar do folderu `mods` razem z Fabric API (Minecraft 1.21.4, Fabric Loader 0.16.10+).

## Budowanie lokalnie
Potrzebny JDK 21 i Gradle 8.12+:

    gradle build

Plik: `build/libs/szczurfx-1.0.0.jar`.
