import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Schema as MongooseSchema, Types } from 'mongoose';
import { Canal, StatutTraitement } from '../models/notification.models';

const newId = () => new Types.ObjectId().toString();

@Schema({ collection: 'notifications', versionKey: false })
export class Notification {
  @Prop({ type: String, default: newId })
  _id: string;

  @Prop({ required: true })
  userId: string;

  @Prop({ type: String, enum: Canal, default: Canal.IN_APP })
  canal: Canal;

  @Prop({ required: true })
  titre: string;

  @Prop({ required: true })
  contenu: string;

  @Prop({ default: false })
  lue: boolean;

  /** Type d'événement d'origine, pour que le frontend puisse ouvrir la bonne page. */
  @Prop({ type: String, default: null })
  eventType: string | null;

  @Prop({ type: Date, default: () => new Date() })
  dateCreation: Date;

  @Prop({ type: Date, default: null })
  dateLecture: Date | null;
}

@Schema({ collection: 'preferences', versionKey: false })
export class Preference {
  /** Une seule préférence par utilisateur : _id = userId. */
  @Prop({ type: String })
  _id: string;

  @Prop({ default: true })
  emailActif: boolean;

  @Prop({ default: true })
  inAppActif: boolean;

  @Prop({ type: [String], default: [] })
  typesDesactives: string[];
}

@Schema({ collection: 'templates', versionKey: false })
export class Template {
  @Prop({ type: String, default: newId })
  _id: string;

  @Prop({ required: true })
  eventType: string;

  @Prop({ type: String, enum: Canal, default: Canal.IN_APP })
  canal: Canal;

  @Prop({ required: true })
  sujet: string;

  @Prop({ required: true })
  corps: string;
}

@Schema({ collection: 'processed_events', versionKey: false })
export class ProcessedEvent {
  @Prop({ type: String, default: newId })
  _id: string;

  /** L'index unique garantit l'idempotence, même avec plusieurs instances du service. */
  @Prop({ required: true, unique: true })
  eventId: string;

  @Prop({ required: true })
  eventType: string;

  @Prop({ type: MongooseSchema.Types.Mixed, default: {} })
  payload: Record<string, unknown>;

  @Prop({ type: String, enum: StatutTraitement, default: StatutTraitement.TRAITE })
  statut: StatutTraitement;

  @Prop({ type: Date, default: () => new Date() })
  dateReception: Date;
}

export const NotificationSchema = SchemaFactory.createForClass(Notification);
NotificationSchema.index({ userId: 1, dateCreation: -1 });
export const PreferenceSchema = SchemaFactory.createForClass(Preference);
export const TemplateSchema = SchemaFactory.createForClass(Template);
TemplateSchema.index({ eventType: 1, canal: 1 });
export const ProcessedEventSchema = SchemaFactory.createForClass(ProcessedEvent);
