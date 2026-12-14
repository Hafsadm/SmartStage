
# SmartStage

Application web d'aide à la recherche de stages,
au matching des compétences et à la préparation des candidatures.

## Étape 1 : dépôt, Docker et backend minimal

## Lancer le projet

```bash
cp .env.example .env
docker compose up --build
```

La copie de `.env.example` est nécessaire uniquement si
le fichier `.env` n'existe pas encore.

Premier build : téléchargement des dépendances Maven
et de l'image WildFly.

## Vérifier que tout fonctionne

```bash
curl http://localhost:8080/api/ping
```

Résultat attendu :

```json
{"api":"OK","database":"OK"}
```

## Rôle de chaque fichier

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | Lance PostgreSQL 16 puis le backend. Le backend attend que la base soit prête grâce au healthcheck. Les données survivent grâce au volume pgdata. |
| `.env.example` | Modèle des variables d'environnement. À copier dans .env. |
| `.gitignore` | Empêche de commiter target/, node_modules/, dist/ et .env. |
| `backend/Dockerfile` | Maven compile le WAR, puis WildFly 31 le déploie. |
| `backend/docker/setup-datasource.cli` | Installe le driver PostgreSQL et crée la datasource SmartStageDS. |
| `backend/pom.xml` | Dépendances Maven : Jakarta EE, PostgreSQL, PDFBox et JWT. |
| `META-INF/persistence.xml` | Unité de persistance JPA avec une datasource JTA et hbm2ddl.auto=update. |
| `WEB-INF/beans.xml` | Active l'injection CDI. |
| `config/JaxRsApplication.java` | Active l'API REST sous /api. |
| `config/CorsFilter.java` | Autorise le frontend React à appeler l'API. |
| `resource/PingResource.java` | Teste l'API et la connexion à PostgreSQL. |

## Pourquoi ROOT.war ?

Le WAR est déployé à la racine du serveur.

L'URL est donc `/api/ping` et non `/smartstage/api/ping`.

## Dépannage

Si PostgreSQL retourne une erreur :

```bash
docker compose logs backend
docker compose logs postgres
```

Si le port 5432 ou 8080 est déjà utilisé, modifier
le port côté gauche dans docker-compose.yml.

Pour repartir complètement de zéro :

```bash
docker compose down -v
```

Attention : cette commande supprime également
les données PostgreSQL.

## Modèle de données prévu

Les quatre entités JPA prévues sont :

- Etudiant
- ProfilVirtuel
- OffreStage
- Compatibilite

---

## Module Lettre et Candidature

Ce module permet de générer une lettre de motivation
personnalisée et de préparer une candidature par email.

### Fonctionnalités réalisées

- Génération d'une lettre modèle.
- Génération intelligente avec Google Gemini.
- Fallback automatique en cas d'échec de Gemini.
- Modification manuelle de la lettre.
- Ouverture de Gmail avec un message prérempli.
- Gestion des lettres longues avec le presse-papiers.
- Alternative avec mailto.
- Interface React responsive.
- Navigation entre la lettre et l'historique.
- Interface d'historique des candidatures.
- Tests automatisés des utilitaires de candidature.

### Technologies utilisées

#### Backend

- Java 17
- Jakarta EE 10
- JAX-RS
- CDI
- JPA
- Maven
- WildFly 31
- PostgreSQL 16
- Google Gemini API

#### Frontend

- React 19
- Vite 8
- JavaScript
- HTML5
- CSS3
- Fetch API
- Node.js

#### Infrastructure

- Docker
- Docker Compose
- Git
- GitHub

### Configuration Gemini

Dans le fichier .env, configurer :

```dotenv
GEMINI_API_KEY=VotreCleAPI
GEMINI_MODEL=gemini-3.5-flash-lite
```

La clé API peut être obtenue depuis Google AI Studio :

https://aistudio.google.com/api-keys

La véritable clé API ne doit jamais être commitée
ni partagée publiquement.

Si la clé est absente ou si Gemini est indisponible,
le système utilise automatiquement une lettre modèle.

### Fonctionnement de LettreService

Le service possède trois méthodes principales :

- genererLettreModele()
- genererLettreGemini()
- genererLettre()

La méthode genererLettreModele() génère une lettre
à partir des informations disponibles.

La méthode genererLettreGemini() communique avec
l'API Google Gemini en utilisant HttpClient.

La méthode genererLettre() essaie d'abord Gemini.
En cas d'échec, elle retourne automatiquement
une lettre modèle.

### Lancer le backend

Depuis la racine du projet :

```bash
docker compose up -d --build
```

Vérifier les conteneurs :

```bash
docker compose ps
```

Tester la disponibilité du backend :

```bash
curl http://localhost:8080/api/ping
```

### Lancer le frontend

Depuis la racine du projet :

```bash
cd frontend
npm ci
npm run dev
```

Adresse du frontend :

http://localhost:5173/

Le backend doit également être démarré.

Sous Windows avec Docker installé dans Ubuntu WSL,
garder Ubuntu actif pendant les tests.

### Tester la génération de lettre

```bash
curl -X POST http://localhost:8080/api/lettre/test
```

Résultat attendu :

```json
{
  "lettre": "Objet : Candidature pour un stage..."
}
```

L'endpoint `/api/lettre/test` est provisoire.

Il utilise un étudiant et une offre de démonstration.

Il doit être remplacé par un endpoint sécurisé
utilisant les données réelles de l'étudiant connecté.

### Utilisation de l'interface

1. Ouvrir SmartStage dans le navigateur.
2. Consulter l'offre de stage de démonstration.
3. Cliquer sur Générer ma lettre.
4. Vérifier et modifier la lettre si nécessaire.
5. Saisir l'adresse email du recruteur.
6. Cliquer sur Postuler avec Gmail.
7. Vérifier le message avant de l'envoyer.

### Gestion de Gmail

Pour une lettre courte, SmartStage prépare une URL
contenant :

- Le destinataire.
- L'objet.
- Le contenu de la lettre.

Pour une lettre longue, SmartStage copie le contenu
dans le presse-papiers et ouvre Gmail avec
le destinataire et l'objet.

L'utilisateur peut ensuite coller la lettre
avec Ctrl + V.

Une solution alternative utilisant mailto
est également disponible.

La limite de 1800 caractères utilisée pour les URL
est un seuil de précaution choisi par le projet.

L'ouverture de Gmail ne confirme pas l'envoi
effectif de la candidature.

### Tests automatisés du frontend

Depuis le dossier frontend :

```bash
npm test
```

Les quatre tests vérifient :

- La préparation des lettres courtes.
- L'extraction de l'objet du message.
- La gestion des lettres longues.
- L'encodage des caractères spéciaux.

### Compiler le frontend

```bash
npm run build
```

Les fichiers compilés sont générés dans
le dossier frontend/dist.

Ce dossier est ignoré par Git.

### Architecture du module

```text
SmartStage/
├── backend/
│   └── src/main/java/ma/ensiasd/smartstage/
│       ├── config/
│       ├── resource/
│       │   ├── PingResource.java
│       │   └── LettreResource.java
│       └── service/
│           └── LettreService.java
│
├── frontend/
│   ├── index.html
│   ├── package.json
│   ├── package-lock.json
│   └── src/
│       ├── App.jsx
│       ├── main.jsx
│       ├── style.css
│       ├── pages/
│       │   ├── LettrePage.jsx
│       │   └── HistoriquePage.jsx
│       └── utils/
│           ├── candidatureEmail.js
│           └── candidatureEmail.test.js
│
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

### Sécurité

- La clé Gemini est stockée dans .env.
- Le fichier .env est ignoré par Git.
- La clé Gemini est utilisée uniquement côté backend.
- Les messages d'erreur ne doivent pas exposer la clé API.
- Le frontend ne communique pas directement avec Gemini.
- L'endpoint de démonstration doit être sécurisé ou supprimé
  avant la livraison finale.

### Intégration restante

- Récupération du profil réel de l'étudiant.
- Récupération des informations réelles des offres.
- Intégration de l'authentification JWT.
- Sécurisation de l'endpoint de génération.
- Implémentation de l'endpoint /postuler.
- Enregistrement du statut de candidature.
- Enregistrement de la date de candidature.
- Connexion de l'historique à PostgreSQL.
- Intégration du frontend dans Docker Compose.
- Tests finaux d'intégration.
- Test Docker Compose sur une machine propre.

L'intégration définitive dépend de la disponibilité
des entités Etudiant, ProfilVirtuel, OffreStage
et Compatibilite.

### Branche de développement

```text
feature/lettre-candidature
```

Cette branche contient le développement
du module Lettre et Candidature.
