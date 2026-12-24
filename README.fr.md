<p align="center"><img src="docs/banner.svg" alt="Toque Compagnon" width="100%"></p>

# Toque Compagnon

🇬🇧 **[English version](README.md)**

L'appli **téléphone et tablette** de [Toque](https://github.com/Wuki60/MrCuisineVibeConnect), l'interface
moderne des robots **Monsieur Cuisine** de Lidl. Elle se relie à votre robot par le **Wi-Fi de la maison** :
vous suivez la cuisson depuis le canapé, vous préparez vos recettes et votre **liste de courses** sur le
téléphone, et vous les retrouvez sur le robot.

## Installer

Téléchargez **`ToqueCompagnon-x.y.z.apk`** directement dans les
**[Releases](https://github.com/Wuki60/ToqueCompagnon/releases/latest)**, depuis le téléphone ou la
tablette, puis ouvrez-le. Android demande d'autoriser l'installation depuis le navigateur : acceptez.
Pas de Play Store, pas de compte.

Ensuite, l'appli se met à jour toute seule : à l'ouverture, elle regarde s'il y a une nouvelle version
sur GitHub et vous la propose (Android demande de confirmer). On peut aussi vérifier à la main dans
l'onglet **Robot › Mises à jour**, ou couper la vérification au démarrage. La nouvelle version s'installe
par-dessus l'ancienne, sans rien perdre.

## Ce que fait l'appli

### Suivre la cuisson
- Le programme en cours, le temps restant, la température et l'étape de la recette guidée, en direct.
- Une **notification** quand le robot a besoin de vous : pesée, étape à la main, fin d'une étape ou de
  la cuisson, pause, couvercle ouvert, température atteinte. Elles arrivent **même appli fermée**
  pendant une cuisson, puis l'appli s'arrête toute seule.
- Une recette guidée quittée sans être finie s'affiche au repos : on la reprend sur l'accueil du robot.
- Un Connect en **extinction totale** s'affiche comme tel (« Base en veille ») : rien ne démarre avant un
  appui sur l'écran du robot.

### Piloter, dans des limites
- Pause, arrêt, reprise, tare de la balance.
- **Passer le préchauffage** d'une cuisson vapeur sur le Connect (le temps démarre alors tout de suite).
- Ajuster la durée, la température, la vitesse et le sens pendant la cuisson.
- Arrêter une recette guidée (avec confirmation).
- Lancer une cuisson manuelle seulement si le couvercle est fermé et le bol en place. Le robot peut
  l'interdire dans ses réglages.

### Les recettes
- Parcourir et chercher les recettes du robot, avec leurs photos.
- Choisir le nombre de personnes : les quantités s'adaptent.
- Gérer ses favoris.
- **Envoyer une recette au robot** : elle vous attend sur son écran d'accueil, prête à lancer.
- Les recettes **Mealie** (auto-hébergées, reliées sur le robot) : une pastille, un filtre « Depuis
  Mealie », et **son propre réglage du robot** pour une étape, gardé sur le robot à côté de la recette
  (rien n'est copié), à vérifier une fois sur le robot avant son lancement.
- Les programmes du robot, Yaourt compris sur le Connect.

### La liste de courses
- Sur une recette, **« Ajouter à la liste »** met tous ses ingrédients dans la liste, aux quantités du
  nombre de personnes choisi.
- Les mêmes ingrédients de plusieurs recettes sont additionnés (200 g + 300 g de farine = 500 g).
- On coche au fil du magasin, on ajoute ses propres articles, et on partage la liste par SMS ou par
  message en un appui.
- La liste reste sur le téléphone et marche sans le robot.

### Sur téléphone et sur tablette
- Sur téléphone : cinq onglets en bas, **En direct**, **Recettes**, **Courses**, **Journal**, **Robot**.
- Sur tablette ou à l'horizontale : un menu sur le côté et deux colonnes (la liste à gauche, la recette
  à droite).
- Le même look que Toque : bleu nuit ou thème clair, les mêmes couleurs d'accent, les mêmes icônes.

### Avec un lecteur d'écran (TalkBack)
- Chaque bouton, onglet, champ et image a un **nom lu à voix haute**, et les titres permettent de sauter d'une partie à l'autre.
- L'appli **dit d'elle-même** ce qui compte : l'étape suivante et sa consigne, une pause et sa cause, un message.
- Une **pesée se suit à l'oreille** : le poids, ce qu'il reste à verser, et le moment où la quantité est atteinte.
- Les durées et les températures sont lues en toutes lettres (« 12 minutes et 40 secondes »).

### L'onglet Robot
- **Renommer ce téléphone** : le nom que le robot affiche dans sa liste et son journal.
- Un téléphone mis en **lecture seule** par le robot le dit : il suit tout, ne commande rien.

## Sécurité

Le téléphone ne remplace pas le robot, il le complète.

- **Restent sur le robot** : lancer une recette, une étape ou un programme, le Turbo, la reprise après
  ouverture du couvercle et la confirmation avant de mixer un contenu chaud.
- Les règles de sécurité du moteur de Toque **ne changent pas** : une commande du téléphone passe par
  les mêmes contrôles qu'un appui sur l'écran du robot, avec des limites en plus.
- Si le téléphone perd la liaison, rien ne change sur le robot : une cuisson continue normalement.

## Vie privée

- **Réseau local uniquement** : pas de compte, pas de serveur. Seule la vérification des mises à jour
  passe par Internet, vers GitHub (et elle se coupe dans l'onglet Robot).
- On relie un téléphone avec un **code affiché sur le robot**. Chaque téléphone reçoit sa propre clé,
  que le robot ne garde que sous forme chiffrée et peut révoquer à tout moment.
- Le robot n'écoute le réseau que si au moins un téléphone est relié ou si l'écran de liaison est ouvert.

## Ce qu'il faut

- Un téléphone ou une tablette **Android 8** ou plus récent.
- Un robot Monsieur Cuisine **Connect** ou **Smart** (en test) avec [Toque](https://github.com/Wuki60/MrCuisineVibeConnect) 0.10.0 ou plus récent
  (Toque 0.13.0 pour renommer le téléphone, Mealie et la lecture seule ; Toque 0.14.0 pour le
  préchauffage de la vapeur et l'extinction totale ; Toque 0.15.0 pour lancer sans bol détecté quand
  le robot ne l'exige pas ; Toque 0.16.0 pour le filtre « Communauté Lidl »).
  Sur le Smart, l'appli montre aussi ses programmes (Mixer, Sous-vide, Mijoter…).
- Le téléphone et le robot sur le **même réseau Wi-Fi**. L'appli retrouve le robot toute seule, même
  quand son adresse change (le robot s'annonce sur le Wi-Fi, et le téléphone cherche aussi sur son réseau).

## Langues

L'appli se traduit **avec le même système que Toque** : les textes sont écrits en français dans le code
(`tr("…")`), et chaque langue a son fichier `app/src/main/assets/lang/<code>.json` :

```json
{ "_name": "English", "Liste de courses": "Shopping list" }
```

- `en.json` doit être complet ; les autres langues peuvent avoir des manques (le texte reste alors en
  français), mais aucun texte inconnu et les mêmes `%s` / `%d`. Un test le vérifie.
- Langues disponibles : français, anglais, allemand, espagnol, catalan, ukrainien, polonais et portugais (Portugal), comme Toque. Par
  défaut l'appli suit la langue du téléphone ; on la change dans **Robot › Langue · Language**.

## Compiler

- Il faut le JDK 17 et le SDK Android avec la plateforme 34.
- APK de debug : `./gradlew :app:assembleDebug`. Tests : `./gradlew :app:testDebugUnitTest`.
- Pas de robot sous la main ? `./gradlew :core:companionDemo -PdemoArgs="--lan"` lance un robot de démo sur le PC :
  une base moteur simulée et 12 recettes inventées. Tapez `help` dans sa console pour jouer le robot (`pair` affiche le code d'appairage).
- `core/` est une copie du dossier `core/` de Toque, modifiée dans le dépôt de Toque (voir [core/README.md](core/README.md)).

## Contribuer

- Un bug ou une idée pour l'appli du téléphone : [ouvrez une issue ici](https://github.com/Wuki60/ToqueCompagnon/issues/new).
- Un problème sur le robot lui-même : sur le [dépôt de Toque](https://github.com/Wuki60/MrCuisineVibeConnect/issues).
- Le code doit rester **léger** (aucune dépendance sans bonne raison, le moins de réseau et de batterie
  possible) et **ne jamais contourner une règle de sécurité** du robot. Chaque contribution est relue.

## Crédits

- Idée et proposition : @badrbelhaj1 ([#92](https://github.com/Wuki60/MrCuisineVibeConnect/issues/92)).
- Traduction portugaise : @Jhacarreiro.
- Toque et tous ses [contributeurs](https://github.com/Wuki60/MrCuisineVibeConnect#crédits).

🌐 [toqueapp.org](https://toqueapp.org), le site communautaire de Toque · ☕ [Soutenir le projet](https://buymeacoffee.com/toqueapp)

Licence [MIT](LICENSE). Projet indépendant, non affilié à Lidl, SilverCrest ni Hoyer. Ce dépôt ne
contient aucune recette, image ni code de Lidl.
