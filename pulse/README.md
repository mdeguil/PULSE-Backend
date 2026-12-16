# PULSE Backend — communication avec l'API d'authentification

## Rôle du backend

Le backend Java PULSE sert de relais entre le client et la Mock API HAC. Il ne
vérifie pas lui-même les mots de passe et ne se connecte pas à Supabase :
la Mock API reçoit les identifiants, interroge la table `utilisateur` et
retourne le résultat. Les secrets Supabase restent configurés côté Mock API.

## Parcours d'authentification

1. Le client envoie `POST /api/v1/auth/login` au backend PULSE avec un JSON
   contenant `email` et `password`.
2. `AuthController` transmet la requête à `AuthApiClient`, qui appelle
   `POST /api/v1/auth/login` sur la Mock API.
3. Le backend relaie au client le statut HTTP et le corps JSON de la réponse.
   En cas de succès, celui-ci contient notamment `accessToken`, `tokenType`
   et `expiresIn`. En cas d'échec, le code et le message d'erreur de l'API
   sont conservés.
4. Pour consulter l'identité, le client envoie
   `GET /api/v1/auth/me` au backend avec
   `Authorization: Bearer <accessToken>`. PULSE transmet cet en-tête à la
   Mock API et relaie sa réponse.

Le backend ne stocke pas le jeton et ne remplace pas l'authentification de
l'API amont. Le jeton de démonstration est actuellement au format
`demo-token-<userId>`.

## Adresse de l'API amont

Deux propriétés désignent l'API d'authentification (origine seule, sans chemin) :

| Propriété | Variable / clé dans `pulse/.env` | Utilisée pour | Valeur par défaut |
|---|---|---|---|
| `pulse.auth-api.base-url` | `pulse.auth-api.base-url` (ou variable d'environnement `PULSE_AUTH_API_BASE_URL`) | relais de `/api/v1/auth/login` et `/api/v1/auth/me` | aucune : le backend ne démarre pas sans elle |
| `pulse.auth.base-url` | `AUTH_BASE_URL` | vérification du jeton Bearer à chaque requête (`AuthInterceptor`) | `http://localhost:8081` |

En local, les deux doivent pointer vers la Mock API, par exemple `http://localhost:5001` (voir le README à la
racine du dépôt).

Dans un conteneur, `localhost` désigne ce même conteneur : utiliser une adresse joignable depuis celui-ci,
comme `http://host.docker.internal:5001` sous Docker Desktop.

## Démarrage et vérification

La procédure complète (Mock API, base PostgreSQL, `.env`, commandes macOS / Ubuntu / Windows) est dans le
[README à la racine du dépôt](../README.md#démarrage-rapide).

Exemple de connexion au backend :

```http
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json

{"email":"utilisateur@example.com","password":"mot-de-passe"}
```

Puis envoyer le jeton retourné lors de la vérification d'identité :

```http
GET http://localhost:8080/api/v1/auth/me
Authorization: Bearer demo-token-<userId>
```

## Gestion des erreurs

Les réponses d'authentification de la Mock API, notamment `400`, `401`,
`403` et `503`, sont relayées au client avec leur corps JSON. Si PULSE ne peut
pas joindre l'API amont, il retourne `503 AUTH_SERVICE_UNAVAILABLE`. Une
requête illisible ou sans les champs requis est rejetée avec
`400 AUTH_BAD_REQUEST`.

Le relais HTTP est implémenté dans
`src/main/java/com/pulse/backend/controller/AuthController.java` et
`src/main/java/com/pulse/backend/service/AuthApiClient.java`. La traduction
des erreurs locales est dans
`src/main/java/com/pulse/backend/controller/AuthApiExceptionHandler.java`.
