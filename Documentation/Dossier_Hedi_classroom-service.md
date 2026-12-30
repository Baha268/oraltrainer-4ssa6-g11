# Dossier complet : Med Hedi Guidara, `classroom-service`

Tout ce qu'il faut savoir sur cette partie : le code, les données, les API et les tests.
Pour le jour J, le texte à dire est dans [Scenario_Hedi_classroom-service.md](Scenario_Hedi_classroom-service.md).

---

## 1. En 30 secondes

`classroom-service` permet à un formateur de gérer ses classes : il crée une classe dans un établissement, inscrit des apprenants, leur donne un parcours à préparer et leur écrit des commentaires.

Sa valeur ajoutée est le **tableau de bord** : il réunit les données de trois services et reste utilisable quand l'un d'eux est arrêté.

| | |
|---|---|
| **Port** | `8089`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `classroom_db` |
| **Branche Git** | `Med-Hedi-guidara` |
| **Dans l'application** | Menu **Classes**, et Administration → **Classes** et **Établissements** |

---

## 2. Les données

```text
Etablissement 1 ──── * Classe 1 ──── * Inscription          (apprenantId)
                              ├───── * ParcoursAssigne      (certificationId, subjectIds)
                              └───── * CommentaireFormateur (formateurId, apprenantId, feedbackId)
```

| Entité | Contient | À retenir |
|---|---|---|
| `Etablissement` | nom, adresse, ville | Ne se supprime pas s'il contient des classes |
| `Classe` | nom, niveau, année, `formateurId`, statut | Statuts `OUVERTE`, `FERMEE`, `ARCHIVEE` |
| `Inscription` | `apprenantId`, date, statut | Unique pour une classe et un apprenant |
| `ParcoursAssigne` | `certificationId`, `subjectIds`, dates | Ce que la classe doit préparer |
| `CommentaireFormateur` | texte, auteur, destinataire, date | Lu par l'apprenant dans « Ma classe » |

**Le point important :** `formateurId`, `apprenantId`, `certificationId` et `subjectIds` sont de simples numéros. Les vraies données sont dans `user-service` et `content-service`. C'est la règle « une base par service ».

---

## 3. Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/classroom-service/src/main/java/com/oraltrainer/classroomservice/`

| Fichier | Rôle |
|---|---|
| `controller/ClasseController.java` | Reçoit les requêtes HTTP. `@PreAuthorize` réserve les écritures aux formateurs |
| `service/ClassroomService.java` | **Le cœur** : toutes les règles métier |
| `clientfeign/UserClient.java`, `ProgressClient.java`, `ContentClient.java` | Les trois appels vers les autres services |
| `clientfeign/…Fallback.java` | Ce qu'on fait quand un service ne répond pas |
| `clientfeign/RemoteErrorDecoder.java` | Traduit l'erreur reçue : un `404` distant reste un `404` |
| `config/FeignConfig.java` | Transmet le jeton de l'utilisateur aux autres services |
| `producer/ClassroomProducer.java` | Crée les deux événements RabbitMQ |
| `producer/OralEventPublisher.java` | Les envoie après la validation en base |
| `config/SecurityConfig.java` | Vérifie le jeton Keycloak et lit les rôles |
| `exception/GlobalExceptionHandler.java` | Transforme les exceptions en réponses `400`, `404`, `409`, `503` |

**S'il n'y a que cinq minutes pour réviser**, lire dans `ClassroomService.java` : `getDashboard`, `addEnrollment` et `addPath`.

---

## 4. Ce qui se passe, étape par étape

### Ouvrir le tableau de bord : `getDashboard`

1. Lire la classe dans `classroom_db`, et garder les inscriptions actives.
2. Demander le nom du formateur et de chaque apprenant à `user-service`.
3. Demander tous les résultats à `progress-service`, en **un seul appel**.
4. Calculer la moyenne de la classe et la liste des apprenants à accompagner.
5. Si un service n'a pas répondu, mettre `donneesPartielles` à `true`. Sans aucun résultat, la moyenne vaut `null`, jamais `0`.

### Inscrire un apprenant : `addEnrollment`

1. Déjà inscrit ? → `409`
2. Classe non ouverte ? → `409`
3. Apprenant inconnu de `user-service` ? → `404`
4. Sinon, enregistrer → `201`

### Assigner un parcours : `addPath`

1. Vérifier chaque sujet auprès de `content-service`. Inconnu → `404` ; service arrêté → `503`, et rien n'est enregistré.
2. Enregistrer le parcours.
3. Après la validation en base, publier `class.path.assigned` avec la liste des apprenants.
4. `notification-service` reçoit l'événement et prévient chaque apprenant.

### Écrire un commentaire : `addComment`

1. Enregistrer le commentaire.
2. Publier `trainer.comment.added`. L'apprenant reçoit le texte en notification.

---

## 5. Les appels vers les autres services

| Vers | Appel | Si le service est arrêté |
|---|---|---|
| `user-service` | `GET /api/users/{id}` | On affiche « Utilisateur n° 1 » |
| `progress-service` | `GET /api/progress/summary?userIds=…` | Les résultats sont annoncés indisponibles |
| `content-service` | `GET /api/subjects/{id}` | L'ajout du parcours est refusé (`503`) |

Dans l'autre sens, `progress-service` appelle `GET /api/classes/by-learner/{userId}` pour savoir quel formateur prévenir en cas d'alerte.

---

## 6. Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=classroom-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/establishments`, `/{id}` | Lire | Tous |
| `POST /api/establishments` | Créer | Formateur |
| `PUT`, `DELETE /api/establishments/{id}` | Modifier, supprimer | Formateur |
| `GET /api/classes` | Lister, filtres `establishmentId` et `formateurId` | Tous |
| `GET /api/classes/{id}` | Lire une classe | Tous |
| `GET /api/classes/{id}/dashboard` | **Tableau de bord** | Tous |
| `GET /api/classes/by-learner/{userId}` | Classes d'un apprenant | Tous |
| `POST /api/classes` | Créer | Formateur |
| `PUT`, `DELETE /api/classes/{id}` | Modifier, supprimer | Formateur |
| `PUT /api/classes/{id}/close` | Fermer | Formateur |
| `GET`, `POST /api/classes/{id}/enrollments` | Lire, inscrire | Tous / Formateur |
| `DELETE /api/classes/{id}/enrollments/{id}` | Désinscrire | Formateur |
| `GET`, `POST /api/classes/{id}/paths` | Lire, assigner | Tous / Formateur |
| `PUT`, `DELETE /api/classes/{id}/paths/{id}` | Modifier, retirer | Formateur |
| `GET`, `POST /api/classes/{id}/comments` | Lire, écrire | Tous / Formateur |
| `PUT`, `DELETE /api/classes/{id}/comments/{id}` | Modifier, supprimer | Formateur |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 7. Tout tester à la main

**D'abord**, la partie C du guide, tests **C1 à C11** : [Guide_Test_Manuel_Baha_Hedi.md](Guide_Test_Manuel_Baha_Hedi.md). Elle couvre les classes, les inscriptions, les notifications et les pannes.

**Ensuite**, ces tests complémentaires, avec le compte `rim` :

### H1. Les établissements

1. **Administration → Établissements → Ajouter**, puis **Enregistrer** sans rien remplir.
   - [ ] « Ce champ est obligatoire. » sous le nom et la ville. L'adresse est facultative.
2. Nom « Institut test », adresse « Rue 1 », ville « Tunis », **Enregistrer**.
   - [ ] « Élément créé. »
3. **Modifier**, changer la ville en « Sousse », **Enregistrer**.
   - [ ] La ville change et l'adresse est conservée.

### H2. Le lien entre établissement et classe

1. **Administration → Classes → Ajouter** : « Classe test », B1, Rim Douss, **Institut test**.
2. **Établissements**, supprimer « Institut test ».
   - [ ] Refus : « Cet établissement contient encore des classes : supprimez-les ou déplacez-les d'abord »

### H3. Modifier et fermer une classe

1. **Classes**, « Classe test », **Modifier** : niveau B2, **Enregistrer**.
   - [ ] Le niveau change ; l'établissement et l'année restent.
2. **Fermer**, puis **Modifier** le nom et **Enregistrer**.
   - [ ] Le statut reste **Fermée** : modifier une classe ne la rouvre pas.

### H4. Les données invalides

```powershell
.\Documentation\demo-soutenance.ps1
```

```powershell
Show-Code http://localhost:8090/api/establishments -Methode POST -Corps '{ "nom": "", "ville": "Tunis" }'
```

- [ ] `400`, « nom : must not be blank »

```powershell
Show-Code http://localhost:8090/api/classes/999
```

- [ ] `404`, « Classe introuvable : id=999 »

```powershell
Show-Code http://localhost:8090/api/classes/1/paths -Methode POST -Corps '{ "certificationId": 1, "subjectIds": [999] }'
```

- [ ] `404`, « Sujet oral introuvable : id=999 »

### H5. L'état du service

Ouvrir http://localhost:8089/actuator/health

- [ ] `status` vaut `UP`, avec un bloc `messagerie` pour RabbitMQ.

### Nettoyage

Supprimer « Classe test », **puis** « Institut test ».

- [ ] Les deux suppressions réussissent.

### Tests automatiques

```powershell
mvn test -pl Backend/classroom-service
```

- [ ] `BUILD SUCCESS`, 15 tests.

---

## 8. Les dix phrases à savoir par cœur

1. « Je stocke des identifiants, pas les données des autres services. »
2. « Le tableau de bord réunit ma base, `user-service` et `progress-service`. »
3. « OpenFeign trouve les services par leur nom dans Eureka. »
4. « Un seul appel ramène les résultats de toute la classe. »
5. « `404` veut dire que la donnée n'existe pas ; ce n'est pas une panne. »
6. « Mes trois fallbacks sont différents, selon ce qui manque. »
7. « Je n'affiche jamais une fausse moyenne : `null`, pas `0`. »
8. « J'utilise RabbitMQ quand le formateur n'a pas besoin d'attendre. »
9. « L'événement part après la validation en base. »
10. « Une double inscription est bloquée par le code et par la base. »

---

## 9. Un vrai commit à faire soi-même

**Le problème :** `POST /api/classes/{id}/paths` accepte une certification qui n'existe pas. Seuls les sujets sont vérifiés.

**Le résultat attendu :** `"certificationId": 999` doit donner `404`, et rien ne doit être enregistré.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Med-Hedi-guidara
```

```powershell
git merge origin/develop
```

2. `dto/` : créer `CertificationDto`, avec au moins `id` et `libelle`. S'inspirer de `SujetOralDto`.
3. `clientfeign/ContentClient.java` : ajouter l'appel `GET /api/certifications/{id}`.
4. `clientfeign/ContentClientFallback.java` : il n'a qu'une méthode, écrite avec une lambda. Avec deux méthodes, il faut une classe anonyme, comme dans `RecordingClientFallback` de `feedback-service`.
5. `service/ClassroomService.java` : dans `addPath` et `updatePath`, vérifier la certification avant les sujets.
6. `ClassroomCrudTest.java` : ajouter un test où `contentClient` lève `ResourceNotFoundException`, et vérifier le `404`.
7. Lancer les tests, puis envoyer avec **son propre compte** :

```powershell
mvn test -pl Backend/classroom-service
```

```powershell
git add Backend/classroom-service
```

```powershell
git commit -m "feat(classroom-service): verifier la certification d'un parcours"
```

```powershell
git push
```

C'est un petit changement, mais il touche OpenFeign, un fallback, une règle métier et un test. Celui qui l'a écrit peut répondre à presque toutes les questions sur ce service.

---

## 10. Les limites à reconnaître

- La certification d'un parcours n'est pas vérifiée (voir le point 9).
- Une classe **fermée** refuse les inscriptions, mais accepte encore un parcours ou un commentaire.
- Par l'API, on peut inscrire un formateur comme apprenant, ou commenter quelqu'un qui n'est pas dans la classe.
- Les noms sont lus un par un dans `user-service`.
- Un apprenant connecté peut lire une classe qui n'est pas la sienne en changeant le numéro dans l'adresse.
