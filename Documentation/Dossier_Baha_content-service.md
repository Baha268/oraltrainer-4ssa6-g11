# Dossier complet : Beha Eddine Cherif, `content-service`

Tout ce qu'il faut savoir sur cette partie : le code, les données, les API et les tests.
Pour le jour J, le texte à dire est dans [Scenario_Baha_content-service.md](Scenario_Baha_content-service.md).

---

## 1. En 30 secondes

`content-service` est le **catalogue** de la plateforme. Il contient ce que l'élève travaille (sujets et exercices) et ce qui sert à le noter (certifications et grilles).

Quatre autres services en dépendent. Sa valeur ajoutée est donc de **ne pas tomber** : il tourne en deux instances, et la gateway passe de l'une à l'autre sans que l'utilisateur le voie.

| | |
|---|---|
| **Ports** | `8082` et `8092`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `content_db`, **partagée par les deux instances** |
| **Branche Git** | `Sherif-Bahaeddine` |
| **Dans l'application** | Menu **Exercices**, et Administration → **Sujets**, **Exercices**, **Certifications** |

---

## 2. Les données

```text
GrilleEvaluation 1 ──── * CritereEvaluation   (critère, pondération)
        │
        ├──── * Certification 1 ──── * SujetOral 1 ──── * Exercice
        └──────────────────────────────────────────────── * Exercice
```

| Entité | Contient | À retenir |
|---|---|---|
| `Certification` | code, libellé, langue, niveau visé, niveau minimal | Le `code` est unique |
| `SujetOral` | titre, thème, consigne, temps de préparation, statut | Sert aux examens blancs |
| `Exercice` | titre, consigne, type, niveau, étiquettes, statut | Sert à l'entraînement |
| `GrilleEvaluation` | nom, niveau, critères | Sert à calculer la note |
| `CritereEvaluation` | critère, pondération | Le total d'une grille fait **100 %** |

**Le cycle de vie :** un sujet ou un exercice est `BROUILLON`, puis `PUBLIE`, puis `ARCHIVE`. L'élève ne voit que ce qui est publié.

---

## 3. Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/content-service/src/main/java/com/oraltrainer/contentservice/`

| Fichier | Rôle |
|---|---|
| `controller/ExerciceController.java` et les trois autres | Reçoivent les requêtes HTTP. `@PreAuthorize` réserve les écritures aux formateurs |
| `service/ContentService.java` | **Le cœur** : toutes les règles métier |
| `dto/ExerciceUpdateRequest.java` et les autres `…UpdateRequest` | Un champ absent veut dire « ne pas modifier » |
| `clientfeign/SimulationClient.java` | **L'appel OpenFeign** vers `simulation-service` |
| `clientfeign/SimulationClientFallback.java` | La réponse `503` quand il est arrêté |
| `config/FeignConfig.java` | Transmet le jeton de l'utilisateur |
| `producer/ContentProducer.java` | Crée les deux événements RabbitMQ |
| `producer/OralEventPublisher.java` | Les envoie après la validation en base |
| `config/CatalogueHealthIndicator.java` | L'indicateur de santé `catalogue` |
| `config/DataInitializer.java` | Les données de départ |
| `config/SecurityConfig.java` | Vérifie le jeton Keycloak et lit les rôles |
| `exception/GlobalExceptionHandler.java` | Transforme les exceptions en réponses `400`, `404`, `409`, `503` |

**La répartition de charge est dans la gateway :** `Backend/api-gateway/src/main/java/com/oraltrainer/apigateway/config/`

| Fichier | Rôle |
|---|---|
| `ContentLoadBalancerConfig.java` | Choisit une instance au hasard |
| `InstancesEnPanneSupplier.java` | Met de côté pendant 10 secondes une instance qui ne répond pas |

**S'il n'y a que cinq minutes pour réviser**, lire dans `ContentService.java` : `validateRubricWeights`, `deleteSubject` et `vientDEtrePublie`.

---

## 4. Ce qui se passe, étape par étape

### Publier un exercice : `changeExerciseStatus`

1. Lire l'exercice. Inconnu ? → `404`
2. Passer le statut à `PUBLIE` et enregistrer.
3. Il vient d'être publié ? Envoyer `exercise.published` après la validation en base.
4. `notification-service` reçoit l'événement, demande la liste des élèves à `user-service` et les prévient.

Publier une deuxième fois n'envoie rien.

### Créer une grille : `createRubric`

1. Additionner les pondérations.
2. Le total ne fait pas 100 % ? → `400`
3. Sinon, enregistrer → `201`, avec l'adresse de la grille dans l'en-tête `Location`.

### Supprimer un sujet : `deleteSubject`

1. Lire le sujet. Inconnu ? → `404`
2. Demander à `simulation-service`, avec OpenFeign, combien d'examens l'utilisent.
3. Au moins un ? → `409`, « archivez-le au lieu de le supprimer »
4. Pas de réponse ? → `503`, et rien n'est supprimé.
5. Aucun examen → suppression, `204`

Sans cette vérification, l'examen de l'élève ne pourrait plus s'ouvrir.

### Un appel quand une instance est arrêtée

1. La gateway demande à Eureka les adresses de `CONTENT-SERVICE`, et en choisit une.
2. La connexion échoue ? Elle met cette instance de côté pendant 10 secondes.
3. Le filtre `Retry` rejoue l'appel sur l'autre instance. **Seulement pour les `GET`** : rejouer un `POST` pourrait créer deux fois la même donnée.
4. Les deux sont arrêtées ? Le circuit breaker répond `503`.

---

## 5. Les échanges avec les autres services

**J'appelle un service avec OpenFeign :**

| Vers | Appel | Pour quoi | S'il est arrêté |
|---|---|---|---|
| `simulation-service` | `GET /api/simulations/usage?subjectId=…` | Savoir si un sujet est utilisé avant de le supprimer | Suppression refusée (`503`) |

**Quatre services m'appellent :**

| Service | Ce qu'il lit | Si je suis arrêté |
|---|---|---|
| `simulation-service` | Le sujet et la certification | L'examen continue, sans le détail du sujet |
| `feedback-service` | L'exercice et sa grille | Il note avec une grille par défaut |
| `progress-service` | La certification et les exercices | L'attestation est refusée (`503`), les conseils sont vides |
| `classroom-service` | Le sujet d'un parcours | L'ajout du parcours est refusé (`503`) |

**RabbitMQ :** je publie `exercise.published` et `subject.published`. Je ne consomme rien.

---

## 6. Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=content-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/exercises` | Lister, filtres `tags`, `niveau` et `statut` | Tous |
| `GET /api/subjects` | Lister, filtres `certificationId` et `statut` | Tous |
| `GET /api/certifications`, `GET /api/rubrics` | Lister | Tous |
| `GET …/{id}` | Lire un élément | Tous |
| `POST` sur les quatre | Créer | Formateur |
| `PUT …/{id}` | Modifier | Formateur |
| `PUT /api/exercises/{id}/publish`, `/archive` | **Publier**, archiver | Formateur |
| `PUT /api/subjects/{id}/publish`, `/archive` | **Publier**, archiver | Formateur |
| `DELETE …/{id}` | Supprimer. Un sujet utilisé dans un examen est refusé (`409`) | Formateur |
| `GET /api/content/hello` | Dire quelle instance répond | Tous |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 7. Tout tester à la main

**D'abord**, la partie B du guide, tests **B1 à B9** : [Guide_Test_Manuel_Baha_Hedi.md](Guide_Test_Manuel_Baha_Hedi.md). Elle couvre la publication, les certifications, les sujets, la règle des 100 %, la sécurité et les pannes.

**Ensuite**, ces tests complémentaires. Dans PowerShell, à la racine du projet :

```powershell
.\Documentation\demo-soutenance.ps1
```

```powershell
Get-Jeton baha
```

### T1. Les filtres

```powershell
Show-Code "http://localhost:8090/api/exercises?niveau=C1"
```

- [ ] `200`. Ajouter `-Detail` à la fin de la commande pour voir la liste.

```powershell
Show-Code http://localhost:8090/api/exercises/abc
```

- [ ] `400` : `abc` n'est pas un numéro.

### T2. Le message attend dans RabbitMQ

```powershell
docker stop oraltrain-notification
```

```powershell
Show-Code http://localhost:8090/api/exercises -Methode POST -Corps '{ "titre": "Exercice test", "type": "MONOLOGUE", "niveau": "B1", "statut": "PUBLIE" }' -Detail
```

- [ ] `201` : la publication marche même si personne n'écoute. Noter l'`id`.

```powershell
Show-Files
```

- [ ] `notification.events.queue` a **1 en attente**, 0 consommateur.

```powershell
docker start oraltrain-notification
```

Attendre 20 secondes, puis relancer `Show-Files`.

- [ ] La file est vide. Un élève connecté reçoit « Nouvel exercice ».

Supprimer l'exercice, avec son numéro à la place de `12` :

```powershell
$n = 12
```

```powershell
Show-Code "http://localhost:8090/api/exercises/$n" -Methode DELETE
```

- [ ] `204`

### T3. OpenFeign : protéger un sujet utilisé

```powershell
Show-Code http://localhost:8090/api/subjects/1 -Methode DELETE
```

- [ ] `409`, « Ce sujet est utilisé par … examen(s) blanc(s) : archivez-le au lieu de le supprimer »

```powershell
docker stop oraltrain-simulation
```

```powershell
Show-Code http://localhost:8090/api/subjects/1 -Methode DELETE
```

- [ ] Après 6 secondes, `503`, « simulation-service ne répond pas pour le moment… ». Rien n'est supprimé.

```powershell
Show-Code http://localhost:8090/api/subjects
```

- [ ] `200` : le reste du catalogue marche toujours.

```powershell
docker start oraltrain-simulation
```

- [ ] Environ 20 secondes plus tard, la suppression redonne `409`.

### T4. L'état des deux instances

Ouvrir http://localhost:8082/actuator/health et http://localhost:8092/actuator/health

- [ ] Les deux affichent `UP`, avec **le même nombre** de sujets et d'exercices : elles partagent la base.

### Tests automatiques

```powershell
mvn test -pl Backend/content-service
```

- [ ] `BUILD SUCCESS`, 17 tests.

---

## 8. Les dix phrases à savoir par cœur

1. « Mon service est le catalogue : quatre services en dépendent. »
2. « Il tourne en deux instances qui partagent la même base. »
3. « Eureka donne les adresses, la gateway en choisit une au hasard. »
4. « Si une instance tombe, elle est mise de côté 10 secondes. »
5. « Je ne rejoue que les `GET`, jamais un `POST`. »
6. « Une grille doit faire 100 %, sinon la note serait fausse. »
7. « Un exercice est brouillon, publié ou archivé. »
8. « À la publication, j'envoie un événement, une seule fois. »
9. « OpenFeign avant de supprimer : j'ai besoin de la réponse tout de suite. »
10. « RabbitMQ après avoir publié : personne n'a besoin d'attendre. »

---

## 9. Un vrai commit à faire soi-même

**Le problème :** `POST /api/rubrics` accepte une grille **sans aucun critère**. La règle des 100 % ne s'applique que s'il y a des critères, donc cette grille ne peut servir à noter personne.

**Le résultat attendu :** `"criteres": []` doit donner `400`, « Une grille doit contenir au moins un critère », et rien ne doit être enregistré.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Sherif-Bahaeddine
```

```powershell
git merge origin/develop
```

2. `service/ContentService.java`, méthode `validateRubricWeights` : au lieu de sortir de la méthode quand la liste est vide, lever une `IllegalArgumentException`, comme pour le total. Dans `updateRubric`, une liste absente veut toujours dire « ne pas modifier » : ce contrôle existe déjà.
3. `ContentCrudTest.java` : compléter `erreursMetier`, ou écrire un nouveau test, pour vérifier le `400`.
4. Lancer les tests, puis envoyer :

```powershell
mvn test -pl Backend/content-service
```

```powershell
git add Backend/content-service
```

```powershell
git commit -m "fix(content-service): refuser une grille sans critere"
```

```powershell
git push
```

---

## 10. Les limites à reconnaître

- Une grille sans critère est acceptée (voir le point 9).
- C'est l'application qui demande les exercices publiés. Un élève qui appelle l'API sans le filtre `statut=PUBLIE` voit aussi les brouillons.
- Le filtre des exercices se fait en Java, après avoir lu toute la table.
- Seuls les sujets sont vérifiés avant une suppression. Un exercice ou une certification déjà utilisés ailleurs ne le sont pas.
- Si RabbitMQ est arrêté au moment de publier, l'exercice est publié mais l'annonce est perdue.
- Les deux instances partagent une seule base MySQL : si elle tombe, les deux tombent.
