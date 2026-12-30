import { BeforeApplicationShutdown, Injectable, Logger, OnApplicationBootstrap } from '@nestjs/common';
import * as amqp from 'amqplib';
import { NotificationService } from '../notification.service';
import { parseEvent } from './event-routing';

const RETRY_DELAY_MS = 5000;

/**
 * Consumer RabbitMQ : écoute tous les événements de oral.events (#) et crée les notifications.
 * Se reconnecte seul si RabbitMQ démarre après lui ou redémarre.
 */
@Injectable()
export class RabbitMQConsumer implements OnApplicationBootstrap, BeforeApplicationShutdown {
  private readonly logger = new Logger(RabbitMQConsumer.name);
  private connection: amqp.ChannelModel | null = null;
  private retryTimer: NodeJS.Timeout | null = null;
  private stopping = false;

  private readonly rabbitUrl = process.env.RABBITMQ_URL ?? 'amqp://guest:guest@127.0.0.1:5672';
  private readonly exchange = 'oral.events';
  private readonly queue = 'notification.events.queue';
  private readonly dlq = 'notification.events.queue.dlq';

  constructor(private readonly notificationService: NotificationService) {}

  get connected(): boolean {
    return this.connection !== null;
  }

  onApplicationBootstrap(): void {
    void this.connect();
  }

  private async connect(): Promise<void> {
    try {
      const connection = await amqp.connect(this.rabbitUrl);
      connection.on('error', (err) => this.logger.warn(`RabbitMQ : ${String(err)}`));
      connection.on('close', () => {
        this.connection = null;
        this.scheduleRetry();
      });
      const channel = await connection.createChannel();
      await channel.assertExchange(this.exchange, 'topic', { durable: true });
      await channel.assertQueue(this.dlq, { durable: true });
      await channel.assertQueue(this.queue, {
        durable: true,
        arguments: { 'x-dead-letter-exchange': '', 'x-dead-letter-routing-key': this.dlq },
      });
      await channel.bindQueue(this.queue, this.exchange, '#');
      await channel.prefetch(10);
      await channel.consume(this.queue, (msg) => msg && void this.handleMessage(channel, msg));
      this.connection = connection;
      this.logger.log(`[RabbitMQ CONSUMER] connecté : ${this.exchange} -> ${this.queue} (#)`);
    } catch (err) {
      this.logger.warn(`RabbitMQ indisponible, nouvel essai dans 5 s (${String(err)})`);
      this.scheduleRetry();
    }
  }

  private scheduleRetry(): void {
    if (!this.stopping && !this.retryTimer) {
      this.retryTimer = setTimeout(() => {
        this.retryTimer = null;
        void this.connect();
      }, RETRY_DELAY_MS);
    }
  }

  private async handleMessage(channel: amqp.Channel, msg: amqp.ConsumeMessage): Promise<void> {
    const event = parseEvent(msg.content.toString('utf8'), msg.fields.routingKey);
    if (!event) {
      this.logger.error('[RabbitMQ CONSUMER] message illisible envoyé dans la DLQ');
      channel.nack(msg, false, false);
      return;
    }
    try {
      const handled = await this.notificationService.handleEvent(event);
      if (!handled) {
        this.logger.log(`[RabbitMQ CONSUMER] déjà traité, ignoré (eventId=${event.eventId})`);
      }
      channel.ack(msg);
    } catch (err) {
      // Une deuxième chance si MongoDB vient de redémarrer, puis la DLQ
      this.logger.error(`[RabbitMQ CONSUMER] échec eventId=${event.eventId} : ${String(err)}`);
      channel.nack(msg, false, !msg.fields.redelivered);
    }
  }

  async beforeApplicationShutdown(): Promise<void> {
    this.stopping = true;
    if (this.retryTimer) clearTimeout(this.retryTimer);
    await this.connection?.close().catch(() => undefined);
  }
}
