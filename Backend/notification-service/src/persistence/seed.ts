import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Canal, StatutTraitement } from '../models/notification.models';
import { Notification, Preference, ProcessedEvent, Template } from './schemas';

/** Modèles de messages : {{champ}} est remplacé par la valeur du payload de l'événement. */
const TEMPLATES: Array<[string, string, string]> = [
  ['feedback.generated', 'Feedback disponible', 'Votre feedback est prêt : {{scoreGlobal}}/20, niveau {{niveauEstime}}.'],
  ['user.registered', 'Bienvenue sur OralTrain !', 'Bonjour {{prenom}}, votre compte est prêt. Choisissez un exercice pour commencer.'],
  ['recording.analysed', 'Enregistrement analysé', "L'analyse de votre enregistrement n° {{recordingId}} est terminée."],
  ['recording.failed', "Échec de l'analyse", "L'enregistrement n° {{recordingId}} n'a pas pu être analysé : {{erreur}}"],
  ['feedback.validated', 'Feedback validé par votre formateur', 'Note retenue : {{scoreGlobal}}/20, niveau {{niveauEstime}}.'],
  ['simulation.completed', 'Examen blanc terminé', 'Résultat : {{scoreGlobal}}/20, niveau {{niveauEstime}}.'],
  ['progress.alert.raised', 'Alerte de progression', 'Apprenant n° {{userId}} : {{message}}'],
  ['attestation.issued', 'Attestation délivrée', 'Niveau {{niveau}} attesté. Code de vérification : {{codeVerification}}.'],
  ['class.path.assigned', 'Nouveau parcours assigné', 'Votre classe n° {{classeId}} a un nouveau parcours à préparer.'],
  ['trainer.comment.added', 'Commentaire de votre formateur', '{{contenu}}'],
  ['exercise.published', 'Nouvel exercice', '« {{titre}} » (niveau {{niveau}}) est disponible dans Exercices.'],
  ['subject.published', "Nouveau sujet d'examen", '« {{titre}} » est disponible dans Examens blancs.'],
];

/** Données de démonstration, insérées une seule fois ($setOnInsert). */
@Injectable()
export class DatabaseSeeder implements OnModuleInit {
  private readonly logger = new Logger(DatabaseSeeder.name);

  constructor(
    @InjectModel(Notification.name) private readonly notifications: Model<Notification>,
    @InjectModel(Preference.name) private readonly preferences: Model<Preference>,
    @InjectModel(Template.name) private readonly templates: Model<Template>,
    @InjectModel(ProcessedEvent.name) private readonly events: Model<ProcessedEvent>,
  ) {}

  async onModuleInit(): Promise<void> {
    await this.events.init(); // l'index unique existe avant la lecture du premier message
    const firstStart = (await this.templates.estimatedDocumentCount()) === 0;
    // Un modèle ajouté dans une nouvelle version arrive aussi dans une base existante ; un modèle modifié est gardé
    for (const [i, [eventType, sujet, corps]] of TEMPLATES.entries()) {
      await this.templates.updateOne(
        { eventType, canal: Canal.IN_APP },
        { $setOnInsert: { _id: String(i + 1), sujet, corps } },
        { upsert: true, setDefaultsOnInsert: true },
      );
    }
    if (!firstStart) {
      return;
    }
    await this.upsert(this.notifications, '1', {
      userId: '1',
      titre: 'Feedback disponible',
      contenu: 'Votre feedback est prêt : 15.2/20, niveau B2.',
      eventType: 'feedback.generated',
    });
    await this.upsert(this.notifications, '2', {
      userId: '2',
      titre: 'Alerte de progression',
      contenu: 'Apprenant n° 1 : stagnation sur la compétence FLUIDITE.',
      eventType: 'progress.alert.raised',
      lue: true,
      dateLecture: new Date(),
    });
    await this.upsert(this.preferences, '1', { emailActif: true, inAppActif: true });
    await this.upsert(this.events, '1', {
      eventId: 'evt-seed-notification-001',
      eventType: 'feedback.generated',
      payload: { feedbackId: 1, recordingId: 1, scoreGlobal: 15.2, niveauEstime: 'B2' },
      statut: StatutTraitement.TRAITE,
    });
    this.logger.log('Données de démonstration insérées dans MongoDB');
  }

  private async upsert(model: Model<any>, id: string, values: object): Promise<void> {
    await model.updateOne({ _id: id }, { $setOnInsert: values }, { upsert: true, setDefaultsOnInsert: true });
  }
}
