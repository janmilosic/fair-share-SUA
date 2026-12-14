import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';
import { LogsModule } from './logs/logs.module';

@Module({
  imports: [
    TypeOrmModule.forRootAsync({
      useFactory: () => ({
        type: 'postgres',
        host: process.env.DB_HOST ?? 'localhost',
        port: Number(process.env.DB_PORT ?? 5436),
        username: process.env.DB_USER ?? 'logs',
        password: process.env.DB_PASSWORD ?? 'logs',
        database: process.env.DB_NAME ?? 'logs',
        autoLoadEntities: true,
        synchronize: true,
      }),
    }),
    LogsModule,
  ],
})
export class AppModule {}