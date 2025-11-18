========================================================
                PROJET : MOTEUR DE RECHERCHE ARABE
========================================================

Développeur : Shaimae Kharbouch

--------------------------------------------------------
1. DESCRIPTION DU PROJET
--------------------------------------------------------
Ce projet est un moteur de recherche arabe intelligent développé en Java avec Spring Boot. 
Il permet d'indexer des fichiers texte et de rechercher des mots-clés dans ces fichiers.

Fonctionnalités principales :
- Indexation automatique des fichiers texte depuis un répertoire donné.
- Recherche rapide de mots-clés avec affichage des résultats sous forme de cartes interactives.
- Surlignage des mots recherchés en blanc sur fond orange pour une meilleure visibilité.
- Résultats cliquables : chaque résultat ouvre le texte complet du fichier dans une fenêtre modale moderne.
- Interface utilisateur moderne avec logo animé, effets visuels et design responsive.
- Footer animé et informations sur l'auteur.
- Intégration avec SAFAR pour le traitement linguistique et l’analyse du texte (SAFAR_v2.jar).

--------------------------------------------------------
2. PRÉREQUIS
--------------------------------------------------------
- Java 17
- Maven (pour gérer les dépendances Spring Boot)
- IDE Java (IntelliJ IDEA, Eclipse ou VS Code)
- Spring Boot
- SAFAR_v2.jar
--------------------------------------------------------
3. INSTALLATION ET EXECUTION
--------------------------------------------------------
1. Cloner ou télécharger le projet sur votre machine.
2. Placer le fichier SAFAR_v2.jar dans le répertoire du projet.
3. Ouvrir le projet dans votre IDE préféré.
4. Construire le projet avec Maven.
5. Lancer l'application Spring Boot.
6. Ouvrir votre navigateur et accéder à :
   http://localhost:8080/
7. Indexer un répertoire contenant vos fichiers texte :
   POST http://localhost:8080/index?root=CHEMIN_DU_REPERTOIRE
8. Effectuer une recherche via l'interface ou directement via :
   GET http://localhost:8080/search?q=mot_cle
9. Cliquer sur un résultat pour afficher tout le contenu du fichier dans une fenêtre modale.

--------------------------------------------------------
4. ORGANISATION DU PROJET
--------------------------------------------------------
- src/main/java/com/moteurderechderchearabe/moteurderechderchearabe/controller/ApiController.java
- src/main/java/com/moteurderechderchearabe/moteurderechderchearabe/index/Indexer.java
- src/main/java/com/moteurderechderchearabe/moteurderechderchearabe/index/Searcher.java
- resources/application.properties (configuration Spring Boot)
- SAFAR_v2.jar (outil d’analyse linguistique)
- README.txt (documentation)

--------------------------------------------------------
5. REMARQUES
--------------------------------------------------------
- Tous les mots recherchés sont mis en évidence pour une meilleure lisibilité.
- Les fichiers texte doivent être encodés en UTF-8 pour un affichage correct des caractères arabes.
- L’interface est responsive et moderne pour impressionner l’utilisateur et le professeur.
- Les résultats sont cliquables et affichent le texte complet dans une fenêtre modale.

--------------------------------------------------------