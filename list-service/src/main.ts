import { NestFactory } from '@nestjs/core';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import { writeFileSync } from 'fs';
import { AppModule } from './app.module';
import { ValidationPipe } from '@nestjs/common';
import { LogPublisher } from './logging/log-publisher.service';
import { requestLogging } from './logging/request-logging.middleware';

async function bootstrap() {
  try {
    process.loadEnvFile('../.env');
  } catch {
    // poda docker-compose
  }

  if (!process.env.JWT_SECRET) throw new Error('Manjka JWT_SECRET');

  const app = await NestFactory.create(AppModule);
  app.use(requestLogging(app.get(LogPublisher)));
  app.useGlobalPipes(new ValidationPipe({ whitelist: true }));

  const config = new DocumentBuilder()
    .setTitle('FairShare List Service')
    .setDescription('Nakupovalni seznami in seznami opravil')
    .setVersion('1.0')
    .addBearerAuth()
    .addSecurityRequirements('bearer')
    .build();
  const document = SwaggerModule.createDocument(app, config);
  SwaggerModule.setup('api', app, document);

  if (process.env.NODE_ENV !== 'production') {
    writeFileSync('./openapi.json', JSON.stringify(document, null, 2));
  }

  await app.listen(process.env.PORT ?? 8005);
}
bootstrap();