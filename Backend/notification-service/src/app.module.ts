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
  providers: [NotificationService, UserClient],
})
export class AppModule {}
