import { Global, Module } from '@nestjs/common';
import { LogPublisher } from './log-publisher.service';

@Global()
@Module({
  providers: [LogPublisher],
  exports: [LogPublisher],
})
export class LoggingModule {}