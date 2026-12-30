import { Module } from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { MongooseModule } from '@nestjs/mongoose';
import { JwtAuthGuard } from './auth/jwt-auth.guard';
import { ServiceTokenProvider } from './auth/service-token';
import { UserClient } from './clientfeign/user.client';
import { EurekaService } from './eureka/eureka.service';
import { HealthController } from './health.controller';
import { HelloController } from './hello.controller';
import { MetricsController } from './metrics.controller';
import {
  EventsController,
  NotificationsController,
  PreferencesController,
  TemplatesController,
} from './notification.controller';
import { NotificationService } from './notification.service';
import {
  Notification,
  NotificationSchema,
  Preference,
  PreferenceSchema,
  ProcessedEvent,
  ProcessedEventSchema,
  Template,
  TemplateSchema,
} from './persistence/schemas';
import { DatabaseSeeder } from './persistence/seed';
import { RabbitMQConsumer } from './rabbitmq/rabbitmq.consumer';

@Module({
  imports: [
    MongooseModule.forRoot(process.env.MONGODB_URI ?? 'mongodb://127.0.0.1:27017/notification_db', {
      serverSelectionTimeoutMS: 5000,
    }),
    MongooseModule.forFeature([
      { name: Notification.name, schema: NotificationSchema },
      { name: Preference.name, schema: PreferenceSchema },
      { name: Template.name, schema: TemplateSchema },
      { name: ProcessedEvent.name, schema: ProcessedEventSchema },
    ]),
  ],
  controllers: [
    HelloController,
    HealthController,
    MetricsController,
    NotificationsController,
    PreferencesController,
    TemplatesController,
    EventsController,
  ],
  providers: [
    { provide: APP_GUARD, useClass: JwtAuthGuard },
    DatabaseSeeder,
    EurekaService,
    NotificationService,
    RabbitMQConsumer,
    ServiceTokenProvider,
    UserClient,
  ],
})
export class AppModule {}
