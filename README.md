# 🎙️ OralTrain — Plateforme d'entraînement et d'évaluation de l'expression orale (FR / EN)

> **Module AWD · Applications Web Distribuées** — Mini-projet 2026-2027
> **Version 2.0 · novembre 2026** (Nouvelle répartition validée)

Application web distribuée, basée sur une architecture **microservices (Spring Boot / Spring Cloud + Node.js / NestJS)**, qui fait parler l'apprenant, analyse sa prise de parole et le prépare aux certifications officielles en **français** et en **anglais**, des niveaux **CECRL A1 à C2**.

---

## 📋 Informations du projet

| | |
|---|---|
| **Projet** | OralTrain |
| **Classe / Équipe** | _4SSA6-G1_ |
| **Dépôt Git** | https://github.com/Baha268/oraltrainer-4ssa6-g11 |
| **Encadrante** | _Mme Rim Douss_ |

### Répartition de l'équipe

| Membre | Microservice | Port | Base de données |
|---|---|---:|---|
| _Beha Eddine Cherif_ | `content-service` | `8082` et `8092` (deux instances) | MySQL (`content_db`) |
| _Ala Salem_ | `recording-service` | `8083` | MySQL (`recording_db`) |
| _Yessmine Aissa Larousse_ | `simulation-service` | `8084` | MySQL (`simulation_db`) |
| _Feriel Dridi_ | `feedback-service` | `8085` | MySQL (`feedback_db`) |
| _Ahmed Chaabeni_ | `progress-service` | `8086` | MySQL (`progress_db`) |
| _Med Hedi Guidara_ | `classroom-service` | `8089` | MySQL (`classroom_db`) |
| _Équipe complète_ | `user-service` | `8091` (publié sur `18091`) | MySQL (`user_db`) |
| _Équipe complète_ | `notification-service` (**Node.js / NestJS**) | `8088` | MongoDB (`notification_db`) |

Hors Docker, les services Spring utilisent H2 en mémoire : aucune base à installer pour développer.

---

## Aperçu

| Examen blanc | Feedback vu par le formateur |
|---|---|
| ![Examen blanc : questions du jury](Documentation/Captures/examen-blanc.jpg) | ![Feedback : notes par critère, audio et ajustement](Documentation/Captures/feedback-formateur.jpg) |
| **Progression** | **Tableau de bord de classe** |
| ![Progression par compétence](Documentation/Captures/progression.jpg) | ![Classe : apprenants, niveaux et alertes](Documentation/Captures/classe.jpg) |

---

## 1. Lancer l'application

Il faut Docker Desktop, un JDK 17 et Maven. Prévoir environ 6 Go de mémoire pour Docker.

```bash
mvn -DskipTests package          # construit les .jar de tous les services
docker compose up -d --build     # démarre toute la plateforme
docker compose ps                # attendre que les services soient « healthy »
```

| Adresse | Contenu |
|---|---|
| http://localhost:4200 | Application web |
| http://localhost:8090 | API Gateway, seul point d'entrée des API |
| http://localhost:8090/swagger-ui.html | Documentation Swagger des 8 microservices |
| http://localhost:8761 | Tableau de bord Eureka |
| http://localhost:8099 | Keycloak |
| http://localhost:15673 | Console RabbitMQ |
| http://localhost:9090 et http://localhost:3000 | Prometheus et Grafana, après `docker compose -f docker-compose.monitoring.yml up -d` |

`docker compose stop` arrête la plateforme en gardant les données ; `docker compose down -v` les efface.
`docker-compose.cloud.yml` lance la même plateforme avec les images publiées sur Docker Hub (`2022501/...`).

**Comptes de démonstration** (mots de passe dans [`Backend/keycloak/OralTrainRealm-realm.json`](Backend/keycloak/OralTrainRealm-realm.json)) : `sarra` et `cherif` ont le rôle `user`, `rim` et `baha` le rôle `admin`.

**Développer un service** : `Lancer-OralTrain.bat` démarre Keycloak, RabbitMQ et MongoDB dans Docker et les services en local avec H2. Il faut d'abord arrêter la plateforme Docker, qui occupe les mêmes ports. Le frontend se lance avec `npm start` dans `Frontend/oraltrain-angular`.

---

## 2. Architecture

```text
              Application web Angular (:4200)
                 │ connexion (PKCE)      │ REST + jeton JWT
                 ▼                       ▼
          Keycloak (:8099) ◄──── API Gateway (:8090)
                 clés publiques          │ lb:// (adresses lues dans Eureka)
   ┌──────────┬───────────┬──────────┬───┴──────┬───────────┬───────────┬─────────────┐
  user     content ×2  recording  simulation  feedback   progress   classroom   notification
 (:8091) (:8082/:8092)  (:8083)    (:8084)    (:8085)    (:8086)     (:8089)      (:8088)
   └──────────┴───────────┴──── MySQL, une base chacun ──┴───────────┘             MongoDB
                 │                                                                    │
                 └───────────── RabbitMQ, exchange topic « oral.events » ─────────────┘

        Eureka (:8761) annuaire          Config Server (:8888) configuration commune
```

Le frontend n'appelle que la gateway et Keycloak, jamais le port d'un microservice.

| Service | Rôle | Entités |
|---|---|---|
| `user-service` | Profils, rôles ; crée le profil à la première connexion Keycloak | `Utilisateur`, `Role` |
| `content-service` | Catalogue : certifications, sujets, exercices, grilles d'évaluation | `Certification`, `SujetOral`, `Exercice`, `GrilleEvaluation`, `CritereEvaluation` |
| `recording-service` | Stocke l'audio, analyse le signal WAV (débit, pauses, hauteur de voix) | `Enregistrement`, `FichierAudio`, `Transcription`, `AnalyseVocale`, `ScorePrononciation` |
| `simulation-service` | Examen blanc : préparation, monologue, échange avec le jury | `Simulation`, `EtapeSimulation`, `RelanceExaminateur`, `NoteEstimee` |
| `feedback-service` | Note par critère, niveau CECRL, corrections et conseils ; le formateur valide ou ajuste | `Feedback`, `ScoreCritere`, `Correction`, `Recommandation` |
| `progress-service` | Historique, objectifs, alertes, attestations, exercices conseillés | `Progression`, `HistoriqueScore`, `Objectif`, `AlerteProgression`, `Attestation` |
| `classroom-service` | Établissements, classes, inscriptions, parcours, tableau de bord | `Etablissement`, `Classe`, `Inscription`, `ParcoursAssigne`, `CommentaireFormateur` |
| `notification-service` | Transforme les événements en notifications, sans doublon | `Notification`, `ModeleMessage`, `PreferenceNotification`, `EvenementTraite` |

---

## 3. Communication entre microservices

### 3.1 Synchrone : OpenFeign

Les services s'appellent par leur nom Eureka, jamais par une adresse écrite en dur. Le jeton de l'utilisateur est transmis ; un traitement lancé par un événement utilise un jeton de service.

| Appelant | Appelé | Endpoint | But |
|---|---|---|---|
| `recording` | `simulation` | `GET /api/simulations/{id}/steps/{stepId}/status` | L'étape d'examen accepte-t-elle un enregistrement ? |
| `content` | `simulation` | `GET /api/simulations/usage` | Le sujet est-il utilisé avant de le supprimer ? |
| `simulation` | `content` | `GET /api/subjects/{id}`, `GET /api/certifications/{id}` | Sujet et durées de l'épreuve |
| `feedback` | `recording` | `GET /api/recordings/{id}/transcription`, `/analysis` | Texte et mesures vocales à noter |
| `feedback` | `content` | `GET /api/exercises/{id}`, `GET /api/rubrics/{id}` | Consigne et grille pondérée |
| `progress` | `content` | `GET /api/certifications/{id}`, `GET /api/exercises` | Niveau exigé pour une attestation, exercices à conseiller |
| `progress` | `classroom` | `GET /api/classes/by-learner/{userId}` | Formateur à prévenir en cas d'alerte |
| `classroom` | `progress` | `GET /api/progress/summary` | Résultats affichés dans le tableau de bord |
| `classroom` | `user`, `content` | `GET /api/users/{id}`, `GET /api/subjects/{id}` | Formateur, apprenants, sujet d'un parcours |
| `notification` | `user` | `GET /api/users`, `GET /api/users/{id}` (HTTP, adresse lue dans Eureka) | Destinataires du message |

**En cas de panne**, chaque client a des délais limités, un circuit breaker Resilience4j et un repli. Selon le cas, la réponse est partielle (`donneesPartielles: true`) ou `503` avec un message clair. La gateway répond `503` avec `Retry-After`, et rejoue un `GET` sur une autre instance quand la première ne répond plus.

### 3.2 Asynchrone : RabbitMQ

| Événement | Publié par | Consommé par | Effet |
|---|---|---|---|
| `recording.analysed` | `recording` | `feedback`, `notification` | Le feedback est généré |
| `recording.failed` | `recording` | `notification` | L'apprenant est prévenu |
| `feedback.generated` | `feedback` | `simulation`, `progress`, `notification` | Note d'examen, historique, message |
| `feedback.validated` | `feedback` | `progress`, `notification` | L'historique prend la note du formateur |
| `simulation.completed` | `simulation` | `progress`, `notification` | Niveau estimé à l'examen |
| `progress.alert.raised`, `attestation.issued` | `progress` | `notification` | Alerte au formateur, attestation disponible |
| `class.path.assigned`, `trainer.comment.added` | `classroom` | `notification` | Message aux apprenants concernés |
| `user.registered` | `user` | `notification` | Message de bienvenue |
| `exercise.published`, `subject.published` | `content` | `notification` | Tous les apprenants sont prévenus |

Les files sont durables, et chacune a une file d'erreurs (`.dlq`). Un événement reçu deux fois n'est traité qu'une fois.

**À montrer en démonstration**

1. `docker stop oraltrain-feedback`, puis envoyer une réponse orale : elle est acceptée et le message attend (*Ready = 1*) dans `feedback.recording.queue`. Après `docker start oraltrain-feedback`, le feedback apparaît.
2. `docker stop oraltrain-content oraltrain-content-2` : la page d'un feedback s'ouvre encore, avec des données partielles, et la gateway répond `503` sur `/api/exercises`.
3. Appeler plusieurs fois `GET /api/content/hello` avec un jeton (Swagger, Postman ou [`demo-soutenance.ps1`](Documentation/demo-soutenance.ps1)) : la réponse vient de `8082` ou de `8092`. Sans jeton, la gateway répond `401`.

---

## 4. Sécurité

- L'application web se connecte à Keycloak (Authorization Code + PKCE) avec le client public `oraltrain-web`.
- La gateway vérifie le jeton, puis **chaque microservice le vérifie à nouveau** : appeler un service directement par son port ne contourne rien.
- `401` sans jeton valide, `403` sans le rôle nécessaire.

| Rôle Keycloak | Droits |
|---|---|
| `user` (apprenant) | Consulter le catalogue, s'entraîner, passer un examen, suivre ses résultats |
| `admin` (formateur) | En plus : gérer le catalogue, les classes et les comptes, valider les feedbacks, supprimer |

---

## 5. API REST, via la gateway

| Chemins | Service |
|---|---|
| `/api/users`, `/api/roles` | user |
| `/api/certifications`, `/api/subjects`, `/api/exercises`, `/api/rubrics` | content |
| `/api/recordings` | recording |
| `/api/simulations` | simulation |
| `/api/feedbacks`, `/api/recordings/{id}/feedback` | feedback |
| `/api/progress`, `/api/goals`, `/api/alerts`, `/api/attestations`, `/api/recommendations` | progress |
| `/api/establishments`, `/api/classes` | classroom |
| `/api/notifications`, `/api/preferences`, `/api/templates`, `/api/events` | notification |

Le détail (paramètres, exemples, codes) est dans Swagger. Conventions communes : `201` avec l'en-tête `Location` à la création, `204` à la suppression, `400` si le corps est invalide, `404` si la ressource est inconnue, `409` en cas de conflit, erreurs au format *Problem Details*.

La collection Postman [`OralTrain_Atelier_API_Gateway.postman_collection.json`](OralTrain_Atelier_API_Gateway.postman_collection.json) obtient son jeton toute seule : renseigner la variable `password` puis lancer la collection.

---

## 6. Supervision et tests

- Chaque service expose `/actuator/health`, `/actuator/info` et `/actuator/prometheus` (`/health`, `/info` et `/metrics` pour le service Node.js). `health` tient compte de la base et de RabbitMQ ; un service en panne passe `DOWN` dans Eureka.
- Tests Spring : `mvn test`. Tests NestJS : `npm test` dans `Backend/notification-service`. Tests Angular : `npm test` dans `Frontend/oraltrain-angular`.

---

## 7. Limites connues

- L'identifiant de l'apprenant envoyé par le client n'est pas comparé au jeton : un utilisateur connecté peut demander les données d'un autre.
- La transcription vient du service vocal du navigateur (Chrome, Edge) ou du clavier. Il n'y a pas de moteur de transcription côté serveur.
- La correction linguistique repose sur des règles (fautes fréquentes, connecteurs, richesse du vocabulaire), pas sur un modèle d'IA. Les notes sont une estimation pour s'entraîner.
- Les notifications sont lues dans l'application, sans e-mail ni WebSocket.

---

## 8. Structure du dépôt

```text
├── Backend/
│   ├── api-gateway/  eureka-server/  config-server/
│   ├── user-service/  content-service/  recording-service/  simulation-service/
│   ├── feedback-service/  progress-service/  classroom-service/   (Spring Boot)
│   ├── notification-service/                                     (NestJS)
│   └── keycloak/                    realm importé au démarrage
├── Frontend/
│   ├── oraltrain-angular/           application web
│   └── web/                         première version, conservée pour mémoire
├── monitoring/                      Prometheus et Grafana
├── Documentation/                   conception, diagrammes, fiches de soutenance
├── docker-compose.yml               plateforme complète
├── docker-compose.cloud.yml         même plateforme, images Docker Hub
└── docker-compose.monitoring.yml
```
