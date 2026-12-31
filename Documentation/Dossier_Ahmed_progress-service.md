# Dossier complet : Ahmed Chaabeni, `progress-service`

**L'idée à faire passer :** « Après chaque séance, mon service recalcule le niveau de l'apprenant. S'il baisse, son formateur est prévenu tout seul. Et une attestation ne se délivre que si le niveau est vraiment atteint. »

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

`Reset-Cherif` est **indispensable ici** : les niveaux annoncés plus bas partent d'un historique vide.

**Une seule fois sur ce PC :** Cherif doit être dans une classe de Rim, sinon l'alerte n'a pas de formateur. Avec `rim` : **Classes → 4SSA6-G1 Prépa DELF B2**, « Inscrire un apprenant », **Cherif OralTrain**, **Inscrire**. S'il est déjà dans la liste, il n'y a rien à faire.

**À ouvrir d'avance**

1. http://localhost:4200 dans une **fenêtre privée**, connecté avec `cherif` (apprenant), page **Ma progression**
2. La même adresse dans une fenêtre normale, connecté avec `rim` (formatrice), en **plein écran**
3. L'éditeur, sur `ProgressCalculator.java`
4. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

### Étape 1 : présenter le service (30 s)

**Montrer :** fenêtre `cherif`, **Ma progression**. « Aucune mesure pour le moment. »

**Dire :**
> « `progress-service` suit l'apprenant dans le temps : ses notes, son niveau, ses objectifs, ses alertes et ses attestations. Il n'est appelé par personne pour calculer : il écoute les événements de RabbitMQ. »

### Étape 2 : une bonne séance (1 min 15)

**Faire,** fenêtre `cherif` :

1. **Exercices**, ouvrir « Argumentation structurée sur la transition numérique ».
2. **Importer un fichier audio**, choisir `Documentation\Audio\reponse-fr.wav`.
3. Coller ce texte, puis **Envoyer ma réponse** :

```text
Selon moi, le télétravail est une solution utile pour les entreprises modernes. D'abord, il permet de gagner du temps et de réduire les transports. Ensuite, il améliore l'équilibre entre la vie privée et le travail. Cependant, certains salariés se sentent isolés. C'est pourquoi je propose un modèle mixte, par exemple trois jours au bureau et deux jours à la maison. En conclusion, chaque équipe doit choisir son organisation.
```

4. Ouvrir **Ma progression**.

**Résultat :** niveau **B2**, tendance **Stable**, cinq compétences avec une mesure chacune.

**Dire :**
> « `feedback-service` a publié `feedback.generated`. J'ai enregistré une mesure par critère, puis recalculé le niveau. »

### Étape 3 : délivrer une attestation (1 min)

**Faire,** fenêtre `rim` : **Classes**, ouvrir la classe, cliquer sur **Progression** à la ligne de Cherif, puis sur **Délivrer une attestation B2**.

**Résultat :** un code `ORAL-…` s'affiche. Le vérifier, à la place de l'exemple :

```powershell
Show-Code http://localhost:8090/api/attestations/verify/ORAL-DELFB2-001 -Detail
```

→ `200`, avec le niveau et la date.

```powershell
Show-Code http://localhost:8090/api/attestations/verify/ORAL-FAUX
```

→ `404`, « Attestation introuvable pour le code : ORAL-FAUX »

**Dire :**
> « Le code est unique en base. Une fausse attestation ne passe pas la vérification. »

### Étape 4 : une mauvaise séance, le moment fort (1 min 30)

**Faire,** fenêtre `cherif` : refaire l'exercice avec le même fichier et ce texte :

```text
Le travail c'est les gens. Le travail est bien et le travail est bien et le travail est bien et le travail est bien et le travail est bien.
```

**Ma progression** : la tendance est **En baisse**, et le niveau passe de **B2 à B1**.

Fenêtre `rim`, recharger **Accueil** : dans « Alertes de progression », Cherif OralTrain, « Dernière séance inférieure de **5.5 points** à la moyenne des précédentes. »

**Dire :**
> « Personne n'a surveillé cet élève. La baisse dépasse 2 points, donc mon service crée une alerte. Il demande à `classroom-service` qui est le formateur de Cherif, puis publie `progress.alert.raised` : Rim est prévenue. »

Cliquer sur **Marquer comme traitée**.

### Étape 5 : l'attestation refusée (1 min 15)

**Faire,** fenêtre `rim` : revenir à la progression de Cherif et cliquer sur **Délivrer une attestation B1**.

**Résultat :** « Le niveau B1 est inférieur au minimum exigé par la certification (B2) »

Puis la panne :

```powershell
docker stop oraltrain-content oraltrain-content-2
```

Cliquer encore sur le même bouton. Après **8 secondes environ** : « content-service ne répond pas pour le moment, réessayez dans quelques instants. »

```powershell
docker start oraltrain-content oraltrain-content-2
```

**Dire, pendant le redémarrage (environ 25 secondes) :**
> « Le niveau exigé est dans `content-service`. Si je ne peux pas le vérifier, je refuse. Une attestation délivrée par erreur serait pire qu'une attestation en retard. »

### Étape 6 : ouvrir le code (1 min)

**Montrer :** `Backend/progress-service/src/main/java/com/oraltrainer/progressservice/service/ProgressCalculator.java`

| Méthode | Ce qu'il faut dire |
|---|---|
| `moyennesRecentes` | « Chaque compétence est jugée sur ses trois dernières mesures. » |
| `recalculer` | « Le niveau est la moyenne des compétences. » |
| `ecartDerniereSeance` | « Je compare chaque compétence avec elle-même, jamais la grammaire avec l'intonation. » |

### Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| Le niveau n'est pas B2 à l'étape 2 | `Reset-Cherif` n'a pas été lancé, ou le texte n'est pas complet |
| Pas d'alerte chez Rim | Une alerte « En baisse » de Cherif est déjà ouverte, ou il n'est pas dans la classe |
| Cherif n'est pas dans la classe | L'inscrire (voir la préparation) |
| `401` dans PowerShell | `Get-Jeton rim` |

**À ne pas faire :** jouer l'étape 4 avec le compte `sarra`. Si elle a déjà une alerte « En baisse » ouverte, mon service n'en crée pas une deuxième.

---

## 2. Comprendre le service

| | |
|---|---|
| **Port** | `8086`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `progress_db` |
| **Branche Git** | `Ahmed-Chaabeni` |
| **Dans l'application** | **Ma progression**, alertes de l'accueil formateur, exercice conseillé de l'accueil apprenant, **Administration → Alertes** |

### Les données

```text
Progression 1 ──── * HistoriqueScore      (compétence, note, date, feedbackId)
     │     ├────── * Objectif             (compétence, niveau visé, échéance)
     │     ├────── * AlerteProgression    (type, message, formateurId, traitée)
     │     └────── * Attestation          (certification, niveau, code)
     └ une seule par apprenant (userId unique)
```

| Entité | À retenir |
|---|---|
| `Progression` | Niveau actuel, tendance, dernière activité |
| `HistoriqueScore` | Une mesure par compétence et par séance. `sourceEventId` unique contre les doublons |
| `Objectif` | Son pourcentage avance tout seul avec les notes |
| `AlerteProgression` | Types `BAISSE`, `STAGNATION`, `INACTIVITE`, `OBJECTIF_EN_RETARD` |
| `Attestation` | `codeVerification` unique |

### Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/progress-service/src/main/java/com/oraltrainer/progressservice/`

| Fichier | Rôle |
|---|---|
| `consumer/ProgressEventConsumer.java` | Écoute trois événements : tout commence ici |
| `service/ProgressService.java` | **Les règles** : mesures, alertes, attestations |
| `service/ProgressCalculator.java` | **Le calcul** du niveau, de la tendance et des objectifs |
| `service/BaremeCecrl.java` | Transforme une note en niveau |
| `clientfeign/ContentClient.java`, `ClassroomClient.java` | Les appels vers les deux autres services |
| `producer/ProgressProducer.java` | Crée `progress.alert.raised` et `attestation.issued` |
| `controller/…` | Un contrôleur par sujet : progression, objectifs, alertes, attestations, recommandations |

**S'il n'y a que cinq minutes pour réviser**, lire `recordFeedback`, `createAttestation` et `verifyLevel` dans `ProgressService.java`.

### Les trois événements écoutés

| Événement | Ce que je fais |
|---|---|
| `feedback.generated` | Une mesure par critère, puis nouveau calcul. Alerte si la baisse atteint 2 points |
| `feedback.validated` | Les notes ajustées par le formateur **remplacent** les anciennes |
| `simulation.completed` | Le niveau de l'examen devient le niveau actuel |

### Refaire le calcul de l'étape 4 à la main

| Compétence | Séance 1 | Séance 2 | Écart |
|---|---|---|---|
| Fluidité | 14,8 | 13,3 | −1,5 |
| Intonation | 12,7 | 12,7 | 0 |
| Grammaire | 16 | 13,5 | −2,5 |
| Vocabulaire | 16 | 4 | −12 |
| Cohérence | 17,5 | 6 | −11,5 |

Moyenne des écarts : −27,5 / 5 = **−5,5**. À partir de 0,5 point, la tendance change. À partir de 2 points de baisse, une alerte part.

### Si un service est arrêté

| Service | Réaction | Pourquoi |
|---|---|---|
| `content-service`, attestation | Refus avec `503` | On ne délivre pas sans vérifier |
| `content-service`, recommandations | Liste sans exercices | Un conseil peut manquer |
| `classroom-service`, alerte | Alerte créée sans formateur | Mieux vaut une alerte incomplète qu'une alerte perdue |

### Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=progress-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/progress/{userId}` | **La progression complète** | Tous |
| `GET /api/progress/{userId}/trend`, `/history` | Tendance, mesures | Tous |
| `GET /api/progress/summary?userIds=1,2` | Résumé d'une classe, utilisé par `classroom-service` | Tous |
| `GET /api/recommendations/{userId}` | Exercices conseillés | Tous |
| `GET`, `POST`, `PUT`, `DELETE /api/goals` | Objectifs | Tous, suppression réservée au formateur |
| `GET /api/alerts` | Lire les alertes | Tous |
| `POST`, `PUT`, `DELETE /api/alerts`, `PUT …/{id}/resolve` | Gérer les alertes | Formateur |
| `GET /api/attestations`, `/verify/{code}` | Lire, **vérifier un code** | Tous |
| `POST`, `DELETE /api/attestations` | **Délivrer**, supprimer | Formateur |
| `POST`, `PUT`, `DELETE /api/progress` | Corriger une progression | Formateur |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 3. Tout tester à la main

Préparation : les commandes de la partie 1, puis `Reset-Cherif`. Comptez 15 minutes.

### T1. La première séance et un objectif

Refaire l'étape 2 du scénario.

- [ ] Niveau B2, tendance Stable, cinq compétences.

Dans **Objectifs** : Fluidité, niveau **C1**, une échéance dans deux mois, **Ajouter l'objectif**.

- [ ] « Objectif ajouté. », à 0 % : il sera calculé à la prochaine séance.

### T2. L'attestation

Refaire l'étape 3 du scénario.

- [ ] « Attestation délivrée. L'apprenant est prévenu. »
- [ ] La notification « Attestation délivrée » est arrivée chez `cherif`, avec le code.

### T3. La baisse et l'alerte

Refaire l'étape 4 du scénario.

- [ ] Niveau B1, tendance En baisse.
- [ ] L'objectif est passé à **82,6 %**.
- [ ] L'alerte est sur l'accueil de `rim`, et dans ses notifications.
- [ ] Après **Marquer comme traitée**, elle disparaît de l'accueil et vaut « Oui » dans **Administration → Alertes**.

### T4. Une note ajustée remplace l'ancienne

Avec `rim`, ouvrir le dernier feedback de Cherif, **Ajuster les notes**, mettre **Vocabulaire** à **12**, **Enregistrer les notes**.

- [ ] Dans la progression de Cherif, le vocabulaire a toujours **2 mesures**, et la dernière vaut 12.

### T5. L'attestation refusée et la panne

Refaire l'étape 5 du scénario.

- [ ] Refus à cause du niveau, puis refus à cause de la panne.

### T6. `classroom-service` arrêté

```powershell
docker stop oraltrain-classroom
```

```powershell
Show-Code "http://localhost:8090/api/alerts?userId=$Cherif" -Methode POST -Corps '{ "type": "INACTIVITE", "message": "Test sans classroom-service" }' -Detail
```

- [ ] Après quelques secondes, `201`, avec `formateurId` à `null` : l'alerte n'est pas perdue.

```powershell
docker start oraltrain-classroom
```

### T7. La sécurité

```powershell
Show-Code http://localhost:8086/api/progress/1 -SansJeton
```

- [ ] `401`, même en appelant le port du service directement.

```powershell
Get-Jeton cherif
```

```powershell
Show-Code "http://localhost:8090/api/attestations?userId=$Cherif" -Methode POST -Corps '{ "certificationId": 1, "niveau": "C2" }'
```

- [ ] `403` : un apprenant ne se délivre pas une attestation.

### T8. L'état du service et les tests automatiques

Ouvrir http://localhost:8086/actuator/health

- [ ] `status` vaut `UP`, avec un bloc `messagerie` pour RabbitMQ.

```powershell
mvn test -pl Backend/progress-service
```

- [ ] `BUILD SUCCESS`, 14 tests.

### Nettoyage

```powershell
Reset-Cherif
```

---

## 4. Questions probables

**Pourquoi trois mesures ?** Une seule séance ratée ne doit pas tout changer, mais le niveau doit rester récent. Trois est un compromis simple.

**Comment évitez-vous de compter deux fois un feedback ?** Je vérifie `feedbackId` avant d'enregistrer, et la base a une contrainte d'unicité sur `sourceEventId`. → `ProgressService.recordFeedback`

**Que se passe-t-il quand le formateur ajuste une note ?** Je reçois `feedback.validated` et je remplace la mesure. Je n'en ajoute pas une nouvelle.

**Peut-on obtenir n'importe quelle attestation ?** Non, deux contrôles : le niveau demandé doit atteindre le minimum de la certification, et l'apprenant doit avoir ce niveau. Sinon `409`. → `verifyLevel`

**Pourquoi deux fallbacks différents pour le même service ?** Une recommandation peut manquer sans danger. Une attestation, non. → `clientfeign/ContentClientFallback.java`

**Pourquoi l'alerte passe-t-elle par RabbitMQ ?** Mon calcul n'a pas besoin d'attendre l'envoi de la notification.

**D'où vient le seuil de 2 points ?** Du Config Server, propriété `oraltrain.progress.seuil-baisse`.

**Recevez-vous dix alertes si l'élève échoue dix fois ?** Non. Tant qu'une alerte de baisse est ouverte, je n'en crée pas d'autre. → `raiseDropAlert`

**Que se passe-t-il si votre service est arrêté ?** Les événements attendent dans `progress.events.queue` et sont traités au redémarrage.

### Dix phrases à savoir par cœur

1. « J'écoute trois événements, personne ne m'appelle pour calculer. »
2. « Une compétence est jugée sur ses trois dernières mesures. »
3. « Je compare chaque compétence avec elle-même. »
4. « À partir de 2 points de baisse, le formateur est prévenu. »
5. « Un feedback n'est compté qu'une fois. »
6. « La note du formateur remplace la note calculée. »
7. « Une attestation a un code unique et vérifiable. »
8. « Si je ne peux pas vérifier, je ne délivre pas. »
9. « Mieux vaut une alerte sans formateur qu'une alerte perdue. »
10. « `409` : le niveau n'est pas atteint. `503` : je ne peux pas vérifier. »

### Les limites à reconnaître

- Seule la **baisse** crée une alerte automatique. `STAGNATION`, `INACTIVITE` et `OBJECTIF_EN_RETARD` se créent à la main.
- La même attestation peut être délivrée deux fois (voir la partie 5).
- Un examen fixe le niveau, mais la séance suivante, ou une note ajustée, le recalcule à partir des mesures.
- Un nouvel objectif reste à 0 % jusqu'à la séance suivante.
- Un apprenant connecté peut lire la progression d'un autre en changeant le numéro dans l'adresse.

---

## 5. Un vrai commit à faire soi-même

**Le problème :** cliquer deux fois sur **Délivrer une attestation B2** crée deux attestations pour la même certification et le même niveau, avec deux codes.

**Le résultat attendu :** la deuxième demande donne `409`, « Cette attestation a déjà été délivrée », et aucun doublon n'est créé.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Ahmed-Chaabeni
```

```powershell
git merge origin/develop
```

2. `service/ProgressService.java`, méthode `createAttestation` : après `verifyLevel`, chercher dans `prog.getAttestations()` une attestation avec la même certification et le même niveau. S'il y en a une, lever une `IllegalStateException`. S'inspirer de `raiseDropAlert`, qui fait déjà ce genre de contrôle.
3. Compléter le test `uneAttestationExigeLeNiveauAtteint`, ou en écrire un nouveau à côté : la première demande donne `201`, la deuxième `409`.
4. Lancer les tests, puis envoyer avec **son propre compte** :

```powershell
mvn test -pl Backend/progress-service
```

```powershell
git add Backend/progress-service
```

```powershell
git commit -m "fix(progress-service): refuser une attestation deja delivree"
```

```powershell
git push
```
