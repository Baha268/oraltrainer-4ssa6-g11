import { Module } from '@nestjs/common';
import { HelloController } from './hello.controller';
import { MetricsController } from './metrics.controller';
import {
  EventsController,
  NotificationsController,
  PreferencesController,
  TemplatesController,
} from './notification.controller';
import { NotificationService } from './notification.service';
import { UserClient } from './clientfeign/user.client';
import { RabbitMQConsumer } from './rabbitmq/rabbitmq.consumer';

@Module({
  imports: [],
  controllers: [
    HelloController,
    MetricsController,
    NotificationsController,
    PreferencesController,
    TemplatesController,
    EventsController,
  ],
  providers: [NotificationService, UserClient, RabbitMQConsumer],
})
export class AppModule {}
