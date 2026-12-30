# DistLamp

Application Android qui allume et éteint la lampe torche d'un téléphone à distance, via Firebase Realtime Database.

La télécommande est une page web : [en ligne](https://distlampweb.netlify.app/), [code source](https://github.com/DistLamp/webpage).

À utiliser sur ses propres appareils, ou avec l'accord de leur propriétaire.

## Fonctionnement

```
Télécommande (page web)  ──écrit true / false──▶  Firebase, nœud « lamp »
                                                          │
                                                          ▼ temps réel
                                          App Android ──▶ lampe torche
```

Il faut se connecter avec un compte Firebase autorisé (e-mail et mot de passe), dans l'app comme sur la télécommande. L'app retient la connexion.

Le bouton de l'app n'allume pas directement la lampe : il écrit lui aussi dans Firebase. L'app et la télécommande suivent donc toujours la même valeur.

## Écoute en arrière-plan

L'écoute démarre à l'ouverture de l'app et continue quand elle n'est plus affichée ou que l'écran est éteint. Android impose pour cela une notification permanente.

Le bouton **Arrêter** de la notification (à déplier) coupe l'écoute et éteint la lampe. Rouvrir l'app, ou appuyer sur **Reprendre**, la relance : la dernière valeur de la base est alors appliquée.

## Prérequis

- Android Studio
- Un appareil sous Android 7.0 (API 24) ou plus, avec un flash et une connexion Internet
- Un projet Firebase avec une Realtime Database et Authentication

Les services Google Play ne sont pas utilisés par l'app.

## Installation

1. Dans la [console Firebase](https://console.firebase.google.com), créer une **Realtime Database**, puis y ajouter la clé `lamp` avec la valeur `false`.
2. Ajouter une application Android avec le package `com.example.distlamp`.
3. Télécharger `google-services.json` et le placer dans `app/`. Ce fichier est ignoré par Git : il faut le remettre sur chaque ordinateur. Il doit contenir `firebase_url` ; sinon, le télécharger à nouveau après avoir créé la base.
4. Dans **Authentication**, activer le mode de connexion **Adresse e-mail/Mot de passe**, puis créer un utilisateur.
5. Dans **Realtime Database > Règles**, publier les règles ci-dessous.
6. Brancher le téléphone avec le débogage USB activé, puis lancer l'app depuis Android Studio ou avec :

```bash
./gradlew :app:installDebug
```

Si `adb` affiche « no permissions » sous Linux, il manque une règle udev pour le téléphone.

## Règles de la base

Seuls les utilisateurs inscrits dans le nœud `autorises` peuvent lire et commander la lampe :

```json
{
  "rules": {
    "lamp": {
      ".read": "auth != null && root.child('autorises').child(auth.uid).val() === true",
      ".write": "auth != null && root.child('autorises').child(auth.uid).val() === true",
      ".validate": "newData.isBoolean()"
    },
    "autorises": {
      ".read": false,
      ".write": false
    }
  }
}
```

Pour autoriser une personne :

1. La créer dans **Authentication > Utilisateurs** et copier son UID.
2. Dans **Realtime Database > Données**, ajouter sous `autorises` la clé `<UID>` avec la valeur booléenne `true`.

Pour lui retirer l'accès, supprimer cette clé. Le nœud `autorises` n'est modifiable que depuis la console Firebase.

Tant que ces règles ne sont pas publiées, une base en mode test reste ouverte à tous, même avec l'écran de connexion. Firebase coupe ensuite tous les accès au bout de 30 jours, et la lampe ne répond plus.

## Tests

| Tests | Commande | Appareil requis |
|---|---|---|
| Logique de la lampe (`LampeTest`) | `./gradlew :app:testDebugUnitTest` | Non |
| Écrans et messages d'erreur (`LampeScreenTest`, `ConnexionScreenTest`, `ErreursTest`) | `./gradlew :app:connectedDebugAndroidTest` | Oui |

Ces tests n'écrivent pas dans Firebase et n'allument pas la lampe.

`connectedDebugAndroidTest` s'exécute sur tous les appareils branchés et **désinstalle l'app à la fin**. Pour ne viser que l'émulateur :

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
```

## Code

Dans `app/src/main/java/com/example/distlamp/` :

- `Controleur.kt` : gère la connexion, écoute Firebase et pilote le flash de l'appareil
- `LampeService.kt` : garde l'écoute active en arrière-plan et affiche la notification
- `DistLampApp.kt` : partage le contrôleur entre l'écran et le service
- `MainActivity.kt` : affiche le bon écran et démarre l'écoute
- `Lampe.kt` : applique les valeurs reçues et retient l'état de la lampe
- `LampeScreen.kt` et `ConnexionScreen.kt` : les écrans, en Jetpack Compose
- `Erreurs.kt` : traduit les erreurs de connexion
- `ui/theme/` : couleurs et thème

## Apparence

L'app est toujours sombre, avec les mêmes couleurs que la page web : fond `#1C1B22`, textes crème `#F4F1EA`, boutons jaunes `#FFC94D`. Le fond est défini à deux endroits, à modifier ensemble : `ui/theme/Color.kt` et `res/values/colors.xml`.

Images, dans `app/src/main/res/drawable/` :

- `logo.xml` : logo complet, en haut de l'écran principal
- `ic_launcher_foreground.xml` et `ic_launcher_monochrome.xml` : icône de l'app
- `ic_splash.xml` : icône de l'écran de lancement (Android 12 et plus)
- `ic_lampe.xml` : icône de la notification

## Limites actuelles

- **Après un redémarrage du téléphone**, il faut rouvrir l'app une fois. De même après « Forcer l'arrêt ».
- **Économies d'énergie** : certains téléphones coupent les apps en arrière-plan. Si la lampe ne répond plus, autoriser DistLamp à utiliser la batterie sans restriction.

## Prochaines étapes

- Relancer l'écoute au démarrage du téléphone
