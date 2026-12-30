import 'reflect-metadata';
import { NestFactory } from '@nestjs/core';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import { ValidationPipe } from '@nestjs/common';
import { AppModule } from './app.module';
import { ProblemDetailsFilter } from './common/problem.filter';
import { EurekaService } from './eureka/eureka.service';

async function bootstrap() {
  const port = Number(process.env.PORT ?? 8088);
  const app = await NestFactory.create(AppModule);
  app.useGlobalPipes(new ValidationPipe({ whitelist: true, transform: true }));
  app.useGlobalFilters(new ProblemDetailsFilter());
  app.enableShutdownHooks();

  const config = new DocumentBuilder()
    .setTitle('OralTrain - Notification Service API')
    .setDescription(
      "Service commun (Node.js / NestJS, MongoDB) sans logique métier : écoute les événements RabbitMQ (exchange oral.events), " +
        "gère l'idempotence (EvenementTraite), applique les modèles et préférences utilisateur, et enregistre les notifications in-app.",
    )
    .setVersion('2.0.0')
    .setContact(
      'OralTrain Team (4SSA6-G1)',
      'https://github.com/Baha268/oraltrainer-4ssa6-g11',
      'contact@oraltrain.local',
    )
    .addServer('/', 'Serveur actif (API Gateway ou direct)')
    .addBearerAuth({ type: 'http', scheme: 'bearer', bearerFormat: 'JWT' }, 'bearerAuth')
    .addSecurityRequirements('bearerAuth')
    .build();

  const document = SwaggerModule.createDocument(app, config);
  SwaggerModule.setup('swagger-ui/index.html', app, document, {
    jsonDocumentUrl: 'v3/api-docs',
  });
  SwaggerModule.setup('swagger-ui', app, document);

  const server = await app.listen(port);
  server.keepAliveTimeout = 65000;
  server.headersTimeout = 66000;

  app.get(EurekaService).register(port);
}

bootstrap();
