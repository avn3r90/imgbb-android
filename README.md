# ImgBB Uploader dla Androida

Nowoczesna aplikacja na Androida (napisana w 100% natywnie: **Kotlin + Jetpack Compose + Room + OkHttp**) do szybkiego wysyłania zdjęć do serwisu **ImgBB.com** z poziomu systemowego menu „Udostępnij”.

---

## 🚀 Główne funkcje

1. **Integracja z menu „Udostępnij” (Share Sheet):**
   * Wybierz jedno lub wiele zdjęć (np. 5 sztuk) w dowolnej aplikacji galerii (Google Zdjęcia, Galeria Samsung, itp.) i kliknij **Udostępnij -> ImgBB Uploader**.
2. **Pytanie o czas wygaśnięcia (Expiration):**
   * Przed wysłaniem aplikacja wyświetla okno z pytaniem: *Kiedy usunąć zdjęcia?*
   * Obsługiwane opcje zgodne z API ImgBB:
     * 5 minut
     * 15 minut
     * 1 godzina
     * 1 dzień
     * 3 dni
     * 1 tydzień
     * 1 miesiąc (30 dni)
     * Nigdy (bez limitu)
3. **Automatyczne kopiowanie do schowka:**
   * Po zakończeniu wysyłania wszystkie wygenerowane linki są automatycznie scalane (oddzielone nową linią) i kopiowane do schowka systemowego.
   * Możliwość wyboru w ustawieniach: kopiowanie bezpośredniego linku do pliku graficznego (`.jpg`/`.png`) lub linku do strony podglądu na ibb.co.
4. **Dashboard z historią i odliczaniem czasu:**
   * Lista wszystkich wcześniej wysłanych zdjęć z miniaturkami i datą wysłania.
   * **Żywe odliczanie czasu:** precyzyjna informacja, ile czasu pozostało do wygaśnięcia danego zdjęcia (*"Pozostało: 3d 14h"*, *"Pozostało: 42 min"*, *"Wygasło"*, *"Bezterminowo"*).
   * Kolorowe etykiety statusu: zielony (aktywne), żółty (kończy się ważność), czerwony (wygasło), niebieski (na zawsze).
   * Filtrowanie: *Wszystkie*, *Aktywne*, *Wygasłe*.
5. **Wielokrotny wybór (Multi-select) i masowe kopiowanie:**
   * Zaznacz pojedyncze zdjęcia lub kliknij *Zaznacz wszystko*.
   * Jeden przycisk kopiuje linki wszystkich zaznaczonych zdjęć naraz do schowka.
   * Możliwość masowego usuwania wpisów z historii.
6. **Dodawanie zdjęć bezpośrednio z aplikacji:**
   * Przycisk `+` (FAB) w prawym dolnym rogu pozwala wybrać zdjęcia z galerii bez konieczności wychodzenia do zewnętrznej aplikacji.

---

## 🔑 Klucz API ImgBB

Aplikacja wymaga darmowego klucza API do serwisu ImgBB:
1. Zaloguj się na [imgbb.com](https://imgbb.com/).
2. Przejdź do zakładki dla deweloperów: [api.imgbb.com](https://api.imgbb.com/).
3. Kliknij **Get API Key** i skopiuj wygenerowany ciąg znaków.
4. W aplikacji kliknij ikonę zębatki w prawym górnym rogu i wklej klucz.

---

## 🔄 Aktualizacje przez Obtainium

Aplikacja jest przystosowana do dystrybucji i aktualizacji za pomocą [Obtainium](https://github.com/ImranR98/Obtainium).

### Konfiguracja w Twoim repozytorium (Gitea / Forgejo / GitHub):

1. **Zautomatyzowane budowanie (CI/CD):**
   * W repozytorium skonfigurowano gotowe workflowy:
     * `.github/workflows/release.yml` (dla GitHuba)
     * `.gitea/workflows/release.yml` (dla Gitea / Forgejo)
   * Wystarczy opublikować nowy tag wersji:
     ```bash
     git tag v1.0.0
     git push origin v1.0.0
     ```
   * Serwer automatycznie skompiluje plik APK i doda go do zakładki **Releases / Wydania**.

2. **Dodanie aplikacji do Obtainium na telefonie:**
   * Otwórz aplikację **Obtainium**.
   * Kliknij **Add App** (Dodaj aplikację).
   * Wklej adres URL do swojego repozytorium (np. `https://git.twojadomena.pl/uzytkownik/imgbb-android`).
   * Jeśli Twoje repozytorium jest prywatne:
     * W ustawieniach źródła w Obtainium zaznacz obsługę uwierzytelniania i wklej swój **Personal Access Token** (PAT) z Gitea/GitHuba.
   * Kliknij **Add**.
   * Obtainium pobierze pierwszy plik APK i zainstaluje go, a od tego momentu będzie samo powiadamiać o każdej nowej wersji!

---

## 💻 Kompilacja lokalna

Jeśli chcesz skompilować APK u siebie:
1. Otwórz ten folder w **Android Studio**.
2. Poczekaj na synchronizację Gradle.
3. Kliknij **Build -> Build Bundle(s) / APK(s) -> Build APK(s)** lub uruchom w terminalu:
   ```bash
   ./gradlew assembleDebug
   ```
   Plik APK znajdziesz w: `app/build/outputs/apk/debug/app-debug.apk`.
