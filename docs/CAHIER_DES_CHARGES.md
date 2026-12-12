# Cahier des charges — LILI8K Culture & Loisirs

## 1. Vision du produit

LILI8K est une application culturelle et de divertissement général destinée à toute la famille, sur Android téléphone, tablette et Android TV.

La télévision par abonnement n'est plus le centre de l'expérience. L'accueil met en avant la culture, la connaissance, le cinéma, les documentaires, les livres, la musique, les actualités et les loisirs familiaux. Les sources de télévision ajoutées par l'utilisateur restent facultatives et secondaires.

## 2. Sections principales

- **Culture et connaissances** : histoire, géographie, sciences, personnalités et découverte du monde.
- **Cinéma et séries** : catalogues, fiches, recherche et informations de disponibilité via des services autorisés.
- **Documentaires** : nature, histoire, sciences, espace et patrimoine.
- **Livres** : recherche de titres, auteurs, couvertures et notices bibliographiques.
- **Musique** : recherche d'artistes, albums et morceaux avec liens vers les services officiels.
- **Actualités** : recherche d'articles et ouverture chez l'éditeur d'origine.
- **Jeux et quiz** : quiz de culture générale, explications et score, avec un premier jeu disponible hors ligne.
- **Famille et jeunesse** : ressources éducatives et navigation vers des sources adaptées aux jeunes.
- **Sport** : actualités, clubs, joueurs et documentaires sportifs.
- **Espace culturel islamique** : conservé comme espace complémentaire.

## 3. Services et sources de données

- Wikipédia pour la recherche de connaissances générales.
- Vikidia pour les recherches éducatives jeunesse.
- Open Library pour les notices de livres.
- iTunes Search pour les métadonnées musicales et les liens officiels.
- Google Actualités RSS pour les résultats d'actualité.
- Les catalogues et API de cinéma déjà intégrés, lorsque les clés requises sont configurées.

Les services externes peuvent changer, limiter les requêtes ou être indisponibles selon la région. L'application doit afficher des erreurs compréhensibles et ne doit pas prétendre fournir les droits de lecture, d'écoute ou de téléchargement des contenus tiers.

## 4. Sources personnelles facultatives

Les formats M3U/M3U8, Xtream et Stalker sont conservés pour les utilisateurs qui ajoutent leurs propres sources autorisées. Ils ne doivent plus dominer l'écran d'accueil ni la navigation principale. Leur gestion reste accessible dans les réglages.

## 5. Expérience utilisateur

- Interface française en première langue.
- Navigation adaptée à la télécommande Android TV et aux écrans tactiles.
- Recherche et favoris lorsque disponibles.
- Contenus et liens clairement attribués à leur source.
- Contrôle parental et espace jeunesse.
- Gestion des erreurs réseau sans bloquer toute l'application.
- Mise à jour par-dessus la version précédente lorsque l'identifiant et la signature Android sont compatibles.

## 6. Sécurité et conformité

- Ne pas contourner les DRM, abonnements ou protections des plateformes.
- Ne pas fournir de flux protégés sans autorisation.
- Ne pas enregistrer de mots de passe ou jetons dans les journaux.
- Distinguer les métadonnées, les liens externes et les contenus réellement lisibles.
- Garder les fonctions sensibles de gestion des sources protégées.

## 7. Qualité et validation

- Tests unitaires pour les règles de quiz, les parseurs et les fonctions métier.
- Compilation Android et tests automatisés à chaque lot de changements.
- Vérification des APK debug et release lorsqu'ils sont produits.
- Essais sur téléphone et Android TV réels avant de déclarer l'expérience finale validée.
- Une compilation réussie ne remplace pas les tests manuels des sources externes ni les essais sur appareils physiques.

## 8. État de la version 0.5.0

La première étape de transformation ajoute la navigation culturelle et de loisirs, les recherches Wikipédia/Vikidia, livres Open Library, musique iTunes, actualités RSS et un quiz hors ligne. Les sections cinéma, documentaires, sport et espace culturel islamique sont conservées. Les tests et la compilation de cette version doivent confirmer l'intégration avant publication.
