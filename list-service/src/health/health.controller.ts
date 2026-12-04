import { Controller, Get } from '@nestjs/common';
import { InjectConnection } from '@nestjs/mongoose';
import { Connection } from 'mongoose';
import { Public } from '../auth';

@Public()
@Controller('health')
export class HealthController {
  constructor(@InjectConnection() private readonly connection: Connection) {}

  @Get()
  check() {
    const dbOk = this.connection.readyState === 1;
    return { status: dbOk ? 'ok' : 'error', database: dbOk ? 'connected' : 'disconnected' };
  }
}