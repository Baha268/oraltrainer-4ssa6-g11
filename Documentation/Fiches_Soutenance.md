# Fiches de soutenance

Une partie commune, puis une fiche par membre. Lisez le fichier cité avant de retenir la réponse : le jury demandera d'ouvrir le code.

## Questions communes

**Pourquoi une API Gateway ?** Le frontend ne connaît qu'une adresse (`:8090`). La gateway choisit le service d'après le chemin, trouve son adresse dans Eureka (`lb://`), vérifie le jeton, gère CORS et répond proprement quand un service est arrêté. Voir `Backend/api-gateway/src/main/resources/application.properties`.

**À quoi sert Eureka ?** Chaque service s'y inscrit avec son nom et son adresse. Les autres l'appellent par son nom. On peut donc ajouter une instance sans rien modifier ailleurs.

**Synchrone ou asynchrone, comment choisir ?** Synchrone (OpenFeign) quand il faut la réponse pour continuer : vérifier qu'une étape d'examen est ouverte. Asynchrone (RabbitMQ) quand l'appelant n'a pas à attendre : générer un feedback après un enregistrement.

**Que se passe-t-il si un service appelé est arrêté ?** Feign abandonne après un délai, Resilience4j ouvre le circuit après plusieurs échecs, et la classe `…ClientFallback` fournit une réponse partielle ou une erreur `503`. Une erreur `404` du service appelé, elle, reste une `404` : ce n'est pas une panne.

**Et si c'est un consommateur RabbitMQ qui est arrêté ?** La file est durable, le message attend. Au redémarrage il est traité. S'il échoue plusieurs fois, il part dans la file `.dlq`.

**Que se passe-t-il si un message arrive deux fois ?** Il est ignoré : chaque consommateur garde une trace de ce qu'il a déjà traité.

**Comment la sécurité fonctionne-t-elle ?** Keycloak signe un jeton JWT. La gateway et chaque microservice vérifient la signature avec la clé publique de Keycloak, puis lisent les rôles `user` et `admin` (`config/SecurityConfig.java`). Un appel direct sur le port d'un service est donc refusé aussi.

**Et quand il n'y a pas d'utilisateur, par exemple dans un `@RabbitListener` ?** Le service demande son propre jeton à Keycloak (*client credentials*), voir `config/FeignConfig.java`.

**Pourquoi une base par service ?** Chaque service change son modèle sans casser les autres. On garde seulement l'identifiant de l'objet distant, et on demande le reste par Feign.

**Pourquoi `notification-service` est-il en Node.js ?** C'est le service partagé qui montre que l'architecture accepte plusieurs technologies : NestJS et MongoDB, mais le même Eureka, le même RabbitMQ et le même Keycloak.

---

## Beha Eddine Cherif : `content-service`

**Rôle.** Le catalogue : certifications, sujets, exercices et grilles d'évaluation.

**Valeur ajoutée.** Deux instances avec répartition de charge, et reprise automatique sur l'autre instance quand l'une s'arrête. Indicateur de santé `catalogue` personnalisé.

**Démonstration.** `Show-Repartition` (script `demo-soutenance.ps1`) : les réponses viennent de `8082` et `8092`. Puis `docker stop oraltrain-content` et recommencer : le service répond toujours. Le scénario complet est dans [Scenario_Baha_content-service.md](Scenario_Baha_content-service.md), le code et les tests dans [Dossier_Baha_content-service.md](Dossier_Baha_content-service.md).

- **Quel algorithme répartit la charge ?** `RandomLoadBalancer`, pour ce service uniquement (`ContentLoadBalancerConfig.java` dans la gateway). Les autres gardent le *round robin* par défaut.
- **Que fait la gateway si l'instance choisie est morte ?** Elle met cette instance de côté pendant 10 secondes (`InstancesEnPanneSupplier.java`), et le filtre `Retry` rejoue le `GET` sur l'autre. Seulement les `GET` : rejouer un `POST` pourrait créer deux fois la même donnée.
- **Quelle règle vérifie une grille ?** La somme des pondérations doit faire 100 %, sinon `400`.
- **Quel appel Feign faites-vous ?** `simulation-service`, avant de supprimer un sujet. S'il est utilisé dans un examen : `409`. Si le service est arrêté : `503`, car une suppression ne s'annule pas.
- **Quels événements RabbitMQ publiez-vous ?** `exercise.published` et `subject.published`, une seule fois, quand l'état passe à « Publié ». `notification-service` prévient tous les apprenants.
- **À quoi sert l'indicateur `catalogue` ?** Il compte sujets et exercices. Si la base ne répond plus, `health` passe `DOWN` et Eureka n'envoie plus de trafic.

## Ala Salem : `recording-service`

**Rôle.** Recevoir l'audio, le conserver, l'analyser et prévenir les autres services.

**Valeur ajoutée.** Une vraie analyse du signal, écrite en Java sans service externe (`service/AudioAnalyzer.java`).

**Démonstration.** Enregistrer une réponse dans « Exercices », puis montrer le débit, les pauses et la hauteur de voix sur le feedback. Scénario, code, tests et questions : [Dossier_Ala_recording-service.md](Dossier_Ala_recording-service.md).

- **Comment détecter les pauses ?** Le son est découpé en trames de 20 ms. Celles qui ont peu d'énergie sont du silence ; un silence d'au moins 0,3 s est une pause.
- **Comment mesurer l'intonation ?** L'autocorrélation donne la hauteur de la voix entre 70 et 400 Hz. Plus elle varie, plus la note monte. Une voix monotone varie de moins de 5 %.
- **D'où vient la note de prononciation ?** De la confiance du moteur de reconnaissance vocale. Sans transcription automatique, il n'y a pas de note de prononciation : on ne l'invente pas.
- **Et si le fichier n'est pas un WAV ?** Statut `ECHEC` avec la raison, et événement `recording.failed`. L'application propose à l'élève de refaire l'enregistrement.
- **Le texte correspond-il à la voix ?** Ce n'est pas vérifié. Sous le texte, le formateur voit s'il a été transcrit ou saisi par l'élève, et il peut réécouter l'audio.
- **Pourquoi l'audio est-il dans une table à part ?** Lister les enregistrements ne charge pas les fichiers.

## Yessmine Aissa Larousse : `simulation-service`

**Rôle.** L'examen blanc : préparation, monologue, échange avec le jury.

**Valeur ajoutée.** Les questions du jury sont créées à partir du sujet, et la note finale est calculée automatiquement à partir des feedbacks reçus.

**Démonstration.** Passer un examen dans « Examens blancs » : l'écran affiche la note sans rechargement manuel. Scénario, code, tests et questions : [Dossier_Yessmine_simulation-service.md](Dossier_Yessmine_simulation-service.md).

- **Comment la note arrive-t-elle ?** `feedback-service` publie `feedback.generated`. `SimulationEventConsumer` range la note sur l'étape. Quand les deux étapes orales sont notées, `finalizeIfComplete` calcule la moyenne et publie `simulation.completed`.
- **Et si un feedback arrive avant la fin de l'examen ?** Il est gardé sur l'étape. Le calcul attend que tout soit terminé, quel que soit l'ordre d'arrivée.
- **Et si deux messages arrivent en même temps ?** `findByIdForUpdate` pose un verrou sur la ligne : aucune des deux notes n'est perdue.
- **Quel appel Feign faites-vous ?** `content-service`, pour le sujet et les durées de la certification.

## Feriel Dridi : `feedback-service`

**Rôle.** Noter la réponse, corriger et conseiller. Le formateur valide ou ajuste.

**Valeur ajoutée.** Un feedback généré sans intervention : six critères, niveau CECRL, corrections et conseils (`FeedbackGenerator.java`, `TextAnalyzer.java`).

**Démonstration.** Ouvrir un feedback avec `rim`, écouter l'audio, ajuster une note : la moyenne change, et le niveau aussi si un seuil est franchi. Scénario, code, tests et questions : [Dossier_Feriel_feedback-service.md](Dossier_Feriel_feedback-service.md).

- **Comment la note globale est-elle calculée ?** Moyenne pondérée par la grille de l'exercice, lue par Feign dans `content-service`. Si la grille est inaccessible, une grille par défaut est utilisée.
- **Est-ce de l'intelligence artificielle ?** Non, ce sont des règles : fautes fréquentes, connecteurs logiques, variété du vocabulaire. La grammaire est plafonnée à 16/20, car ne pas trouver de faute ne prouve pas qu'il n'y en a pas.
- **Où sont le synchrone et l'asynchrone ?** Le message `recording.analysed` déclenche le travail (asynchrone), puis Feign lit la transcription, l'analyse et la grille (synchrone).
- **La note d'origine est-elle perdue après un ajustement ?** Non. La note du formateur est enregistrée à côté de la note calculée, et les deux s'affichent.

## Ahmed Chaabeni : `progress-service`

**Rôle.** Suivre l'apprenant : historique, objectifs, alertes, attestations.

**Valeur ajoutée.** Niveau et tendance recalculés après chaque séance, alerte automatique au formateur, attestation avec un code vérifiable.

**Démonstration.** « Ma progression » : courbes, niveau et tendance, puis l'alerte sur l'accueil de `rim` et la vérification d'un code d'attestation. Scénario, code, tests et questions : [Dossier_Ahmed_progress-service.md](Dossier_Ahmed_progress-service.md).

- **Comment le niveau est-il calculé ?** Moyenne des trois dernières mesures de chaque compétence, puis moyenne des compétences (`ProgressCalculator.java`). Une séance ratée ne suffit donc pas à tout changer.
- **Et la tendance ?** Chaque compétence de la dernière séance est comparée à ses trois mesures précédentes, puis on fait la moyenne des écarts. À partir de 0,5 point, c'est une hausse ou une baisse.
- **Peut-on obtenir n'importe quelle attestation ?** Non. Le niveau minimal est lu dans `content-service`. S'il n'est pas atteint : `409`.
- **Comment le bon formateur est-il prévenu ?** Feign vers `classroom-service` (`/api/classes/by-learner/{userId}`), puis l'événement `progress.alert.raised`.

## Med Hedi Guidara : `classroom-service`

**Rôle.** Établissements, classes, inscriptions, parcours et commentaires.

**Valeur ajoutée.** Un tableau de bord qui réunit trois services et reste utilisable quand l'un d'eux est arrêté.

**Démonstration.** Ouvrir une classe avec `rim`, puis `docker stop oraltrain-progress` et recharger : les noms restent, la page annonce que des résultats manquent. Le scénario complet est dans [Scenario_Hedi_classroom-service.md](Scenario_Hedi_classroom-service.md).

- **D'où viennent les données ?** Les inscriptions de la base locale, les noms de `user-service`, les résultats de `progress-service`.
- **Pourquoi un seul appel à `progress-service` ?** `/api/progress/summary?userIds=1,2,3` renvoie toute la classe. Un appel par élève serait bien plus lent.
- **Que veut dire `donneesPartielles` ?** Un service n'a pas répondu. Le frontend affiche un avertissement plutôt qu'une moyenne fausse.
- **Quelles règles métier ?** Pas deux inscriptions du même apprenant, pas d'inscription dans une classe fermée, et le formateur doit exister.

## Équipe : `user-service` et `notification-service`

- **Qui stocke les mots de passe ?** Keycloak seulement. `user-service` garde le profil, créé à la première connexion et relié par `keycloakId`.
- **Comment `notification-service` trouve-t-il `user-service` ?** Il s'inscrit dans Eureka et y lit l'adresse, comme un service Spring.
- **Pourquoi MongoDB ?** Le contenu d'un événement change selon son type : un document convient mieux qu'une table fixe.
- **Comment écoute-t-il tous les événements ?** Sa file est liée à l'exchange avec le motif `#`.

---

## Avant la démonstration

1. Redémarrer Docker Desktop, puis `docker compose up -d` au moins 5 minutes avant.
2. Vérifier que tout est `healthy` avec `docker compose ps`, et que les 10 applications sont dans Eureka (gateway et Config Server compris).
3. Se connecter une fois avec `sarra` et une fois avec `rim`.
4. Autoriser le micro dans Chrome ou Edge.
