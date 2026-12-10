# Architecture technique initiale — LILI8K

## 1. Stratégie de plateformes

### Première cible
- Android téléphone et tablette.
- Android TV et appareils Google TV compatibles.

Ces deux cibles peuvent partager une base Android, avec des interfaces adaptées au tactile ou à la télécommande.

### Cibles Smart TV supplémentaires
- Samsung Tizen : application et intégration spécifiques à Tizen.
- LG webOS : application et intégration spécifiques à webOS.

Une application Android ne s'installe pas directement sur Tizen ou webOS. Ces versions devront donc être développées et testées séparément. Elles ne sont pas déclarées compatibles tant qu'un build et des tests réels ne le confirment pas.

## 2. Socle Android proposé
- Langage : Kotlin.
- Interface : Jetpack Compose, avec adaptation téléphone / TV.
- Lecture vidéo : AndroidX Media3 (ExoPlayer).
- Stockage local structuré : Room.
- Préférences : DataStore.
- Asynchronisme : Kotlin Coroutines et Flow.
- Architecture : séparation UI, domaine et données (MVVM / principes Clean Architecture).

Les versions exactes des dépendances seront fixées lors de la création du projet Gradle et vérifiées à la compilation.

## 3. Modules fonctionnels
- app : démarrage, navigation et configuration.
- core/model : modèles communs.
- core/database : base locale Room.
- core/network : accès réseau et gestion des erreurs.
- core/player : lecteur Media3.
- feature/home : accueil.
- feature/live : télévision en direct.
- feature/movies : films.
- feature/series : séries.
- feature/search : recherche.
- feature/favorites : favoris.
- feature/settings : paramètres.
- data/iptv : adaptateurs M3U/M3U8, Xtream et Stalker.

Cette liste est une organisation cible ; les modules seront ajoutés progressivement quand ils seront nécessaires.

## 4. Contrats des sources IPTV
Chaque type de source doit être isolé derrière une interface commune afin que l'interface et le lecteur ne dépendent pas directement du format d'abonnement.

Les adaptateurs devront valider les champs nécessaires, gérer les erreurs réseau et les réponses invalides, normaliser les chaînes, films et séries, ne jamais afficher les mots de passe ou jetons dans les journaux et utiliser uniquement des sources autorisées par l'utilisateur.

## 5. Stockage et sécurité
- Les informations sensibles d'accès ne doivent pas être enregistrées en clair dans les journaux.
- Les secrets locaux devront être protégés avec les mécanismes Android appropriés.
- Les données de catalogue seront séparées des informations d'authentification.
- Le contrôle parental sera appliqué dans la couche domaine, pas uniquement masqué visuellement dans l'interface.

## 6. Navigation et accessibilité
- Téléphone/tablette : navigation tactile.
- Android TV : navigation directionnelle, focus visible et commandes télécommande.
- Les écrans partagent les mêmes modèles de données mais peuvent avoir des présentations différentes.

## 7. Qualité et tests
- Tests unitaires pour les parseurs et les règles métier.
- Tests de dépôt pour le stockage et les sources.
- Tests UI pour la navigation et le focus TV.
- Vérification de compilation à chaque étape.
- Aucun APK ne sera annoncé comme prêt sans build réellement produit et vérifié.

## 8. Décisions à confirmer avant le premier build
- Version minimale Android.
- Identifiant d'application (applicationId).
- Nom de package définitif.
- Choix du système de construction et versions Gradle/Android Gradle Plugin compatibles.
- Priorité exacte des appareils de test.

## 9. État
Architecture proposée, à confirmer avant génération du projet Android.