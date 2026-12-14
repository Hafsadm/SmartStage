# SmartStage

Application web d'aide à la recherche de stages, au matching multicritère des compétences et à la préparation des candidatures.

La branche `main` intègre l'ensemble des modules du projet :
- **Compte, CV & Profil virtuel** : inscription/connexion JWT, dépôt de CV PDF (PDFBox) avec extraction regex et `SkillsDictionary`, profil modifiable.
- **Offres & Matching intelligent** : scraper Jsoup multi-sources avec extraction email, dédoublonnage `urlUnique`, timer planifié, jeu de secours de 40 offres, moteur `MatchingService` pondéré et tableau de bord classé.
- **Lettre & Candidature** : génération par Google Gemini API avec fallback automatique, préparation Gmail / `mailto:` / presse-papiers, confirmation `POST /api/postuler` et historique.

## 1. Technologies utilisées

| Couche | Technologies |
|---|---|
| Backend | Java 17, Jakarta EE 10, JAX-RS, CDI, JPA, Maven, WildFly 31 |
| Base de données | PostgreSQL 16, Hibernate ORM |
| Authentification | JWT (JJWT), PBKDF2-HMAC-SHA256 |
| Génération de lettres | Google Gemini API, Java HttpClient, Jakarta JSON Processing |
| Frontend | React 19, Vite 8, JavaScript, HTML5, CSS3, Fetch API |
| Infrastructure | Docker, Docker Compose, Node.js 24 pour le build frontend, Nginx |
| Tests | JUnit Jupiter 5.13.4, Maven Surefire 3.5.4, Node.js `node:test` |
| Gestion de versions | Git, GitHub |

## 2. Installation et lancement

### Prérequis

- Git, Docker Engine et Docker Compose (`docker compose`).
- Une connexion Internet pour télécharger les images et les dépendances au premier build.
- Une clé Gemini est facultative : une lettre modèle est disponible sans IA.

Java, Maven et Node.js ne sont pas nécessaires sur la machine hôte pour la version Dockerisée. Ils sont nécessaires pour les tests et le développement local correspondants.

### Récupérer le projet

```bash
git clone -b feature/lettre-candidature --single-branch https://github.com/Hafsadm/SmartStage.git
cd SmartStage
```

Si le dépôt existe déjà, utiliser la copie existante et la branche appropriée. Après intégration et validation collective, utiliser `main`.

### Préparer les variables d'environnement

Sous Linux ou Ubuntu WSL, à la racine du projet :

```bash
cp -n .env.example .env
```

Sous CMD Windows, si le fichier n'existe pas encore :

```cmd
if not exist .env copy .env.example .env
```

Ne pas écraser un `.env` existant. Pour une nouvelle installation, générer un secret JWT aléatoire dans un terminal Linux :

```bash
openssl rand -hex 32
```

Copier le résultat dans `JWT_SECRET` du fichier `.env` local. Ne pas partager ce résultat. Une clé existante ne doit pas être remplacée lors d'un simple redémarrage ; sa rotation invalide les JWT déjà émis.

| Variable | Description |
|---|---|
| `DB_NAME` | Nom de la base, `smartstage` en développement |
| `DB_USER` | Utilisateur PostgreSQL local |
| `DB_PASSWORD` | Mot de passe PostgreSQL local |
| `JWT_SECRET` | Secret obligatoire, aléatoire, au moins 32 octets ; utiliser la génération ci-dessus |
| `GEMINI_API_KEY` | Clé Gemini facultative ; vide pour utiliser le fallback |
| `GEMINI_MODEL` | Modèle configurable, `gemini-3.5-flash-lite` testé pendant le développement |

Les valeurs PostgreSQL d'exemple ne sont destinées qu'à un environnement de développement. La modification des identifiants dans `.env` ne change pas automatiquement les identifiants d'une base déjà initialisée.

Vérifier la configuration sans afficher les secrets :

```bash
docker compose config --quiet
```

### Démarrer les trois services

```bash
docker compose up -d --build
docker compose ps
```

| Service | Conteneur | Port hôte | Rôle |
|---|---|---|---|
| `postgres` | `smartstage-db` | 5432 | Base PostgreSQL |
| `backend` | `smartstage-backend` | 8080 | API Jakarta EE sur WildFly |
| `frontend` | `smartstage-frontend` | 5173 | React compilé, servi par Nginx sur le port interne 80 |

Ouvrir http://localhost:5173/. L'API est également disponible directement sur http://localhost:8080/api/ping.

Il n'est pas nécessaire de lancer `npm run dev` lorsque le frontend Docker est démarré. Sous Windows, si Docker est installé dans Ubuntu WSL, exécuter les commandes Docker dans Ubuntu et garder cet environnement actif. Adapter le chemin Windows monté sous `/mnt/c/` à sa propre installation.

### Vérifier le fonctionnement

Attendre le déploiement de `ROOT.war` avant d'exécuter :

```bash
curl http://localhost:8080/api/ping
curl http://localhost:5173/api/ping
```

Les deux réponses attendues sont :

```json
{"api":"OK","database":"OK"}
```

## 3. Architecture technique

```text
Navigateur (localhost:5173)
        |
        v
Nginx / React (frontend:80)
        | /api/*
        v
WildFly / Jakarta EE (backend:8080)
        |
        +--> AuthService / JwtAuthFilter
        +--> LettreService --> Google Gemini API (facultatif)
        +--> CandidatureService / JPA / Hibernate
                         |
                         v
                  PostgreSQL (postgres:5432)
```

Nginx sert les fichiers React et transmet `/api/` à WildFly. En développement, Vite assure le même rôle de proxy. Le frontend utilise des URL relatives, par exemple `/api/lettre/1`.

PostgreSQL doit être déclaré healthy avant le démarrage du backend. Le frontend attend le démarrage du conteneur backend, mais WildFly peut encore être en cours d'initialisation. Le volume `pgdata` conserve les données entre les arrêts ordinaires.

Le WAR est déployé sous le nom `ROOT.war` : l'API est accessible à `/api`, et non à `/smartstage/api`.

### Principaux composants

| Fichier ou classe | Responsabilité |
|---|---|
| `docker-compose.yml` | Orchestre les trois services et exige un secret JWT |
| `.env.example`, `.gitignore` | Modèle de configuration et exclusion des secrets locaux |
| `backend/Dockerfile` | Construction Maven du WAR et déploiement WildFly |
| `backend/docker/setup-datasource.cli` | Driver PostgreSQL et datasource `SmartStageDS` |
| `backend/pom.xml` | Dépendances Jakarta EE, PostgreSQL, PDFBox, JWT, JUnit et plugins |
| `META-INF/persistence.xml` | Unité `smartstagePU`, JTA, `hbm2ddl.auto=update` |
| `WEB-INF/beans.xml` | Activation CDI |
| `config/JaxRsApplication.java` | Racine REST `/api` |
| `config/CorsFilter.java` | Autorisations CORS de développement |
| `resource/PingResource.java` | Vérification API et base de données |
| `service/AuthService.java` | Inscription, connexion, hachage des mots de passe et validation JWT |
| `config/JwtRequired.java`, `config/JwtAuthFilter.java` | Protection des ressources REST concernées |
| `resource/LettreResource.java` | Récupération des données de l'étudiant et de l'offre, génération sécurisée |
| `service/LettreService.java` | Gemini, lettre modèle et fallback |
| `resource/CandidatureResource.java` | Endpoint de confirmation de candidature |
| `service/CandidatureService.java` | Enregistrement transactionnel et récupération de l'historique |
| `resource/HistoriqueResource.java` | Historique de l'étudiant connecté |
| `frontend/Dockerfile`, `frontend/.dockerignore` | Build Node.js et service Nginx ; exclusion des fichiers inutiles |
| `frontend/nginx.conf`, `frontend/vite.config.js` | Reverse proxy Docker et proxy de développement |
| `frontend/src/App.jsx` | Session frontend et navigation |
| `frontend/src/pages/ConnexionPage.jsx` | Connexion étudiante provisoire pour le module autonome |
| `frontend/src/pages/LettrePage.jsx` | Génération, édition et confirmation de candidature |
| `frontend/src/pages/HistoriquePage.jsx` | Historique alimenté par l'API |
| `frontend/src/utils/candidatureApi.js` | Appels REST authentifiés |
| `frontend/src/utils/candidatureEmail.js` | Préparation Gmail, mailto et presse-papiers |

### Modèle de données

- `Etudiant` : identité, email, mot de passe haché et date d'inscription.
- `ProfilVirtuel` : profil d'un étudiant, filière, compétences, données extraites du CV.
- `OffreStage` : intitulé, entreprise, description, URL unique et email de contact.
- `Compatibilite` : association unique entre un étudiant et une offre, scores, compétences manquantes, lettre, statut et date de postulation.

```text
Etudiant 1 ---- 0..1 ProfilVirtuel
Etudiant 1 ---- 0..* Compatibilite 0..* ---- 1 OffreStage
```

La génération exige une compatibilité associant l'étudiant connecté à l'offre et un profil suffisamment renseigné. La confirmation de candidature met à jour la ligne `Compatibilite` existante ; elle ne crée pas une seconde ligne pour la même association et ne modifie pas les scores du matching.

## 4. Authentification et API REST

L'inscription et la connexion utilisent le module d'authentification intégré depuis `main`. Les mots de passe sont hachés avec PBKDF2-HMAC-SHA256. Après connexion, un JWT d'une durée de validité de 24 heures est retourné.

Les ressources protégées exigent l'en-tête `Authorization: Bearer <token>`. Le filtre vérifie la signature, l'expiration, le rôle et l'identifiant de l'étudiant. L'identité utilisée par les services vient du token validé, et non d'un identifiant étudiant fourni par le navigateur.

| Méthode et endpoint | JWT requis | Rôle |
|---|---|---|
| `GET /api/ping` | Non | État de l'API et de la base |
| `POST /api/auth/register` | Non | Inscription (`nom`, `prenom`, `email`, `motDePasse`) |
| `POST /api/auth/login` | Non | Connexion (`email`, `motDePasse`) |
| `GET /api/profil` | Oui | Récupération du profil virtuel étudiant |
| `PUT /api/profil` | Oui | Mise à jour manuelle du profil et des compétences |
| `POST /api/profil/cv` | Oui | Dépôt d'un CV PDF (< 5 Mo) et extraction PDFBox |
| `GET /api/offres` | Oui | Offres classées par compatibilité (filtres `minScore`, `tri`, `statut`, `ville`, `q`) |
| `GET /api/offres/{id}` | Oui | Détail d'une offre et score par critère |
| `POST /api/offres/refresh` | Oui | Rafraîchissement manuel du scraping (avec secours JSON) |
| `GET /api/offres/skills` | Oui | Référentiel `SkillsDictionary` (compétences, catégories, poids) |
| `POST /api/lettre/{offreId}` | Oui | Génération de lettre pour une offre associée |
| `POST /api/postuler` | Oui | Confirmation (`offreId`, `lettre`) |
| `GET /api/historique` | Oui | Historique des candidatures de l'étudiant connecté |

L'ancien endpoint `/api/lettre/test` a été remplacé par l'endpoint authentifié de génération.

| Code HTTP | Cas principal |
|---|---|
| 200 | Connexion ou opération réussie |
| 201 | Inscription réussie |
| 400 | Données de candidature invalides |
| 401 | JWT absent, invalide ou expiré sur une ressource protégée |
| 404 | Compatibilité étudiant-offre introuvable |
| 409 | Profil insuffisamment renseigné pour générer la lettre |

Les exemples d'appels authentifiés se trouvent dans le scénario de démonstration, section 11.

## 5. Module Lettre et Candidature

### Configuration Gemini

Dans `.env`, renseigner si nécessaire `GEMINI_API_KEY` et `GEMINI_MODEL`. La clé peut être obtenue depuis Google AI Studio : https://aistudio.google.com/apikey. Le modèle `gemini-3.5-flash-lite` a été utilisé avec succès lors des tests de développement ; sa disponibilité dépend du service Google et de la configuration du compte.

Après modification de ces variables, recréer le backend :

```bash
docker compose up -d --force-recreate --no-deps backend
```

| Méthode de LettreService | Responsabilité |
|---|---|
| `genererLettreModele()` | Produit une lettre à partir du nom, de la filière, des compétences, de l'intitulé et de l'entreprise |
| `genererLettreGemini()` | Construit le prompt et appelle Gemini avec HttpClient ; contrôle la réponse |
| `genererLettre()` | Essaie Gemini puis retourne la lettre modèle en cas d'échec |

La clé n'est jamais nécessaire dans React. Le backend envoie à Gemini les informations utiles à la lettre, notamment le nom, la filière et les compétences, ainsi que l'intitulé et l'entreprise. Il n'envoie pas le mot de passe ni le CV brut. L'interface informe l'étudiant de cet usage. Relire la lettre avant utilisation : un texte généré peut comporter des affirmations inexactes.

### Parcours utilisateur

1. Ouvrir http://localhost:5173/ et se connecter.
2. Saisir l'identifiant d'une offre associée au profil (sélection manuelle provisoire, en attendant le dashboard intégré).
3. Générer la lettre ; vérifier et modifier le texte si nécessaire.
4. Vérifier l'adresse email du recruteur récupérée depuis l'offre ; choisir Gmail, la copie ou une autre messagerie.
5. Relire le brouillon dans la messagerie et l'envoyer si souhaité.
6. Revenir dans SmartStage et confirmer explicitement l'envoi de la candidature.
7. Consulter la page Historique.

Pour une lettre courte, le destinataire, l'objet et le corps sont encodés dans l'URL Gmail ou mailto. Pour une lettre longue, SmartStage tente de copier le corps dans le presse-papiers et ouvre la messagerie avec le destinataire et l'objet. Coller ensuite le texte avec `Ctrl + V`. Si la copie automatique échoue, copier le texte manuellement. Le seuil de 1 800 caractères d'URL est une précaution du projet, pas une limite officielle de Gmail.

SmartStage ne transmet pas directement d'email et ne peut pas vérifier que Gmail a effectivement envoyé le message. L'enregistrement repose sur la confirmation explicite de l'étudiant. La lettre sauvegardée correspond au texte préparé dans SmartStage ; des modifications effectuées ensuite dans Gmail ne sont pas synchronisées.

Lors de la première confirmation, le service enregistre `POSTULE`, `datePostulation` et `lettreMotivation`. Une nouvelle confirmation pour la même association conserve la lettre et la date initiales. Le traitement est transactionnel et utilise un verrou pessimiste sur la compatibilité.

L'historique retourne uniquement les candidatures de l'étudiant connecté, triées par date décroissante. L'API a été validée avec une candidature enregistrée et avec un historique vide. L'affichage graphique final doit encore être confirmé visuellement.

## 6. Développement local hors conteneur frontend

Arrêter le frontend Docker avant de lancer Vite sur le même port. Conserver le backend et PostgreSQL :

```bash
docker compose stop frontend
docker compose up -d postgres backend
```

Dans un terminal disposant de Node.js et npm :

```bash
cd frontend
npm ci
npm run dev
```

Vite écoute sur `http://localhost:5173` et transmet `/api` vers `http://localhost:8080`.

Pour compiler localement :

```bash
npm run build
```

Les fichiers générés se trouvent dans `frontend/dist`, ignoré par Git. Pour revenir à Docker, arrêter Vite avec `Ctrl + C`, retourner à la racine et exécuter `docker compose up -d --build frontend`.

## 7. Tests et résultats

### Tests automatisés

Depuis la racine du projet, avec Maven et un JDK compatible :

```bash
mvn -f backend/pom.xml clean test
```

| Test JUnit dans `LettreServiceTest` | Vérification |
|---|---|
| `testLettreNonVide()` | Lettre modèle non vide |
| `testPersonnalisationLettre()` | Présence des cinq informations fournies |
| `testFallbackGemini()` | IOException simulée : retour du modèle |
| `testGeminiReussi()` | Retour de la réponse Gemini simulée |

Ces tests ne nécessitent pas de clé Gemini ni de serveur WildFly. Le message `Panne Gemini simulee` est attendu.

Frontend :

```bash
cd frontend
npm ci
npm test
npm run build
```

Les tests de `candidatureEmail.test.js` couvrent la lettre courte, l'extraction de l'objet, la lettre longue et l'encodage des caractères spéciaux.

Résultats observés le 14 décembre 2026 :

| Vérification | Résultat |
|---|---|
| Maven / JUnit, compilation cible Java 17 | 4 tests réussis, 0 échec, 0 erreur ; BUILD SUCCESS |
| Node.js `node:test` | 4 tests réussis, 0 échec |
| Vite 8.4.2 | Build de production réussi |
| Docker Compose | Configuration valide, trois services démarrés lors du test intégré |

### Tests manuels d'intégration

Tests réalisés le 14 décembre 2026 avec des comptes et une offre fictifs dans PostgreSQL :

| Scénario | Résultat observé |
|---|---|
| Ping backend direct et via Nginx | HTTP 200, API et base OK |
| Inscription d'un étudiant | HTTP 201 |
| Connexion et génération authentifiée | Lettre personnalisée obtenue |
| Gemini avec clé active | Lettre générée distincte du modèle de secours |
| Gemini sans clé | Lettre modèle retournée ; exception interceptée dans les logs |
| Gmail, lettre longue | Destinataire et objet préremplis ; collage du corps confirmé |
| Confirmation simulée, sans envoi d'email | Statut `POSTULE`, date et lettre de 1 331 caractères enregistrés |
| Nouvelle confirmation | Date initiale et lettre conservées |
| Historique authentifié | HTTP 200, candidature retournée |
| Historique avec faux JWT | HTTP 401 |
| Candidature sans JWT | HTTP 401 |
| JWT à signature modifiée | HTTP 401 |
| JWT expiré correctement signé | HTTP 401 |
| JWT original | HTTP 200 |
| Offre inexistante | HTTP 404 |
| Identifiants de candidature invalides | HTTP 400 |
| Historique d'un autre étudiant | HTTP 200, liste vide |
| Génération sans compatibilité de cet étudiant | HTTP 404 |
| Confirmation sans compatibilité de cet étudiant | HTTP 404 |

Les tests manuels ne constituent pas un audit exhaustif de sécurité. Aucun email réel n'a été envoyé pendant la démonstration. Les tests unitaires Gmail ne prouvent pas à eux seuls le comportement de tous les clients mailto.

### Reproduire le fallback dans Docker

Depuis la racine, dans Ubuntu ou Linux :

```bash
GEMINI_API_KEY="" docker compose up -d --force-recreate --no-deps backend
```

Vérifier que la clé est vide sans l'afficher :

```bash
docker compose exec -T backend sh -c 'if [ -z "$GEMINI_API_KEY" ]; then echo "Gemini DESACTIVE"; else echo "Gemini ACTIF"; fi'
```

Attendre le ping HTTP 200, puis générer une lettre depuis un compte et une offre de démonstration (section 11). Les logs peuvent contenir `Erreur Gemini : IllegalStateException` ; dans ce test, cette exception est attendue et interceptée.

Restaurer la configuration locale normale :

```bash
docker compose up -d --force-recreate --no-deps backend
```

## 8. Test Docker depuis une installation propre

Un premier test a été réalisé le 14 décembre 2026 dans un clone indépendant de la branche, sur la même machine physique, avec un volume PostgreSQL séparé et sans clé Gemini. La construction sans cache, les trois services, les deux pings et le fallback de l'ancien module provisoire ont fonctionné.

Ce premier test ne valide pas à lui seul la version actuelle intégrant l'authentification et la persistance. Le test final doit être reproduit après publication des derniers commits. Un test sur une autre machine physique reste à réaliser.

Pour reproduire : arrêter le projet original depuis son dossier, sans supprimer les données :

```bash
docker compose down
```

Les noms fixes des conteneurs et les ports empêchent le lancement simultané des deux copies avec la configuration actuelle.

Depuis un dossier parent, créer un nouveau clone dans un dossier non existant :

```bash
git clone -b feature/lettre-candidature --single-branch https://github.com/Hafsadm/SmartStage.git SmartStage-validation-finale
cd SmartStage-validation-finale
```

Dans Ubuntu ou Linux, copier `.env.example` vers `.env`, générer un nouveau secret JWT comme en section 2, et laisser la clé Gemini vide. Ne pas réutiliser le `.env` du projet original. Éviter les variables héritées du terminal :

```bash
unset JWT_SECRET GEMINI_API_KEY GEMINI_MODEL
```

Puis :

```bash
docker compose -p smartstage-validation-finale config --quiet
docker compose -p smartstage-validation-finale build --no-cache
docker compose -p smartstage-validation-finale up -d
docker compose -p smartstage-validation-finale ps
```

Une fois WildFly prêt, vérifier les deux pings, le rejet HTTP 401 d'un historique sans JWT et reproduire le scénario de démonstration de la section 11. Le nouveau nom de projet permet d'utiliser un volume distinct de celui de la copie originale. Vérifier que le nom de projet et le dossier n'ont pas été utilisés pour une validation précédente si l'objectif est une base vierge.

Arrêter la copie de validation :

```bash
docker compose -p smartstage-validation-finale down
```

Revenir dans le dossier original et relancer :

```bash
docker compose up -d --build
docker compose ps
```

Ne pas utiliser `down -v` pour un simple arrêt : cette option supprime les volumes PostgreSQL.

## 9. Sécurité et limites

- Ne jamais commiter `.env`, une clé Gemini réelle ou un secret JWT réel. Le modèle `.env.example` contient des champs vides pour ces secrets.
- Docker Compose exige `JWT_SECRET` ; le backend rejette une clé absente, trop courte ou égale à l'ancien secret de développement connu.
- Révoquer et remplacer toute clé exposée. Vérifier la rotation effective avant livraison.
- Ne pas partager les tokens JWT, ni afficher `docker compose config` sans filtrage lorsqu'il contient des secrets. Utiliser `config --quiet` pour valider.
- La configuration CORS, les ports publiés, HTTP sans TLS et les valeurs PostgreSQL locales ne sont pas adaptés à une exposition publique. Une mise en production nécessiterait notamment HTTPS, des secrets dédiés et des restrictions réseau et CORS.
- La session frontend actuelle est conservée en mémoire. La déconnexion supprime le token côté interface ; elle ne constitue pas une révocation serveur immédiate du JWT.
- Les informations envoyées à Gemini doivent être limitées aux données utiles et relues par l'utilisateur.
- L'ouverture de Gmail ne prouve pas l'envoi de l'email. La confirmation est déclarative.
- Le dashboard de matching et l'authentification frontend définitive doivent être intégrés avec les modules des collègues, en veillant à préserver le statut, la date et la lettre lors des recalculs du matching.

## 10. Dépannage

```bash
docker compose ps
docker compose logs --tail=50 backend
docker compose logs --tail=50 postgres
docker compose logs --tail=50 frontend
```

- Backend non disponible : vérifier le déploiement de `ROOT.war`. Un conteneur démarré ne signifie pas que l'API est déjà prête.
- Port 5173 occupé : arrêter Vite avant de démarrer Nginx. Si les ports 5432, 8080 ou 5173 sont occupés, libérer les ports ou adapter la configuration et les URL correspondantes.
- Docker non reconnu dans CMD : utiliser Ubuntu WSL si Docker y est installé.
- HTTP 401 : se reconnecter, vérifier le secret JWT et l'en-tête Bearer.
- HTTP 404 pour une lettre : vérifier l'existence de la compatibilité entre l'étudiant et l'offre.
- HTTP 409 pour une lettre : renseigner la filière et les compétences du profil.
- Gmail vide : vérifier si la lettre est longue et utiliser le presse-papiers ou copier manuellement.
- Gemini indisponible : vérifier la clé et le modèle, puis recréer le backend. Le fallback reste utilisable.

Pour arrêter le projet en conservant les données :

```bash
docker compose down
```

## 11. Scénario de démonstration reproductible

Ce scénario est destiné uniquement à une base locale de démonstration. Toutes les identités et offres ci-dessous sont fictives. Ne pas envoyer de mail réel. Le chargement SQL temporaire permet de tester le module indépendamment du dashboard et du matching des collègues.

### 11.1 Créer un compte étudiant via l'API

Dans Ubuntu WSL, depuis la racine du projet démarré :

```bash
curl -i -X POST http://localhost:5173/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"nom":"Demo","prenom":"Ayman","email":"demo@smartstage.example","motDePasse":"SmartStage2026!"}'
```

Attendre HTTP 201 lors de la première inscription. Si le compte existe déjà dans une base de test, utiliser la connexion sans recréer le compte. Le mot de passe est réservé à cette démonstration.

### 11.2 Insérer le profil et l'offre de test

```bash
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Dans PostgreSQL, exécuter :

```sql
BEGIN;

INSERT INTO profil_virtuel (
    etudiant_id, texte_brut_cv, email_extrait, niveau_etudes,
    filiere, competences, date_mise_a_jour
)
SELECT id, 'Etudiant en ingenierie logicielle', email, 'Bac+3',
       'Ingenierie Logicielle', 'Java, SQL, Git, Docker', CURRENT_TIMESTAMP
FROM etudiant
WHERE email = 'demo@smartstage.example'
ON CONFLICT (etudiant_id) DO NOTHING;

INSERT INTO offre_stage (
    titre, entreprise, ville, description, url_unique,
    email_contact, source, date_publication
)
VALUES (
    'Developpeur Backend Java', 'Entreprise Demo', 'Agadir',
    'Stage en developpement Java, SQL et Jakarta EE',
    'https://example.com/smartstage-demo', 'recrutement@example.com',
    'DEMO', CURRENT_TIMESTAMP
)
ON CONFLICT (url_unique) DO NOTHING;

INSERT INTO compatibilite (etudiant_id, offre_stage_id, statut)
SELECT e.id, o.id, 'NON_POSTULE'
FROM etudiant e CROSS JOIN offre_stage o
WHERE e.email = 'demo@smartstage.example'
  AND o.url_unique = 'https://example.com/smartstage-demo'
ON CONFLICT (etudiant_id, offre_stage_id) DO NOTHING;

COMMIT;

SELECT e.id AS etudiant_id, o.id AS offre_id, o.titre, c.statut
FROM compatibilite c
JOIN etudiant e ON e.id = c.etudiant_id
JOIN offre_stage o ON o.id = c.offre_stage_id
WHERE e.email = 'demo@smartstage.example'
  AND o.url_unique = 'https://example.com/smartstage-demo';
```

Noter l'identifiant réel de l'offre (il vaut 1 dans la base utilisée pour les tests initiaux, mais peut être différent). Les scores restent nuls ; ils seront calculés par le module de matching. Les insertions sont répétables sans écraser les données de candidature déjà enregistrées.

Quitter PostgreSQL avec `\q`.

### 11.3 Parcours graphique

1. Ouvrir http://localhost:5173/ et se connecter avec `demo@smartstage.example` et `SmartStage2026!`.
2. Renseigner l'identifiant de l'offre obtenu ci-dessus, puis générer une lettre.
3. Relire ou modifier le texte. Montrer le destinataire et l'objet préremplis dans Gmail, puis le collage de la lettre longue si nécessaire.
4. **Ne pas envoyer l'email fictif.** Pour ce test local uniquement, revenir dans SmartStage et simuler la confirmation d'envoi.
5. Ouvrir Historique et vérifier la présence de la candidature et de sa date.
6. Montrer les résultats des tests de sécurité et du fallback sans Gemini.

### 11.4 Vérifications REST facultatives

Dans Ubuntu WSL, récupérer le token sans l'afficher :

```bash
TOKEN=$(curl -fsS -X POST http://localhost:5173/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@smartstage.example","motDePasse":"SmartStage2026!"}' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
test -n "$TOKEN" && echo 'JWT OK'
```

Adapter `OFFRE_ID` à l'identifiant obtenu par la requête SQL :

```bash
OFFRE_ID=1
curl -i -X POST "http://localhost:5173/api/lettre/$OFFRE_ID" \
  -H "Authorization: Bearer $TOKEN"
```

La réponse contient `offreId`, `intitule`, `entreprise`, `emailContact` et `lettre`.

Pour tester uniquement l'API de confirmation, sans utiliser le navigateur et sur une candidature fictive :

```bash
curl -i -X POST http://localhost:5173/api/postuler \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"offreId\":$OFFRE_ID,\"lettre\":\"Lettre de test pour une candidature fictive.\"}"
```

Réponse attendue : HTTP 200 et les champs `id`, `statut` (`POSTULE`) et `datePostulation`. Si la candidature est déjà confirmée, la date et la lettre initiales sont conservées.

```bash
curl -i http://localhost:5173/api/historique \
  -H "Authorization: Bearer $TOKEN"
curl -i http://localhost:5173/api/historique
unset TOKEN
```

Résultats attendus : HTTP 200 avec la candidature pour la première requête et HTTP 401 pour la seconde.

### 11.5 Vérifier PostgreSQL

Dans `psql` :

```sql
SELECT c.id, c.etudiant_id, c.offre_stage_id, c.statut,
       c.date_postulation, LENGTH(c.lettre_motivation) AS taille_lettre
FROM compatibilite c
JOIN etudiant e ON e.id = c.etudiant_id
JOIN offre_stage o ON o.id = c.offre_stage_id
WHERE e.email = 'demo@smartstage.example'
  AND o.url_unique = 'https://example.com/smartstage-demo';
```

Attendu après confirmation : `POSTULE`, une date non nulle et une taille de lettre positive. Les tests initiaux ont enregistré une lettre de 1 331 caractères, mais la longueur dépend du texte utilisé.

## 12. Structure principale du projet

```text
SmartStage/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   ├── docker/setup-datasource.cli
│   └── src/
│       ├── main/
│       │   ├── java/ma/ensiasd/smartstage/
│       │   │   ├── config/
│       │   │   ├── dto/
│       │   │   ├── entity/
│       │   │   ├── exception/
│       │   │   ├── repository/
│       │   │   ├── resource/
│       │   │   └── service/
│       │   ├── resources/META-INF/persistence.xml
│       │   └── webapp/WEB-INF/
│       └── test/java/ma/ensiasd/smartstage/service/LettreServiceTest.java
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
│       │   ├── ConnexionPage.jsx
│       │   ├── LettrePage.jsx
│       │   └── HistoriquePage.jsx
│       └── utils/
│           ├── candidatureApi.js
│           ├── candidatureEmail.js
│           └── candidatureEmail.test.js
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

## 13. État d'intégration et livraison

| Tâche | État |
|---|---|
| Entités JPA et authentification JWT | Intégrées au module |
| Lettre modèle, Gemini et fallback | Implémentés et testés |
| Gmail et presse-papiers | Implémentés et testés en démonstration |
| Alternative mailto | Implémentée ; comportement du client mail à vérifier selon l'environnement |
| Confirmation, persistance du statut et de la date | Implémentées et testées |
| API historique et isolation des étudiants | Implémentées et testées |
| Page historique React | Implémentée ; validation visuelle finale à confirmer |
| Tests automatisés Java et JavaScript | 8/8 réussis |
| Configuration Docker et secret JWT obligatoire | Configuration validée |
| Rotation d'une clé Gemini exposée | À confirmer |
| Validation Docker de la version intégrée depuis un clone neuf | À réaliser après publication des derniers commits |
| Test sur une autre machine | À réaliser |
| Dashboard de matching et navigation définitive | À raccorder avec les autres modules |
| Démonstration collective et fusion dans `main` | À finaliser après revue et validation |

Branche de développement : `feature/lettre-candidature`.

Dépôt : https://github.com/Hafsadm/SmartStage

La fusion dans `main` doit intervenir après l'intégration avec les autres modules, la revue du code et la validation des tests finaux. Ne pas publier les secrets ou les données locales de démonstration.
