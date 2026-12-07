# SmartStage — Étape 1 : dépôt, Docker et backend minimal

## Lancer le projet
```bash
cp .env.example .env        # (optionnel, des valeurs par défaut existent)
docker compose up --build   # (ou docker-compose up --build)
```
Premier build : quelques minutes (téléchargement Maven + image WildFly).

## Vérifier que tout fonctionne
```bash
curl http://localhost:8080/api/ping
# attendu : {"api":"OK","database":"OK"}
```

## Rôle de chaque fichier
| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | Lance PostgreSQL 16 puis le backend. Le backend attend que la base soit prête (healthcheck). Les données survivent grâce au volume `pgdata`. |
| `.env.example` | Modèle des variables secrètes. Tu copies en `.env` (ignoré par Git). |
| `.gitignore` | Empêche de commiter `target/`, `node_modules/`, `.env`. |
| `backend/Dockerfile` | Build en 2 temps : Maven compile le WAR, puis WildFly 31 le déploie. |
| `backend/docker/setup-datasource.cli` | Script exécuté à la construction de l'image : installe le driver PostgreSQL et crée la datasource `SmartStageDS`. Les paramètres de connexion viennent des variables d'environnement. |
| `backend/pom.xml` | Dépendances Maven. Jakarta EE et le driver sont `provided` (fournis par WildFly). PDFBox et jjwt sont déjà là pour les étapes suivantes. |
| `META-INF/persistence.xml` | Unité de persistance JPA : utilise la datasource JTA et `hbm2ddl.auto=update`. |
| `WEB-INF/beans.xml` | Active l'injection CDI (`@Inject`, `@ApplicationScoped`...). |
| `config/JaxRsApplication.java` | `@ApplicationPath("/api")` : active l'API REST sous `/api`. |
| `config/CorsFilter.java` | Autorise React (autre port) à appeler l'API. |
| `resource/PingResource.java` | `GET /api/ping` : teste l'API et la connexion à la base. |

## Pourquoi `ROOT.war` ?
Le WAR est déployé à la racine du serveur, donc l'URL est `/api/ping` et non `/smartstage/api/ping`.

## Dépannage
- `"database": "ERREUR..."` : regarde `docker compose logs backend` et `docker compose logs postgres`.
- Port 5432 ou 8080 déjà utilisé : change le port côté gauche dans `docker-compose.yml` (ex. `"5433:5432"`).
- Repartir de zéro : `docker compose down -v` (supprime aussi les données).

## Prochaine étape
Étape 3 : les 4 entités JPA (`Etudiant`, `ProfilVirtuel`, `OffreStage`, `Compatibilite`).
