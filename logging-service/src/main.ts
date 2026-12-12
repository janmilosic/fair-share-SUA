import { NestFactory } from '@nestjs/core';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import { AppModule } from './app.module';

try {
  process.loadEnvFile('../.env');
} catch {

}

async function bootstrap() {
  if (!process.env.LOGS_ADMIN_KEY) throw new Error('LOGS_ADMIN_KEY ni nastavljen');

  const app = await NestFactory.create(AppModule);

  const config = new DocumentBuilder()
    .setTitle('FairShare Logging Service')
    .setVersion('1.0')
    .addApiKey({ type: 'apiKey', name: 'X-Admin-Key', in: 'header' }, 'admin-key')
    .addSecurityRequirements('admin-key')
    .build();
  SwaggerModule.setup('api', app, SwaggerModule.createDocument(app, config));

  await app.listen(process.env.PORT ?? 8006);
}
void bootstrap();