import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { randomUUID } from 'crypto';
import {
  Canal,
  EvenementTraiteDto,
  ModeleMessageDto,
  NotificationDto,
  PreferenceNotificationDto,
  StatutTraitement,
} from './models/notification.models';

/**
 * Service de stockage et logique CRUD pour notification-service.
 * Prêt pour connexion MongoDB via la variable d'environnement MONGO_URI.
 */
@Injectable()
export class NotificationService {
  // Configuration cible MongoDB (utilisée lorsque MongoDB est activé en production / Docker)
  public static readonly DEFAULT_MONGO_URI =
    process.env.MONGO_URI ?? 'mongodb://localhost:27017/notification_db';

  private seq = 10;
  private notifications: NotificationDto[] = [];
  private preferences: PreferenceNotificationDto[] = [];
  private templates: ModeleMessageDto[] = [];
  private events: EvenementTraiteDto[] = [];

  constructor() {
    this.seedInitialData();
  }

  private seedInitialData() {
    const now = new Date().toISOString();

    this.notifications.push(
      {
        id: '1',
        userId: '1',
        canal: Canal.IN_APP,
        titre: 'Feedback pédagogique disponible',
        contenu: 'Votre enregistrement sur le télétravail a obtenu 15.2/20 (B2).',
        lue: false,
        dateCreation: now,
        dateLecture: null,
      },
      {
        id: '2',
        userId: '2',
        canal: Canal.EMAIL,
        titre: 'Alerte de progression détectée',
        contenu: 'Stagnation détectée pour l’apprenant #1 sur la compétence FLUIDITE.',
        lue: true,
        dateCreation: now,
        dateLecture: now,
      },
    );

    this.preferences.push({
      userId: '1',
      emailActif: true,
      inAppActif: true,
      typesDesactives: [],
    });

    this.templates.push(
      {
        id: '1',
        eventType: 'feedback.generated',
        canal: Canal.IN_APP,
        sujet: 'Feedback disponible',
        corps: 'Votre feedback #{{feedbackId}} est prêt (score {{scoreGlobal}}/20, niveau {{niveauEstime}}).',
      },
      {
        id: '2',
        eventType: 'user.registered',
        canal: Canal.EMAIL,
        sujet: 'Bienvenue sur OralTrain !',
        corps: 'Votre compte OralTrain a bien été activé.',
      },
    );

    this.events.push({
      id: '1',
      eventId: 'evt-seed-notification-001',
      eventType: 'feedback.generated',
      payload: { feedbackId: 1, recordingId: 1, scoreGlobal: 15.2, niveauEstime: 'B2' },
      statut: StatutTraitement.TRAITE,
      dateReception: now,
    });
  }

  // --- Notifications ---

  findAllNotifications(userId?: string, lue?: string): NotificationDto[] {
    return this.notifications.filter((n) => {
      if (userId && n.userId !== userId) return false;
      if (lue !== undefined && lue !== '') {
        const expected = lue === 'true';
        if (n.lue !== expected) return false;
      }
      return true;
    });
  }

  findNotificationById(id: string): NotificationDto {
    const found = this.notifications.find((n) => n.id === id);
    if (!found) {
      throw new NotFoundException(`Notification introuvable : id=${id}`);
    }
    return found;
  }

  createNotification(input: Partial<NotificationDto>): NotificationDto {
    if (!input.userId || !input.titre || !input.contenu) {
      throw new BadRequestException('Les champs userId, titre et contenu sont obligatoires');
    }
    const created: NotificationDto = {
      id: String(++this.seq),
      userId: String(input.userId),
      canal: input.canal ?? Canal.IN_APP,
      titre: input.titre,
      contenu: input.contenu,
      lue: input.lue ?? false,
      dateCreation: input.dateCreation ?? new Date().toISOString(),
      dateLecture: input.lue ? new Date().toISOString() : null,
    };
    this.notifications.push(created);
    return created;
  }

  updateNotification(id: string, input: Partial<NotificationDto>): NotificationDto {
    const existing = this.findNotificationById(id);
    if (input.userId !== undefined) existing.userId = String(input.userId);
    if (input.canal !== undefined) existing.canal = input.canal;
    if (input.titre !== undefined) existing.titre = input.titre;
    if (input.contenu !== undefined) existing.contenu = input.contenu;
    if (input.lue !== undefined) {
      existing.lue = input.lue;
      existing.dateLecture = input.lue ? existing.dateLecture ?? new Date().toISOString() : null;
    }
    return existing;
  }

  markNotificationAsRead(id: string): NotificationDto {
    const existing = this.findNotificationById(id);
    existing.lue = true;
    existing.dateLecture = new Date().toISOString();
    return existing;
  }

  deleteNotification(id: string): void {
    const idx = this.notifications.findIndex((n) => n.id === id);
    if (idx === -1) {
      throw new NotFoundException(`Notification introuvable : id=${id}`);
    }
    this.notifications.splice(idx, 1);
  }

  // --- Préférences ---

  findAllPreferences(userId?: string): PreferenceNotificationDto[] {
    return userId ? this.preferences.filter((p) => p.userId === userId) : this.preferences;
  }

  findPreferenceByUserId(userId: string): PreferenceNotificationDto {
    const found = this.preferences.find((p) => p.userId === userId);
    if (!found) {
      throw new NotFoundException(`Préférences introuvables pour userId=${userId}`);
    }
    return found;
  }

  upsertPreference(input: Partial<PreferenceNotificationDto>, routeUserId?: string): PreferenceNotificationDto {
    const uid = String(routeUserId ?? input.userId ?? '');
    if (!uid) {
      throw new BadRequestException('Le champ userId est obligatoire');
    }
    const existing = this.preferences.find((p) => p.userId === uid);
    if (existing) {
      if (input.emailActif !== undefined) existing.emailActif = input.emailActif;
      if (input.inAppActif !== undefined) existing.inAppActif = input.inAppActif;
      if (input.typesDesactives !== undefined) existing.typesDesactives = input.typesDesactives;
      return existing;
    }
    const created: PreferenceNotificationDto = {
      userId: uid,
      emailActif: input.emailActif ?? true,
      inAppActif: input.inAppActif ?? true,
      typesDesactives: input.typesDesactives ?? [],
    };
    this.preferences.push(created);
    return created;
  }

  deletePreference(userId: string): void {
    const idx = this.preferences.findIndex((p) => p.userId === userId);
    if (idx === -1) {
      throw new NotFoundException(`Préférences introuvables pour userId=${userId}`);
    }
    this.preferences.splice(idx, 1);
  }

  // --- Modèles de messages ---

  findAllTemplates(): ModeleMessageDto[] {
    return this.templates;
  }

  findTemplateById(id: string): ModeleMessageDto {
    const found = this.templates.find((t) => t.id === id);
    if (!found) {
      throw new NotFoundException(`Modèle introuvable : id=${id}`);
    }
    return found;
  }

  createTemplate(input: Partial<ModeleMessageDto>): ModeleMessageDto {
    if (!input.eventType || !input.sujet || !input.corps) {
      throw new BadRequestException('Les champs eventType, sujet et corps sont obligatoires');
    }
    const created: ModeleMessageDto = {
      id: String(++this.seq),
      eventType: input.eventType,
      canal: input.canal ?? Canal.IN_APP,
      sujet: input.sujet,
      corps: input.corps,
    };
    this.templates.push(created);
    return created;
  }

  updateTemplate(id: string, input: Partial<ModeleMessageDto>): ModeleMessageDto {
    const existing = this.findTemplateById(id);
    if (input.eventType !== undefined) existing.eventType = input.eventType;
    if (input.canal !== undefined) existing.canal = input.canal;
    if (input.sujet !== undefined) existing.sujet = input.sujet;
    if (input.corps !== undefined) existing.corps = input.corps;
    return existing;
  }

  deleteTemplate(id: string): void {
    const idx = this.templates.findIndex((t) => t.id === id);
    if (idx === -1) {
      throw new NotFoundException(`Modèle introuvable : id=${id}`);
    }
    this.templates.splice(idx, 1);
  }

  // --- Événements traités (idempotence) ---

  findAllEvents(): EvenementTraiteDto[] {
    return this.events;
  }

  findEventById(id: string): EvenementTraiteDto {
    const found = this.events.find((e) => e.id === id);
    if (!found) {
      throw new NotFoundException(`Événement introuvable : id=${id}`);
    }
    return found;
  }

  createEvent(input: Partial<EvenementTraiteDto>): EvenementTraiteDto {
    const eventId = input.eventId ?? randomUUID();
    if (this.events.some((e) => e.eventId === eventId)) {
      throw new ConflictException(`Événement déjà traité (idempotence) : eventId=${eventId}`);
    }
    if (!input.eventType) {
      throw new BadRequestException('Le champ eventType est obligatoire');
    }
    const created: EvenementTraiteDto = {
      id: String(++this.seq),
      eventId,
      eventType: input.eventType,
      payload: input.payload ?? {},
      statut: input.statut ?? StatutTraitement.TRAITE,
      dateReception: input.dateReception ?? new Date().toISOString(),
    };
    this.events.push(created);
    return created;
  }

  deleteEvent(id: string): void {
    const idx = this.events.findIndex((e) => e.id === id);
    if (idx === -1) {
      throw new NotFoundException(`Événement introuvable : id=${id}`);
    }
    this.events.splice(idx, 1);
  }
}
