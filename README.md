# DistLamp

Application Android qui allume et éteint la lampe torche d'un téléphone à distance, via Firebase Realtime Database.

À utiliser sur ses propres appareils, ou avec l'accord de leur propriétaire.

## Fonctionnement

```
Télécommande (page web)  ──écrit true / false──▶  Firebase, nœud « lampe »
                                                          │
                                                          ▼ temps réel
                                          App Android ──▶ lampe torche
```

Le bouton de l'app n'allume pas directement la lampe : il écrit lui aussi dans Firebase. L'app et la télécommande suivent donc toujours la même valeur.

## Prérequis

- Android Studio
- Un appareil sous Android 7.0 (API 24) ou plus, avec un flash et une connexion Internet
- Un projet Firebase avec une Realtime Database

Les services Google Play ne sont pas utilisés par l'app.

## Installation

1. Dans la [console Firebase](https://console.firebase.google.com), créer une **Realtime Database**, puis y ajouter la clé `lampe` avec la valeur `false`.
2. Ajouter une application Android avec le package `com.example.distlamp`.
3. Télécharger `google-services.json` et le placer dans `app/`. Ce fichier est ignoré par Git : il faut le remettre sur chaque ordinateur. Il doit contenir `firebase_url` ; sinon, le télécharger à nouveau après avoir créé la base.
4. Brancher le téléphone avec le débogage USB activé, puis lancer l'app depuis Android Studio ou avec :

```bash
./gradlew :app:installDebug
```

Si `adb` affiche « no permissions » sous Linux, il manque une règle udev pour le téléphone.

## Tests

| Tests | Commande | Appareil requis |
|---|---|---|
| Logique de la lampe (`LampeTest`) | `./gradlew :app:testDebugUnitTest` | Non |
| Écran (`LampeScreenTest`) | `./gradlew :app:connectedDebugAndroidTest` | Oui |

Ces tests n'écrivent pas dans Firebase et n'allument pas la lampe.

`connectedDebugAndroidTest` s'exécute sur tous les appareils branchés et **désinstalle l'app à la fin**. Pour ne viser que l'émulateur :

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
```

## Code

Dans `app/src/main/java/com/example/distlamp/` :

- `MainActivity.kt` : écoute Firebase et pilote le flash de l'appareil
- `Lampe.kt` : applique les valeurs reçues et retient l'état de la lampe
- `LampeScreen.kt` : l'écran, en Jetpack Compose

## Limites actuelles

- **Base non sécurisée** : elle est en mode test, donc toute personne qui connaît son adresse peut commander la lampe.
- **Premier plan uniquement** : l'app doit être affichée à l'écran pour réagir. À sa réouverture, elle applique la dernière valeur de la base.

## Prochaines étapes

1. Sécuriser la base avec Firebase Authentication et des règles d'accès
2. Écouter en arrière-plan avec un service de premier plan
