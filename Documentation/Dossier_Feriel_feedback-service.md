# Dossier complet : Feriel Dridi, `feedback-service`

**L'idée à faire passer :** « Dès qu'une réponse est analysée, mon service la note, la corrige et donne des conseils, sans intervention. Mais le formateur a toujours le dernier mot. »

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

1. http://localhost:4200, connecté avec `rim` (formatrice), page **Feedbacks à valider**
2. La même adresse dans une **fenêtre privée**, connecté avec `cherif` (apprenant), page **Exercices**
3. L'éditeur, sur `FeedbackGenerator.java`
4. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

### Étape 1 : présenter le service (30 s)

**Montrer :** fenêtre `rim`, **Feedbacks à valider**.

**Dire :**
> « `feedback-service` attend l'événement `recording.analysed` dans RabbitMQ. Il lit ensuite l'analyse et le texte dans `recording-service`, et la grille de notation dans `content-service`, avec OpenFeign. Il produit une note, un niveau, des corrections et des conseils. »

### Étape 2 : une réponse avec des fautes (1 min 15)

**Faire,** fenêtre `cherif` :

1. Ouvrir « Argumentation structurée sur la transition numérique ».
2. **Importer un fichier audio**, choisir `Documentation\Audio\reponse-fr.wav`.
3. Coller ce texte, puis **Envoyer ma réponse** :

```text
Je pense que le télétravail est une bonne solution pour les entreprises modernes. D'abord, il permet de gagner du temps et de faire beaucoup de choses. Ensuite, il améliore l'équilibre entre la vie privée et le travail. Cependant, malgré que ce soit pratique, il peut créer un sentiment de solitude. En conclusion, je suis favorable à un modèle mixte.
```

**Résultat,** en 2 secondes environ : **14,4/20, niveau B1**, et deux corrections :

- « malgré que » → « bien que »
- « beaucoup de choses » → « de nombreux aspects »

**Dire :**
> « Personne n'a demandé ce feedback. Il s'est créé tout seul à l'arrivée du message. »

### Étape 3 : expliquer la note (1 min 15)

**Montrer :** les notes par critère, puis `Backend/feedback-service/src/main/java/com/oraltrainer/feedbackservice/service/FeedbackGenerator.java`

| Critère | Note | Poids | D'où elle vient |
|---|---|---|---|
| Fluidité | 15,4 | 20 | Pauses et débit |
| Intonation | 12,7 | 15 | Variation de la hauteur de voix |
| Grammaire | 13,5 | 15 | 16, moins 2,5 par faute repérée |
| Vocabulaire | 14 | 15 | Variété des mots |
| Cohérence | 16 | 15 | 4 connecteurs logiques trouvés |

**Dire :**
> « La note globale est une moyenne pondérée par la grille de l'exercice. La prononciation n'est pas notée ici, car je n'ai pas de donnée : son poids est réparti sur les autres critères. Je n'invente pas de note. »

### Étape 4 : le formateur a le dernier mot (1 min 15)

**Faire,** fenêtre `rim` :

1. Recharger **Feedbacks à valider**, ouvrir le feedback de Cherif.
2. **Ajuster les notes**, mettre **Cohérence** à **18**, puis **Enregistrer les notes**.

**Résultat :** la note passe de **14,4 à 14,8** et le niveau de **B1 à B2**. Sous la cohérence : « Ajusté par le formateur (note calculée : 16/20). »

Fenêtre `cherif`, **Notifications** : « Feedback validé par votre formateur, Note retenue : 14.8/20, niveau B2. »

**Dire :**
> « Je garde les deux notes, celle du calcul et celle du formateur. Je publie ensuite `feedback.validated` : l'apprenant est prévenu, et `progress-service` remplace l'ancienne note dans sa progression. »

### Étape 5 : les règles (45 s)

**Faire :**

```powershell
Show-Code http://localhost:8090/api/feedbacks -Methode POST -Corps '{ "userId": 1, "recordingId": 1, "scoreGlobal": 10 }'
```

→ `409`, « Un feedback existe déjà pour recordingId=1 »

```powershell
Show-Code "http://localhost:8090/api/feedbacks/1/adjust?formateurId=2" -Methode PUT -Corps '{ "scoresCriteres": [ { "critere": "COHERENCE", "score": 25 } ] }'
```

→ `400`, « scoresCriteres[0].score : must be less than or equal to 20 »

**Dire :**
> « Un enregistrement a un seul feedback. Cette règle me protège aussi quand RabbitMQ livre deux fois le même message : le deuxième est ignoré. »

### Étape 6 : la panne, le moment fort (1 min 30)

**Faire :**

```powershell
docker stop oraltrain-content oraltrain-content-2
```

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav -Texte "Je pense que le télétravail est utile. D'abord, il fait gagner du temps. Cependant, malgré que ce soit pratique, il isole certains salariés."
```

Attendre **environ 10 secondes**, puis, fenêtre `rim`, recharger **Feedbacks à valider** et ouvrir le premier feedback.

**Résultat :** le feedback existe, avec ses notes et sa correction. Un bandeau dit : « Un service ne répond pas : certaines informations manquent sur cette page. »

```powershell
docker start oraltrain-content oraltrain-content-2
```

**Dire, pendant le redémarrage (environ 25 secondes) :**
> « Sans `content-service`, je n'ai plus la grille de l'exercice. J'utilise une grille par défaut, et l'élève reçoit quand même sa correction. Par contre, si c'est `recording-service` qui manque, je n'ai rien à noter : le message est rejoué, puis rangé dans une file à part, la DLQ. »

### Étape 7 : conclure (15 s)

**Dire :**
> « L'asynchrone déclenche mon travail, le synchrone me donne les données, et le formateur garde le contrôle. »

### Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| Le feedback n'arrive pas | `Show-Files` : la file `feedback.recording.queue` doit avoir 1 consommateur |
| La note n'est pas 14,4 | Vérifier que le texte est collé en entier, sans modification |
| Le bouton « Ajuster les notes » manque | Le feedback est déjà validé ou ajusté, ou la fenêtre est celle d'un apprenant |
| `401` dans PowerShell | `Get-Jeton rim` |

---

## 2. Comprendre le service

| | |
|---|---|
| **Port** | `8085`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `feedback_db` |
| **Branche Git** | `Dridi-Feriel` |
| **Dans l'application** | **Mes feedbacks** (apprenant), **Feedbacks à valider** (formateur) |

### Les données

```text
Feedback 1 ──── * ScoreCritere     (critère, note calculée, note ajustée, poids)
    │    └───── * Correction       (extrait, proposition, explication)
    └────────── * Recommandation   (conseil, priorité)
```

| Entité | À retenir |
|---|---|
| `Feedback` | `recordingId` (un seul feedback par enregistrement), note, niveau, statut, `validePar` |
| `ScoreCritere` | `score` est la note calculée, `scoreAjuste` celle du formateur |
| `Correction` | Type : grammaire, lexique ou reformulation |
| `Recommandation` | Trois conseils au plus, pour les critères sous 14/20 |

**Statuts :** `GENERE` → `VALIDE` (accepté tel quel) ou `AJUSTE` (notes changées).

### Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/feedback-service/src/main/java/com/oraltrainer/feedbackservice/`

| Fichier | Rôle |
|---|---|
| `consumer/FeedbackEventConsumer.java` | Écoute `recording.analysed` : tout commence ici |
| `service/FeedbackService.java` | **Les règles** : `generate`, `validate`, `adjust` |
| `service/FeedbackGenerator.java` | **Le calcul** des notes et des conseils |
| `service/TextAnalyzer.java` | Fautes fréquentes, connecteurs, variété du vocabulaire |
| `service/BaremeCecrl.java` | Transforme une note en niveau |
| `clientfeign/RecordingClient.java`, `ContentClient.java` | Les appels vers les deux autres services |
| `config/RabbitMQConfig.java` | La file et sa DLQ |
| `producer/FeedbackProducer.java` | Crée `feedback.generated` et `feedback.validated` |

**S'il n'y a que cinq minutes pour réviser**, lire `generate` et `adjust` dans `FeedbackService.java`, puis `remplir` dans `FeedbackGenerator.java`.

### Ce qui se passe à l'arrivée d'un message : `generate`

1. Un feedback existe déjà pour cet enregistrement ? → on s'arrête.
2. Lire l'analyse et le texte dans `recording-service`.
3. Lire l'exercice et sa grille dans `content-service`.
4. Noter la voix, puis le texte s'il a **au moins 15 mots**.
5. Calculer la moyenne pondérée, le niveau et les conseils.
6. Enregistrer, puis publier `feedback.generated`.

### Les niveaux

| Note | 0 | 8 | 11 | 14,5 | 17 | 18,5 |
|---|---|---|---|---|---|---|
| **Niveau à partir de** | A1 | A2 | B1 | B2 | C1 | C2 |

### Si un service est arrêté

| Service | Réaction | Pourquoi |
|---|---|---|
| `content-service` | Grille par défaut | On peut noter sans la grille exacte |
| `recording-service` | Message rejoué, puis DLQ | Sans l'analyse, il n'y a rien à noter |

### Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=feedback-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/feedbacks`, `/{id}` | Lister (filtres `userId`, `statut`), lire | Tous |
| `GET /api/feedbacks/{id}/context` | **Le feedback avec le texte, l'analyse et l'exercice** | Tous |
| `GET /api/feedbacks/by-recording/{recordingId}` | Trouver le feedback d'un enregistrement | Tous |
| `PUT /api/feedbacks/{id}/validate` | **Valider** | Formateur |
| `PUT /api/feedbacks/{id}/adjust` | **Ajuster les notes** | Formateur |
| `POST /api/feedbacks` | Créer à la main | Formateur |
| `PUT`, `DELETE /api/feedbacks/{id}` | Modifier, supprimer | Formateur |
| `POST`, `DELETE …/corrections` | Ajouter, retirer une correction | Formateur |
| `POST`, `DELETE …/recommendations` | Ajouter, retirer un conseil | Formateur |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 3. Tout tester à la main

Préparation : les commandes de la partie 1, puis `Reset-Cherif`. Comptez 15 minutes.

### T1. Le feedback automatique

Refaire l'étape 2 du scénario.

- [ ] 14,4/20, B1, cinq critères, deux corrections, deux conseils.
- [ ] **Réécouter la réponse** fonctionne.

### T2. Ajuster, puis valider

Refaire l'étape 4 du scénario.

- [ ] 14,8/20, B2, statut « Ajusté », la note calculée reste visible.

Envoyer une deuxième réponse, l'ouvrir avec `rim` et cliquer sur **Valider ce feedback**.

- [ ] Statut « Validé », la note ne change pas, les boutons disparaissent.

### T3. Sans texte, puis avec un texte trop court

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav
```

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav -Texte "Le télétravail est utile."
```

- [ ] Les deux feedbacks n'ont que **Fluidité** et **Intonation** : moins de 15 mots, c'est trop peu pour juger la langue.

### T4. Les refus

Les deux commandes de l'étape 5 du scénario.

- [ ] `409`, puis `400`.

```powershell
Show-Code http://localhost:8090/api/feedbacks/999
```

- [ ] `404`, « Feedback introuvable : id=999 »

### T5. La panne de `content-service`

Refaire l'étape 6 du scénario.

- [ ] Le feedback arrive quand même, avec le bandeau.
- [ ] Après le redémarrage, le titre de l'exercice revient et le bandeau disparaît.

### T6. Mon propre service arrêté

```powershell
docker stop oraltrain-feedback
```

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav
```

```powershell
Show-Files
```

- [ ] L'envoi donne `201`, et `feedback.recording.queue` a **1 en attente**, 0 consommateur.

```powershell
docker start oraltrain-feedback
```

- [ ] Moins de 30 secondes plus tard, le feedback est là et la file est vide.

Avant de continuer, attendre que la page **Feedbacks à valider** réponde de nouveau. Tout de suite après `docker start`, la gateway donne encore `503`.

### T7. La sécurité

```powershell
Show-Code http://localhost:8085/api/feedbacks -SansJeton
```

- [ ] `401`, même en appelant le port du service directement.

```powershell
Get-Jeton cherif
```

```powershell
Show-Code "http://localhost:8090/api/feedbacks/1/validate?formateurId=2" -Methode PUT
```

- [ ] `403` : un apprenant ne valide pas son propre feedback.

### T8. L'état du service et les tests automatiques

Ouvrir http://localhost:8085/actuator/health

- [ ] `status` vaut `UP`, avec un bloc `messagerie` pour RabbitMQ.

```powershell
mvn test -pl Backend/feedback-service
```

- [ ] `BUILD SUCCESS`, 14 tests.

### Nettoyage

```powershell
Reset-Cherif
```

---

## 4. Questions probables

**Est-ce de l'intelligence artificielle ?** Non, ce sont des règles : une liste de fautes fréquentes, des connecteurs logiques et la variété du vocabulaire. Avantage : je peux expliquer chaque point. → `service/TextAnalyzer.java`

**Pourquoi la grammaire est-elle plafonnée à 16 ?** Mes règles ne connaissent que les fautes fréquentes. Ne rien trouver ne prouve pas que tout est juste.

**Où sont le synchrone et l'asynchrone ?** RabbitMQ déclenche le travail. OpenFeign va chercher les données, car j'en ai besoin tout de suite.

**Que se passe-t-il si un message arrive deux fois ?** `existsByRecordingId` renvoie vrai, donc je m'arrête. Aucun double feedback.

**Et si le traitement échoue ?** Le message est essayé 4 fois, puis va dans `feedback.recording.queue.dlq`. Il n'est pas perdu et ne bloque pas les suivants. → `config/RabbitMQConfig.java`

**Avec quel jeton appelez-vous les autres services dans un consommateur ?** Il n'y a pas d'utilisateur, donc mon service demande son propre jeton à Keycloak. → `config/FeignConfig.java`

**Pourquoi la note reste-t-elle la même quand `content-service` est arrêté ?** Pour cet exercice, la grille par défaut a les mêmes poids que la grille réelle. Avec une autre grille, la note pourrait changer un peu.

**D'où vient le seuil de 14 pour les conseils ?** Du Config Server, propriété `oraltrain.feedback.seuil-recommandation`.

**La note du formateur efface-t-elle la note calculée ?** Non, elle est enregistrée à côté, dans `scoreAjuste`.

### Dix phrases à savoir par cœur

1. « Un message `recording.analysed` arrive, un feedback est créé. »
2. « Je note la voix et le texte. »
3. « La note globale est une moyenne pondérée par la grille. »
4. « Un critère sans donnée n'est pas noté. »
5. « Ce sont des règles, je peux tout expliquer. »
6. « Le formateur ajuste, et la note calculée reste visible. »
7. « Un enregistrement, un seul feedback. »
8. « Sans la grille, j'utilise une grille par défaut. »
9. « Sans l'analyse, le message est rejoué, puis part dans la DLQ. »
10. « `feedback.generated` sert à trois services, sans que je les appelle. »

### Les limites à reconnaître

- Seules les fautes de la liste sont repérées. Un correcteur complet demanderait un outil spécialisé.
- La note de prononciation est une estimation, basée sur la reconnaissance vocale.
- Ajuster un critère qui n'a pas été noté est ignoré sans message (voir la partie 5).
- Le numéro du formateur est envoyé par l'application, il n'est pas lu dans le jeton.
- Un apprenant connecté peut lire le feedback d'un autre en changeant le numéro dans l'adresse.

---

## 5. Un vrai commit à faire soi-même

**Le problème :** si on ajuste un critère absent du feedback, par exemple `PRONONCIATION`, la réponse est `200` et le statut devient `AJUSTE`, mais aucune note ne change. Le formateur croit avoir ajusté.

**Le résultat attendu :** `400`, « Critère non noté dans ce feedback : PRONONCIATION », et le feedback ne change pas.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Dridi-Feriel
```

```powershell
git merge origin/develop
```

2. `service/FeedbackService.java`, méthode `adjust` : au lieu d'ignorer un critère introuvable, lever une `IllegalArgumentException`. Regarder `orElseThrow`, déjà utilisé dans `deleteCorrection`.
3. Ajouter un test dans la classe qui contient `creerPuisModifierConserveNotesEtCorrections` : ajuster un critère absent, vérifier le `400`, puis relire le feedback et vérifier que son statut n'a pas changé.
4. Lancer les tests, puis envoyer avec **son propre compte** :

```powershell
mvn test -pl Backend/feedback-service
```

```powershell
git add Backend/feedback-service
```

```powershell
git commit -m "fix(feedback-service): refuser l'ajustement d'un critere non note"
```

```powershell
git push
```
