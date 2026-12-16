# PULSE Backend

API REST Spring Boot de **PULSE V1 – Coach & Challenges** (HealthAI Coach, MSPR TPRE501) : préférences,
objectifs, défis, participations, progression et administration. Base path : `/api/v1`.

L'authentification est déléguée à un service externe. En local, ce service est simulé par la **Mock API**
Flask (`Mock/`) : PULSE l'appelle pour la connexion (`/api/v1/auth/login`) et pour vérifier le jeton Bearer
à chaque requête. Les données métier sont dans une base **PostgreSQL**.

> **Usage de démonstration uniquement** : la Mock API génère des jetons déterministes `demo-token-<userId>`
> dont l'expiration n'est pas appliquée.

## Sommaire

- [Contenu du dépôt](#contenu-du-dépôt)
- [Prérequis](#prérequis)
- [Démarrage rapide](#démarrage-rapide)
- [Relancer les services](#relancer-les-services)
- [Vérifier que tout fonctionne](#vérifier-que-tout-fonctionne)
- [Routes de l'API](#routes-de-lapi)
- [Lancer les tests](#lancer-les-tests)
- [Dépannage](#dépannage)
- [Documentation complémentaire](#documentation-complémentaire)

## Contenu du dépôt

| Dossier | Rôle |
|---|---|
| `pulse/` | Backend Spring Boot (Java 17+, Maven Wrapper) |
| `Mock/` | Mock API d'authentification (Flask), utilisateurs de démo dans `Mock/fixtures/users.json` |
| `db/` | Création de la base + jeu de données HAC-DATA-001 (`pulse.sql` en local, `pulse-supabase.sql` pour Supabase) |
| `bruno/` | Collection [Bruno](https://www.usebruno.com/) pour tester l'API |
| `docs/` | Règles métier, modèle de données, conventions d'API, scénarios d'acceptation, décisions |

## Prérequis

| Outil | Version | Vérifier avec |
|---|---|---|
| Docker + Docker Compose v2 | récente | `docker --version` et `docker compose version` |
| Java JDK | 17 ou plus | `java -version` |
| Git | récente | `git --version` |

Maven n'est pas nécessaire : le wrapper `mvnw` le télécharge au premier lancement (accès Internet requis).

**macOS**

```bash
brew install --cask docker      # puis lancer Docker Desktop une première fois
brew install openjdk@17
```

**Ubuntu**

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk docker.io docker-compose-v2
sudo usermod -aG docker $USER   # puis se déconnecter / reconnecter pour utiliser docker sans sudo
```

**Windows (PowerShell)**

```powershell
winget install Docker.DockerDesktop
winget install EclipseAdoptium.Temurin.17.JDK
# Fermer puis rouvrir le terminal, et lancer Docker Desktop
```

## Démarrage rapide

Trois services tournent en local :

| Service | Adresse | Lancé par |
|---|---|---|
| Mock API d'authentification | `http://localhost:5001` | Docker Compose |
| PostgreSQL | `localhost:5433` | Docker |
| Backend PULSE | `http://localhost:8080` | `mvnw spring-boot:run` |

> Les ports 5001 et 5433 évitent les conflits courants : sur macOS, le port 5000 est pris par AirPlay, et
> le port 5432 est souvent pris par un PostgreSQL déjà installé (Postgres.app, service système…).

Toutes les commandes se lancent **depuis la racine du dépôt** (`PULSE-Backend`), sauf mention contraire.
Docker Desktop doit être démarré.

### 1. Démarrer la Mock API d'authentification

macOS / Ubuntu :

```bash
API_PORT=5001 docker compose -f Mock/docker/docker-compose.yml up --build -d
```

Windows (PowerShell) :

```powershell
$env:API_PORT = "5001"
docker compose -f Mock/docker/docker-compose.yml up --build -d
```

Les utilisateurs sont lus dans `Mock/fixtures/users.json` (mots de passe hachés). Les mots de passe de démo
ne sont pas dans le dépôt : ils sont dans `Mock/fixtures/demo-passwords.local.txt` (ignoré par Git),
à récupérer auprès de l'équipe. Après une modification de `users.json`, relancer la commande ci-dessus
(`--build` reconstruit l'image).

Pour chaque utilisateurs, le mot de passe est : "test"

### 2. Créer la base PostgreSQL et charger les données

Choisir un mot de passe pour l'utilisateur `postgres` et le reporter à l'étape 3. Ces commandes sont
identiques sur les trois systèmes :

```bash
docker run -d --name pulse-db -e POSTGRES_PASSWORD=<mot_de_passe> -p 5433:5432 postgres:16
docker cp db/pulse.sql pulse-db:/pulse.sql
docker exec pulse-db psql -U postgres -f /pulse.sql
```

Si la dernière commande échoue juste après la création du conteneur (`the database system is starting up`),
attendre quelques secondes et la relancer. Le résultat se termine par un tableau des 6 tables avec leur nombre
de lignes.

> `db/pulse.sql` **supprime puis recrée** la base `pulse` : relancer les deux dernières commandes remet les
> données de démo à zéro. Arrêter le backend avant (le script échoue si une connexion est ouverte).

### 3. Configurer le backend

Créer le fichier `pulse/.env` (non versionné) à partir du modèle :

macOS / Ubuntu :

```bash
cp pulse/.env.example pulse/.env
```

Windows (PowerShell) :

```powershell
Copy-Item pulse/.env.example pulse/.env
```

Ouvrir `pulse/.env` dans un éditeur et vérifier que ces clés ont ces valeurs (modifier celles qui existent,
ajouter celles qui manquent) :

```dotenv
DB_HOST=localhost
DB_PORT=5433
DB_NAME=pulse
DB_USERNAME=postgres
DB_PASSWORD=<mot_de_passe choisi à l'étape 2>

# Service d'authentification (Mock API de l'étape 1)
AUTH_BASE_URL=http://localhost:5001
pulse.auth-api.base-url=http://localhost:5001
```

Les deux dernières lignes sont **obligatoires** : `AUTH_BASE_URL` sert à vérifier le jeton à chaque requête
(sa valeur par défaut, `http://localhost:8081`, ne correspond pas à la Mock API) et `pulse.auth-api.base-url`
sert au relais de `/api/v1/auth/**` (sans valeur, le backend ne démarre pas). Les clés `SUPABASE_*` ne
servent pas en local.

### 4. Démarrer le backend

Depuis le dossier `pulse` :

macOS / Ubuntu :

```bash
cd pulse
sh ./mvnw spring-boot:run
```

Windows (PowerShell) :

```powershell
cd pulse
.\mvnw.cmd spring-boot:run
```

Le backend est prêt quand le terminal affiche `Started PulseBackendApplication`. Le laisser ouvert ;
`Ctrl + C` pour l'arrêter.

Le frontend (dépôt `PULSE-Frontend`) se lance ensuite avec `npm run dev` : voir son README.

## Relancer les services

Une fois l'installation faite, après un redémarrage de la machine :

macOS / Ubuntu :

```bash
docker start pulse-db
API_PORT=5001 docker compose -f Mock/docker/docker-compose.yml up -d
cd pulse && sh ./mvnw spring-boot:run
```

Windows (PowerShell) :

```powershell
docker start pulse-db
$env:API_PORT = "5001"
docker compose -f Mock/docker/docker-compose.yml up -d
cd pulse; .\mvnw.cmd spring-boot:run
```

Pour tout arrêter : `Ctrl + C` dans le terminal du backend, puis :

```bash
docker compose -f Mock/docker/docker-compose.yml down
docker stop pulse-db
```

## Vérifier que tout fonctionne

- Documentation interactive (Swagger UI) : <http://localhost:8080/api/docs> — bouton *Authorize* avec
  l'`accessToken` obtenu à la connexion.
- Sans jeton, `http://localhost:8080/api/v1/me` doit répondre `401` avec `{"code":"AUTH_INVALID_TOKEN",...}`.
- Collection Bruno : voir `bruno/README.md` (régler `mockBaseUrl` sur le port 5001).

Tester une connexion (remplacer le mot de passe) :

macOS / Ubuntu :

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alex.martin@demo.healthaicoach.fr","password":"<mot_de_passe>"}'
```

Windows (PowerShell) :

```powershell
$body = @{ email = "alex.martin@demo.healthaicoach.fr"; password = "<mot_de_passe>" } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/api/v1/auth/login -Method Post -ContentType "application/json" -Body $body
```

Comptes de démo (`Mock/fixtures/users.json`) :

| E-mail | Rôle | Statut |
|---|---|---|
| `alex.martin@demo.healthaicoach.fr` | `USER` | `ACTIVE` |
| `samira.benali@demo.healthaicoach.fr` | `USER` | `ACTIVE` |
| `thomas.roy@demo.healthaicoach.fr` | `USER` | `DISABLED` |
| `chloe.nguyen@demo.healthaicoach.fr` | `USER` | `ACTIVE` |
| `mehdi.laurent@demo.healthaicoach.fr` | `USER` | `ACTIVE` |
| `lea.bernard@demo.healthaicoach.fr` | `FUNCTIONAL_ADMIN` | `ACTIVE` |

### Simuler une panne du service d'authentification (503)

macOS / Ubuntu :

```bash
curl -X POST http://localhost:5001/simulator/unavailable -H "Content-Type: application/json" -d '{"enabled": true}'
```

Windows (PowerShell) :

```powershell
Invoke-RestMethod -Uri http://localhost:5001/simulator/unavailable -Method Post -ContentType "application/json" -Body '{"enabled": true}'
```

Remettre `false` pour rétablir le service.

## Routes de l'API

Toutes les routes sauf `/api/v1/auth/**` exigent `Authorization: Bearer <accessToken>`. L'utilisateur courant
vient toujours du jeton, jamais de la requête. Détail complet : `docs/api-conventions.md` et Swagger UI.

| Méthode | Route | Rôle |
|---|---|---|
| `POST` | `/api/v1/auth/login` | public (relais vers la Mock API) |
| `GET` | `/api/v1/auth/me` | public (relais vers la Mock API) |
| `GET` | `/api/v1/me` | `USER`, `FUNCTIONAL_ADMIN` |
| `GET`, `PUT` | `/api/v1/me/preferences` | `USER` |
| `GET`, `POST` | `/api/v1/me/goals` | `USER` |
| `GET`, `PUT` | `/api/v1/me/goals/{goalId}` | `USER` |
| `PUT` | `/api/v1/me/goals/{goalId}/progress` | `USER` |
| `POST` | `/api/v1/me/goals/{goalId}/suspend`, `/close` | `USER` |
| `GET` | `/api/v1/challenges`, `/api/v1/challenges/{challengeId}` | `USER` |
| `POST` | `/api/v1/challenges/{challengeId}/join`, `/leave` | `USER` |
| `GET` | `/api/v1/me/participations`, `/api/v1/me/metrics`, `/api/v1/me/progress` | `USER` |
| `GET`, `POST` | `/api/v1/admin/challenges` | `FUNCTIONAL_ADMIN` |
| `GET`, `PUT` | `/api/v1/admin/challenges/{challengeId}` | `FUNCTIONAL_ADMIN` |
| `GET`, `POST` | `/api/v1/admin/contents` | `FUNCTIONAL_ADMIN` |
| `PUT` | `/api/v1/admin/contents/{contentId}` | `FUNCTIONAL_ADMIN` |

Erreurs : toujours `{ "code": "...", "message": "..." }` (`401`, `403`, `404`, `409`, `503`…).

## Lancer les tests

Tests Java, depuis `pulse` :

```bash
sh ./mvnw test        # macOS / Ubuntu
```

```powershell
.\mvnw.cmd test       # Windows
```

Tests de la Mock API (faux client en mémoire, aucune configuration), depuis `Mock` :

macOS / Ubuntu :

```bash
cd Mock
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
python -m pytest -q
```

Windows (PowerShell) :

```powershell
cd Mock
py -3.12 -m venv .venv; .\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m pytest -q
```

## Dépannage

| Symptôme | Solution |
|---|---|
| `failed to connect to the docker API` / daemon inaccessible | Docker Desktop n'est pas démarré (Ubuntu : `sudo systemctl start docker`). Attendre qu'il soit prêt et relancer. |
| `permission denied` sur `docker` (Ubuntu) | Ajouter l'utilisateur au groupe `docker` (voir Prérequis) et se reconnecter, ou préfixer par `sudo`. |
| `port is already allocated` | Le port est pris : choisir un autre port (`-p 5434:5432` / `API_PORT=5002`) et reporter la valeur dans `pulse/.env`. |
| `zsh: permission denied: ./mvnw` | Lancer `sh ./mvnw ...` (ou `chmod +x mvnw` une fois). |
| `Postgres.app rejected "trust" authentication` ou `password authentication failed` | Le backend tombe sur un autre PostgreSQL : vérifier `DB_PORT=5433` et `DB_PASSWORD` dans `pulse/.env`. |
| `Schema-validation: missing table` | La base n'a pas été chargée : refaire les commandes `docker cp` / `docker exec` de l'étape 2. |
| `Could not resolve placeholder 'pulse.auth-api.base-url'` | Ajouter `pulse.auth-api.base-url=http://localhost:5001` dans `pulse/.env`. |
| Toutes les routes répondent `503 AUTH_SERVICE_UNAVAILABLE` | La Mock API est arrêtée ou injoignable : `docker compose -f Mock/docker/docker-compose.yml ps`, et vérifier `AUTH_BASE_URL` / `pulse.auth-api.base-url`. |
| `401 AUTH_INVALID_CREDENTIALS` | E-mail ou mot de passe incorrect (même réponse dans les deux cas, volontairement). |
| `403 AUTH_ACCOUNT_DISABLED` | Compte `DISABLED` dans `Mock/fixtures/users.json` (cas de Thomas Roy). |
| `403 ACCESS_DENIED` | Rôle insuffisant : routes `/admin` réservées à `FUNCTIONAL_ADMIN`, routes personnelles réservées à `USER`. |
| Le port 8080 est occupé | Ajouter `SERVER_PORT=8081` dans `pulse/.env`, et adapter `API_PROXY_TARGET` dans le `.env` du frontend. |

## Documentation complémentaire

- [Index de la documentation fonctionnelle et technique](docs/README.md)
- [Contrat du service d'authentification](docs/auth-simulator.md)
- [Guide de la Mock API](Mock/README.md)
- [Communication d'authentification côté PULSE](pulse/README.md)
- [Base de données](docs/database.md)
