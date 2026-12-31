# DistLamp

Application Android qui permet d'allumer et d'éteindre la lampe torche d'un téléphone à distance, depuis une page web.

La télécommande est une page web : [en ligne](https://distlampweb.netlify.app/), [code source](https://github.com/DistLamp/webpage).

À utiliser sur ses propres appareils, ou avec l'accord de leur propriétaire.

## Fonctionnement

```
Page web (compte e-mail)  ──allumer / éteindre──▶  Firebase Realtime Database
                                                          │
                                                          ▼ temps réel
                                          App Android ──▶ lampe torche
```

1. L'app affiche un code, par exemple `K7QF-3MXP`.
2. Sur la page web, l'utilisateur crée un compte, puis ajoute le téléphone avec ce code et un nom facultatif.
3. Il peut ensuite allumer, éteindre ou retirer chacun de ses téléphones.

Le code ne sert qu'une fois : l'app en affiche un nouveau après chaque ajout. Plusieurs comptes peuvent contrôler le même téléphone. Dans l'app, **Retirer tous les accès** les supprime tous.

L'app ne demande aucune connexion. Elle crée seule une identité Firebase anonyme, propre au téléphone. Si l'app est désinstallée ou ses données effacées, cette identité est perdue et le téléphone doit être ajouté à nouveau.

## Communication en temps réel

L'app et la page gardent chacune une connexion WebSocket chiffrée ouverte avec Firebase, gérée par le SDK. Elles ne se parlent jamais directement et n'ont pas besoin d'être sur le même réseau.

1. La page écrit `on: true` dans la base.
2. Firebase vérifie les règles et enregistre la valeur.
3. Firebase la pousse aussitôt au téléphone, et l'app allume la lampe.
4. L'app écrit l'état réel de la lampe dans `applied`. Sans cette confirmation au bout de 5 secondes, la page signale que le téléphone ne répond pas et annule la commande.

Si la lampe est allumée ou éteinte depuis le téléphone (raccourci d'Android ou autre app), l'app met aussi `on` et `applied` à jour, et la page suit.

Après une coupure, le SDK se reconnecte seul et l'app reçoit la dernière valeur.

Pour la présence, l'app demande d'avance à Firebase de passer `online` à `false` si la connexion se coupe. Si le réseau disparaît brutalement, Firebase peut mettre un moment à le détecter : la page affiche encore le téléphone en ligne pendant ce temps.

## Écoute en arrière-plan

L'écoute démarre à l'ouverture de l'app et continue quand elle n'est plus affichée ou que l'écran est éteint. Android impose pour cela une notification permanente.

Le bouton **Arrêter** de la notification (à déplier) coupe l'écoute et éteint la lampe : le téléphone apparaît alors hors ligne sur la page. Rouvrir l'app, ou appuyer sur **Reprendre**, la relance.

## Prérequis

- Android Studio
- Un appareil sous Android 7.0 (API 24) ou plus, avec un flash et une connexion Internet
- Un projet Firebase avec une Realtime Database et Authentication

Les services Google Play ne sont pas utilisés par l'app.

## Installation

1. Dans la [console Firebase](https://console.firebase.google.com), créer une **Realtime Database**.
2. Ajouter une application Android avec le package `io.github.distlamp`.
3. Télécharger `google-services.json` et le placer dans `app/`. Ce fichier est ignoré par Git : il faut le remettre sur chaque ordinateur. Il doit contenir `firebase_url` ; sinon, le télécharger à nouveau après avoir créé la base.
4. Dans **Authentication > Mode de connexion**, activer **Adresse e-mail/Mot de passe** (pour la page web) et **Anonyme** (pour l'app).
5. Dans **Realtime Database > Règles**, publier le contenu de `firebase/database.rules.json`.
6. Brancher le téléphone avec le débogage USB activé, puis lancer l'app depuis Android Studio ou avec :

```bash
./gradlew :app:installDebug
```

Si `adb` affiche « no permissions » sous Linux, il manque une règle udev pour le téléphone.

## Version à distribuer

Android n'accepte une mise à jour que si elle est signée avec la même clé que la version installée.

1. Créer la clé, une seule fois, dans un dossier hors du dépôt. `keytool` est fourni avec Android Studio, dans `jbr/bin` :

   ```bash
   keytool -genkeypair -keystore distlamp.jks -alias distlamp -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=DistLamp"
   ```

2. Créer `keystore.properties` à la racine du projet :

   ```
   storeFile=/chemin/complet/vers/distlamp.jks
   password=MOT_DE_PASSE
   ```

3. À chaque nouvelle version, augmenter `versionCode` et `versionName` dans `app/build.gradle.kts`, puis lancer :

   ```bash
   ./gradlew :app:assembleRelease
   ```

L'APK signé est créé dans `app/build/outputs/apk/release/app-release.apk`. L'essayer sur un téléphone avant de le distribuer : il est optimisé, et peut échouer là où la version de développement fonctionne.

Pour la publier, créer une [Release GitHub](https://github.com/DistLamp/AndroidApp/releases) avec une étiquette du type `v1.1` :

- Y joindre l'APK sous le nom exact `DistLamp.apk`. La page web utilise l'adresse fixe `https://github.com/DistLamp/AndroidApp/releases/latest/download/DistLamp.apk`, qui mène toujours à la dernière version.
- Attendre la fin de l'envoi du fichier avant de publier.
- Ne pas cocher « pre-release » : cette adresse l'ignorerait.
- Vérifier ensuite le téléchargement depuis cette adresse.

La clé et `keystore.properties` sont ignorés par Git. **Conserver une copie de la clé et du mot de passe en lieu sûr** : sans eux, plus aucune mise à jour n'est possible.

La version de développement et la version signée ont le même identifiant mais pas la même signature : il faut désinstaller l'une avant d'installer l'autre, puis ajouter le téléphone à nouveau.

## Reprendre le projet sur un autre ordinateur

Ces fichiers ne sont pas dans le dépôt :

| Fichier | Comment le retrouver |
|---|---|
| `distlamp.jks` et son mot de passe | **uniquement depuis une sauvegarde** |
| `keystore.properties` | à recréer, avec le nouveau chemin de la clé |
| `app/google-services.json` | à télécharger dans Firebase : **Paramètres du projet > Général**, app `io.github.distlamp` |
| `local.properties` | recréé par Android Studio |

1. Installer Git et Android Studio, puis cloner le dépôt.
2. Remettre `google-services.json` dans `app/`.
3. Copier `distlamp.jks` dans un dossier hors du dépôt, puis créer `keystore.properties` (voir [Version à distribuer](#version-à-distribuer)).
4. Ouvrir le projet dans Android Studio et attendre la fin de la synchronisation.
5. Vérifier avec `./gradlew :app:assembleRelease`.

Ne jamais recréer une clé pour remplacer l'ancienne : elle ne pourrait pas mettre à jour les apps déjà installées.

Chaque ordinateur signe la version de développement avec sa propre clé. Android la refuse donc par-dessus une version installée depuis un autre ordinateur, ou par-dessus la version signée.

La page web a son propre fichier à remettre, `.env` : voir [son README](https://github.com/DistLamp/webpage#readme).

## Base de données

Exemple avec un téléphone ajouté par un compte :

```
codes
  K7QF3MXP: "idTéléphone"
phones
  idTéléphone
    members
      idCompte: "M4TR8WZC"
    on: false
    applied: false
    online: true
users
  idCompte
    phones
      idTéléphone
        name: "Mon téléphone"
```

| Chemin | Contenu |
|---|---|
| `codes/{code}` | code valable en ce moment, et téléphone qu'il permet d'ajouter |
| `phones/{phoneId}/on` | état demandé : allumée (`true`) ou éteinte (`false`) |
| `phones/{phoneId}/applied` | état réel de la lampe, confirmé par l'app |
| `phones/{phoneId}/online` | app connectée ou non |
| `phones/{phoneId}/members/{uid}` | compte autorisé, avec le code qui a servi à l'ajout |
| `users/{uid}/phones/{phoneId}/name` | nom donné au téléphone par ce compte |

`phoneId` est l'identité anonyme du téléphone, `uid` celle du compte.

Un ajout est enregistré à deux endroits : `members` donne le droit de commander le téléphone, `users` sert à afficher la liste sur la page. **Retirer**, sur la page, efface les deux. **Retirer tous les accès**, dans l'app, n'efface que `members` : le téléphone reste dans la liste avec la mention « Accès retiré ».

Les règles, dans `firebase/database.rules.json`, limitent chaque téléphone aux comptes qui l'ont ajouté. Elles sont indispensables : tant qu'elles ne sont pas publiées, une base en mode test reste ouverte à tous. Firebase coupe ensuite tous les accès au bout de 30 jours, et les lampes ne répondent plus.

## Tests

| Tests | Commande | Appareil requis |
|---|---|---|
| Lampe et code d'ajout (`LampTest`, `PairingCodeTest`) | `./gradlew :app:testDebugUnitTest` | Non |
| Écran (`LampScreenTest`) | `./gradlew :app:connectedDebugAndroidTest` | Oui |

Ces tests n'écrivent pas dans Firebase et n'allument pas la lampe.

`connectedDebugAndroidTest` s'exécute sur tous les appareils branchés et **désinstalle l'app à la fin**. Pour ne viser que l'émulateur :

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
```

## Code

Dans `app/src/main/java/com/example/distlamp/` :

- `LampController.kt` : crée l'identité du téléphone, écoute Firebase et pilote le flash
- `Pairing.kt` : publie le code d'ajout et suit les comptes autorisés
- `PairingCode.kt` : génère et met en forme les codes
- `LampService.kt` : garde l'écoute active en arrière-plan et affiche la notification
- `DistLampApp.kt` : partage le contrôleur entre l'écran et le service
- `MainActivity.kt` : affiche le bon écran et démarre l'écoute
- `Lamp.kt` : applique les valeurs reçues et retient l'état de la lampe
- `LampScreen.kt` : l'écran, en Jetpack Compose
- `ui/theme/` : couleurs et thème

## Apparence

L'app est toujours sombre, avec les mêmes couleurs que la page web : fond `#1C1B22`, textes crème `#F4F1EA`, boutons jaunes `#FFC94D`. Le fond est défini à deux endroits, à modifier ensemble : `ui/theme/Color.kt` et `res/values/colors.xml`.

Images, dans `app/src/main/res/drawable/` :

- `logo.xml` : logo complet, en haut de l'écran principal
- `ic_launcher_foreground.xml` et `ic_launcher_monochrome.xml` : icône de l'app
- `ic_splash.xml` : icône de l'écran de lancement (Android 12 et plus)
- `ic_lamp.xml` : icône de la notification

## Limites actuelles

- **Après un redémarrage du téléphone**, il faut rouvrir l'app une fois. De même après « Forcer l'arrêt ».
- **Longue veille** : écran éteint pendant des heures, Android endort le processeur et la connexion à Firebase peut tomber par moments. Le téléphone apparaît alors hors ligne, le plus souvent de quelques minutes à une demi-heure, puis se reconnecte seul. Rouvrir l'app le reconnecte aussitôt. C'est un choix : l'empêcher viderait la batterie plus vite.
