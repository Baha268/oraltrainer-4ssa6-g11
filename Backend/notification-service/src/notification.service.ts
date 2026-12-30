import { ConflictException, Injectable, Logger, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { randomUUID } from 'crypto';
import { Model } from 'mongoose';
import {
  EventRequest,
  NotificationRequest,
  NotificationUpdateRequest,
  PreferenceUpdateRequest,
  TemplateRequest,
  TemplateUpdateRequest,
} from './dto/requests.dto';
import {
  Canal,
  EvenementTraiteDto,
  ModeleMessageDto,
  NotificationDto,
  PreferenceNotificationDto,
  StatutTraitement,
} from './models/notification.models';
import { Notification, Preference, ProcessedEvent, Template } from './persistence/schemas';
import { UserClient } from './clientfeign/user.client';
import { concernsAllLearners, OralEventMessage, recipientsOf, render } from './rabbitmq/event-routing';

const DUPLICATE_KEY = 11000;

/** Notifications, préférences, modèles et événements traités, conservés dans MongoDB. */
@Injectable()
export class NotificationService {
  private readonly logger = new Logger(NotificationService.name);

  constructor(
    @InjectModel(Notification.name) private readonly notifications: Model<Notification>,
    @InjectModel(Preference.name) private readonly preferences: Model<Preference>,
    @InjectModel(Template.name) private readonly templates: Model<Template>,
    @InjectModel(ProcessedEvent.name) private readonly events: Model<ProcessedEvent>,
    private readonly userClient: UserClient,
  ) {}

  // --- Événements RabbitMQ ---

  /**
   * Transforme un événement en notifications. Renvoie false s'il a déjà été traité.
   * L'id de chaque notification est déterministe : si le service s'arrête au milieu du traitement,
   * RabbitMQ relivre le message et rien n'est créé en double.
   */
  async handleEvent(event: OralEventMessage): Promise<boolean> {
    const { eventId, eventType } = event;
    if (await this.events.exists({ eventId })) {
      return false;
    }
    const template = await this.templates.findOne({ eventType, canal: Canal.IN_APP }).lean();
    const recipients = concernsAllLearners(event) ? await this.userClient.getActiveLearnerIds() : recipientsOf(event);
    let created = 0;
    for (const userId of recipients) {
      if (!(await this.acceptsInApp(userId, eventType))) {
        continue;
      }
      await this.notifications.updateOne(
        { _id: `${eventId}:${userId}` },
        { $setOnInsert: { userId, eventType, ...render(template, event) } },
        { upsert: true, setDefaultsOnInsert: true },
      );
      created++;
    }
    await this.events.updateOne(
      { eventId },
      {
        $setOnInsert: {
          eventType,
          payload: event.payload ?? {},
          statut: created > 0 ? StatutTraitement.TRAITE : StatutTraitement.IGNORE,
        },
      },
      { upsert: true, setDefaultsOnInsert: true },
    );
    this.logger.log(`[${eventType}] ${created} notification(s) enregistrée(s) (eventId=${eventId})`);
    return true;
  }

  private async acceptsInApp(userId: string, eventType: string): Promise<boolean> {
    const preference = await this.preferences.findById(userId).lean();
    return !preference || (preference.inAppActif && !preference.typesDesactives.includes(eventType));
  }

  // --- Notifications ---

  async findAllNotifications(userId?: string, lue?: string): Promise<NotificationDto[]> {
    const filter: Record<string, unknown> = {};
    if (userId) filter.userId = userId;
    if (lue === 'true' || lue === 'false') filter.lue = lue === 'true';
    const found = await this.notifications.find(filter).sort({ dateCreation: -1 }).limit(200).lean();
    return found.map(toDto<NotificationDto>);
  }

  async findNotificationById(id: string): Promise<NotificationDto> {
    return toDto(found(await this.notifications.findById(id).lean(), `Notification introuvable : id=${id}`));
  }

  async createNotification(input: NotificationRequest): Promise<NotificationDto> {
    const created = await this.notifications.create({ ...input, dateLecture: input.lue ? new Date() : null });
    return toDto(created.toObject());
  }

  async updateNotification(id: string, input: NotificationUpdateRequest): Promise<NotificationDto> {
    const changes: Partial<Notification> = { ...input };
    if (input.lue !== undefined) {
      changes.dateLecture = input.lue ? new Date() : null;
    }
    const updated = await this.notifications.findByIdAndUpdate(id, { $set: changes }, { new: true }).lean();
    return toDto(found(updated, `Notification introuvable : id=${id}`));
  }

  markNotificationAsRead(id: string): Promise<NotificationDto> {
    return this.updateNotification(id, { lue: true });
  }

  async deleteNotification(id: string): Promise<void> {
    found(await this.notifications.findByIdAndDelete(id), `Notification introuvable : id=${id}`);
  }

  // --- Préférences ---

  async findAllPreferences(userId?: string): Promise<PreferenceNotificationDto[]> {
    const list = await this.preferences.find(userId ? { _id: userId } : {}).lean();
    return list.map(preferenceDto);
  }

  async findPreferenceByUserId(userId: string): Promise<PreferenceNotificationDto> {
    return preferenceDto(
      found(await this.preferences.findById(userId).lean(), `Préférences introuvables pour userId=${userId}`),
    );
  }

  async upsertPreference(userId: string, input: PreferenceUpdateRequest): Promise<PreferenceNotificationDto> {
    const { emailActif, inAppActif, typesDesactives } = input;
    const changes = Object.fromEntries(
      Object.entries({ emailActif, inAppActif, typesDesactives }).filter(([, value]) => value !== undefined),
    );
    const saved = await this.preferences
      .findByIdAndUpdate(userId, { $set: changes }, { new: true, upsert: true, setDefaultsOnInsert: true })
      .lean();
    return preferenceDto(saved);
  }

  async deletePreference(userId: string): Promise<void> {
    found(await this.preferences.findByIdAndDelete(userId), `Préférences introuvables pour userId=${userId}`);
  }

  // --- Modèles de messages ---

  async findAllTemplates(): Promise<ModeleMessageDto[]> {
    return (await this.templates.find().lean()).map(toDto<ModeleMessageDto>);
  }

  async findTemplateById(id: string): Promise<ModeleMessageDto> {
    return toDto(found(await this.templates.findById(id).lean(), `Modèle introuvable : id=${id}`));
  }

  async createTemplate(input: TemplateRequest): Promise<ModeleMessageDto> {
    return toDto((await this.templates.create(input)).toObject());
  }

  async updateTemplate(id: string, input: TemplateUpdateRequest): Promise<ModeleMessageDto> {
    const updated = await this.templates.findByIdAndUpdate(id, { $set: input }, { new: true }).lean();
    return toDto(found(updated, `Modèle introuvable : id=${id}`));
  }

  async deleteTemplate(id: string): Promise<void> {
    found(await this.templates.findByIdAndDelete(id), `Modèle introuvable : id=${id}`);
  }

  // --- Événements traités (idempotence) ---

  async findAllEvents(): Promise<EvenementTraiteDto[]> {
    const list = await this.events.find().sort({ dateReception: -1 }).limit(200).lean();
    return list.map(toDto<EvenementTraiteDto>);
  }

  async findEventById(id: string): Promise<EvenementTraiteDto> {
    return toDto(found(await this.events.findById(id).lean(), `Événement introuvable : id=${id}`));
  }

  async createEvent(input: EventRequest): Promise<EvenementTraiteDto> {
    const eventId = input.eventId ?? randomUUID();
    try {
      return toDto((await this.events.create({ ...input, eventId })).toObject());
    } catch (error) {
      if ((error as { code?: number }).code === DUPLICATE_KEY) {
        throw new ConflictException(`Événement déjà traité (idempotence) : eventId=${eventId}`);
      }
      throw error;
    }
  }

  async deleteEvent(id: string): Promise<void> {
    found(await this.events.findByIdAndDelete(id), `Événement introuvable : id=${id}`);
  }
}

function found<T>(document: T | null, message: string): T {
  if (!document) {
    throw new NotFoundException(message);
  }
  return document;
}

/** Le champ technique _id de MongoDB devient id dans l'API. */
function toDto<T>(document: { _id: string }): T {
  const { _id, ...rest } = document;
  return { id: _id, ...rest } as T;
}

function preferenceDto(preference: Preference): PreferenceNotificationDto {
  const { _id, ...rest } = preference;
  return { userId: _id, ...rest };
}
