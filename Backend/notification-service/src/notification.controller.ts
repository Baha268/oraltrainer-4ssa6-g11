import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  Param,
  Post,
  Put,
  Query,
} from '@nestjs/common';
import { ApiOperation, ApiQuery, ApiResponse, ApiTags } from '@nestjs/swagger';
import {
  EvenementTraiteDto,
  ModeleMessageDto,
  NotificationDto,
  PreferenceNotificationDto,
} from './models/notification.models';
import { NotificationService } from './notification.service';
import { UserClient } from './clientfeign/user.client';
import { UtilisateurDto } from './dto/user.dto';

@ApiTags('Notifications')
@Controller('api/notifications')
export class NotificationsController {
  constructor(
    private readonly service: NotificationService,
    private readonly userClient: UserClient,
  ) {}

  @Get()
  @ApiOperation({ summary: 'Lister les notifications (filtres optionnels userId, lue)' })
  @ApiQuery({ name: 'userId', required: false })
  @ApiQuery({ name: 'lue', required: false })
  findAll(@Query('userId') userId?: string, @Query('lue') lue?: string): NotificationDto[] {
    return this.service.findAllNotifications(userId, lue);
  }

  @Get('recipient/:userId')
  @ApiOperation({ summary: 'Consulter le destinataire (e-mail et rôles) dans user-service' })
  getRecipient(@Param('userId') userId: string): Promise<UtilisateurDto> {
    return this.userClient.getUserById(userId);
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer une notification par ID' })
  findById(@Param('id') id: string): NotificationDto {
    return this.service.findNotificationById(id);
  }

  @Post()
  @ApiOperation({ summary: 'Créer une notification' })
  @ApiResponse({ status: 201, description: 'Notification créée' })
  create(@Body() body: Partial<NotificationDto>): NotificationDto {
    return this.service.createNotification(body);
  }

  @Put(':id')
  @ApiOperation({ summary: 'Mettre à jour une notification' })
  update(@Param('id') id: string, @Body() body: Partial<NotificationDto>): NotificationDto {
    return this.service.updateNotification(id, body);
  }

  @Put(':id/read')
  @ApiOperation({ summary: 'Marquer une notification comme lue' })
  markAsRead(@Param('id') id: string): NotificationDto {
    return this.service.markNotificationAsRead(id);
  }

  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer une notification' })
  remove(@Param('id') id: string): void {
    this.service.deleteNotification(id);
  }
}

@ApiTags('Préférences de Notification')
@Controller('api/preferences')
export class PreferencesController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister les préférences (filtre optionnel userId)' })
  @ApiQuery({ name: 'userId', required: false })
  findAll(@Query('userId') userId?: string): PreferenceNotificationDto[] {
    return this.service.findAllPreferences(userId);
  }

  @Get(':userId')
  @ApiOperation({ summary: 'Consulter les préférences d’un utilisateur' })
  findByUserId(@Param('userId') userId: string): PreferenceNotificationDto {
    return this.service.findPreferenceByUserId(userId);
  }

  @Post()
  @ApiOperation({ summary: 'Créer ou mettre à jour les préférences d’un utilisateur' })
  createOrUpdate(@Body() body: Partial<PreferenceNotificationDto>): PreferenceNotificationDto {
    return this.service.upsertPreference(body);
  }

  @Put()
  @ApiOperation({ summary: 'Mettre à jour les préférences (userId dans le corps JSON)' })
  updateFromBody(@Body() body: Partial<PreferenceNotificationDto>): PreferenceNotificationDto {
    return this.service.upsertPreference(body);
  }

  @Put(':userId')
  @ApiOperation({ summary: 'Mettre à jour les préférences d’un utilisateur par ID' })
  updateByUserId(
    @Param('userId') userId: string,
    @Body() body: Partial<PreferenceNotificationDto>,
  ): PreferenceNotificationDto {
    return this.service.upsertPreference(body, userId);
  }

  @Delete(':userId')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer les préférences d’un utilisateur' })
  remove(@Param('userId') userId: string): void {
    this.service.deletePreference(userId);
  }
}

@ApiTags('Modèles de Messages')
@Controller('api/templates')
export class TemplatesController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister tous les modèles de messages' })
  findAll(): ModeleMessageDto[] {
    return this.service.findAllTemplates();
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer un modèle par ID' })
  findById(@Param('id') id: string): ModeleMessageDto {
    return this.service.findTemplateById(id);
  }

  @Post()
  @ApiOperation({ summary: 'Créer un modèle de message' })
  create(@Body() body: Partial<ModeleMessageDto>): ModeleMessageDto {
    return this.service.createTemplate(body);
  }

  @Put(':id')
  @ApiOperation({ summary: 'Modifier un modèle de message' })
  update(@Param('id') id: string, @Body() body: Partial<ModeleMessageDto>): ModeleMessageDto {
    return this.service.updateTemplate(id, body);
  }

  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer un modèle de message' })
  remove(@Param('id') id: string): void {
    this.service.deleteTemplate(id);
  }
}

@ApiTags('Événements Traités')
@Controller('api/events')
export class EventsController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister les événements traités (trace idempotente)' })
  findAll(): EvenementTraiteDto[] {
    return this.service.findAllEvents();
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer un événement traité par ID' })
  findById(@Param('id') id: string): EvenementTraiteDto {
    return this.service.findEventById(id);
  }

  @Post()
  @ApiOperation({ summary: 'Enregistrer un événement traité (contrôle d’idempotence sur eventId)' })
  create(@Body() body: Partial<EvenementTraiteDto>): EvenementTraiteDto {
    return this.service.createEvent(body);
  }

  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer un événement traité' })
  remove(@Param('id') id: string): void {
    this.service.deleteEvent(id);
  }
}
