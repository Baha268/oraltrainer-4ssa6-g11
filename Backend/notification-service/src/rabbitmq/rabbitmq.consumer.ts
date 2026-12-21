import {
  ConflictException,
  Injectable,
  Logger,
  OnModuleDestroy,
  OnModuleInit,
} from '@nestjs/common';
import * as amqp from 'amqplib';
import { Canal } from '../models/notification.models';
import { NotificationService } from '../notification.service';

interface OralEventMessage {
  eventId?: string;
  eventType?: string;
  version?: string;
  occurredAt?: string;
  producer?: string;
  userId?: number | string;
  payload?: Record<string, unknown>;
}

/**
 * Consumer RabbitMQ de notification-service : écoute tous les événements sur oral.events (#)
 * et crée automatiquement une notification IN_APP idempotente pour chaque événement métier.
 */
@Injectable()
export class RabbitMQConsumer implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(RabbitMQConsumer.name);
  private connection: amqp.ChannelModel | null = null;
  private channel: amqp.Channel | null = null;

  private readonly rabbitUrl =
    process.env.RABBITMQ_URL ?? 'amqp://guest:guest@127.0.0.1:5672';
  private readonly exchange = 'oral.events';
  private readonly queue = 'notification.events.queue';
  private readonly dlq = 'notification.events.queue.dlq';

  constructor(private readonly notificationService: NotificationService) {}

  async onModuleInit(): Promise<void> {
    try {
      this.connection = await amqp.connect(this.rabbitUrl);
      this.channel = await this.connection.createChannel();

      await this.channel.assertExchange(this.exchange, 'topic', {
        durable: true,
      });
      await this.channel.assertQueue(this.dlq, { durable: true });
      await this.channel.assertQueue(this.queue, {
        durable: true,
        arguments: {
          'x-dead-letter-exchange': '',
          'x-dead-letter-routing-key': this.dlq,
        },
      });
      await this.channel.bindQueue(this.queue, this.exchange, '#');

      await this.channel.consume(this.queue, (msg) => {
        if (!msg) return;
        this.handleMessage(msg);
      });

      this.logger.log(
        `---> [RabbitMQ CONSUMER] notification-service connecté sur ${this.exchange} -> ${this.queue} (#)`,
      );
    } catch (err) {
      const message = err instanceof Error ? err.message : String(err);
      this.logger.warn(
        `RabbitMQ indisponible au démarrage de notification-service (${message})`,
      );
    }
  }

  private handleMessage(msg: amqp.ConsumeMessage): void {
    try {
      const raw = msg.content.toString('utf8');
      const event = JSON.parse(raw) as OralEventMessage;
      const eventType = event.eventType ?? msg.fields.routingKey ?? 'unknown.event';
      const eventId = event.eventId ?? `${eventType}-${Date.now()}`;
      const payload = event.payload ?? {};

      // Idempotence via EvenementTraite
      try {
        this.notificationService.createEvent({
          eventId,
          eventType,
          payload,
        });
      } catch (err) {
        if (err instanceof ConflictException) {
          this.logger.log(
            `---> [RabbitMQ CONSUMER] notification-service: événement déjà traité (idempotent) eventId=${eventId}`,
          );
          this.channel?.ack(msg);
          return;
        }
        throw err;
      }

      const targetUserId = this.resolveTargetUserId(event, payload);
      const { titre, contenu } = this.formatNotification(eventType, payload, event.producer);

      this.notificationService.createNotification({
        userId: targetUserId,
        canal: Canal.IN_APP,
        titre,
        contenu,
      });

      this.logger.log(
        `---> [RabbitMQ CONSUMER] notification-service: [${eventType}] -> notification créée pour userId=${targetUserId} (eventId=${eventId})`,
      );
      this.channel?.ack(msg);
    } catch (err) {
      const message = err instanceof Error ? err.message : String(err);
      this.logger.error(
        `Erreur traitement message RabbitMQ -> envoi vers DLQ (${message})`,
      );
      this.channel?.nack(msg, false, false);
    }
  }

  private resolveTargetUserId(
    event: OralEventMessage,
    payload: Record<string, unknown>,
  ): string {
    if (event.userId !== undefined && event.userId !== null) {
      return String(event.userId);
    }
    if (payload.apprenantId !== undefined && payload.apprenantId !== null) {
      return String(payload.apprenantId);
    }
    if (payload.formateurId !== undefined && payload.formateurId !== null) {
      return String(payload.formateurId);
    }
    return '1';
  }

  private formatNotification(
    eventType: string,
    payload: Record<string, unknown>,
    producer?: string,
  ): { titre: string; contenu: string } {
    switch (eventType) {
      case 'user.registered':
        return {
          titre: 'Bienvenue sur OralTrainer',
          contenu: `Votre compte (${String(payload.prenom ?? '')} ${String(payload.nom ?? '')}) a été créé avec succès.`,
        };
      case 'recording.analysed':
        return {
          titre: 'Enregistrement analysé',
          contenu: `Votre enregistrement #${String(payload.recordingId ?? '')} vient d'être analysé.`,
        };
      case 'recording.failed':
        return {
          titre: 'Échec de traitement audio',
          contenu: `Le traitement de l'enregistrement #${String(payload.recordingId ?? '')} a échoué : ${String(payload.erreur ?? 'erreur inconnue')}.`,
        };
      case 'feedback.generated':
        return {
          titre: 'Feedback pédagogique disponible',
          contenu: `Nouveau feedback disponible (score ${String(payload.scoreGlobal ?? '-')}/100, niveau ${String(payload.niveauEstime ?? '-')}).`,
        };
      case 'feedback.validated':
        return {
          titre: 'Feedback validé par votre formateur',
          contenu: `Votre feedback #${String(payload.feedbackId ?? '')} a été validé (${String(payload.statut ?? 'VALIDE')}).`,
        };
      case 'simulation.completed':
        return {
          titre: 'Simulation d’examen terminée',
          contenu: `Simulation #${String(payload.simulationId ?? '')} terminée : score ${String(payload.scoreGlobal ?? '-')}/100 (${String(payload.niveauEstime ?? '-')}).`,
        };
      case 'progress.alert.raised':
        return {
          titre: 'Alerte de progression',
          contenu: String(payload.message ?? 'Une alerte de progression a été déclenchée.'),
        };
      case 'attestation.issued':
        return {
          titre: 'Attestation de niveau délivrée',
          contenu: `Félicitations ! Attestation niveau ${String(payload.niveau ?? '-')} émise (code ${String(payload.codeVerification ?? '-')}).`,
        };
      case 'class.path.assigned':
        return {
          titre: 'Nouveau parcours assigné',
          contenu: `Un nouveau parcours d'entraînement a été assigné à la classe #${String(payload.classeId ?? '')}.`,
        };
      case 'trainer.comment.added':
        return {
          titre: 'Nouveau commentaire formateur',
          contenu: String(payload.contenu ?? 'Votre formateur a ajouté un commentaire.'),
        };
      default:
        return {
          titre: `Événement ${eventType}`,
          contenu: `Événement reçu depuis ${producer ?? 'OralTrainer'} : ${JSON.stringify(payload)}`,
        };
    }
  }

  async onModuleDestroy(): Promise<void> {
    try {
      await this.channel?.close();
      await this.connection?.close();
    } catch {
      // Ignore cleanup errors on shutdown
    }
  }
}
