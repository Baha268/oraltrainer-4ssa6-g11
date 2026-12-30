import { ApiProperty, ApiPropertyOptional, PartialType } from '@nestjs/swagger';
import { Transform } from 'class-transformer';
import { IsArray, IsBoolean, IsEnum, IsNotEmpty, IsObject, IsOptional, IsString } from 'class-validator';
import { Canal, StatutTraitement } from '../models/notification.models';

/** Les autres services utilisent un userId numérique : 1 et "1" sont acceptés. */
const ToText = () => Transform(({ value }) => (typeof value === 'number' ? String(value) : value));

export class NotificationRequest {
  @ApiProperty({ example: '1' })
  @ToText()
  @IsString()
  @IsNotEmpty()
  userId: string;

  @ApiPropertyOptional({ enum: Canal })
  @IsOptional()
  @IsEnum(Canal)
  canal?: Canal;

  @ApiProperty({ example: 'Rappel' })
  @IsString()
  @IsNotEmpty()
  titre: string;

  @ApiProperty({ example: 'Votre examen blanc est demain.' })
  @IsString()
  @IsNotEmpty()
  contenu: string;

  @ApiPropertyOptional({ example: false })
  @IsOptional()
  @IsBoolean()
  lue?: boolean;
}

export class NotificationUpdateRequest extends PartialType(NotificationRequest) {}

export class PreferenceUpdateRequest {
  @ApiPropertyOptional({ example: true })
  @IsOptional()
  @IsBoolean()
  emailActif?: boolean;

  @ApiPropertyOptional({ example: true })
  @IsOptional()
  @IsBoolean()
  inAppActif?: boolean;

  @ApiPropertyOptional({ type: [String], example: ['recording.analysed'] })
  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  typesDesactives?: string[];
}

export class PreferenceRequest extends PreferenceUpdateRequest {
  @ApiProperty({ example: '1' })
  @ToText()
  @IsString()
  @IsNotEmpty()
  userId: string;
}

export class TemplateRequest {
  @ApiProperty({ example: 'feedback.generated' })
  @IsString()
  @IsNotEmpty()
  eventType: string;

  @ApiPropertyOptional({ enum: Canal })
  @IsOptional()
  @IsEnum(Canal)
  canal?: Canal;

  @ApiProperty({ example: 'Feedback disponible' })
  @IsString()
  @IsNotEmpty()
  sujet: string;

  @ApiProperty({ example: 'Votre note est de {{scoreGlobal}}/20.' })
  @IsString()
  @IsNotEmpty()
  corps: string;
}

export class TemplateUpdateRequest extends PartialType(TemplateRequest) {}

export class EventRequest {
  @ApiPropertyOptional({ example: '3f6c1e2a-8b1d-4c3e-9a77-5d2f0e4b9c10' })
  @IsOptional()
  @IsString()
  eventId?: string;

  @ApiProperty({ example: 'feedback.generated' })
  @IsString()
  @IsNotEmpty()
  eventType: string;

  @ApiPropertyOptional({ example: { feedbackId: 1 } })
  @IsOptional()
  @IsObject()
  payload?: Record<string, unknown>;

  @ApiPropertyOptional({ enum: StatutTraitement })
  @IsOptional()
  @IsEnum(StatutTraitement)
  statut?: StatutTraitement;
}
