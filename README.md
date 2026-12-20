# Devoir 2 - Pipeline CI/CD : registre de modèles ML

Pipeline CI/CD **GitHub Actions** pour l'API REST du registre de modèles ML du Devoir 1
([dépôt du Devoir 1](https://github.com/MOUAD-ERRAJI-211/Devoir_1_D-veloppement_API_REST)).
Le code de l'API (Python / FastAPI / SQLite) a été repris tel quel dans ce dépôt pour que le pipeline puisse le construire.

Binôme : **ERRAJI** - **LAHDER**. Livrable : `CICD_ERRAJI_LAHDER.pdf`, généré à partir de `report/rapport.tex`.

On a coupé le devoir en deux :

- **Partie 1 (faite)** : étape **Build**, étape **Packaging** (Dockerfile, publication de l'image sur GitHub Container Registry, tags liés au commit), et début du rapport LaTeX.
- **Partie 2 (à faire)** : étape **Déploiement** (Docker / Docker Compose), démonstration du déploiement automatique après une modification du code, puis fin du rapport.

```
push sur main ──► [1. Build] ──► [2. Packaging] ──► [3. Déploiement]
                   Partie 1        Partie 1            Partie 2 (TODO)
```

---

## Partie 1 : ce qui est fait

### Fichiers ajoutés

| Fichier | Rôle |
|---|---|
| `.github/workflows/ci-cd.yml` | le pipeline : jobs `build` et `package` |
| `Dockerfile` | image de l'API (python:3.13-slim, utilisateur non-root, healthcheck) |
| `.dockerignore` | exclut tests, `.git`, bases SQLite, `.env`, rapport... de l'image |
| `report/rapport.tex` | rapport LaTeX : partie 1 rédigée, partie 2 prête à remplir |
| `app/`, `tests/`, `seed.py`, `requirements.txt`, `postman/` | code du Devoir 1 (non modifié) |

### 1. Build (job `build`)

Déclenché à chaque `push` sur `main` (et manuellement via *Run workflow*).

1. checkout du code ;
2. installation de Python 3.13 (avec cache pip) ;
3. `pip install -r requirements.txt` ;
4. `python -m compileall` : vérifie qu'il n'y a pas d'erreur de syntaxe ;
5. import de `app.main` : vérifie que l'application se construit ;
6. `pytest` : les 11 tests du Devoir 1.

Si une étape échoue, le job est rouge et **le packaging n'est pas lancé** (`needs: build`), donc aucune image cassée n'est publiée.

### 2. Packaging (job `package`)

- Construit l'image avec le `Dockerfile` (Buildx, cache GitHub Actions).
- La pousse sur **GitHub Container Registry** : `ghcr.io/mouad-erraji-211/devoir_2_pipeline_ci-cd`.
- Chaque image a 3 tags :
  - `sha-<7 premiers caractères du commit>` (ex. `sha-1a2b3c4`) ;
  - `<sha complet du commit>` ;
  - `latest` (dernière version de `main`).
  - Le label OCI `org.opencontainers.image.revision` contient aussi le sha du commit.
- Le job expose l'image publiée dans sa sortie `image` (`ghcr.io/...:<sha complet>`) pour l'étape de déploiement.

**Aucun secret dans le dépôt** : la connexion au registre utilise `secrets.GITHUB_TOKEN`, un jeton temporaire créé automatiquement par GitHub Actions pour chaque exécution, avec seulement la permission `packages: write`.

### Image Docker

- `DATABASE_URL=sqlite:////data/registry.db` : la base SQLite est dans `/data`, déclaré comme `VOLUME`. Il suffit de monter un volume sur `/data` pour garder les données entre deux déploiements.
- Port `8000`, utilisateur non-root `appuser`, `HEALTHCHECK` sur `GET /`.

Testé en local :

```bash
docker build -t ml-registry:local .
docker run -d -p 8000:8000 -v mlreg-data:/data ml-registry:local
curl http://localhost:8000/          # {"message":"ML Model Registry API","docs":"/docs"}
```

Récupérer une image publiée par le pipeline :

```bash
docker pull ghcr.io/mouad-erraji-211/devoir_2_pipeline_ci-cd:latest
docker pull ghcr.io/mouad-erraji-211/devoir_2_pipeline_ci-cd:sha-<commit>
```

### Lancer l'API sans Docker

```bash
python -m venv .venv
.venv\Scripts\activate          # Windows  (Linux/Mac : source .venv/bin/activate)
pip install -r requirements.txt
python -m pytest -q
uvicorn app.main:app --reload    # http://127.0.0.1:8000/docs
```

---

## Partie 2 : à faire (binôme)

### 1. Docker Compose : `docker-compose.yml` à créer

- Service `api` qui utilise **l'image du registre** (pas de `build:`), par ex. `image: ghcr.io/mouad-erraji-211/devoir_2_pipeline_ci-cd:${IMAGE_TAG:-latest}`.
- Port `8000:8000`, volume nommé monté sur `/data` (la base SQLite), `restart: unless-stopped`.
- L'API n'a pas de serveur de base de données (SQLite = un fichier), donc un seul service suffit. Expliquer ce choix dans le rapport. Si vous voulez montrer plusieurs services, PostgreSQL est possible mais demande de modifier `app/database.py` (`check_same_thread` est propre à SQLite) et d'ajouter un driver.

### 2. Job `deploy` dans `.github/workflows/ci-cd.yml`

À ajouter à la fin du fichier (l'emplacement est marqué en commentaire) :

- `needs: package` pour qu'il ne tourne qu'après une publication réussie ;
- déployer l'image `${{ needs.package.outputs.image }}` (tag = sha du commit) ;
- `docker compose pull` puis `docker compose up -d` ;
- terminer par un test : `curl --fail --retry 10 --retry-delay 3 http://localhost:8000/`.

Deux possibilités pour « l'environnement Docker » :

- **Runner self-hosted (le plus simple)** : installer un runner GitHub Actions sur un PC/VM qui a Docker (*Settings → Actions → Runners → New self-hosted runner*), et mettre `runs-on: self-hosted` sur le job `deploy`. Le déploiement se fait directement sur cette machine.
- **Serveur distant en SSH** : VM (Azure for Students, etc.) avec Docker. Ajouter `SSH_HOST`, `SSH_USER`, `SSH_PRIVATE_KEY` dans *Settings → Secrets and variables → Actions*, et utiliser par ex. `appleboy/ssh-action` pour lancer `docker compose` sur le serveur.

Accès au registre depuis la machine de déploiement : soit rendre le package public (*profil GitHub → Packages → devoir_2_pipeline_ci-cd → Package settings → Change visibility*), soit faire `docker login ghcr.io` avec le `GITHUB_TOKEN` du job (ou un PAT `read:packages` stocké en **secret**, jamais en clair).

### 3. Démonstrations demandées

- [ ] Exécution complète et verte du pipeline (Build → Packaging → Déploiement).
- [ ] Image visible dans le registre (page du package, avec les tags `sha-...`).
- [ ] API déployée qui répond (`curl http://<hôte>:8000/` ou `/models`).
- [ ] **Modification du code → push → déployée sans rien faire à la main**. Par ex. changer le message de `GET /` dans `app/main.py` (`"ML Model Registry API v2"`), pousser, attendre le pipeline, puis refaire le `curl` et montrer le nouveau message et le nouveau tag `sha-...` (`docker ps`).

### 4. Rapport

Dans `report/rapport.tex`, tous les endroits à compléter sont marqués avec `\afaire{...}` (encadrés orange dans le PDF) :

- section « Déploiement » et « Démonstration » ;
- captures de la partie 2 (noms de fichiers déjà prévus, voir plus bas) ;
- conclusion.

---

## Rapport LaTeX

```
report/
  rapport.tex
  images/        <- mettre les captures ici (PNG)
```

Compilation : `pdflatex rapport.tex` deux fois depuis `report/` (ou importer le dossier `report/` dans Overleaf), puis renommer le PDF en `CICD_ERRAJI_LAHDER.pdf`.

Une capture absente est remplacée par un cadre « Capture à ajouter : images/xxx.png », donc le rapport compile toujours. Il suffit de déposer le PNG avec le bon nom dans `report/images/`.

| Fichier | Contenu | Qui |
|---|---|---|
| `p1-actions-run.png` | onglet Actions : exécution verte Build → Packaging | Partie 1 |
| `p1-build-logs.png` | logs du job Build (installation + `11 passed`) | Partie 1 |
| `p1-build-failure.png` | exécution où un test échoue : Build rouge, Packaging non lancé | Partie 1 |
| `p1-package-logs.png` | logs du job Packaging (login, push, tags) | Partie 1 |
| `p1-ghcr-package.png` | page du package sur GHCR avec les tags `sha-...` | Partie 1 |
| `p1-docker-pull.png` | `docker pull` + `docker run` de l'image publiée en local | Partie 1 |
| `p2-compose.png` | `docker-compose.yml` / `docker compose ps` | Partie 2 |
| `p2-pipeline-complet.png` | pipeline vert avec les 3 jobs | Partie 2 |
| `p2-deploy-logs.png` | logs du job Déploiement | Partie 2 |
| `p2-api-reponse.png` | API déployée qui répond à une requête | Partie 2 |
| `p2-modif-code.png` | le commit de modification du code | Partie 2 |
| `p2-redeploiement.png` | nouvelle réponse de l'API + nouveau tag après le push | Partie 2 |
| `p2-secrets.png` | *Settings → Secrets* (sans montrer les valeurs) si utilisés | Partie 2 |
