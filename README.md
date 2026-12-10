# LILI8K

Application IPTV Android et Android TV, interface utilisateur en français.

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
- Réception d'un abonnement depuis un téléphone en scannant un QR, sur le même réseau local, avec jeton aléatoire à usage unique et taille de formulaire limitée.
- Écran de paramètres défilant pour accéder aux réglages et à la liste des abonnements sur téléphone et Android TV.
- Navigation d'accueil Home, Live TV, Films, Séries, Kids, Sport et Replay, avec indicateurs d'heure et de connexion Wi-Fi.

## Limites connues

- Le transfert QR est limité au réseau local / même Wi-Fi. Le transfert à distance par Internet nécessite un service relais sécurisé qui n'est pas encore intégré.
- Le Replay dépend entièrement du support timeshift et des durées d'archive annoncées par le fournisseur.
- Le filtre adulte, Kids et Sport repose sur les noms et groupes fournis par les playlists ; il peut manquer des éléments ou classer certains libellés de manière imparfaite.
- Les portails Stalker ne sont pas tous identiques. Les catalogues et liens de lecture doivent être validés avec plusieurs fournisseurs et middleware réels.
- Les catégories M3U sont estimées à partir des noms et groupes, car le format des playlists varie.
- EPG, Replay et certaines fonctions Stalker peuvent ne retourner aucun résultat si le fournisseur ne les expose pas.
- L'application ne fournit aucun contenu : l'utilisateur ajoute ses propres sources et abonnements autorisés.
- La compilation automatisée et les tests unitaires ne remplacent pas les essais de lecture sur de vrais téléphones, box et téléviseurs Android.

## Construction

GitHub Actions exécute les tests unitaires puis construit un APK debug Android. Les APK sont publiés comme artefacts du workflow.

## Dépôt

https://github.com/rokhoualin-cyber/LILI8K
