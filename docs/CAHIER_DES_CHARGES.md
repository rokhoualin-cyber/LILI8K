# Cahier des charges — LILI8K

## 1. Présentation
LILI8K est une application IPTV destinée aux appareils Android, Android TV et Smart TV compatibles.

## 2. Périmètre fonctionnel initial
Les éléments ci-dessous constituent le périmètre de départ à valider avant l'implémentation :

### Sources et abonnements
- Playlists M3U et M3U8.
- Connexion Xtream Codes.
- Connexion Stalker Portal.
- Ajout, modification et suppression des sources par l'utilisateur.
- Affichage clair de l'état de connexion d'une source.

### Contenus
- Télévision en direct.
- Films à la demande.
- Séries.
- Recherche et favoris.

### Lecture
- Lecteur vidéo intégré.
- Commandes compatibles télécommande TV et écran tactile.
- Gestion des erreurs de lecture avec messages compréhensibles.

### Compatibilité et ergonomie
- Interface adaptée aux grands écrans et aux petits écrans.
- Navigation au clavier et à la télécommande.
- Interface française en première langue.

### Sécurité
- Contrôle parental configurable.
- Protection des réglages sensibles.
- Aucun contenu IPTV fourni avec l'application : l'utilisateur ajoute ses propres sources autorisées.

## 3. Principes de développement
- Garder le code organisé par fonctionnalités.
- Éviter les fichiers et réglages dupliqués.
- Séparer l'interface, les sources IPTV et le moteur de lecture.
- Tester chaque étape avant de passer à la suivante.
- Documenter les changements dans GitHub.

## 4. Étapes du projet
1. Valider les plateformes et le périmètre exact.
2. Définir l'architecture technique.
3. Créer la structure de l'application.
4. Construire l'interface principale.
5. Ajouter la gestion des sources IPTV.
6. Intégrer le lecteur.
7. Ajouter les fonctions de sécurité et de personnalisation validées.
8. Tester sur téléphone, Android TV et les appareils réellement pris en charge.
9. Préparer les builds de test.

## 5. Points à confirmer
- Modèles et systèmes Smart TV visés (Samsung Tizen, LG webOS ou Android/Google TV).
- Version minimale d'Android.
- Design final de l'écran d'accueil.
- Fonctions supplémentaires souhaitées.
- Méthode de distribution et de mise à jour.

## 6. État
Document initial — le périmètre doit être confirmé avant de figer les choix techniques.
