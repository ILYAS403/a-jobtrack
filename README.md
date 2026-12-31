# a jobtrack.

## Description

**a jobtrack.** est une application web de suivi des candidatures. Elle récupère les messages Gmail autorisés, examine leur contenu et en extrait les informations utiles pour afficher les candidatures dans un tableau de suivi.

Le projet est composé de trois parties :

- **Frontend** : application Angular et TypeScript.
- **Backend** : API REST développée avec Java et Spring Boot.
- **Base de données** : PostgreSQL pour conserver les candidatures et les métadonnées des messages traités.

Le nom du projet annonce une évolution possible avec l’IA. À ce jour, l’analyse des mails repose sur des règles Java ; aucune IA n’est encore intégrée.

## Fonctionnalités disponibles

- Connexion à Gmail avec OAuth 2.0 et autorisation de lecture seule.
- Import des messages Gmail correspondant à la période configurée.
- Lecture du contenu complet du mail par le backend, y compris les messages texte et HTML.
- Extraction de l’entreprise, du poste, de la date de candidature et du statut à partir du sujet et du corps du message.
- Détection par règles de candidatures envoyées, confirmations, entretiens, refus et demandes d’informations.
- Enregistrement et mise à jour des candidatures et des métadonnées de mail en PostgreSQL.
- Évitement des doublons grâce à l’identifiant Gmail du message.
- Tableau Angular avec recherche, filtre par statut, pagination et indicateurs.
- Affichage des erreurs renvoyées par l’API Gmail lors d’un échec d’import.

### Période et volume configurés

L’import est actuellement limité aux messages du **1er au 31 décembre 2026**. Il récupère au maximum les **100 messages les plus récents** de cette période, puis traite jusqu’à **100 messages reconnus comme liés à une candidature**. La période est fixée dans le code et devra être rendue configurable pour les prochains mois.

## Tâches déjà réalisées

- Création de la structure du projet avec un frontend Angular et un backend Spring Boot.
- Création des entités et de la persistance PostgreSQL pour les candidatures et les emails.
- Création de l’API `GET /api/applications` pour fournir les candidatures à l’interface.
- Mise en place de la connexion OAuth Google et de l’accès Gmail en lecture seule.
- Récupération des messages Gmail et décodage de leur contenu texte ou HTML côté backend.
- Mise en place de règles d’extraction et de classification des messages.
- Ajout de formulations françaises de refus, comme « suite favorable » et « au regret de vous informer ».
- Réduction des faux positifs pour le mot « entretien », qui peut aussi désigner l’entretien d’un appareil.
- Ajout du statut `CANDIDATURE_ENVOYEE` et des statuts `CANDIDATURE_CONFIRMEE`, `ENTRETIEN`, `REFUS`, `DEMANDE_INFORMATION` et `AUTRE`.
- Création de l’interface de suivi avec recherche, filtres, pagination et affichage des activités.
- Configuration du bouton d’import Gmail et de l’affichage de ses résultats ou erreurs.

## Technologies utilisées

| Domaine | Technologies |
| --- | --- |
| Frontend | Angular, TypeScript, HTML, CSS, RxJS |
| Backend | Java 21, Spring Boot, Spring Web, Spring Data JPA |
| Authentification Gmail | Spring Security OAuth2 Client, Google OAuth 2.0 |
| Base de données | PostgreSQL |
| Construction | Maven, npm |
| API de messagerie | Gmail API |

## Architecture

```text
Navigateur Angular
       │ HTTP
       ▼
API REST Spring Boot ───── OAuth 2.0 ───── Gmail API
       │                                  │
       │ SQL                              └─ Messages autorisés en lecture
       ▼
   PostgreSQL
```

### Organisation du backend

- `controller` expose les routes HTTP.
- `service` contient l’import Gmail, l’extraction et la logique métier.
- `repository` communique avec PostgreSQL via Spring Data JPA.
- `entity` décrit les données persistées.
- `dto` décrit les objets échangés avec l’API.
- `enums` contient les statuts de candidature et les types de message.
- `config` regroupe la sécurité OAuth et les adaptations de contraintes de statut.

### Organisation du frontend

- `pages` contient la page de suivi des candidatures.
- `services` communique avec l’API backend.
- `models` définit les types de candidatures utilisés par Angular.

## Statuts de candidature

| Statut technique | Affichage |
| --- | --- |
| `CANDIDATURE_ENVOYEE` | Envoyée |
| `CANDIDATURE_CONFIRMEE` | Reçue |
| `ENTRETIEN` | Entretien |
| `REFUS` | Refus |
| `DEMANDE_INFORMATION` | À compléter |
| `AUTRE` | En attente |

Les statuts sont déterminés par des expressions et des règles explicites. Un message reconnu comme lié à une candidature mais sans résultat plus précis est classé `CANDIDATURE_ENVOYEE`.

## Confidentialité et accès Gmail

La connexion utilise le scope Gmail `gmail.readonly`. L’application demande donc un accès de lecture aux messages, pas l’autorisation d’envoyer ou de supprimer des mails. Le backend récupère le corps des messages pour en extraire les informations ; l’import actuel enregistre l’identifiant Gmail, le sujet, l’expéditeur, la date et le type de message, mais n’enregistre pas le corps complet.

L’analyse actuelle est exécutée par le backend avec des règles Java. Le texte des mails n’est pas envoyé à un service d’IA.

## Captures d’écran

Les captures seront ajoutées ici plus tard. Pour présenter le projet, ajoute idéalement ces images dans `docs/images/` :

```text
docs/images/
├── ajobtrack-logo.png
├── tableau-candidatures.png
├── connexion-gmail.png
├── import-candidatures.png
└── filtres-et-statuts.png
```

1. `ajobtrack-logo.png` : le logo et le nom de l’application.
2. `tableau-candidatures.png` : la page principale avec quelques candidatures d’exemple.
3. `connexion-gmail.png` : l’état de la connexion Gmail dans l’application.
4. `import-candidatures.png` : le résultat d’un import réussi.
5. `filtres-et-statuts.png` : la recherche ou le filtre par statut, avec les statuts visibles.

Tu pourras ensuite afficher une image avec une syntaxe Markdown comme `![Tableau des candidatures](docs/images/tableau-candidatures.png)`. Pense à masquer les adresses email, les informations personnelles et le contenu privé des messages avant de prendre les captures.

## Prérequis

- Java 21.
- Maven 3.10 ou supérieur.
- Node.js et npm, compatibles avec la version Angular du projet.
- PostgreSQL.
- Un client OAuth 2.0 de type application Web créé dans Google Cloud.
- L’API Gmail activée dans le projet Google Cloud.

## Installation et lancement local

### 1. Créer la base PostgreSQL

Créer une base appelée `AI_JobAssistant` dans PostgreSQL, ou définir une autre URL avec la variable `DB_URL`.

### 2. Configurer OAuth Google et PostgreSQL

Dans Google Cloud, créer un client OAuth 2.0 de type **Application Web**, activer l’API Gmail et ajouter l’URI de redirection suivante :

```text
http://localhost:8080/api/gmail/callback
```

Dans un terminal PowerShell, définir les variables avant de démarrer le backend :

```powershell
$env:GOOGLE_CLIENT_ID="votre_client_id"
$env:GOOGLE_CLIENT_SECRET="votre_client_secret"
$env:DB_URL="jdbc:postgresql://localhost:5432/AI_JobAssistant"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="votre_mot_de_passe_postgres"
```

Ne publie pas les valeurs réelles de `GOOGLE_CLIENT_SECRET` ou `DB_PASSWORD` dans GitHub ou dans une capture d’écran.

### 3. Démarrer le backend

Dans un terminal :

```powershell
cd backend
mvn spring-boot:run
```

L’API est disponible sur `http://localhost:8080`.

### 4. Démarrer le frontend

Dans un autre terminal :

```powershell
cd frontend
npm install
npm start
```

L’application Angular est disponible sur `http://localhost:4200`.

### 5. Connecter Gmail et importer les candidatures

Depuis l’application, choisir **Connecter Gmail**, accepter l’accès en lecture seule, puis utiliser le bouton d’import. Le backend récupère les messages et renvoie la liste actualisée des candidatures.

## API principale

| Méthode | Route | Description | Accès |
| --- | --- | --- | --- |
| `GET` | `/api/applications` | Renvoie la liste des candidatures enregistrées | Public actuellement |
| `POST` | `/api/gmail/applications/import` | Importe et analyse les messages Gmail | Session Google OAuth requise |

## Améliorations possibles

### Ajouter une IA pour les mails ambigus

L’IA pourrait intervenir uniquement quand les règles actuelles ne parviennent pas à déterminer clairement le statut ou les informations du mail. Elle pourrait proposer une entreprise, un poste, une date et un statut, avec un niveau de confiance et les phrases ayant motivé sa réponse. Le backend devrait valider ces résultats avant de les enregistrer.

Cette fonction n’est **pas encore développée**. Avec un service d’IA externe, le texte du mail lui serait transmis. Pour préserver la confidentialité, il faudra choisir explicitement entre un modèle local, l’envoi d’un extrait minimisé à un fournisseur externe, ou l’absence d’IA.

### Autres améliorations

- Rendre la période et le nombre de mails configurables depuis l’interface.
- Ajouter une page de détail pour consulter les messages liés à une candidature.
- Ajouter une correction manuelle des informations et statuts mal détectés.
- Améliorer la reconnaissance des entreprises, des postes et des formulations multilingues.
- Protéger les routes de données par utilisateur et isoler les candidatures de chaque compte.
- Chiffrer et gérer de façon sécurisée les jetons OAuth si leur persistance est ajoutée.
- Ajouter des tests unitaires et d’intégration pour l’extraction, les statuts et l’API.
- Ajouter une configuration Docker et une chaîne CI/CD si un déploiement est prévu.

## Auteur

Ilyas Dahir
