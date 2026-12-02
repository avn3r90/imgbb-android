# ImgBB & Video Uploader dla Androida

Nowoczesna aplikacja na Androida (napisana w 100% natywnie: **Kotlin + Jetpack Compose + Room + OkHttp**) do szybkiego wysyłania zdjęć (ImgBB) oraz wideo (Gofile.io) z poziomu systemowego menu „Udostępnij”.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.antigravity.imgbbuploader%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Favn3r90%2Fffsend-android%22%2C%22author%22%3A%22avn3r90%22%2C%22name%22%3A%22ImgBB%20%26%20Video%20Uploader%22%7D">
  <img src="assets/badge_obtainium.png" alt="Get it on Obtainium" height="60" />
</a>

*(Kliknięcie przycisku na telefonie z zainstalowanym Obtainium automatycznie doda repozytorium `avn3r90/ffsend-android` i włączy aktualizacje.)*

---

## 🚀 Główne funkcje

1. **Integracja z menu „Udostępnij” (Share Sheet):**
   * Wybierz zdjęcia lub wideo w dowolnej aplikacji galerii i kliknij **Udostępnij -> ImgBB Uploader**.
   * Aplikacja **automatycznie rozpoznaje typ pliku**:
     * Zdjęcia (`image/*`) $\rightarrow$ wysyłane do **ImgBB**.
     * Wideo (`video/*`) $\rightarrow$ wysyłane z paskiem postępu na żywo do **Gofile.io** (bez limitu rozmiaru, bez logowania).
2. **Pytanie o czas wygaśnięcia (Expiration):**
   * Przed wysłaniem aplikacja pyta o czas ważności plików:
     * **Dla zdjęć (ImgBB):** 5 min, 15 min, 1h, 1 dzień, 3 dni, 1 tydzień, 1 miesiąc, Nigdy.
     * **Dla wideo (Gofile.io):** 1 dzień, 3 dni, 7 dni, 10 dni (standard Gofile), 30 dni, bez limitu.
3. **Pasek postępu na żywo (procenty + MB):**
   * Podczas przesyłania aplikacja wyświetla dokładny postęp (np. `Wysyłanie 1 z 1: 45% (18.2 MB / 40.5 MB)`).
4. **Automatyczne kopiowanie do schowka:**
   * Po zakończeniu wysyłania linki (`ibb.co` lub `gofile.io/d/...`) są automatycznie kopiowane do schowka.
5. **Dashboard z historią, miniaturkami i odliczaniem:**
   * Lista wysłanych zdjęć i filmów z etykietami `[WIDEO]`, miniaturkami klatek (Coil Video Decoder) oraz żywym odliczaniem.
   * Funkcja **Odśwież (Reupload):** ponowne wysłanie pliku bezpośrednio z poziomu aplikacji.
   * Funkcja **Zaznacz wszystko** i masowe kopiowanie linków.
6. **Wybieranie multimediów w aplikacji:**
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


---

## 📦 Wykorzystywane biblioteki i rozwiązania

Aplikacja korzysta z następujących bibliotek open-source oraz usług:

### Biblioteki Android / Kotlin
| Biblioteka | Wersja | Przeznaczenie | Licencja |
| :--- | :--- | :--- | :--- |
| **Kotlin & Coroutines** (`kotlinx-coroutines-android`) | 1.9.24 / 1.8.0 | Język programowania oraz obsługa operacji asynchronicznych | Apache 2.0 |
| **Jetpack Compose BOM** (`ui`, `material3`, `material-icons-extended`) | 2024.05.00 | Deklaratywny interfejs użytkownika Material Design 3 | Apache 2.0 |
| **AndroidX Core KTX & Activity Compose** | 1.13.1 / 1.9.0 | Integracja z systemem Android (Share Sheet, Photo Picker) | Apache 2.0 |
| **AndroidX Lifecycle** (`lifecycle-runtime-ktx`, `lifecycle-viewmodel-compose`) | 2.8.0 | Zarządzanie stanem i cyklem życia komponentów | Apache 2.0 |
| **Room** (`room-runtime`, `room-ktx`, `room-compiler`) | 2.6.1 | Lokalna baza danych SQLite przechowująca historię wysłanych plików | Apache 2.0 |
| **Coil** (`coil-compose`, `coil-video`) | 2.6.0 | Asynchroniczne ładowanie miniaturek zdjęć i klatek wideo | Apache 2.0 |
| **OkHttp** (`okhttp`, `logging-interceptor`) | 4.12.0 | Klient HTTP do przesyłania plików ze śledzeniem postępu na żywo | Apache 2.0 |
| **Gson** (`com.google.code.gson:gson`) | 2.10.1 | Parsowanie odpowiedzi JSON z API | Apache 2.0 |

### Zewnętrzne API i narzędzia
* **ImgBB API** – hosting przesyłanych zdjęć z obsługą czasu wygaśnięcia.
* **Gofile.io API** – hosting przesyłanych plików wideo bez limitu rozmiaru.
* **Obtainium** – wsparcie automatycznych aktualizacji bezpośrednio z wydań (Releases) repozytorium Git.

---

## 📄 Licencja

Ten projekt jest udostępniany na licencji **GNU General Public License v3.0 (GPL-3.0)**.
Szczegółowy tekst licencji znajduje się w pliku [LICENSE](LICENSE).
