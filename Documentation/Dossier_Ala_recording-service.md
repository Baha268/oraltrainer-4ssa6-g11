# Dossier complet : Ala Salem, `recording-service`

**L'idée à faire passer :** « Mon service écoute vraiment la voix. Il mesure les pauses, le débit et l'intonation en Java, sans service externe. Et quand l'audio est mauvais, il le dit au lieu d'inventer une note. »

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

1. http://localhost:4200, connecté avec `rim` (formatrice), page **Administration → Enregistrements**
2. La même adresse dans une **fenêtre privée**, connecté avec `cherif` (apprenant)
3. L'éditeur, sur `AudioAnalyzer.java`
4. PowerShell, avec les commandes chargées

Les mots de passe sont dans `Backend/keycloak/OralTrainRealm-realm.json`.

### Étape 1 : présenter le service (30 s)

**Montrer :** fenêtre `rim`, **Administration → Enregistrements**.

**Dire :**
> « `recording-service` reçoit la réponse orale, la conserve et l'analyse. Il annonce ensuite le résultat dans RabbitMQ, et c'est ce message qui déclenche le feedback. »

### Étape 2 : envoyer une réponse (1 min 15)

**Faire,** fenêtre `cherif` :

1. **Exercices**, ouvrir « Argumentation structurée sur la transition numérique ».
2. **Importer un fichier audio**, choisir `Documentation\Audio\reponse-fr.wav`.
3. Coller ce texte dans « Ce que vous avez dit », puis **Envoyer ma réponse** :

```text
Selon moi, le télétravail est une solution utile pour les entreprises modernes. D'abord, il permet de gagner du temps et de réduire les transports. Ensuite, il améliore l'équilibre entre la vie privée et le travail. Cependant, certains salariés se sentent isolés. C'est pourquoi je propose un modèle mixte, par exemple trois jours au bureau et deux jours à la maison. En conclusion, chaque équipe doit choisir son organisation.
```

**Résultat,** en 2 secondes environ : débit **186 mots/min**, **6 pauses** de 0,9 s en moyenne, voix à **205 Hz ± 23**. Cliquer sur **Réécouter la réponse**.

**Dire :**
> « Ces trois mesures viennent de mon service. Les pauses et la hauteur de voix sont calculées dans le signal audio. Le débit utilise aussi le texte : le nombre de mots divisé par la durée. Sous le texte, l'application indique s'il a été transcrit ou saisi par l'élève. »

### Étape 3 : ouvrir le code (1 min 30)

**Montrer :** `Backend/recording-service/src/main/java/com/oraltrainer/recordingservice/service/AudioAnalyzer.java`

| Méthode | Ce qu'il faut dire |
|---|---|
| `energieParTrame` | « Je découpe le son en morceaux de 20 millisecondes et je mesure leur énergie. » |
| `detecterParole` | « Peu d'énergie, c'est du silence. Le seuil s'adapte au volume du micro. » |
| `mesurerPauses` | « Un silence d'au moins 0,3 seconde compte comme une pause. » |
| `mesurerHauteurs` | « Je cherche la période qui se répète dans le son : c'est l'autocorrélation. Elle donne la hauteur de la voix. » |

### Étape 4 : quand l'audio est mauvais (1 min)

**Faire :**

```powershell
Send-Audio .\Documentation\Audio\silence.wav
```

→ `201`, statut `ECHEC`, « Aucune voix détectée : parlez plus près du micro pendant quelques secondes. »

```powershell
Send-Audio .\Documentation\Captures\classe.jpg -Type image/jpeg
```

→ `400`, « Seuls les fichiers audio sont acceptés (reçu : image/jpeg) »

Fenêtre `cherif`, **Mes feedbacks** : l'échec est affiché avec sa raison et le bouton **Refaire l'enregistrement**.

**Dire :**
> « Ce sont deux cas différents. Une image est refusée tout de suite : `400`. Un vrai fichier audio mais silencieux est conservé, avec le statut `ECHEC` et la raison. L'apprenant est prévenu par l'événement `recording.failed`, et le bouton le ramène à l'exercice. Le message disparaît dès qu'une nouvelle réponse est analysée. »

### Étape 5 : la panne, le moment fort (1 min 30)

**Faire :**

```powershell
docker stop oraltrain-simulation
```

```powershell
Show-Code "http://localhost:8090/api/recordings/check-step?simulationId=1&stepId=2"
```

→ après **6 secondes**, `503`, « simulation-service ne répond pas pour le moment, réessayez dans quelques instants. »

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav
```

→ `201` : les exercices marchent toujours.

```powershell
docker start oraltrain-simulation
```

**Dire, pendant le redémarrage (environ 25 secondes) :**
> « Pour un examen, je dois vérifier que l'étape est ouverte. Sans réponse de `simulation-service`, je refuse avec un `503` clair plutôt que d'accepter un audio invalide. Un exercice n'a pas besoin de ce service, donc il continue de fonctionner. »

### Étape 6 : conclure (20 s)

**Montrer :** fenêtre `rim`, **Administration → Événements reçus** : `recording.analysed`, puis `feedback.generated`.

**Dire :**
> « J'ai fini mon travail quand j'ai publié `recording.analysed`. Je ne sais pas qui l'écoute, et je n'attends personne. »

### Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| `401` dans PowerShell | `Get-Jeton rim` |
| `Send-Audio` n'est pas reconnu | Relancer `.\Documentation\demo-soutenance.ps1` dans cette fenêtre |
| Le feedback n'arrive pas | `Show-Files` : la file `feedback.recording.queue` doit être vide |
| `503` partout | `docker compose ps`, puis `docker compose up -d` |

**Parler au micro en direct** est plus parlant, mais plus risqué : il faut autoriser le micro et avoir une salle calme. Essayez-le avant sur le PC de la soutenance, et gardez le fichier en secours.

---

## 2. Comprendre le service

| | |
|---|---|
| **Port** | `8083`, mais l'application passe toujours par la gateway (`8090`) |
| **Base** | MySQL, `recording_db` |
| **Branche Git** | `Salem_Ala` |
| **Dans l'application** | Enregistreur des **Exercices** et des **Examens blancs**, **Administration → Enregistrements** |

### Les données

```text
Enregistrement 1 ──── 0..1 Transcription   (texte, langue, confiance)
      │        └───── 0..1 AnalyseVocale 1 ──── 0..1 ScorePrononciation
      └ (par enregistrementId) FichierAudio   (contenu du fichier)
```

| Entité | À retenir |
|---|---|
| `Enregistrement` | `userId`, puis `exerciseId` **ou** `simulationId` + `etapeId`. Statut, relances, dernière erreur |
| `Transcription` | `moteur` dit d'où vient le texte : le navigateur ou la saisie de l'élève |
| `FichierAudio` | Table à part : lister les enregistrements ne charge pas les fichiers |
| `AnalyseVocale` | Débit, pauses, hauteur de voix, notes de fluidité et d'intonation |
| `ScorePrononciation` | Existe seulement si le navigateur a transcrit la voix |

**Statuts :** `RECU` → `ANALYSE` ou `ECHEC`. `EN_TRANSCRIPTION` et `EN_ANALYSE` servent aux enregistrements créés par l'API sans fichier.

### Le code, dans l'ordre où l'ouvrir

Dossier : `Backend/recording-service/src/main/java/com/oraltrainer/recordingservice/`

| Fichier | Rôle |
|---|---|
| `controller/RecordingController.java` | Reçoit les requêtes, dont l'envoi du fichier (`/upload`) |
| `service/RecordingService.java` | **Les règles** : contrôles, enregistrement, analyse, relance |
| `service/AudioAnalyzer.java` | **La valeur ajoutée** : le calcul sur le signal |
| `clientfeign/SimulationClient.java` | L'appel vers `simulation-service` |
| `clientfeign/SimulationClientFallback.java` | La réponse `503` quand il est arrêté |
| `producer/RecordingProducer.java` | Crée `recording.analysed` et `recording.failed` |
| `producer/OralEventPublisher.java` | Les envoie après la validation en base |
| `exception/GlobalExceptionHandler.java` | Transforme les exceptions en `400`, `404`, `409`, `503` |

**S'il n'y a que cinq minutes pour réviser**, lire `uploadAudio`, `analyserAudio` et `retry` dans `RecordingService.java`.

### Ce qui se passe quand on envoie un audio

1. Fichier vide ou pas un fichier audio ? → `400`
2. Ni exercice, ni examen ? → `400`
3. C'est un examen ? Demander à `simulation-service` si l'étape est ouverte. Sinon → `409`
4. Enregistrer l'audio.
5. L'analyser.
   - Réussite : statut `ANALYSE`, événement `recording.analysed`.
   - Échec : statut `ECHEC` avec la raison, événement `recording.failed`.

### Comment les notes sont calculées

| Note | Règle |
|---|---|
| **Fluidité** | 18/20 jusqu'à 15 % de silence, puis elle baisse. Un débit hors de 100 à 180 mots/min enlève jusqu'à 6 points |
| **Intonation** | Plus la hauteur varie, plus la note monte. Une voix monotone varie de moins de 5 % |
| **Prononciation** | Confiance de la reconnaissance vocale du navigateur × 20, au plus 18,5 |

### Toutes les API

Swagger : http://localhost:8090/webjars/swagger-ui/index.html?urls.primaryName=recording-service

| Méthode et chemin | Effet | Qui |
|---|---|---|
| `GET /api/recordings`, `/{id}` | Lister (filtres `userId`, `statut`), lire | Tous |
| `POST /api/recordings/upload` | **Envoyer un audio et l'analyser** | Tous |
| `POST /api/recordings` | Déclarer un enregistrement sans fichier | Tous |
| `POST /api/recordings/{id}/retry` | Refaire l'analyse du même fichier (3 fois au plus) | Tous |
| `GET /api/recordings/{id}/audio` | Réécouter | Tous |
| `GET`, `PUT /api/recordings/{id}/transcription` | Lire, corriger le texte | Tous |
| `GET /api/recordings/{id}/analysis` | Lire l'analyse | Tous |
| `GET /api/recordings/check-step` | Étape d'examen ouverte ? (`simulationId`, `stepId`) | Tous |
| `PUT /api/recordings/{id}`, `/{id}/analysis` | Modifier | Formateur |
| `DELETE /api/recordings/{id}` | Supprimer avec l'audio | Formateur |

« Tous » veut dire : tout utilisateur connecté. Sans jeton, la réponse est toujours `401`.

---

## 3. Tout tester à la main

Préparation : les commandes de la partie 1, puis `Reset-Cherif`. Comptez 15 minutes.

### T1. Un audio avec son texte

Refaire l'étape 2 du scénario.

- [ ] 186 mots/min, 6 pauses, 205 Hz ± 23, et cinq notes par critère.
- [ ] Sous le texte : « Saisi ou corrigé par vous. » La formatrice, elle, lit : « Saisi ou corrigé par l'élève : comparez-le avec l'audio. »
- [ ] **Réécouter la réponse** joue le fichier envoyé.

### T2. Le même audio sans texte

```powershell
Send-Audio .\Documentation\Audio\reponse-fr.wav
```

- [ ] `201`, débit `0`, fluidité 15,4/20, intonation 12,7/20.
- [ ] Dans **Mes feedbacks**, ce feedback n'a que deux notes : on ne note pas ce qu'on n'a pas.

### T3. Le silence

```powershell
Send-Audio .\Documentation\Audio\silence.wav
```

- [ ] `201`, statut `ECHEC`, « Aucune voix détectée… ». Noter le numéro de l'enregistrement.

Fenêtre `cherif`, **Mes feedbacks**.

- [ ] L'échec est affiché avec sa raison et le bouton **Refaire l'enregistrement**.

Cliquer sur ce bouton, importer `reponse-fr.wav` et envoyer. Revenir sur **Mes feedbacks**.

- [ ] L'échec a disparu.

La relance existe aussi dans l'API, mais pas dans l'application : le même fichier donne toujours le même résultat. Remplacer `12` par le numéro noté, et lancer la dernière commande **quatre fois** :

```powershell
$n = 12
```

```powershell
Show-Code "http://localhost:8090/api/recordings/$n/retry" -Methode POST
```

- [ ] `200` trois fois, puis `409`, « Nombre maximal de relances atteint (3) : refaites l'enregistrement »

### T4. Les fichiers refusés

```powershell
Send-Audio .\Documentation\Captures\classe.jpg -Type image/jpeg
```

- [ ] `400`, « Seuls les fichiers audio sont acceptés (reçu : image/jpeg) »

```powershell
Send-Audio .\README.md
```

- [ ] `201`, statut `ECHEC`, « Format audio non lisible : envoyez un fichier WAV. » Le fichier se dit audio, mais son contenu ne l'est pas.

### T5. La sécurité

```powershell
Show-Code http://localhost:8083/api/recordings -SansJeton
```

- [ ] `401`, même en appelant le port du service directement.

```powershell
Get-Jeton cherif
```

```powershell
Show-Code http://localhost:8090/api/recordings/1 -Methode DELETE
```

- [ ] `403`, « Votre rôle ne permet pas cette opération. »

### T6. La panne

Refaire l'étape 5 du scénario.

- [ ] `503` pour l'étape d'examen, `201` pour l'exercice.
- [ ] Environ 25 secondes après `docker start`, la première commande répond `200`.

### T7. L'état du service et les tests automatiques

Ouvrir http://localhost:8083/actuator/health

- [ ] `status` vaut `UP`, avec un bloc `messagerie` pour RabbitMQ.

```powershell
mvn test -pl Backend/recording-service
```

- [ ] `BUILD SUCCESS`, 19 tests.

### Nettoyage

```powershell
Reset-Cherif
```

---

## 4. Questions probables

**Est-ce de l'intelligence artificielle ?** Non, c'est du traitement du signal : énergie du son et autocorrélation. Je peux expliquer chaque note. → `service/AudioAnalyzer.java`

**Qui transcrit la voix ?** Le navigateur, si l'apprenant coche la case, ou l'apprenant qui écrit son texte. Mon service ne transcrit pas.

**Pourquoi n'y a-t-il pas toujours une note de prononciation ?** Elle dépend de la confiance de la reconnaissance vocale. Sans elle, je n'ai aucune mesure, donc je ne donne pas de note.

**Pourquoi seulement le WAV ?** Java le lit sans bibliothèque externe. L'application convertit l'audio du navigateur avant l'envoi.

**Pourquoi un appel OpenFeign vers `simulation-service` et pas un événement ?** J'ai besoin de la réponse avant d'accepter l'audio : c'est synchrone. → `verifySimulationStepIfApplicable`

**Pourquoi RabbitMQ pour le feedback ?** L'apprenant n'a pas à attendre la correction. Si `feedback-service` est arrêté, le message attend dans la file.

**À quel moment l'événement est-il envoyé ?** Après la validation en base. Sinon, `feedback-service` pourrait chercher un enregistrement qui n'existe pas encore. → `producer/OralEventPublisher.java`

**L'élève peut-il coller un texte différent de ce qu'il dit ?** Oui, et je le signale. Si le texte n'est pas la transcription exacte du navigateur, le formateur lit « Saisi ou corrigé par l'élève : comparez-le avec l'audio. » Il peut réécouter et ajuster les notes. Il n'y a pas non plus de note de prononciation dans ce cas.

**À quoi sert la relance de l'API ?** L'audio est conservé : on peut refaire l'analyse après une mise à jour du calcul, sans redemander l'enregistrement. Pour un élève, elle ne sert à rien, donc l'application lui propose de refaire l'enregistrement. La limite de 3 vient du Config Server, propriété `oraltrain.recording.max-relances`.

**Pourquoi `201` quand l'analyse échoue ?** L'audio est bien créé et conservé. C'est son statut qui dit `ECHEC`, avec la raison.

**Quelle taille maximale ?** 20 Mo. Au-delà : `413`.

### Dix phrases à savoir par cœur

1. « Je reçois l'audio, je l'analyse et j'annonce le résultat. »
2. « Je découpe le son en trames de 20 millisecondes. »
3. « Une pause, c'est au moins 0,3 seconde de silence. »
4. « L'autocorrélation donne la hauteur de la voix. »
5. « Sans donnée, je ne donne pas de note. »
6. « L'audio est dans une table à part, pour que les listes restent rapides. »
7. « OpenFeign, parce que j'ai besoin de la réponse tout de suite. »
8. « RabbitMQ, parce que personne n'a besoin d'attendre le feedback. »
9. « `400` : mauvais fichier. `409` : mauvais moment. `503` : service arrêté. »
10. « L'événement part après la validation en base. »

### Les limites à reconnaître

- Les notes sont des **indicateurs d'entraînement**, pas une évaluation officielle.
- **Le texte saisi n'est pas comparé à la voix.** Le débit, la grammaire, le vocabulaire et la cohérence en dépendent. Il faudrait transcrire l'audio sur le serveur.
- Les fichiers audio sont dans MySQL. Avec beaucoup d'utilisateurs, il faudrait un stockage de fichiers dédié.
- Relancer un enregistrement qui n'a pas de fichier le laisse bloqué (voir la partie 5).
- Un apprenant connecté peut lire l'enregistrement d'un autre en changeant le numéro dans l'adresse.

---

## 5. Un vrai commit à faire soi-même

**Le problème :** un enregistrement en `ECHEC` **sans fichier audio** peut être relancé par l'API. Il passe alors en `EN_TRANSCRIPTION` et y reste, car il n'y a rien à analyser. C'est le cas de l'enregistrement n° 2 des données de départ.

**Le résultat attendu :** relancer sans fichier doit donner `409`, « Aucun fichier audio à analyser », et le statut doit rester `ECHEC`.

**Les étapes**

1. Récupérer le projet à jour sur sa branche :

```powershell
git checkout Salem_Ala
```

```powershell
git merge origin/develop
```

2. `service/RecordingService.java`, méthode `retry` : chercher le fichier audio **avant** d'augmenter le nombre de relances. S'il n'existe pas, lever une `IllegalStateException`, comme les deux contrôles au début de la méthode.
3. Supprimer le bloc à la fin de la méthode, devenu inutile.
4. Ajouter un test dans la classe qui contient `unAudioSilencieuxDonneUnEchecRejouable` : créer un enregistrement sans fichier, le mettre en `ECHEC`, le relancer, vérifier le `409`.
5. Lancer les tests, puis envoyer avec **son propre compte** :

```powershell
mvn test -pl Backend/recording-service
```

```powershell
git add Backend/recording-service
```

```powershell
git commit -m "fix(recording-service): refuser la relance sans fichier audio"
```

```powershell
git push
```
