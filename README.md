# LILI8K

Application Android et Android TV de culture, de découverte et de divertissement familial, avec interface utilisateur en français. Les sources personnelles de télévision restent une fonction secondaire facultative.

## Culture & Loisirs

L'accueil est désormais organisé autour de la découverte culturelle et du divertissement général plutôt qu'autour de la télévision.

- **Culture et connaissances** : recherche d'articles dans Wikipédia en français.
- **Livres** : recherche de notices, auteurs, couvertures et liens de consultation dans Open Library.
- **Musique** : recherche de titres, artistes et albums dans le catalogue iTunes ; l'ouverture et l'écoute passent par le service officiel.
- **Actualités** : recherche d'articles via le flux RSS de Google Actualités en français ; les articles s'ouvrent chez leur éditeur.
- **Espace jeunesse** : recherche d'articles éducatifs sur Vikidia.
- **Quiz familial** : quiz de culture générale utilisable hors ligne, avec validation des réponses, explications et score.
- **Cinéma et documentaires** : les espaces de découverte et les fiches documentaires existants restent accessibles.
- **Sport et espace culturel islamique** : conservés comme espaces complémentaires.
- **Sources personnelles** : les abonnements M3U/M3U8, Xtream et Stalker restent disponibles en second plan dans les réglages et les rubriques « Mes sources personnelles ».

Les catalogues externes fournissent des fiches et des liens, pas des droits de lecture ou de téléchargement. La disponibilité, les langues et les résultats dépendent des services tiers et de la connexion. Aucun contenu protégé n'est fourni ni débloqué par l'application.

## État du transfert QR

- **Relais Internet Cloudflare déployé** : https://lili8k-subscription-relay.rokhoualin.workers.dev. Le Worker utilise le Durable Object SQLite PairingStore, avec sessions de 10 minutes, jetons séparés téléphone/téléviseur et réception à usage unique.
- **Intégration Android** : l’écran Sécurité utilise cette adresse par défaut ; le téléviseur crée la session et récupère l’abonnement envoyé par le téléphone.
- **Ancien transfert QR local** : le code serveur local est conservé avec ses tests, mais il n'est pas relié à l'interface active. Le transfert utilisé par l'écran Sécurité passe par le relais Internet Cloudflare.
- **Validation restante** : le transfert réel téléphone → téléviseur depuis deux réseaux différents doit encore être testé sur appareils physiques. Le déploiement réussi et la compilation ne prouvent pas à eux seuls le fonctionnement de bout en bout.

## Feuille de route — ZIZO WORLD

Objectif : faire évoluer Zizo Cinéma vers un espace de découverte et de lecture réunissant les plateformes mondiales, les catalogues de films et séries récents, les chaînes disponibles légalement et l'IPTV gratuite autorisée.

- **ZIZO WORLD** : nouvelle section distincte dans l'application, sans modifier la disposition principale déjà validée.
- **Découverte mondiale** : connecter des services et catalogues compatibles (dans l'esprit de Stremio) au moyen d'intégrations officielles, d'API publiques ou d'extensions autorisées, lorsque leurs conditions le permettent.
- **Films et séries récents** : présenter les nouveautés, tendances, fiches, affiches et informations de disponibilité provenant de sources autorisées.
- **Plateformes** : ouvrir les applications ou pages officielles des services pris en charge ; la lecture dépendra des droits, de l'abonnement et des mécanismes d'authentification de chaque service.
- **Chaînes et IPTV gratuite** : intégrer des chaînes gratuites provenant de sources publiques et autorisées, en complément des playlists personnelles M3U/M3U8, Xtream et Stalker déjà prises en charge.
- **Recherche unifiée** : rechercher films, séries, chaînes et plateformes depuis ZIZO WORLD, avec filtres par type, langue et disponibilité.
- **Sécurité et transparence** : ne pas contourner les protections, abonnements ou DRM des plateformes ; afficher clairement la source et les conditions d'accès au contenu.

Cette feuille de route est planifiée ; les intégrations ne sont pas encore implémentées. Chaque service devra être vérifié séparément selon ses API, ses conditions d'utilisation et sa disponibilité régionale.

## Fonctionnalités implémentées

- Importation et analyse des playlists M3U / M3U8, avec contrôle de l'en-tête, limite stricte de 15 Mo, prise en charge du BOM UTF-8 et classification des films / séries avec libellés français, anglais et arabes.
- Connexion Xtream Codes : Live TV, films, séries et épisodes.
- Connexion Stalker Portal : chaînes Live, catalogues VOD et séries, pagination avec protection contre les portails qui répètent la même page.
- Lecteur vidéo AndroidX Media3 avec lecture progressive, HLS et MPEG-DASH, mode plein écran, commandes, navigation précédent/suivant et reprise de lecture des films et épisodes.
- Guide EPG Xtream pour les chaînes Live lorsque le fournisseur expose les données.
- Détection des chaînes Xtream disposant d'une archive et tentative de lecture Replay / timeshift, selon la compatibilité du fournisseur.
- Recherche, filtrage par catégories, tri alphabétique et favoris locaux.
- Sections Kids et Sport alimentées par une détection de mots-clés en français, anglais et arabe.
- Gestion de plusieurs abonnements M3U, Xtream et Stalker : ajout, test de connexion, modification, suppression et sélection du compte actif.
- Affichage des logos et catégories lorsque la playlist ou le fournisseur les transmet.
- Contrôle parental par code PIN et filtrage des libellés identifiés comme contenus adultes, y compris dans les listes d'épisodes.
- Historique local de reprise de lecture, avec possibilité de recommencer depuis le début et d'effacer l'historique.
- Réception d'un abonnement depuis un téléphone via QR local ou relais Internet Cloudflare ; sessions à durée limitée, secrets distincts et jeton à usage unique. Le scénario Internet reste à valider sur appareils physiques.
- Écran de paramètres défilant pour accéder aux réglages et à la liste des abonnements sur téléphone et Android TV.
- Navigation d'accueil Home, Live TV, Films, Séries, Kids, Sport et Replay, avec indicateurs d'heure et de connexion Wi-Fi.

## Limites connues

- Le relais QR Internet est déployé et intégré dans le code ; son transfert de bout en bout entre réseaux distincts reste à valider sur un téléphone et un téléviseur réels.
- Le Replay dépend entièrement du support timeshift et des durées d'archive annoncées par le fournisseur.
- Le filtre adulte, Kids et Sport repose sur les noms et groupes fournis par les playlists ; il peut manquer des éléments ou classer certains libellés de manière imparfaite.
- Les portails Stalker ne sont pas tous identiques. Les catalogues et liens de lecture doivent être validés avec plusieurs fournisseurs et middleware réels.
- Les catégories M3U sont estimées à partir des noms et groupes, car le format des playlists varie.
- EPG, Replay et certaines fonctions Stalker peuvent ne retourner aucun résultat si le fournisseur ne les expose pas.
- L'application ne fournit aucun contenu : l'utilisateur ajoute ses propres sources et abonnements autorisés.
- La compilation automatisée et les tests unitaires ne remplacent pas les essais de lecture sur de vrais téléphones, box et téléviseurs Android.

## Construction

GitHub Actions exécute les tests unitaires puis construit un APK debug Android. Lorsqu'une clé de signature permanente est configurée, le workflow construit également un APK release signé et publie les deux artefacts.

### Construction locale

Le dépôt inclut le Gradle Wrapper (Gradle 8.9). Prérequis : JDK 17 et Android SDK avec `compileSdk 35`.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

L'APK debug est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

### Mise à jour par-dessus la version installée

L'identifiant Android de Zizo Cinéma est `com.zizocinema.app` (application distincte de l'ancienne LILI8K, qui peut rester installée côte à côte). Les futures versions de Zizo Cinéma doivent être signées avec la même clé permanente et utiliser un `versionCode` croissant.

Configurer les quatre secrets suivants dans **Settings → Secrets and variables → Actions → New repository secret** :

- `LILI8K_KEYSTORE_BASE64` : contenu Base64 du fichier keystore permanent.
- `LILI8K_KEYSTORE_PASSWORD` : mot de passe du keystore.
- `LILI8K_KEY_ALIAS` : alias de la clé.
- `LILI8K_KEY_PASSWORD` : mot de passe de la clé.

Ne jamais committer le keystore ni communiquer ces mots de passe dans une conversation. Sans ces quatre secrets, le workflow continue à produire uniquement l'APK debug ; il ne garantit pas la compatibilité de signature avec une version installée. Le passage initial vers une clé permanente peut nécessiter une seule réinstallation si le certificat de l'ancienne APK est différent.

## Dépôt

https://github.com/rokhoualin-cyber/LILI8K
