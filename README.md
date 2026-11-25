# ImgBB & Video Uploader dla Androida

Nowoczesna aplikacja na Androida (napisana w 100% natywnie: **Kotlin + Jetpack Compose + Room + OkHttp**) do szybkiego wysyłania zdjęć (ImgBB) oraz wideo (Litterbox) z poziomu systemowego menu „Udostępnij”.

---

## 🚀 Główne funkcje

1. **Integracja z menu „Udostępnij” (Share Sheet):**
   * Wybierz zdjęcia lub wideo w dowolnej aplikacji galerii i kliknij **Udostępnij -> ImgBB Uploader**.
   * Aplikacja **automatycznie rozpoznaje typ pliku**:
     * Zdjęcia (`image/*`) $\rightarrow$ wysyłane do **ImgBB**.
     * Wideo (`video/*`) $\rightarrow$ wysyłane strumieniowo do **Litterbox** (bez limitu konta, do 1 GB).
2. **Pytanie o czas wygaśnięcia (Expiration):**
   * Przed wysłaniem aplikacja pyta: *Kiedy usunąć pliki?*
   * **Dla zdjęć (ImgBB):** 5 min, 15 min, 1h, 1 dzień, 3 dni, 1 tydzień, 1 miesiąc, Nigdy.
   * **Dla wideo (Litterbox):** 1 godzina, 12 godzin, 24 godziny (1 dzień), 72 godziny (3 dni).
3. **Automatyczne kopiowanie do schowka:**
   * Po zakończeniu wysyłania linki są automatycznie łączone i kopiowane do schowka.
4. **Dashboard z historią, miniaturkami i odliczaniem:**
   * Lista wysłanych zdjęć i filmów z etykietami `[WIDEO]`, miniaturkami klatek (Coil Video Decoder) oraz żywym odliczaniem do usunięcia.
   * Funkcja **Odśwież (Reupload):** ponowne wysłanie pliku z nowym czasem wygaśnięcia bezpośrednio z poziomu aplikacji.
   * Funkcja **Zaznacz wszystko** i masowe kopiowanie linków.
5. **Wybieranie multimediów w aplikacji:**
   * Przycisk `+` (FAB) otwiera nowoczesny systemowy próbnik zdjęć i filmów.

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
