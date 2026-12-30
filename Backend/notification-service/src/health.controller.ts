import { Controller, Get, Res } from '@nestjs/common';
import { InjectConnection } from '@nestjs/mongoose';
import { ApiOperation, ApiTags } from '@nestjs/swagger';
import type { Response } from 'express';
import { readFileSync } from 'fs';
import { Connection, ConnectionStates } from 'mongoose';
import { join } from 'path';
import { Public } from './auth/auth.decorators';
import { RabbitMQConsumer } from './rabbitmq/rabbitmq.consumer';

const pkg = JSON.parse(readFileSync(join(__dirname, '..', 'package.json'), 'utf8')) as Record<string, string>;

/** Équivalent d'Actuator pour le service Node.js. */
@ApiTags('Monitoring')
@Public()
@Controller()
export class HealthController {
  constructor(
    @InjectConnection() private readonly mongo: Connection,
    private readonly consumer: RabbitMQConsumer,
  ) {}

  @Get(['health', 'actuator/health'])
  @ApiOperation({ summary: 'Santé du service : DOWN (503) si MongoDB est arrêté' })
  health(@Res({ passthrough: true }) response: Response) {
    const mongoUp = this.mongo.readyState === ConnectionStates.connected;
    response.status(mongoUp ? 200 : 503);
    return {
      status: mongoUp ? 'UP' : 'DOWN',
      components: {
        mongo: { status: mongoUp ? 'UP' : 'DOWN' },
        // Sans RabbitMQ, l'API reste utilisable : l'état est signalé sans arrêter le service
        rabbit: { status: this.consumer.connected ? 'UP' : 'UNKNOWN' },
      },
    };
  }

  @Get(['info', 'actuator/info'])
  @ApiOperation({ summary: 'Nom, version et description du service (package.json)' })
  info() {
    return {
      app: { name: pkg.name, version: pkg.version, description: pkg.description, team: '4SSA6-G11' },
    };
  }
}
