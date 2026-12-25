# Devoir 2 - Pipeline CI/CD du registre de modèles ML

Pipeline GitHub Actions qui construit, empaquette et déploie automatiquement l'API REST du Devoir 1 (Java 17 / Spring Boot) à chaque push sur `main`.

- **Binôme :** Mouad Erraji, Abdelaziz Lahder (Master Data et IA, INPT, 2026-2027)
- **Module :** Développement d'APIs et SDLC (Prof. Driss Allaki)
- **Rapport :** [`CICD_ERRAJI_LAHDER.pdf`](CICD_ERRAJI_LAHDER.pdf)
- **Image :** `ghcr.io/mouad-erraji-211/devoir_2_pipeline_ci-cd`

## Pipeline (`.github/workflows/ci-cd.yml`)

```
push sur main ──> 1. Build ──> 2. Packaging ──> 3. Déploiement
                  (ubuntu)      (ubuntu)          (runner auto-hébergé + Docker)
```

| Job | Rôle |
|---|---|
| **Build** | Java 17 + cache Maven, `./mvnw -B verify` : compilation, 14 tests JUnit, jar. Un échec arrête le pipeline. |
| **Packaging** | Image Docker (Dockerfile multi-étapes) poussée sur GitHub Container Registry avec les tags `sha-<7 caractères>`, `<sha complet>` et `latest`. |
| **Déploiement** | Sur un runner auto-hébergé (PC Windows avec Docker Desktop) : `docker compose pull` puis `up --wait` de l'API et de PostgreSQL, puis vérification que `GET /` renvoie la version du commit. |

## Secrets

Aucun mot de passe, jeton ou clé dans le dépôt :

| Secret | Usage |
|---|---|
| `GITHUB_TOKEN` | fourni automatiquement par GitHub Actions : push (packaging) et pull (déploiement) de l'image sur ghcr.io |
| `POSTGRES_PASSWORD` | secret du dépôt (*Settings → Secrets and variables → Actions*) : mot de passe de la base, passé à Docker Compose |

## Fichiers

| Fichier | Contenu |
|---|---|
| `Dockerfile` | build Maven (JDK 17) puis image d'exécution `eclipse-temurin:17-jre`, utilisateur non-root, HEALTHCHECK, version = commit (`GIT_SHA`) |
| `docker-compose.yml` | services `db` (postgres:16, volume, healthcheck) et `api` (image du registre, port 8090) |
| `src/main/resources/application-prod.properties` | profil `prod` : connexion PostgreSQL à partir des variables d'environnement |

## Installer le runner auto-hébergé

*Settings → Actions → Runners → New self-hosted runner* (Windows x64), puis dans `C:\actions-runner` :

```powershell
.\config.cmd --url https://github.com/MOUAD-ERRAJI-211/Devoir_2_Pipeline_CI-CD --token <jeton affiché par GitHub> --labels docker
.\run.cmd
```

Docker Desktop doit être démarré. Le job de déploiement cible `runs-on: [self-hosted, windows, docker]`.

## Vérifier le déploiement

```bash
curl http://localhost:8090/
# {"message":"ML Model Registry API","version":"<sha du commit>","docs":"/docs"}
docker compose -p mlregistry ps
```

L'API déployée est la même que celle du Devoir 1 (routes `/users`, `/models`, `/evaluations`, `/tags`, Swagger sur `/docs`, messages d'erreur en anglais ou en français selon `Accept-Language`).

## Lancer en local sans Docker

```bash
./mvnw spring-boot:run      # base H2 en mémoire, http://localhost:8080
./mvnw test
```
