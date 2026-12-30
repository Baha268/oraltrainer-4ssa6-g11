import {
  Body,
  Controller,
  Delete,
  Get,
  Headers,
  HttpCode,
  Param,
  Post,
  Put,
  Query,
  Res,
} from '@nestjs/common';
import { ApiOperation, ApiQuery, ApiResponse, ApiTags } from '@nestjs/swagger';
import {
  EvenementTraiteDto,
  ModeleMessageDto,
  NotificationDto,
  PreferenceNotificationDto,
} from './models/notification.models';
import type { Response } from 'express';
import { Roles } from './auth/auth.decorators';
import {
  EventRequest,
  NotificationRequest,
  NotificationUpdateRequest,
  PreferenceRequest,
  PreferenceUpdateRequest,
  TemplateRequest,
  TemplateUpdateRequest,
} from './dto/requests.dto';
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
  findAll(@Query('userId') userId?: string, @Query('lue') lue?: string): Promise<NotificationDto[]> {
    return this.service.findAllNotifications(userId, lue);
  }

  @Get('recipient/:userId')
  @ApiOperation({ summary: 'Consulter le destinataire (e-mail et rôles) dans user-service' })
  getRecipient(
    @Param('userId') userId: string,
    @Headers('authorization') authorization: string,
  ): Promise<UtilisateurDto> {
    return this.userClient.getUserById(userId, authorization);
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer une notification par ID' })
  findById(@Param('id') id: string): Promise<NotificationDto> {
    return this.service.findNotificationById(id);
  }

  @Roles('admin')
  @Post()
  @ApiOperation({ summary: 'Créer une notification' })
  @ApiResponse({ status: 201, description: 'Notification créée' })
  async create(
    @Body() body: NotificationRequest,
    @Res({ passthrough: true }) response: Response,
  ): Promise<NotificationDto> {
    const created = await this.service.createNotification(body);
    response.location(`/api/notifications/${created.id}`);
    return created;
  }

  @Roles('admin')
  @Put(':id')
  @ApiOperation({ summary: 'Mettre à jour une notification' })
  update(@Param('id') id: string, @Body() body: NotificationUpdateRequest): Promise<NotificationDto> {
    return this.service.updateNotification(id, body);
  }

  @Put(':id/read')
  @ApiOperation({ summary: 'Marquer une notification comme lue' })
  markAsRead(@Param('id') id: string): Promise<NotificationDto> {
    return this.service.markNotificationAsRead(id);
  }

  @Roles('admin')
  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer une notification' })
  remove(@Param('id') id: string): Promise<void> {
    return this.service.deleteNotification(id);
  }
}

@ApiTags('Préférences de Notification')
@Controller('api/preferences')
export class PreferencesController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister les préférences (filtre optionnel userId)' })
  @ApiQuery({ name: 'userId', required: false })
  findAll(@Query('userId') userId?: string): Promise<PreferenceNotificationDto[]> {
    return this.service.findAllPreferences(userId);
  }

  @Get(':userId')
  @ApiOperation({ summary: 'Consulter les préférences d’un utilisateur' })
  findByUserId(@Param('userId') userId: string): Promise<PreferenceNotificationDto> {
    return this.service.findPreferenceByUserId(userId);
  }

  @Post()
  @ApiOperation({ summary: 'Créer ou mettre à jour les préférences d’un utilisateur' })
  @HttpCode(200)
  createOrUpdate(@Body() body: PreferenceRequest): Promise<PreferenceNotificationDto> {
    return this.service.upsertPreference(body.userId, body);
  }

  @Put()
  @ApiOperation({ summary: 'Mettre à jour les préférences (userId dans le corps JSON)' })
  updateFromBody(@Body() body: PreferenceRequest): Promise<PreferenceNotificationDto> {
    return this.service.upsertPreference(body.userId, body);
  }

  @Put(':userId')
  @ApiOperation({ summary: 'Mettre à jour les préférences d’un utilisateur par ID' })
  updateByUserId(
    @Param('userId') userId: string,
    @Body() body: PreferenceUpdateRequest,
  ): Promise<PreferenceNotificationDto> {
    return this.service.upsertPreference(userId, body);
  }

  @Roles('admin')
  @Delete(':userId')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer les préférences d’un utilisateur' })
  remove(@Param('userId') userId: string): Promise<void> {
    return this.service.deletePreference(userId);
  }
}

@ApiTags('Modèles de Messages')
@Controller('api/templates')
export class TemplatesController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister tous les modèles de messages' })
  findAll(): Promise<ModeleMessageDto[]> {
    return this.service.findAllTemplates();
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer un modèle par ID' })
  findById(@Param('id') id: string): Promise<ModeleMessageDto> {
    return this.service.findTemplateById(id);
  }

  @Roles('admin')
  @Post()
  @ApiOperation({ summary: 'Créer un modèle de message' })
  async create(
    @Body() body: TemplateRequest,
    @Res({ passthrough: true }) response: Response,
  ): Promise<ModeleMessageDto> {
    const created = await this.service.createTemplate(body);
    response.location(`/api/templates/${created.id}`);
    return created;
  }

  @Roles('admin')
  @Put(':id')
  @ApiOperation({ summary: 'Modifier un modèle de message' })
  update(@Param('id') id: string, @Body() body: TemplateUpdateRequest): Promise<ModeleMessageDto> {
    return this.service.updateTemplate(id, body);
  }

  @Roles('admin')
  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer un modèle de message' })
  remove(@Param('id') id: string): Promise<void> {
    return this.service.deleteTemplate(id);
  }
}

@ApiTags('Événements Traités')
@Controller('api/events')
export class EventsController {
  constructor(private readonly service: NotificationService) {}

  @Get()
  @ApiOperation({ summary: 'Lister les événements traités (trace idempotente)' })
  findAll(): Promise<EvenementTraiteDto[]> {
    return this.service.findAllEvents();
  }

  @Get(':id')
  @ApiOperation({ summary: 'Récupérer un événement traité par ID' })
  findById(@Param('id') id: string): Promise<EvenementTraiteDto> {
    return this.service.findEventById(id);
  }

  @Roles('admin')
  @Post()
  @ApiOperation({ summary: 'Enregistrer un événement traité (contrôle d’idempotence sur eventId)' })
  async create(
    @Body() body: EventRequest,
    @Res({ passthrough: true }) response: Response,
  ): Promise<EvenementTraiteDto> {
    const created = await this.service.createEvent(body);
    response.location(`/api/events/${created.id}`);
    return created;
  }

  @Roles('admin')
  @Delete(':id')
  @HttpCode(204)
  @ApiOperation({ summary: 'Supprimer un événement traité' })
  remove(@Param('id') id: string): Promise<void> {
    return this.service.deleteEvent(id);
  }
}
