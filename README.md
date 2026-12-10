# LILI8K

Application IPTV Android et Android TV — interface principale en français.

## Fonctionnalités présentes dans le code
- Importation et analyse des playlists M3U / M3U8.
- Connexion Xtream Codes : Live TV, films, séries et épisodes.
- Connexion Stalker Portal : chaînes Live, catalogue VOD et premiers essais de séries (selon middleware).
- Lecteur vidéo Media3 avec commandes de lecture et navigation précédent/suivant.
- Guide électronique des programmes (EPG) Xtream pour les chaînes Live, lorsque le serveur fournit les données.
- Section Replay Xtream : repérage des chaînes dont l'archive est activée et tentative de lecture avec un retour de deux heures ; disponibilité et durée dépendent du fournisseur.
- Recherche dans les listes et favoris locaux.
- Gestion locale de plusieurs abonnements, suppression et sélection de l'abonnement actif par compte (type, serveur, utilisateur/MAC), y compris lorsque plusieurs comptes partagent la même URL de serveur.
- Détection des attributs M3U `group-title` et `tvg-logo` pour classer les listes et afficher les logos lorsque la playlist les fournit.
- Contrôle parental local par PIN et filtre de mots-clés pour contenus adultes.
- Réception d'un abonnement par QR sur le même réseau Wi-Fi (M3U, Xtream, Stalker), avec jeton aléatoire à usage unique et validation des champs obligatoires.
- Interface Compose avec navigation Home, Live TV, Films, Séries, Kids, Sport et Replay.

## Limites et travaux de validation
- Le transfert QR actuel est local au réseau Wi-Fi ; le jeton est à usage unique et les champs obligatoires sont contrôlés. Le transfert à distance par Internet n'est pas encore intégré.
- Le Replay est actuellement implémenté pour les serveurs Xtream qui exposent l'archive ; le format timeshift et la fenêtre disponible varient selon le fournisseur. La durée d'archive annoncée par le serveur est prise en compte pour éviter de demander une période supérieure à celle déclarée.
- Le filtre adulte repose sur des mots-clés et ne garantit pas une détection complète.
- Les portails Stalker varient : VOD, séries et lecture doivent être testés avec plusieurs middleware réels.
- Les catégories M3U sont estimées à partir des noms et groupes fournis par la playlist.
- EPG, Replay/Catch-up, profils utilisateurs, synchronisation distante et tests de certification Smart TV restent à développer.
- Les sections Kids, Sport et Replay ont encore besoin de leurs parcours de navigation et données dédiés.
- L'application ne fournit aucun contenu : l'utilisateur ajoute ses propres sources autorisées.

## Construction
Le workflow GitHub Actions construit un APK debug Android. Une construction réussie ne remplace pas les tests sur téléphone et Android TV.

## Dépôt
https://github.com/rokhoualin-cyber/LILI8K


### Historique de lecture
- La position de lecture des films et épisodes est enregistrée automatiquement toutes les 5 secondes.
- Lorsqu'un même film ou épisode est relancé, la lecture reprend à la dernière position enregistrée.
- La progression est conservée localement sur l'appareil ; elle n'est pas synchronisée entre appareils.

## Validation des abonnements et compatibilité réseau

- Les formulaires locaux et les transferts QR utilisent la même validation des champs.
- Les adresses de serveur doivent être des URL HTTP ou HTTPS valides avec un nom d'hôte.
- Les comptes Xtream exigent un nom d'utilisateur et un mot de passe.
- Les portails Stalker exigent une adresse MAC au format `00:1A:79:XX:XX:XX`.
- Les liens M3U peuvent inclure leurs paramètres de requête; ils ne sont pas tronqués lors de l'enregistrement.
- Le manifeste Android autorise le trafic HTTP pour rester compatible avec les fournisseurs IPTV qui ne proposent pas HTTPS. HTTPS reste préférable lorsque le fournisseur le prend en charge.
