# Guide de test manuel : Baha (`content-service`) et Hedi (`classroom-service`)

Suivez les tests dans l'ordre et cochez chaque résultat. Comptez environ 15 minutes par partie.

> **Ne testez pas les deux parties en même temps sur le même PC** : chacune arrête des services dont l'autre a besoin.

---

## A. Préparation (une seule fois)

**A1. Démarrer.** Ouvrir PowerShell **à la racine du projet** :

```powershell
docker compose up -d
```

```powershell
docker compose ps
```

- [ ] 17 conteneurs. Tous indiquent `healthy`, sauf `oraltrain-frontend` qui indique seulement `Up`.

**A2. Charger les commandes de test.** À refaire dans chaque nouvelle fenêtre PowerShell :

```powershell
.\Documentation\demo-soutenance.ps1
```

- [ ] La ligne « Commandes : Get-Jeton rim | … » s'affiche.

Gardez cette fenêtre ouverte. Un jeton dure **5 minutes** ; les commandes `Show-…` le renouvellent seules. Dans **Swagger**, il faut relancer `Get-Jeton` et coller le nouveau.

**A3. Ouvrir deux navigateurs**

| Fenêtre | Compte | Rôle |
|---|---|---|
| Normale, http://localhost:4200 | `rim` | Formatrice |
| **Privée**, http://localhost:4200 | `sarra` | Apprenante |

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

- [ ] La fenêtre normale affiche « Rim Douss, Formateur » et le menu **Administration**.
- [ ] La fenêtre privée affiche « Sarra Ben Ali, Apprenant », sans menu **Administration**.

---

## B. Partie Baha : `content-service`

### B1. Les deux instances

Ouvrir http://localhost:8761

- [ ] `CONTENT-SERVICE` apparaît avec deux instances, `8082` et `8092`.

### B2. Brouillon, puis publication

1. Fenêtre `rim` : **Administration → Exercices → Ajouter**.
2. Cliquer sur **Enregistrer** sans rien remplir.
   - [ ] « Ce champ est obligatoire. » s'affiche sous le titre et la consigne.
3. Titre « Présenter son métier », consigne « Parlez de votre métier idéal. », **Enregistrer**.
   - [ ] « Élément créé. » et le statut est **Brouillon**.
4. Fenêtre `sarra` : page **Exercices**, recharger.
   - [ ] L'exercice **n'apparaît pas**.
5. Fenêtre `rim` : **Publier**. Fenêtre `sarra` : recharger.
   - [ ] L'exercice **apparaît**.
   - [ ] **Notifications** contient « Nouvel exercice » (RabbitMQ, événement `exercise.published`).
6. Fenêtre `rim` : **Modifier**, changer seulement le titre, **Enregistrer**.
   - [ ] Le titre change ; le statut reste **Publié** et la consigne est conservée. Sarra ne reçoit **pas** de deuxième notification.
7. Fenêtre `rim` : **Archiver**. Fenêtre `sarra` : recharger.
   - [ ] L'exercice a disparu chez Sarra.
8. Fenêtre `rim` : **Supprimer**, puis confirmer.
   - [ ] « Élément supprimé. »

### B2 bis. Certifications et sujets

1. Fenêtre `rim` : **Administration → Certifications → Ajouter**. Code `TEST-B1`, nom « Certification test », langue FR, niveau visé B1, niveau minimal B1, épreuves requises 1, **Enregistrer**.
   - [ ] « Élément créé. »
2. Recommencer avec **le même code**.
   - [ ] Refus : « Une certification avec le code 'TEST-B1' existe déjà ». Cliquer sur **Annuler**.
3. **Administration → Sujets → Ajouter**. Titre « Les réseaux sociaux », thème « Société », consigne « Donnez votre avis. », préparation `10`, certification « Certification test », **Enregistrer**.
   - [ ] Refus : « Entre 30 et 1800. »
4. Mettre `120`, **Enregistrer**.
   - [ ] Le sujet est créé en **Brouillon**.
5. Fenêtre `sarra` : **Examens blancs**, choisir « Certification test ».
   - [ ] « Aucun sujet publié pour cette certification. »
6. Fenêtre `rim` : **Publier** le sujet. Fenêtre `sarra` : recharger, choisir « Certification test ».
   - [ ] Sarra reçoit « Nouveau sujet d'examen ».
   - [ ] « Les réseaux sociaux » est proposé. **Ne pas cliquer sur « Préparer l'examen »** : un examen créé ne se supprime pas depuis l'application.
7. Fenêtre `rim` : **Certifications**, supprimer « Certification test ».
   - [ ] Refus : « Cette donnée existe déjà ou est encore utilisée par une autre ressource. »
8. Supprimer d'abord le **sujet**, puis la **certification**.
   - [ ] Les deux suppressions réussissent.

### B3. La règle des 100 % dans Swagger

1. PowerShell :

```powershell
Get-Jeton baha
```

2. Ouvrir http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=content-service
3. **Authorize**, coller avec Ctrl+V, **Authorize**, **Close**.
4. `POST /api/rubrics` → **Try it out**, coller, puis **Execute** :

```json
{ "nom": "Grille test", "niveau": "B2", "criteres": [ { "code": "FLUIDITE", "ponderation": 50 }, { "code": "GRAMMAIRE", "ponderation": 40 } ] }
```

   - [ ] `400`, « La somme des pondérations d'une grille doit valoir 100 % (actuel : 90.0 %) ».

5. Remplacer `40` par `50`, **Execute**.
   - [ ] `201`. Dans les en-têtes, `location` commence par `http://localhost:8090/`.
6. Noter l'`id` reçu. `DELETE /api/rubrics/{id}` → **Try it out**, mettre ce numéro, **Execute**.
   - [ ] `204`.

### B4. Les erreurs

```powershell
Get-Jeton baha
```

```powershell
Show-Code http://localhost:8090/api/exercises/999
```

- [ ] `404`, « Exercice introuvable : id=999 »

```powershell
Show-Code http://localhost:8090/api/exercises -Methode POST -Corps '{ "titre": "", "type": "MONOLOGUE", "niveau": "B2" }'
```

- [ ] `400`, « titre : must not be blank »

```powershell
Show-Code http://localhost:8090/api/certifications -Methode POST -Corps '{ "code": "DELF-B2", "libelle": "Test", "langue": "FR", "niveauCible": "B2", "niveauMinimalAttestation": "B2" }'
```

- [ ] `409`, « Une certification avec le code 'DELF-B2' existe déjà »

### B5. La sécurité

```powershell
Show-Code http://localhost:8082/api/exercises -SansJeton
```

- [ ] `401`, même sans passer par la gateway.

```powershell
Get-Jeton sarra
```

```powershell
Show-Code http://localhost:8090/api/exercises
```

- [ ] `200` : Sarra peut lire.

```powershell
Show-Code http://localhost:8090/api/exercises/1 -Methode DELETE
```

- [ ] `403` : Sarra ne peut pas supprimer.

### B6. La répartition de charge

```powershell
Show-Repartition
```

- [ ] Des réponses de `8082` **et** de `8092`. Le partage varie à chaque fois.

### B7. Une instance en panne

```powershell
docker stop oraltrain-content
```

```powershell
Show-Repartition
```

- [ ] **20 réponses de `8092`**, aucune erreur.
- [ ] La page **Exercices** marche toujours dans le navigateur.

```powershell
docker start oraltrain-content
```

Attendre 25 secondes, puis :

```powershell
Show-Repartition
```

- [ ] `8082` est revenu.

### B8. Les deux instances en panne

```powershell
docker stop oraltrain-content oraltrain-content-2
```

```powershell
Show-Code http://localhost:8090/api/exercises
```

- [ ] `503`, « content-service ne répond pas pour le moment… », après environ 5 secondes.
- [ ] Fenêtre `sarra`, **Mes feedbacks**, ouvrir un feedback de type « Exercice » : la page s'affiche quand même, en 8 secondes environ.

```powershell
docker start oraltrain-content oraltrain-content-2
```

Attendre 30 secondes.

- [ ] La page **Exercices** marche à nouveau.

### B8 bis. OpenFeign : un sujet utilisé ne se supprime pas

Fenêtre `rim` : **Administration → Sujets**, supprimer « Le télétravail dans les entreprises modernes », puis confirmer.

- [ ] Refus : « Ce sujet est utilisé par … examen(s) blanc(s) : archivez-le au lieu de le supprimer »

Le test avec `simulation-service` arrêté est dans [Dossier_Baha_content-service.md](Dossier_Baha_content-service.md), test T3.

### B9. L'indicateur de santé

Ouvrir http://localhost:8082/actuator/health

- [ ] Le bloc `catalogue` est `UP`, avec le nombre de sujets et d'exercices.

---

## C. Partie Hedi : `classroom-service`

### C1. Un nouvel apprenant

1. Fenêtre privée : se déconnecter de `sarra`, se connecter avec `cherif`.
   - [ ] Sa page s'ouvre, et ses notifications contiennent « Bienvenue sur OralTrain ! ».
2. Se déconnecter, puis se reconnecter avec `sarra`.

### C2. Créer une classe

Fenêtre `rim` : **Administration → Classes → Ajouter**. Nom « Groupe test », niveau B1, formateur Rim Douss, établissement ESPRIT, **Enregistrer**.

- [ ] La classe est **Ouverte**.

Menu **Classes**, ouvrir « Groupe test ».

- [ ] « Aucun apprenant inscrit. », sans moyenne ni message de panne.

### C3. Inscrire Sarra

« Inscrire un apprenant » : Sarra Ben Ali, **Inscrire**.

- [ ] Son nom, son niveau, sa moyenne, sa tendance et ses alertes s'affichent tout de suite.

### C4. Parcours et commentaire, avec RabbitMQ

1. « Assigner un parcours » : cocher le sujet, choisir une date limite, **Assigner**.
2. « Écrire un commentaire » : Sarra, « Bon travail, continuez. », **Envoyer**.
3. Fenêtre `sarra` : recharger.
   - [ ] Deux nouvelles notifications : le commentaire et le parcours.
   - [ ] Dans **Ma classe**, « Groupe test » affiche le parcours et le commentaire.

### C5. Les règles

```powershell
Get-Jeton rim
```

```powershell
Show-Code http://localhost:8090/api/classes/1/enrollments -Methode POST -Corps '{ "apprenantId": 1 }'
```

- [ ] `409`, « L'apprenant id=1 est déjà inscrit dans cette classe »

```powershell
Show-Code http://localhost:8090/api/classes -Methode POST -Corps '{ "nom": "Test", "niveau": "B1", "formateurId": 999 }'
```

- [ ] `404`, « Utilisateur introuvable : id=999 »

```powershell
Show-Code http://localhost:8090/api/establishments/1 -Methode DELETE
```

- [ ] `409`, « Cet établissement contient encore des classes… »

### C6. La sécurité

```powershell
Show-Code http://localhost:8089/api/classes -SansJeton
```

- [ ] `401`

```powershell
Get-Jeton sarra
```

```powershell
Show-Code http://localhost:8090/api/classes/1 -Methode DELETE
```

- [ ] `403`

### C7. `progress-service` en panne

```powershell
docker stop oraltrain-progress
```

Fenêtre `rim` : recharger la page de « Groupe test », attendre environ 6 secondes.

- [ ] Le nom de Sarra est toujours là.
- [ ] Un bandeau annonce la panne, avec « Moyenne indisponible pour le moment » et « Résultats indisponibles ». **Jamais 0/20.**

```powershell
docker start oraltrain-progress
```

Attendre 30 secondes, recharger.

- [ ] La moyenne est revenue.

### C8. `notification-service` en panne : le message attend

```powershell
docker stop oraltrain-notification
```

Fenêtre `rim` : envoyer à Sarra le commentaire « Message en attente ».

- [ ] « Commentaire envoyé. » : le formateur n'est pas bloqué.

```powershell
docker exec oraltrain-rabbitmq rabbitmqctl -q list_queues name messages_ready
```

- [ ] `notification.events.queue` vaut **1**.

```powershell
docker start oraltrain-notification
```

Attendre 15 secondes, puis recharger la fenêtre `sarra`.

- [ ] « Message en attente » est arrivé.

### C9. `content-service` en panne : le parcours est refusé

```powershell
docker stop oraltrain-content oraltrain-content-2
```

Fenêtre `rim`, sans recharger la page : cocher le sujet et cliquer sur **Assigner**. Attendre environ 6 secondes.

- [ ] Un message d'erreur : « content-service ne répond pas pour le moment… ». Aucun parcours n'est ajouté.

```powershell
docker start oraltrain-content oraltrain-content-2
```

Attendre 30 secondes.

### C10. La classe fermée

1. Fenêtre `rim` : **Administration → Classes**, ligne « Groupe test », **Fermer**.
   - [ ] Statut **Fermée**.
2. Menu **Classes**, ouvrir « Groupe test », inscrire **Cherif OralTrain**.
   - [ ] Refus : « La classe n'est plus ouverte aux inscriptions (statut : FERMEE) »

### C11. Supprimer

**Administration → Classes**, ligne « Groupe test », **Supprimer**, confirmer.

- [ ] La classe disparaît. Dans **Administration → Utilisateurs**, Sarra existe toujours.

---

## D. Nettoyage

- Vérifier que « Présenter son métier » et « Groupe test » sont bien supprimés.
- Facultatif : **Administration → Utilisateurs**, supprimer « Cherif OralTrain ». Son profil sera recréé à sa prochaine connexion.
- Vérifier que tout tourne :

```powershell
docker compose up -d
```

## E. Tests automatiques (facultatif)

```powershell
mvn test -pl Backend/content-service,Backend/classroom-service
```

- [ ] `BUILD SUCCESS` : 17 tests pour Baha, 15 pour Hedi.

---

## F. En cas de problème

| Problème | Solution |
|---|---|
| `Get-Jeton` n'est pas reconnu | Refaire l'étape A2 dans cette fenêtre |
| `401` dans Swagger | Le jeton a expiré : relancer `Get-Jeton` et le coller à nouveau |
| `erreur 401` dans PowerShell | Relancer l'étape A2 : la fenêtre utilise une ancienne version du script |
| `503` après un redémarrage | Attendre 30 secondes et recommencer |
| La page reste en chargement | La recharger |
| Un service ne revient pas | `docker compose up -d` |

**Noter chaque échec** avec le numéro du test (par exemple « C7 »), ce que vous avez fait et ce qui s'est affiché.
