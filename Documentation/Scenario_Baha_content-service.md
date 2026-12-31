# Scénario de soutenance : Beha Eddine Cherif, `content-service`

**L'idée à faire passer :** « Mon service est le catalogue de la plateforme. Quatre autres services en dépendent, donc il ne doit pas tomber : il tourne en deux instances, et la gateway passe de l'une à l'autre sans que l'utilisateur le voie. »

Durée visée : 6 à 7 minutes, puis les questions. Répétez une fois avec un chronomètre.

---

## 1. Préparer (10 minutes avant)

Dans PowerShell, à la racine du projet :

```powershell
docker compose up -d
```

```powershell
docker compose ps
```

Tous les services doivent être `healthy`. Chargez ensuite les commandes de la démonstration :

```powershell
.\Documentation\demo-soutenance.ps1
```

| Commande | Effet |
|---|---|
| `Get-Jeton baha` | Demande un jeton à Keycloak et le **copie** pour Swagger |
| `Show-Repartition` | Appelle la gateway 20 fois et montre quelle instance a répondu |
| `Show-Code <url>` | Affiche le code HTTP et le message du service (`-SansJeton`, `-Methode DELETE`) |

**Fenêtres à ouvrir d'avance**

1. http://localhost:4200, connecté avec `baha` (formateur)
2. La même adresse dans une **fenêtre privée**, connecté avec `sarra` (apprenante), page « Exercices »
3. Swagger, directement sur le bon service : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=content-service
4. Eureka : http://localhost:8761
5. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

> **Attention :** un jeton dure **5 minutes**. Lancez `Get-Jeton baha` juste avant l'étape 3, pas pendant la préparation. Si Swagger répond `401`, relancez la commande et collez le nouveau jeton.

---

## 2. Le déroulé

### Étape 1 : présenter le service (45 s)

**Montrer :** Eureka. `CONTENT-SERVICE` a deux instances, `8082` et `8092`.

**Dire :**
> « `content-service` gère le catalogue : les certifications, les sujets d'oral, les exercices et les grilles d'évaluation. Quatre services l'appellent avec OpenFeign : `simulation` pour le sujet d'un examen, `feedback` pour la grille de notation, `progress` pour conseiller des exercices, et `classroom` pour les parcours. »

### Étape 2 : le catalogue dans l'application (1 min 30)

**Faire :**

1. Fenêtre `baha` : **Administration → Exercices → Ajouter**. Titre « Présenter son métier », consigne « Parlez de votre métier idéal pendant une minute. », puis **Enregistrer**.
2. L'exercice apparaît en **Brouillon**.
3. Fenêtre `sarra` : recharger « Exercices ». Il n'y est pas.
4. Fenêtre `baha` : cliquer sur **Publier**.
5. Fenêtre `sarra` : recharger. L'exercice est là, et **Notifications** affiche « Nouvel exercice ».

**Dire :**
> « Un exercice a un cycle de vie : brouillon, publié, archivé. Le formateur prépare tranquillement, l'apprenant ne voit que ce qui est publié. L'application n'appelle jamais mon service directement : tout passe par la gateway. Et à la publication, j'envoie un événement `exercise.published` dans RabbitMQ : tous les apprenants sont prévenus. »

### Étape 3 : l'API et la règle métier dans Swagger (1 min 30)

**Faire :**

1. PowerShell : `Get-Jeton baha`
2. Swagger : **Authorize**, coller avec Ctrl+V, **Authorize**, **Close**.
3. `POST /api/rubrics` → **Try it out**, coller cette grille dont le total fait 90 %, puis **Execute** :

```json
{ "nom": "Grille démo", "niveau": "B2", "criteres": [ { "code": "FLUIDITE", "ponderation": 50 }, { "code": "GRAMMAIRE", "ponderation": 40 } ] }
```

**Résultat :** `400`, « La somme des pondérations d'une grille doit valoir 100 % (actuel : 90.0 %) ».

4. Remplacer `40` par `50`, puis **Execute**.

**Résultat :** `201`, et dans les en-têtes `location: http://localhost:8090/api/rubrics/…`

**Dire :**
> « La somme des critères doit faire 100 %, sinon la note calculée par `feedback-service` serait fausse. L'erreur suit le format standard Problem Details. Quand la création réussit, je renvoie `201` et l'en-tête `Location`, avec l'adresse de la gateway et non celle du conteneur. »

### Étape 4 : la sécurité (45 s)

**Faire :**

```powershell
Show-Code http://localhost:8082/api/exercises -SansJeton
```

→ `401` : même en appelant le port du service, sans passer par la gateway.

```powershell
Get-Jeton sarra
```

```powershell
Show-Code http://localhost:8090/api/exercises/1 -Methode DELETE
```

→ `403` : une apprenante ne peut pas supprimer.

**Dire :**
> « La gateway vérifie le jeton, et mon service le vérifie encore. `401`, on ne sait pas qui vous êtes. `403`, on le sait, mais votre rôle ne suffit pas. »

### Étape 5 : la répartition de charge (45 s)

**Faire :**

```powershell
Show-Repartition
```

→ Les réponses viennent de `8082` et de `8092`. Le partage n'est pas exactement 10/10, et c'est normal.

**Dire :**
> « Deux instances, une seule adresse. La gateway demande la liste à Eureka et en choisit une au hasard, avec `RandomLoadBalancer`. »

### Étape 6 : la panne, le moment fort (1 min 15)

**Faire :**

```powershell
docker stop oraltrain-content
```

```powershell
Show-Repartition
```

→ **20 réponses sur 20**, toutes de `8092`. Aucune erreur.

Montrer que l'application marche toujours (recharger « Exercices »), puis :

```powershell
docker start oraltrain-content
```

**Dire, pendant le redémarrage (environ 20 secondes) :**
> « Je viens d'arrêter un serveur et aucun appel n'a échoué. Si la gateway tombe sur l'instance arrêtée, elle la met de côté pendant 10 secondes, et le filtre `Retry` rejoue l'appel sur l'autre. Je ne rejoue que les `GET` : rejouer un `POST` pourrait créer deux fois la même donnée. »

Relancer `Show-Repartition` : `8082` est revenu.

### Étape 7 : conclure (20 s)

**Montrer :** http://localhost:8082/actuator/health, le bloc `catalogue`.

**Dire :**
> « J'ai ajouté mon propre indicateur de santé : il lit vraiment le catalogue. Si la base ne répond plus, le service passe `DOWN` dans Eureka et ne reçoit plus d'appels. »

**Nettoyer après la soutenance :** supprimer l'exercice « Présenter son métier » et la grille « Grille démo » (`DELETE /api/rubrics/{id}`).

---

## 3. En option

### « Où utilisez-vous OpenFeign ? » (1 min)

```powershell
Get-Jeton baha
```

```powershell
Show-Code http://localhost:8090/api/subjects/1 -Methode DELETE
```

→ `409`, « Ce sujet est utilisé par … examen(s) blanc(s) : archivez-le au lieu de le supprimer »

**Dire :**
> « Avant de supprimer un sujet, je demande à `simulation-service` si un examen l'utilise. J'ai besoin de la réponse tout de suite, donc c'est OpenFeign et pas RabbitMQ. Et si ce service est arrêté, je refuse avec un `503` : une suppression ne s'annule pas. »

### « Et si les deux instances tombent ? »

```powershell
docker stop oraltrain-content oraltrain-content-2
```

```powershell
Show-Code http://localhost:8090/api/exercises
```

→ `503`. Le premier appel prend environ 5 secondes ; ensuite le circuit s'ouvre et la réponse est immédiate.

Dans la fenêtre `sarra`, ouvrir « Mes feedbacks » puis un feedback : la page s'affiche **avec des données partielles**, en 8 secondes environ.

```powershell
docker start oraltrain-content oraltrain-content-2
```

Il faut environ 25 secondes pour retrouver les deux. **Attendez ce retour avant de laisser la parole**, car les examens et les feedbacks de vos camarades utilisent le catalogue.

### « Et avec RabbitMQ, que se passe-t-il si le consommateur est arrêté ? »

```powershell
docker stop oraltrain-notification
```

Publier un exercice dans l'application, puis ouvrir http://localhost:15673 (`guest` / `guest`), **Queues and Streams** : `notification.events.queue` indique **Ready = 1**.

```powershell
docker start oraltrain-notification
```

La notification arrive chez Sarra dès que le service est revenu : le message attendait.

---

## 4. Questions probables

### Sur mon service

**Quelles sont vos entités ?** `Certification`, `SujetOral`, `Exercice`, `GrilleEvaluation` et `CritereEvaluation`. Un sujet appartient à une certification ; un exercice peut avoir un sujet et une grille ; une grille contient ses critères.

**Pourquoi des objets `…UpdateRequest` au lieu de l'entité ?** Un champ absent veut dire « ne pas modifier ». Avec l'entité, un champ oublié effaçait la valeur enregistrée. → `dto/ExerciceUpdateRequest.java`, `ContentService.updateExercise`

**Que se passe-t-il si on supprime une grille utilisée par un exercice ?** La base refuse, et je renvoie `409` avec un message clair, sans montrer l'erreur SQL. → `exception/GlobalExceptionHandler.java`

**Quels codes HTTP utilisez-vous ?** `201` création, `204` suppression, `400` données invalides, `401`/`403` sécurité, `404` inconnu, `409` conflit (par exemple un code de certification déjà pris).

**Quels événements publiez-vous ?** Deux : `exercise.published` et `subject.published`. Ils partent une seule fois, quand l'état passe à « Publié ». Un brouillon, une modification ou une deuxième publication n'envoie rien. → `ContentService.vientDEtrePublie`, `producer/ContentProducer.java`

**Comment savez-vous qui prévenir ?** Je ne le sais pas, et ce n'est pas mon rôle : le catalogue ne connaît pas les apprenants. `notification-service` reçoit l'événement et demande la liste à `user-service`.

**Et si RabbitMQ est arrêté ?** L'exercice est publié quand même, en 8 secondes environ. Seule la notification est perdue, et l'erreur est notée dans les journaux. Mon service reste `UP`. → `config/MessagerieHealthIndicator.java`

**Où utilisez-vous OpenFeign ?** Dans `deleteSubject`. Avant de supprimer un sujet, je demande à `simulation-service` combien d'examens l'utilisent. S'il y en a, je réponds `409`. → `clientfeign/SimulationClient.java`

**Pourquoi refuser quand `simulation-service` est arrêté ?** Une suppression ne s'annule pas. Dans le doute, je refuse avec un `503`. → `clientfeign/SimulationClientFallback.java`

**`content` appelle `simulation`, et `simulation` appelle `content` : est-ce un problème ?** Non, ce ne sont pas les mêmes opérations. Lire un sujet ne déclenche jamais l'appel vers `simulation`, donc il n'y a pas de boucle.

**Les deux instances partagent-elles les données ?** Oui, la même base MySQL `content_db`. Sinon, un exercice créé sur l'une serait invisible sur l'autre. La deuxième démarre après la première, qui crée les tables.

**Comment testez-vous ?** 17 tests avec MockMvc : `401`, `403`, `404`, la règle des 100 %, la modification partielle, les événements envoyés, et la suppression d'un sujet utilisé, libre, ou sans réponse de `simulation-service`. → `mvn test -pl Backend/content-service`

### Sur la répartition et les pannes

**Où est configuré le choix aléatoire ?** Dans la gateway, pour ce service seulement : `ContentLoadBalancerConfig.java`, activé par `@LoadBalancerClient` dans `ApiGatewayApplication.java`. Les autres services gardent le *round robin* par défaut.

**Pourquoi mettre une instance de côté ?** Une instance arrêtée reste un moment dans la liste d'Eureka. Avec un choix au hasard, la gateway pouvait la reprendre plusieurs fois de suite et répondre `503`. Elle retient donc celle qui a refusé la connexion et l'évite 10 secondes. → `InstancesEnPanneSupplier.java`

**Que veut dire `lb://CONTENT-SERVICE` ?** « Demande l'adresse à Eureka et répartis. » Aucune adresse n'est écrite en dur.

**À quoi sert le circuit breaker en plus du `Retry` ?** `Retry` règle une panne d'une instance. Le circuit breaker évite d'attendre un service entièrement arrêté : après plusieurs échecs, il répond `503` tout de suite pendant 10 secondes, puis réessaie.

**Pourquoi une instance arrêtée reste-t-elle un moment dans Eureka ?** Si elle s'arrête brutalement, Eureka attend la fin de son bail. C'est pour cela que la gateway a aussi un délai de connexion d'une seconde et le `Retry`.

### Sur Keycloak et Docker

**Où sont lus les rôles ?** Dans le jeton, `realm_access.roles` et `resource_access.gateway.roles`. Je les transforme en `ROLE_admin` et `ROLE_user`. → `config/SecurityConfig.java`

**Comment vérifier un jeton sans appeler Keycloak à chaque requête ?** Par sa signature : le service lit une fois les clés publiques de Keycloak, puis vérifie seul.

**Pourquoi deux adresses Keycloak dans `docker-compose.yml` ?** Le jeton porte l'adresse vue par le navigateur (`localhost:8099`). Dans Docker, `localhost` serait le conteneur lui-même, donc les clés sont lues sur `keycloak:8099`.

**À quoi servent les `healthcheck` ?** `depends_on` seul attend que le conteneur démarre, pas qu'il soit prêt. Avec `service_healthy`, un service attend que MySQL et le Config Server répondent vraiment.

### Les limites (mieux vaut les dire soi-même)

- **Le filtre des exercices se fait en Java**, après avoir lu toute la table. C'est suffisant pour un petit catalogue ; sinon, j'écrirais une requête dans le repository.
- **C'est l'application qui demande les exercices publiés** (`?statut=PUBLIE`). Un apprenant qui appelle l'API sans ce filtre voit aussi les brouillons. Je le corrigerais dans le service, selon le rôle.
- **Si RabbitMQ est arrêté au moment de publier, l'annonce est perdue.** Pour ne rien perdre, il faudrait enregistrer l'événement en base et le renvoyer plus tard.
- **Une grille sans aucun critère est acceptée** : la règle des 100 % ne s'applique que s'il y a des critères.

---

## 5. Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| `401` dans Swagger ou PowerShell | Le jeton a expiré : `Get-Jeton baha`, puis le coller à nouveau |
| `Show-Repartition` montre une seule instance | L'autre démarre encore : attendre 20 secondes |
| `503` partout | `docker compose ps`, puis `docker compose up -d` |
| Swagger s'ouvre sur un autre service | Choisir `content-service` dans la liste, en haut |
| Une page reste en chargement | La recharger |

**À ne pas faire :** ouvrir `http://localhost:8090/api/content/hello` dans le navigateur. Sans jeton, la réponse est `401`. Si cela arrive, dites que c'est normal : la gateway protège toutes les API.
