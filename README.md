# FORMA 2.4.95

Android WebView app. Build APK using GitHub Actions workflow.

System insets: native root handles bars, cutouts and keyboard on API 30+; legacy Android uses system fitting. Web content adds 0 CSS px at the top and 16 at the bottom.

## 2.4.95 — krytyczna poprawka trwałości notatek

Notatnik edytuje niezależną kopię danych, dzięki czemu zmiany nie omijają porównania stanu. Zmiany notatnika na Androidzie są zapisywane z potwierdzeniem (SharedPreferences.commit). Jeśli zapis się nie powiedzie, edytor zachowuje treść i informuje o błędzie. Nie zmieniono formatu danych ani identyfikatora aplikacji. Nie odzyskuje notatek, które wcześniej nie trafiły do pamięci trwałej.

Test regresji: `node tests/notebook-persistence.cjs` (Node.js).
