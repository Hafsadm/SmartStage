# SmartStage

Application web d'aide à la recherche de stages, au matching des compétences et à la préparation des candidatures.

Ce document décrit le socle technique du projet et l'état actuel du module Lettre et Candidature, développé sur la branche `feature/lettre-candidature`.

## 1. Technologies utilisées

| Couche | Technologies |
|---|---|
| Backend | Java 17, Jakarta EE 10, JAX-RS, CDI, JPA, Maven, WildFly 31 |
| Base de données | PostgreSQL 16, Hibernate ORM |
| Génération de lettres | Google Gemini API, Java HttpClient, Jakarta JSON Processing |
| Frontend | React 19, Vite 8, JavaScript, HTML5, CSS3, Fetch API |
| Infrastructure | Docker, Docker Compose, Node.js 24 pour le build frontend, Nginx |
| Tests | JUnit Jupiter 5.13.4, Maven Surefire 3.5.4, Node.js `node:test` |
| Gestion de versions | Git, GitHub |

## 2. Installation et lancement

### Prérequis

- Git.
- Docker Engine et Docker Compose (commande `docker compose`).
- Une connexion Internet pour récupérer les images Docker et les dépendances lors de la construction.
- Une clé Google Gemini est facultative : le module possède une lettre modèle de secours.

Java, Maven et Node.js n'ont pas besoin d'être installés sur la machine hôte pour lancer la version Dockerisée. Ils sont nécessaires pour les commandes de développement et de tests locaux correspondantes.

### Récupérer la branche de développement

```bash
git clone -b feature/lettre-candidature --single-branch https://github.com/Hafsadm/SmartStage.git
cd SmartStage
```

Si le dépôt existe déjà localement, utiliser la copie existante et la branche appropriée.

### Préparer les variables d'environnement

Sous Linux ou Ubuntu WSL, à la racine du projet :

```bash
cp -n .env.example .env
```

Sous CMD Windows, si le fichier `.env` n'existe pas encore :

```cmd
if not exist .env copy .env.example .env
```

Ne pas écraser un fichier `.env` existant. Les valeurs par défaut sont prévues pour le développement local uniquement.

### Démarrer les trois services

Depuis la racine du projet, dans le terminal qui dispose de Docker :

```bash
docker compose up -d --build
docker compose ps
```

Le premier build télécharge notamment les images de Maven, WildFly, PostgreSQL, Node.js et Nginx ainsi que les dépendances du projet.

| Service | Conteneur | Port hôte | Rôle |
|---|---|---|---|
| `postgres` | `smartstage-db` | 5432 | Base de données PostgreSQL |
| `backend` | `smartstage-backend` | 8080 | API Jakarta EE sur WildFly |
| `frontend` | `smartstage-frontend` | 5173 | Application React compilée, servie par Nginx sur le port interne 80 |

Ouvrir l'application dans le navigateur : http://localhost:5173/

L'API est également accessible directement sur http://localhost:8080/api/ping.

Il n'est pas nécessaire de lancer `npm run dev` lorsque le frontend Docker est démarré.

Sous Windows, si Docker est installé dans Ubuntu WSL, exécuter les commandes Docker dans Ubuntu et garder cet environnement actif pendant les tests. Exemple de chemin pour une copie située dans le profil Windows : `/mnt/c/Users/AdMin/SmartStage` (à adapter).

### Vérifier le fonctionnement

Attendre que WildFly ait terminé le déploiement de `ROOT.war`, puis exécuter :

```bash
curl http://localhost:8080/api/ping
curl http://localhost:5173/api/ping
```

Les deux requêtes doivent retourner :

```json
{"api":"OK","database":"OK"}
```

Le premier test vérifie directement le backend et PostgreSQL. Le second vérifie également le passage par Nginx.

## 3. Architecture technique

```text
Navigateur (localhost:5173)
        |
        v
Nginx / React (frontend:80)
        |
        | /api/*
        v
WildFly / Jakarta EE (backend:8080)
        |
        +--> PostgreSQL (postgres:5432)
        |
        +--> Google Gemini API (facultatif, via Internet)
```

Nginx sert les fichiers React compilés et transmet les requêtes `/api/` au service `backend`. En développement, Vite assure le même rôle de proxy. React utilise donc des URL relatives, par exemple `/api/lettre/test`.

Le backend attend que PostgreSQL soit déclaré healthy avant de démarrer. Le frontend attend le démarrage du conteneur backend ; cela ne garantit pas que WildFly soit déjà prêt à répondre aux requêtes.

Le volume `pgdata` conserve les données PostgreSQL entre les arrêts et redémarrages ordinaires.

### Pourquoi ROOT.war ?

Le WAR est déployé à la racine de WildFly. L'URL de l'API est donc `/api/ping`, et non `/smartstage/api/ping`.

### Rôle des fichiers principaux

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | Orchestre PostgreSQL, WildFly et le frontend Nginx. |
| `.env.example` | Modèle des variables d'environnement à copier dans `.env`. |
| `.gitignore` | Exclut notamment `.env`, `target/`, `node_modules/` et `dist/`. |
| `backend/Dockerfile` | Compile le WAR avec Maven et le déploie dans WildFly. |
| `backend/docker/setup-datasource.cli` | Installe le driver PostgreSQL et crée la datasource SmartStageDS. |
| `backend/pom.xml` | Dépendances Jakarta EE, PostgreSQL, PDFBox, JWT, JUnit et plugins Maven. |
| `META-INF/persistence.xml` | Configure l'unité de persistance `smartstagePU` (JTA, `hbm2ddl.auto=update`). |
| `WEB-INF/beans.xml` | Active CDI. |
| `config/JaxRsApplication.java` | Active l'API REST sous `/api`. |
| `config/CorsFilter.java` | Configure les autorisations CORS de l'API. |
| `resource/PingResource.java` | Vérifie l'API et la connexion PostgreSQL. |
| `resource/LettreResource.java` | Expose l'endpoint provisoire de génération de lettre. |
| `service/LettreService.java` | Génère la lettre avec Gemini ou avec le modèle de secours. |
| `frontend/Dockerfile` | Build multi-stage : Node.js compile React, puis Nginx sert les fichiers. |
| `frontend/.dockerignore` | Exclut les dépendances, builds et fichiers d'environnement locaux du contexte Docker. |
| `frontend/nginx.conf` | Configure le serveur web et le reverse proxy vers WildFly. |
| `frontend/vite.config.js` | Configure le proxy `/api` en développement. |
| `frontend/src/utils/candidatureEmail.js` | Prépare les URL Gmail et mailto et gère le presse-papiers. |

### Modèle de données prévu

Les quatre entités JPA prévues dans le projet sont `Etudiant`, `ProfilVirtuel`, `OffreStage` et `Compatibilite`.

Le module Lettre et Candidature doit être raccordé à ces entités lorsqu'elles seront disponibles. Le fait que PostgreSQL et JPA démarrent correctement ne signifie pas que la persistance des candidatures est déjà implémentée.

## 4. Module Lettre et Candidature

### Fonctionnalités réalisées

- Génération d'une lettre modèle à partir des informations fournies.
- Génération avec Google Gemini et fallback automatique en cas d'échec.
- Interface React responsive de génération et modification de la lettre.
- Ouverture de Gmail avec destinataire et objet préremplis, et contenu pour les lettres courtes.
- Gestion des lettres longues par le presse-papiers et alternative `mailto:`.
- Navigation entre la page de lettre et la page d'historique.
- Interface d'historique préparée, non encore connectée aux candidatures réelles.
- Tests automatisés Java et JavaScript.
- Dockerisation du frontend et communication par reverse proxy.

### Configuration Gemini

Dans le fichier local `.env`, configurer si nécessaire :

```dotenv
GEMINI_API_KEY=
GEMINI_MODEL=gemini-3.5-flash-lite
```

Renseigner la clé uniquement dans `.env`. Elle peut être créée depuis Google AI Studio : https://aistudio.google.com/apikey

Le modèle indiqué est celui configuré et testé pendant le développement. Il est configurable via `GEMINI_MODEL` si nécessaire.

Après modification des variables, recréer le conteneur backend :

```bash
docker compose up -d --force-recreate backend
```

En l'absence de clé, ou en cas d'échec de Gemini, le système retourne automatiquement la lettre modèle. Une clé API n'est donc pas obligatoire pour la démonstration du fallback.

### Fonctionnement de LettreService

| Méthode | Responsabilité |
|---|---|
| `genererLettreModele()` | Construit une lettre à partir du nom, de la filière, des compétences, de l'intitulé du stage et de l'entreprise. |
| `genererLettreGemini()` | Construit le prompt et appelle Gemini avec Java HttpClient ; vérifie le statut HTTP et le contenu de la réponse. |
| `genererLettre()` | Essaie Gemini, puis retourne la lettre modèle si une exception est rencontrée. |

La clé est lue côté serveur à partir des variables d'environnement. Les appels Gemini ne sont pas effectués depuis le navigateur.

### Endpoint de démonstration

```bash
curl -i -X POST http://localhost:5173/api/lettre/test
```

L'appel direct au backend est aussi possible :

```bash
curl -i -X POST http://localhost:8080/api/lettre/test
```

Résultat attendu : `HTTP 200` et une réponse JSON de la forme :

```json
{"lettre":"Objet : Candidature pour un stage..."}
```

Cet endpoint est provisoire. Il utilise un étudiant et une offre de démonstration. Il n'est pas encore sécurisé par JWT et ne doit pas être exposé publiquement dans cet état. Il devra être remplacé ou sécurisé lors de l'intégration du profil réel de l'étudiant connecté.

### Utilisation de l'interface

1. Ouvrir http://localhost:5173/.
2. Consulter l'offre de stage de démonstration.
3. Cliquer sur « Générer ma lettre ».
4. Relire et modifier la lettre si nécessaire.
5. Saisir l'adresse email du recruteur.
6. Cliquer sur « Postuler avec Gmail », « Copier la lettre » ou « Autre messagerie ».
7. Vérifier le message dans la messagerie avant de l'envoyer.

Pour une lettre courte, SmartStage prépare une URL contenant le destinataire, l'objet et le corps du message. Pour une lettre longue, il tente de copier le corps dans le presse-papiers et ouvre la messagerie avec le destinataire et l'objet ; l'utilisateur peut ensuite coller la lettre avec `Ctrl + V`. Si la copie automatique échoue, il peut la copier manuellement.

Le seuil de 1 800 caractères d'URL est une précaution choisie par le projet, pas une limite officielle de Gmail.

L'ouverture de Gmail ou d'une autre messagerie ne confirme pas l'envoi effectif du message. L'enregistrement du statut et de la date de candidature n'est pas encore implémenté.

La page Historique affiche actuellement « Historique indisponible » en l'absence de données. Ce comportement correspond à l'état provisoire du module.

## 5. Développement local hors conteneur frontend

Arrêter le frontend Docker avant de démarrer Vite sur le même port. Le backend et PostgreSQL doivent rester disponibles.

```bash
docker compose stop frontend
docker compose up -d postgres backend
```

Dans un terminal disposant de Node.js et npm, depuis la racine du projet :

```bash
cd frontend
npm ci
npm run dev
```

Vite écoute sur `http://localhost:5173` et transmet les requêtes `/api` vers `http://localhost:8080`.

Pour compiler le frontend localement, depuis `frontend` :

```bash
npm run build
```

Les fichiers générés se trouvent dans `frontend/dist`, ignoré par Git.

Pour revenir au frontend Docker, arrêter Vite avec `Ctrl + C`, retourner à la racine du projet puis exécuter `docker compose up -d --build frontend` dans le terminal Docker.

## 6. Tests automatisés

### Backend — JUnit 5

Depuis la racine du projet, avec Maven et un JDK compatible :

```bash
mvn -f backend/pom.xml test
```

La classe `LettreServiceTest` contient quatre tests :

| Test | Vérification |
|---|---|
| `testLettreNonVide()` | La lettre modèle n'est ni nulle ni vide. |
| `testPersonnalisationLettre()` | La lettre contient les cinq informations fournies. |
| `testFallbackGemini()` | Une IOException simulée déclenche exactement la lettre modèle. |
| `testGeminiReussi()` | Une réponse Gemini simulée est retournée directement. |

Résultat observé le 14 décembre 2026, sous Windows avec JDK 21 et compilation cible Java 17 :

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Le message `Gemini indisponible : IOException - Panne Gemini simulee` est normal pendant le test du fallback.

Les tests simulent Gemini par redéfinition de méthode. Ils n'effectuent pas de véritable appel à Gemini et ne nécessitent ni clé API, ni WildFly, ni base PostgreSQL.

### Frontend — Node.js

Depuis la racine du projet :

```bash
cd frontend
npm ci
npm test
```

Les quatre tests de `candidatureEmail.test.js` couvrent la préparation des lettres courtes, l'extraction de l'objet, le traitement des lettres longues et l'encodage des caractères spéciaux.

Le résultat attendu est quatre tests réussis et aucun échec. Les tests frontend ont été signalés réussis pendant le développement ; conserver ou reproduire la sortie de `npm test` pour la validation finale.

Les tests unitaires ne remplacent pas la vérification manuelle de l'ouverture effective d'une messagerie, ni les futurs tests d'intégration des candidatures.

## 7. Test Docker depuis une installation propre

Le 14 décembre 2026, un test a été réalisé à partir d'un nouveau clone GitHub de la branche `feature/lettre-candidature`, avec un volume PostgreSQL séparé et sans clé Gemini.

Pour reproduire ce test, arrêter d'abord le projet original depuis son dossier avec `docker compose down` (sans `-v`). Les noms fixes des conteneurs et les ports publiés empêchent de lancer simultanément les deux installations sans modification de configuration.

Depuis un dossier parent, dans un terminal Git :

```bash
git clone -b feature/lettre-candidature --single-branch https://github.com/Hafsadm/SmartStage.git SmartStage-test-propre
cd SmartStage-test-propre
```

Depuis le dossier de test, dans Ubuntu ou un terminal Linux :

```bash
cp -n .env.example .env
unset GEMINI_API_KEY GEMINI_MODEL
```

Vérifier que `GEMINI_API_KEY` est vide dans le `.env` de test, puis :

```bash
docker compose -p smartstage-test-propre build --no-cache
docker compose -p smartstage-test-propre up -d
docker compose -p smartstage-test-propre ps
```

Lorsque WildFly est prêt :

```bash
curl http://localhost:8080/api/ping
curl http://localhost:5173/api/ping
docker compose -p smartstage-test-propre exec backend sh -c 'if [ -z "$GEMINI_API_KEY" ]; then echo "Cle Gemini absente"; else echo "Cle Gemini presente"; fi'
curl -i -X POST http://localhost:5173/api/lettre/test
docker compose -p smartstage-test-propre logs --tail=30 backend
```

### Résultats observés

| Vérification | Résultat |
|---|---|
| Construction des images sans cache | Réussie pour le backend et le frontend |
| Création d'un volume PostgreSQL distinct | `smartstage-test-propre_pgdata` créé |
| Démarrage de PostgreSQL | Healthy |
| Démarrage de WildFly et Nginx | Réussi |
| Ping direct du backend | API OK, database OK |
| Ping via Nginx | API OK, database OK |
| Absence de clé Gemini | Confirmée sans révéler de secret |
| Génération sans clé Gemini | HTTP 200, lettre modèle retournée |
| Logs WildFly | `ROOT.war` déployé ; `IllegalStateException` Gemini attendue |

Le test a été effectué sur la même machine physique dans une copie indépendante. Le parcours graphique complet de ce nouveau clone et le test sur une autre machine restent à valider. Les endpoints de candidature réelle ne sont pas encore disponibles.

### Restaurer le projet original

Depuis le dossier du clone de test :

```bash
docker compose -p smartstage-test-propre down
```

Revenir dans le dossier SmartStage original puis :

```bash
docker compose up -d --build
docker compose ps
curl http://localhost:5173/api/ping
```

Le redémarrage du projet original a également été validé le 14 décembre 2026 : trois services démarrés et ping via Nginx retournant API OK et database OK.

## 8. Sécurité et limites actuelles

- Ne jamais commiter le fichier `.env` ni une clé Gemini réelle. `.env.example` doit contenir une clé vide.
- La clé Gemini est utilisée uniquement côté backend ; les messages d'erreur ne doivent pas exposer les secrets.
- Révoquer et remplacer toute clé qui aurait été exposée.
- Les mots de passe et le secret JWT par défaut sont réservés au développement ; les remplacer avant toute mise en production.
- Le filtre CORS et les ports publiés actuels correspondent à une configuration de développement local, pas à une configuration de production.
- L'endpoint `/api/lettre/test` reste un endpoint de démonstration non authentifié. Il devra être sécurisé ou supprimé avant livraison finale.
- Lors de l'intégration des profils réels, limiter les données personnelles envoyées à Gemini aux informations nécessaires à la rédaction de la lettre et informer l'utilisateur de cet usage.
- Relire les lettres générées : la génération automatique peut produire des formulations inexactes malgré les instructions du prompt.

## 9. Dépannage

Afficher l'état des services et les logs depuis la racine du projet :

```bash
docker compose ps
docker compose logs --tail=50 backend
docker compose logs --tail=50 postgres
docker compose logs --tail=50 frontend
```

- Si le backend ne répond pas immédiatement, vérifier la fin du déploiement de `ROOT.war` dans les logs.
- Si le port 5173 est occupé, arrêter Vite avant de lancer le frontend Docker.
- Si les ports 5432, 8080 ou 5173 sont déjà utilisés, libérer le port ou adapter le port hôte (côté gauche du mapping) dans `docker-compose.yml`. Adapter également les URL de test et le proxy Vite si nécessaire.
- Si Docker n'est pas reconnu sous Windows alors qu'il est installé dans Ubuntu WSL, lancer `wsl -d Ubuntu` puis se placer dans le dossier du projet.
- Si Gemini échoue, vérifier la configuration locale et recréer le conteneur backend. La lettre modèle reste disponible.

Pour arrêter sans supprimer les données :

```bash
docker compose down
```

Pour repartir complètement de zéro, uniquement si la suppression des données est souhaitée :

```bash
docker compose down -v
```

**Attention : `-v` supprime les volumes du projet, notamment les données PostgreSQL. Ne pas utiliser cette option pour un simple redémarrage.**

## 10. Structure du projet

Principaux fichiers et dossiers du module :

```text
SmartStage/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   ├── docker/
│   │   └── setup-datasource.cli
│   └── src/
│       ├── main/
│       │   ├── java/ma/ensiasd/smartstage/
│       │   │   ├── config/
│       │   │   ├── resource/
│       │   │   │   ├── PingResource.java
│       │   │   │   └── LettreResource.java
│       │   │   └── service/
│       │   │       └── LettreService.java
│       │   ├── resources/META-INF/persistence.xml
│       │   └── webapp/WEB-INF/beans.xml
│       └── test/java/ma/ensiasd/smartstage/service/
│           └── LettreServiceTest.java
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── vite.config.js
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
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

## 11. Intégration restante

| Tâche | État |
|---|---|
| Récupération du profil étudiant et des données réelles des offres | En attente des entités des autres modules |
| Authentification JWT et sécurisation de la génération | À intégrer |
| Endpoint `POST /postuler` (sous l'API) | À implémenter selon le contrat définitif |
| Enregistrement du statut et de la date de candidature | À implémenter |
| Historique réel depuis PostgreSQL | Interface créée, données à connecter |
| Tests d'intégration des candidatures et des droits d'accès | À réaliser |
| Test complet sur une autre machine | À réaliser |
| Démonstration intégrée et fusion dans `main` | À finaliser après validation |

L'intégration définitive dépend des entités `Etudiant`, `ProfilVirtuel`, `OffreStage` et `Compatibilite`. Ne pas considérer les candidatures comme enregistrées ni l'historique comme fonctionnel tant que cette intégration n'est pas terminée.

## 12. Scénario de démonstration provisoire

1. Démarrer les trois conteneurs avec Docker Compose et vérifier leur état.
2. Présenter le ping direct du backend puis le ping via Nginx.
3. Ouvrir la page Lettre et générer une lettre pour l'offre de démonstration.
4. Montrer la modification du texte et la préparation d'un email Gmail avec une adresse de test, sans envoyer de message réel.
5. Montrer le presse-papiers, la gestion des lettres longues et l'alternative mailto.
6. Expliquer le fallback automatique et présenter le résultat HTTP 200 obtenu sans clé Gemini lors du test du clone propre.
7. Présenter les tests JUnit et JavaScript.
8. Montrer la page Historique et expliquer que sa connexion aux candidatures réelles reste à intégrer.

Ce scénario couvre le module actuellement disponible. Il devra être complété par le parcours d'un étudiant authentifié, la confirmation de candidature, l'enregistrement du statut et de la date et l'historique réel après l'intégration des modules.

## 13. Branche de développement

Le travail du module Lettre et Candidature est publié sur :

```text
feature/lettre-candidature
```

Dépôt : https://github.com/Hafsadm/SmartStage

La branche personnelle ne doit être fusionnée dans `main` qu'après intégration des dépendances, revue et validation des tests finaux.
