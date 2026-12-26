# Guide de migration vers un projet Firebase indépendant — PROFESSEUR AI

Ce guide permet d'isoler complètement **PROFESSEUR AI** (`com.aistudio.professeur.krmtzq`) dans son propre projet Firebase, sans jamais modifier **YA FATOU AI** ni le projet actuel (`gen-lang-client-0373461867`).

## État actuel vérifié
- `applicationId` : `com.aistudio.professeur.krmtzq`
- `app/google-services.json` : contient une entrée Android distincte pour `com.aistudio.professeur.krmtzq` rattachée au projet partagé `gen-lang-client-0373461867` (qui héberge aussi d'autres applications du compte, dont `com.aistudio.yafatouai.x9k4mv`).
- `firebase_appcheck_debug` : présent **uniquement** en `debugImplementation` (absent de `releaseRuntimeClasspath`).
- Variante Release : utilise exclusivement `RecaptchaAppCheckProviderFactory` avec `recaptcha_site_key`.

## Étapes manuelles pour un projet Firebase 100 % indépendant
1. Dans la **console Firebase**, créez un nouveau projet dédié (ex. `professeur-ai-prod`).
2. Ajoutez une application Android avec le nom de package exact : `com.aistudio.professeur.krmtzq`.
3. Enregistrez les empreintes **SHA-1** et **SHA-256** :
   - votre certificat de **Debug** (pour les tests locaux),
   - votre certificat de **Release / Play App Signing** (pour la version publiée).
4. Activez **Firebase AI Logic** (API Gemini) dans la console Firebase du nouveau projet.
5. Dans **Google Cloud Console → Sécurité → reCAPTCHA Enterprise**, créez une clé **Android** liée au package `com.aistudio.professeur.krmtzq`.
6. Dans **Firebase → App Check**, associez le fournisseur **reCAPTCHA Enterprise** à l'application Android `com.aistudio.professeur.krmtzq` avec cette clé site (et enregistrez un jeton Debug uniquement pour vos tests locaux, jamais en Release).
7. Remplacez `app/google-services.json` par celui téléchargé depuis le **nouveau** projet.
8. Remplacez uniquement la valeur de `recaptcha_site_key` dans `app/src/main/res/values/firebase_applet_config.xml` par la nouvelle clé site reCAPTCHA Enterprise Android.
9. Recompilez et testez sur un appareil Android réel en vérifiant une vraie réponse Gemini HTTP 200 (en Debug puis en Release signé).

## Compilation Release signée
Aucune clé de signature Release (`my-upload-key.jks` / `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`) n'est présente dans l'environnement cloud. Pour générer une APK Release signée localement ou en CI :
- Définissez les variables d'environnement `KEYSTORE_PATH`, `STORE_PASSWORD` et `KEY_PASSWORD` pointant vers votre keystore de publication (`keyAlias = "upload"` ou adaptez selon votre configuration locale).
- Lancez `./gradlew :app:assembleRelease` (ou `:app:bundleRelease` pour Google Play).
