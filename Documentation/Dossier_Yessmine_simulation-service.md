# Dossier complet : Yessmine Aissa Larousse, `simulation-service`

**L'idée à faire passer :** « Mon service fait passer un examen blanc complet : les questions du jury sont créées à partir du sujet, et la note finale se calcule toute seule, même si la correction arrive en retard. »

| Partie | Contenu |
|---|---|
| [1](#1-le-scénario-du-jour-j) | Le scénario du jour J (6 à 7 minutes) |
| [2](#2-comprendre-le-service) | Comprendre le service : données, code, API |
| [3](#3-tout-tester-à-la-main) | Tout tester à la main |
| [4](#4-questions-probables) | Questions probables et limites |
| [5](#5-un-vrai-commit-à-faire-soi-même) | Un vrai commit à faire soi-même |

---

## 1. Le scénario du jour J

### Préparer (10 minutes avant)

Dans PowerShell, à la racine du projet :

```powershell
docker compose up -d
```

```powershell
docker compose ps
```

Tous les services doivent être `healthy`. Chargez ensuite les commandes, puis remettez à zéro le compte de démonstration :

```powershell
.\Documentation\demo-soutenance.ps1
```

```powershell
Reset-Cherif
```

**À ouvrir d'avance**

1. http://localhost:4200 dans une **fenêtre privée**, connecté avec `cherif` (apprenant), page **Examens blancs**
2. La même adresse dans une fenêtre normale, connecté avec `rim` (formatrice)
3. L'éditeur, sur `SimulationService.java`
4. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

### Étape 1 : présenter le service (30 s)

**Montrer :** fenêtre `cherif`, **Examens blancs**.

**Dire :**
> « `simulation-service` gère l'examen blanc : préparation, monologue, puis échange avec le jury. Il lit le sujet dans `content-service` avec OpenFeign, et reçoit les notes de `feedback-service` par RabbitMQ. »

### Étape 2 : créer et commencer un examen (1 min)

**Faire :**

1. Certification **Diplôme d'Études en Langue Française B2**, sujet **Le télétravail dans les entreprises modernes**, puis **Préparer l'examen**.
2. **Commencer l'examen**. Le chronomètre part de 5:00.
3. **Recharger la page** (F5) : le temps continue, il ne repart pas à 5:00.

**Dire :**
> « Le temps restant est calculé par le serveur à partir de l'heure de départ. Recharger la page ne donne pas de temps en plus. »

### Étape 3 : les règles (45 s)

**Faire :** lire le numéro de l'examen dans l'adresse (`/examens/12`), et le mettre à la place de `12` :

```powershell
$n = 12
```

```powershell
Show-Code "http://localhost:8090/api/simulations/$n/start" -Methode POST
```

→ `409`, « La simulation ne peut être démarrée que depuis l'état CREEE »

**Dire :**
> « L'examen suit un ordre fixe. On ne peut pas le démarrer deux fois, ni sauter une étape. `409` veut dire : la demande est correcte, mais pas maintenant. »

### Étape 4 : le monologue et les questions du jury (1 min 15)

**Faire,** fenêtre `cherif` :

1. **Je suis prêt**.
2. **Importer un fichier audio**, choisir `Documentation\Audio\reponse-fr.wav`.
3. Coller ce texte, puis **Envoyer ma réponse** :

```text
Selon moi, le télétravail est une solution utile pour les entreprises modernes. D'abord, il permet de gagner du temps et de réduire les transports. Ensuite, il améliore l'équilibre entre la vie privée et le travail. Cependant, certains salariés se sentent isolés. C'est pourquoi je propose un modèle mixte, par exemple trois jours au bureau et deux jours à la maison. En conclusion, chaque équipe doit choisir son organisation.
```

**Résultat :** trois questions du jury apparaissent, et la note du monologue s'affiche : **15,4/20**.

**Dire :**
> « Les questions reprennent le titre et le thème du sujet choisi. Et la note du monologue est déjà là, alors que l'examen n'est pas fini : je la garde sur l'étape. »

### Étape 5 : la correction en retard, le moment fort (1 min 45)

**Faire :**

```powershell
docker stop oraltrain-feedback
```

Fenêtre `cherif` : importer le même fichier, coller ce texte, **Envoyer ma réponse** :

```text
Selon moi, un exemple concret est mon stage : trois jours au bureau et deux jours à la maison. Cependant, certains collègues préfèrent le bureau car ils se sentent seuls. En conclusion, je propose un modèle mixte pour chaque équipe.
```

**Résultat :** « Correction en cours ». L'examen n'est pas bloqué.

```powershell
Show-Files
```

→ `feedback.recording.queue` : **1 en attente**, 0 consommateur.

```powershell
docker start oraltrain-feedback
```

**Ne plus toucher à la page.** Après 15 secondes environ, le résultat s'affiche tout seul : **15/20, niveau B2**.

**Dire, pendant l'attente :**
> « Le service de correction est arrêté, mais la réponse de l'élève n'est pas perdue : le message attend dans RabbitMQ. Au redémarrage, il est traité. Mon service reçoit la note, voit que les deux étapes orales sont notées, et calcule la moyenne. »

### Étape 6 : ouvrir le code (1 min)

**Montrer :** `Backend/simulation-service/src/main/java/com/oraltrainer/simulationservice/service/SimulationService.java`

| Méthode | Ce qu'il faut dire |
|---|---|
| `applyFeedback` | « Je range la note sur la bonne étape, même si l'examen est encore en cours. » |
| `finalizeIfComplete` | « Je calcule seulement quand l'examen est fini **et** que les deux étapes sont notées. L'ordre d'arrivée n'a pas d'importance. » |
| `findForUpdate` | « Je verrouille la ligne : si deux messages arrivent en même temps, aucune note n'est perdue. » |

### Étape 7 : conclure (15 s)

**Dire :**
> « À la fin, je publie `simulation.completed`. `progress-service` met à jour le niveau de l'apprenant, et `notification-service` le prévient. »

### Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| Le résultat n'arrive pas après 40 secondes | `docker compose ps` : `oraltrain-feedback` doit être `healthy`. Puis recharger la page |
| « Le détail du sujet est momentanément indisponible » | `content-service` est arrêté : `docker compose up -d` |
| `401` dans PowerShell | `Get-Jeton rim` |
| L'examen de la démonstration est raté | `Reset-Cherif`, puis en créer un nouveau |

**À ne pas faire :** arrêter `content-service` avant la fin du monologue. Les questions du jury contiendraient « Sujet n° 1 (détail momentanément indisponible) ».

---

## 2. Comprendre le service

| | |
|---|---|
| **Port** | `8084`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `simulation_db` |
| **Branche Git** | `Yessmine_Aissa_Larousse` |
| **Dans l'application** | Menu **Examens blancs**. La formatrice y voit tous les examens |

### Les données

```text
Simulation 1 ──── * EtapeSimulation 1 ──── * RelanceExaminateur
     └───── 0..1 NoteEstimee
```

| Entité | À retenir |
|---|---|
| `Simulation` | `userId`, `certificationId`, `subjectId`, statut, dates |
| `EtapeSimulation` | Type, ordre, durée, statut, `recordingId`, note reçue (`scoreFeedback`) |
| `RelanceExaminateur` | Une question du jury |
| `NoteEstimee` | Note finale, niveau, détail par étape |

**Statuts de l'examen :** `CREEE` → `EN_COURS` → `EN_ATTENTE_FEEDBACK` → `TERMINEE`. `ABANDONNEE` existe, mais rien ne le déclenche encore (voir la partie 5).

**Les trois étapes :** préparation (durée lue dans le sujet), monologue (5 min), échange avec le jury (7 min).

### Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/simulation-service/src/main/java/com/oraltrainer/simulationservice/`

| Fichier | Rôle |
|---|---|
| `controller/SimulationController.java` | Reçoit les requêtes HTTP |
| `service/SimulationService.java` | **Le cœur** : l'ordre des étapes et la note finale |
| `service/RelanceGenerator.java` | **Les questions du jury**, en français ou en anglais |
| `consumer/SimulationEventConsumer.java` | Écoute `feedback.generated` |
| `producer/SimulationProducer.java` | Crée `simulation.completed` |
| `clientfeign/ContentClient.java` | Lit le sujet et la certification |
| `clientfeign/ContentClientFallback.java` | Garde l'examen utilisable si `content-service` est arrêté |
| `repository/SimulationRepository.java` | `findByIdForUpdate`, le verrou sur la ligne |

**S'il n'y a que cinq minutes pour réviser**, lire `completeStep`, `applyFeedback` et `finalizeIfComplete` dans `SimulationService.java`.

### Ce qui se passe, étape par étape

**Terminer une étape : `completeStep`**

1. L'étape n'est pas en cours ? → `409`
2. Étape orale sans enregistrement ? → `400`
3. L'étape passe à `TERMINEE`, la suivante à `EN_COURS`.
4. Si la suivante est l'échange, les trois questions sont créées.
5. S'il n'y a plus d'étape, l'examen passe à `EN_ATTENTE_FEEDBACK`.

**Recevoir une note : `applyFeedback`**

1. Verrouiller l'examen, trouver l'étape, y ranger la note.
2. Si l'examen est fini et les deux étapes orales notées : moyenne, niveau, statut `TERMINEE`.
3. Publier `simulation.completed`.

### Les échanges avec les autres services

| Avec | Comment | Pour quoi |
|---|---|---|
| `content-service` | OpenFeign | Lire le sujet et la certification |
| `recording-service` | Il m'appelle avec OpenFeign | Savoir si l'étape accepte un audio |
| `content-service` | Il m'appelle avec OpenFeign | Savoir si un sujet est utilisé avant de le supprimer |
| `feedback-service` | RabbitMQ, `feedback.generated` | Recevoir la note d'une étape |
| `progress-service`, `notification-service` | RabbitMQ, `simulation.completed` | Annoncer le résultat |

### Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=simulation-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/simulations`, `/{id}` | Lister, lire | Tous |
| `GET /api/simulations/usage?subjectId=1` | Nombre d'examens qui utilisent un sujet | Tous |
| `GET /api/simulations/{id}/details` | L'examen avec son sujet et sa certification | Tous |
| `POST /api/simulations` | Créer un examen | Tous |
| `POST /api/simulations/{id}/start` | **Démarrer** | Tous |
| `POST /api/simulations/{id}/steps/{stepId}/complete` | **Terminer une étape** (`recordingId`) | Tous |
| `GET /api/simulations/{id}/steps/{stepId}/status` | L'étape accepte-t-elle un audio ? | Tous |
| `GET /api/simulations/{id}/steps/{stepId}/prompts` | Lire les questions du jury | Tous |
| `POST`, `DELETE …/prompts` | Ajouter, retirer une question | Formateur |
| `GET /api/simulations/{id}/result` | Lire la note | Tous |
| `PUT /api/simulations/{id}/result` | Fixer la note à la main | Formateur |
| `PUT`, `DELETE /api/simulations/{id}` | Modifier, supprimer | Formateur |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 3. Tout tester à la main

Préparation : les commandes de la partie 1, puis `Reset-Cherif`. Comptez 15 minutes.

### T1. Un examen complet

Refaire les étapes 2 à 5 du scénario.

- [ ] Après F5, le chronomètre continue.
- [ ] Trois questions citent « Le télétravail dans les entreprises modernes ».
- [ ] Le résultat s'affiche sans recharger la page : 15/20, B2.
- [ ] Dans la fenêtre `rim`, **Examens blancs**, l'examen est « Terminé » avec sa note.
- [ ] Dans la fenêtre `cherif`, la notification « Examen blanc terminé » est arrivée.

### T2. Les refus

Créer un nouvel examen, **sans le commencer**, et mettre son numéro à la place de `12` :

```powershell
$n = 12
```

```powershell
Show-Code "http://localhost:8090/api/simulations/$n/result"
```

- [ ] `404`, « Aucun résultat calculé pour la simulation id=… »

```powershell
Show-Code http://localhost:8090/api/simulations -Methode POST -Corps '{ "userId": 1, "certificationId": 1, "subjectId": 999 }'
```

- [ ] `404`, « Sujet oral introuvable : id=999 »

Cliquer sur **Commencer l'examen**, puis :

```powershell
Show-Code "http://localhost:8090/api/simulations/$n/start" -Methode POST
```

- [ ] `409`, « La simulation ne peut être démarrée que depuis l'état CREEE »

### T3. Un examen en anglais

Certification **IELTS Speaking Academic**, puis **Préparer l'examen** et **Commencer l'examen**. Passer la préparation et envoyer le fichier audio sans texte.

- [ ] Les questions du jury sont en anglais.

### T4. `content-service` arrêté pendant un examen

Garder un examen ouvert à l'étape « Échange avec le jury », puis :

```powershell
docker stop oraltrain-content oraltrain-content-2
```

Recharger la page. **Le premier chargement prend environ 10 secondes.**

- [ ] « Le détail du sujet est momentanément indisponible. Vous pouvez continuer l'examen. »
- [ ] Les questions du jury sont toujours là : elles sont dans ma base.

```powershell
docker start oraltrain-content oraltrain-content-2
```

- [ ] Environ 25 secondes plus tard, le titre du sujet est revenu.

### T5. La sécurité

```powershell
Show-Code http://localhost:8084/api/simulations -SansJeton
```

- [ ] `401`, même en appelant le port du service directement.

```powershell
Get-Jeton cherif
```

```powershell
Show-Code http://localhost:8090/api/simulations/1/result -Methode PUT -Corps '{ "scoreGlobal": 20, "niveauEstime": "C2" }'
```

- [ ] `403` : un apprenant ne peut pas changer sa note.

### T6. L'état du service et les tests automatiques

Ouvrir http://localhost:8084/actuator/health

- [ ] `status` vaut `UP`, avec un bloc `messagerie` pour RabbitMQ.

```powershell
mvn test -pl Backend/simulation-service
```

- [ ] `BUILD SUCCESS`, 18 tests.

### Nettoyage

L'application ne propose pas de supprimer un examen. Cette commande le fait pour le compte `cherif` :

```powershell
Reset-Cherif
```

---

## 4. Questions probables

**Comment la note arrive-t-elle ?** `feedback-service` publie `feedback.generated` avec le numéro de l'examen et de l'étape. Mon consommateur range la note. → `consumer/SimulationEventConsumer.java`

**Et si la note arrive avant la fin de l'examen ?** Elle est gardée sur l'étape. Le calcul attend que tout soit terminé. Un test vérifie ce cas : `examenCompletMemeSiUnFeedbackArriveAvantLaFinDeLEtape`.

**Et si le même message arrive deux fois ?** La même note est réécrite sur la même étape. Une fois l'examen `TERMINEE`, le message est ignoré.

**Et si deux messages arrivent en même temps ?** `findByIdForUpdate` pose un verrou en base. Le deuxième attend que le premier ait fini.

**Pourquoi la préparation n'est-elle pas notée ?** L'élève ne parle pas. La moyenne porte sur le monologue et l'échange.

**Les questions du jury, est-ce de l'intelligence artificielle ?** Non, ce sont trois modèles de questions complétés avec le titre et le thème du sujet. → `service/RelanceGenerator.java`

**Que fait votre fallback ?** Il renvoie un sujet marqué indisponible. L'élève peut continuer : bloquer un examen en cours serait pire que cacher un titre.

**Pourquoi un `404` de `content-service` ne déclenche-t-il pas le fallback ?** Le service a répondu : la donnée n'existe pas. Ce n'est pas une panne, et cela ne compte pas pour le circuit breaker. → `clientfeign/FallbackSupport.java`

**Quand il n'y a pas d'utilisateur, avec quel jeton appelez-vous un autre service ?** Avec le jeton du service lui-même, demandé à Keycloak. → `config/FeignConfig.java`

### Dix phrases à savoir par cœur

1. « Un examen a trois étapes, dans un ordre fixe. »
2. « Le chronomètre est calculé par le serveur. »
3. « Les questions du jury viennent du sujet choisi. »
4. « La note est la moyenne des deux étapes orales. »
5. « Une note qui arrive tôt est gardée, une note en retard est attendue. »
6. « Le verrou évite de perdre une note. »
7. « OpenFeign pour lire le sujet, RabbitMQ pour recevoir les notes. »
8. « Si la correction est arrêtée, l'examen continue. »
9. « `409` : bonne demande, mauvais moment. »
10. « À la fin, je publie `simulation.completed`, sans savoir qui l'écoute. »

### Les limites à reconnaître

- La certification n'est pas vérifiée à la création, seulement le sujet.
- `completeStep` ne vérifie pas que l'enregistrement existe. L'application envoie toujours un vrai numéro.
- La durée maximale d'une étape est contrôlée par l'application, pas par le serveur.
- Un apprenant connecté peut lire l'examen d'un autre en changeant le numéro dans l'adresse.

---

## 5. Un vrai commit à faire soi-même

**Le problème :** le statut `ABANDONNEE` existe, et l'application sait l'afficher (« Abandonné »), mais aucune API ne permet d'abandonner un examen.

**Le résultat attendu :** `POST /api/simulations/{id}/abandon` passe un examen `CREEE` ou `EN_COURS` à `ABANDONNEE`. Pour les autres statuts : `409`.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Yessmine_Aissa_Larousse
```

```powershell
git merge origin/develop
```

2. `service/SimulationService.java` : ajouter une méthode `abandon`, sur le modèle de `start`. Utiliser `findForUpdate`, contrôler le statut, renseigner `dateFin`.
3. `controller/SimulationController.java` : ajouter l'adresse, sur le modèle de `/{id}/start`.
4. Ajouter un test dans la classe qui contient `lesEtapesEnvoyeesSontConservees` : abandonner donne `ABANDONNEE`, abandonner une deuxième fois donne `409`.
5. Lancer les tests, puis envoyer avec **son propre compte** :

```powershell
mvn test -pl Backend/simulation-service
```

```powershell
git add Backend/simulation-service
```

```powershell
git commit -m "feat(simulation-service): abandonner un examen blanc"
```

```powershell
git push
```
