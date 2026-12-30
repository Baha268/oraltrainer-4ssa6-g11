# Scénario de soutenance : Med Hedi Guidara, `classroom-service`

**L'idée à faire passer :** « Mon service réunit les informations de plusieurs services dans un seul tableau de bord. Si l'un d'eux tombe, la page reste utilisable et dit honnêtement ce qui manque. »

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
| `Get-Jeton rim` | Demande un jeton à Keycloak (valable **5 minutes**) |
| `Show-Code <url>` | Affiche le code HTTP et le message du service |

**Fenêtres à ouvrir d'avance**

1. http://localhost:4200, connecté avec `rim` (formatrice)
2. La même adresse dans une **fenêtre privée**, connecté avec `sarra` (apprenante), page « Accueil »
3. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

---

## 2. Le déroulé

### Étape 1 : présenter le service (30 s)

**Montrer :** fenêtre `rim`, page **Classes**.

**Dire :**
> « `classroom-service` gère les établissements, les classes, les inscriptions, les parcours à préparer et les commentaires du formateur. Il appelle trois services avec OpenFeign : `user` pour les noms, `progress` pour les résultats et `content` pour vérifier les sujets. Et il publie des événements dans RabbitMQ. »

### Étape 2 : créer une classe (1 min)

**Faire :**

1. **Administration → Classes → Ajouter**.
2. Nom « Groupe démo », niveau B1, formateur **Rim Douss**, établissement **ESPRIT - Pôle Langues**, puis **Enregistrer**.
3. Menu **Classes**, ouvrir « Groupe démo ». Il n'y a encore aucun apprenant.

**Dire :**
> « Avant d'enregistrer la classe, mon service demande à `user-service` si le formateur existe. S'il n'existe pas, la réponse est `404` et rien n'est créé. »

### Étape 3 : inscrire une apprenante (1 min)

**Faire :** dans « Inscrire un apprenant », choisir **Sarra Ben Ali**, puis **Inscrire**.

**Résultat :** sa ligne apparaît avec son nom, son niveau, sa moyenne, sa tendance et ses alertes. La moyenne de la classe est calculée.

**Dire :**
> « Je n'ai enregistré que l'identifiant de Sarra. Son nom vient de `user-service`, ses résultats de `progress-service`. Chaque service garde ses données, et mon tableau de bord les réunit. »

### Étape 4 : prévenir l'apprenante avec RabbitMQ (1 min 15)

**Faire :**

1. « Assigner un parcours » : cocher le sujet, choisir une date limite, **Assigner**.
2. « Écrire un commentaire » : choisir Sarra, écrire « Bon travail, continuez. », **Envoyer**.
3. Fenêtre `sarra` : recharger la page et ouvrir **Notifications**.

**Résultat :** deux nouvelles notifications, « Commentaire de votre formateur » et « Nouveau parcours assigné ».

**Dire :**
> « Ici, c'est asynchrone. Je publie `class.path.assigned` et `trainer.comment.added`, et `notification-service` s'occupe du reste. S'il est arrêté, le message attend dans la file : le formateur n'est jamais bloqué. »

### Étape 5 : les règles métier (45 s)

**Faire :**

```powershell
Get-Jeton rim
```

```powershell
Show-Code http://localhost:8090/api/classes/1/enrollments -Methode POST -Corps '{ "apprenantId": 1 }'
```

→ `409`, « L'apprenant id=1 est déjà inscrit dans cette classe »

```powershell
Show-Code http://localhost:8090/api/classes -Methode POST -Corps '{ "nom": "Test", "niveau": "B1", "formateurId": 999 }'
```

→ `404`, « Utilisateur introuvable : id=999 »

**Dire :**
> « `409`, la demande est correcte mais elle contredit l'état actuel. `404`, la ressource n'existe pas. Le deuxième message vient de `user-service` : mon service le transmet tel quel, car ce n'est pas une panne. »

### Étape 6 : la panne, le moment fort (1 min 30)

**Faire :**

```powershell
docker stop oraltrain-progress
```

Fenêtre `rim` : recharger la page de la classe. **Attendre environ 6 secondes.**

**Résultat :** le nom de Sarra est toujours là. Un bandeau annonce qu'un service ne répond pas, la moyenne devient « indisponible » et sa ligne indique « Résultats indisponibles ».

```powershell
docker start oraltrain-progress
```

**Dire, pendant le redémarrage (environ 25 secondes) :**
> « La page ne tombe pas avec `progress-service`. OpenFeign abandonne après quelques secondes, et mon fallback prend le relais. Je n'affiche pas zéro : zéro voudrait dire que l'élève a de mauvaises notes. Je dis que l'information manque. Après plusieurs échecs, le circuit breaker s'ouvre et la page répond tout de suite. »

Recharger la page : la moyenne est revenue.

### Étape 7 : conclure et nettoyer (20 s)

**Faire :** **Administration → Classes**, ligne « Groupe démo », **Supprimer**, puis confirmer.

**Dire :**
> « La classe part avec ses inscriptions, ses parcours et ses commentaires. Sarra, elle, n'est pas touchée : elle appartient à `user-service`. »

---

## 3. En option

**La sécurité**

```powershell
Show-Code http://localhost:8089/api/classes -SansJeton
```

→ `401`, même en appelant le port du service directement.

```powershell
Get-Jeton sarra
```

```powershell
Show-Code http://localhost:8090/api/classes/1 -Methode DELETE
```

→ `403` : une apprenante ne peut pas supprimer une classe.

**La classe fermée** (avant l'étape 7) : **Administration → Classes → Fermer** sur « Groupe démo », puis, avec le numéro de la classe lu dans l'adresse de sa page :

```powershell
Show-Code http://localhost:8090/api/classes/NUMERO/enrollments -Methode POST -Corps '{ "apprenantId": 3 }'
```

→ `409`, « La classe n'est plus ouverte aux inscriptions (statut : FERMEE) »

---

## 4. Questions probables

### Sur mon service

**Quelles sont vos entités ?** `Etablissement`, `Classe`, `Inscription`, `ParcoursAssigne` et `CommentaireFormateur`. Une classe appartient à un établissement et contient ses inscriptions, ses parcours et ses commentaires.

**Pourquoi stocker `apprenantId` et pas l'apprenant ?** L'apprenant appartient à `user-service`, qui a sa propre base. Si je copiais son nom, il deviendrait faux dès qu'il change.

**Comment empêchez-vous une double inscription ?** Deux protections : le service vérifie et répond `409`, et la base a une contrainte d'unicité sur la classe et l'apprenant, au cas où deux demandes arrivent en même temps. → `ClassroomService.addEnrollment`, `entity/Inscription.java`

**Qui est « à accompagner » ?** Un apprenant dont la tendance est en baisse, ou qui a une alerte ouverte. → `ClassroomService.getDashboard`

**Comment testez-vous ?** 15 tests : la sécurité, les règles métier, l'événement envoyé, et le tableau de bord quand les autres services sont arrêtés. → `mvn test -pl Backend/classroom-service`

### Sur OpenFeign et les pannes

**Comment OpenFeign trouve-t-il les autres services ?** Par leur nom dans Eureka, par exemple `@FeignClient(name = "progress-service")`. Aucune adresse n'est écrite.

**Pourquoi un seul appel à `progress-service` pour toute la classe ?** `/api/progress/summary?userIds=1,2,3` renvoie tous les résultats d'un coup. Un appel par élève serait plus lent.

**Vos trois fallbacks font-ils la même chose ?** Non, cela dépend du besoin :

| Service arrêté | Réaction | Pourquoi |
|---|---|---|
| `user` | « Utilisateur n° 1 » s'affiche | On peut lire la page sans le nom |
| `progress` | Les résultats sont annoncés indisponibles | Une fausse moyenne serait pire que rien |
| `content` | L'ajout du parcours est refusé avec `503` | On ne donne pas à préparer un sujet non vérifié |

**Quelle différence entre un `404` et une panne ?** Un `404` est une vraie réponse : le service marche, la donnée n'existe pas. Il ne déclenche pas le fallback et ne compte pas pour le circuit breaker. → `clientfeign/FallbackSupport.java`

**Comment le jeton passe-t-il d'un service à l'autre ?** Un intercepteur recopie le jeton de l'utilisateur dans chaque appel Feign. → `config/FeignConfig.java`

### Sur RabbitMQ

**Pourquoi un événement et pas un appel Feign vers `notification-service` ?** Le formateur n'a pas besoin d'attendre que la notification soit créée. Et si ce service est arrêté, le message n'est pas perdu.

**À quel moment l'événement est-il envoyé ?** Après la validation de la transaction. Sinon, on pourrait annoncer un parcours qui n'a finalement pas été enregistré. → `producer/OralEventPublisher.java`

**Pourquoi mettre la liste des apprenants dans l'événement ?** `notification-service` sait ainsi qui prévenir sans avoir à me rappeler.

**Que se passe-t-il si RabbitMQ est arrêté ?** Le parcours est enregistré, mais l'événement n'est pas envoyé et l'erreur est notée dans les journaux. Mon service reste `UP` : ses API marchent encore. → `config/MessagerieHealthIndicator.java`

### Les limites (mieux vaut les dire soi-même)

- **La certification d'un parcours n'est pas vérifiée**, seulement les sujets. Il faudrait le même appel à `content-service`.
- **On peut commenter un apprenant qui n'est pas dans la classe**, et inscrire un formateur comme apprenant, en passant par l'API. L'application, elle, ne le propose pas.
- **Les noms sont lus un par un** dans `user-service`. Pour une grande classe, il faudrait un appel groupé, comme pour les résultats.

---

## 5. Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| `401` dans PowerShell | Le jeton a expiré : `Get-Jeton rim` |
| Sarra n'est pas proposée à l'inscription | Elle est déjà dans cette classe |
| Pas de notification chez Sarra | Attendre 15 secondes ou recharger sa page |
| La moyenne ne revient pas après l'étape 6 | Attendre encore 10 secondes, puis recharger |
| `503` partout | `docker compose ps`, puis `docker compose up -d` |

**À ne pas faire :** arrêter `oraltrain-user` pour la démonstration de panne. La page finit par s'afficher, mais le premier chargement prend environ **14 secondes**. Gardez `oraltrain-progress`.
