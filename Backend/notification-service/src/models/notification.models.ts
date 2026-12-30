import { ApiProperty, ApiPropertyOptional } from '@nestjs/swagger';

export enum Canal {
  IN_APP = 'IN_APP',
  EMAIL = 'EMAIL',
}

export enum StatutTraitement {
  TRAITE = 'TRAITE',
  IGNORE = 'IGNORE',
  ECHEC = 'ECHEC',
}

export class NotificationDto {
  @ApiProperty({ example: '1', description: 'Identifiant interne de la notification' })
  id: string;

  @ApiProperty({ example: '1', description: "Identifiant de l'utilisateur destinataire" })
  userId: string;

  @ApiProperty({ enum: Canal, example: Canal.IN_APP })
  canal: Canal;

  @ApiProperty({ example: 'Feedback disponible' })
  titre: string;

  @ApiProperty({ example: 'Votre feedback DELF B2 est prêt.' })
  contenu: string;

  @ApiProperty({ example: false })
  lue: boolean;

  @ApiProperty({ example: '2026-12-08T20:00:00.000Z' })
  dateCreation: string | Date;

  @ApiPropertyOptional({ example: null })
  dateLecture?: string | Date | null;

  @ApiPropertyOptional({ example: 'feedback.generated', description: "Événement à l'origine de la notification" })
  eventType?: string | null;
}

export class PreferenceNotificationDto {
  @ApiProperty({ example: '1' })
  userId: string;

  @ApiProperty({ example: true })
  emailActif: boolean;

  @ApiProperty({ example: true })
  inAppActif: boolean;

  @ApiProperty({ type: [String], example: [] })
  typesDesactives: string[];
}

export class ModeleMessageDto {
  @ApiProperty({ example: '1' })
  id: string;

  @ApiProperty({ example: 'feedback.generated' })
  eventType: string;

  @ApiProperty({ enum: Canal, example: Canal.IN_APP })
  canal: Canal;

  @ApiProperty({ example: 'Nouveau retour pédagogique disponible' })
  sujet: string;

  @ApiProperty({ example: 'Bonjour {{prenom}}, votre score est de {{scoreGlobal}}/20 ({{niveauEstime}}).' })
  corps: string;
}

export class EvenementTraiteDto {
  @ApiProperty({ example: '1' })
  id: string;

  @ApiProperty({ example: '3f6c1e2a-8b1d-4c3e-9a77-5d2f0e4b9c10' })
  eventId: string;

  @ApiProperty({ example: 'feedback.generated' })
  eventType: string;

  @ApiProperty({ example: { feedbackId: 1, recordingId: 1, scoreGlobal: 15.2 } })
  payload: Record<string, unknown>;

  @ApiProperty({ enum: StatutTraitement, example: StatutTraitement.TRAITE })
  statut: StatutTraitement;

  @ApiProperty({ example: '2026-12-08T20:00:00.000Z' })
  dateReception: string | Date;
}
