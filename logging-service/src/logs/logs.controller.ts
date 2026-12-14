import { Controller, Delete, Get, HttpCode, Param, Post, UseGuards } from '@nestjs/common';
import { ApiOperation, ApiParam, ApiTags } from '@nestjs/swagger';
import { AdminKeyGuard } from '../admin-key.guard';
import { LogsService } from './logs.service';

@ApiTags('logs')
@UseGuards(AdminKeyGuard)
@Controller('logs')
export class LogsController {
  constructor(private readonly logsService: LogsService) {}

  @Post()
  @HttpCode(200)
  @ApiOperation({ summary: 'Prenese vse loge iz RabbitMQ vrste v bazo' })
  importFromQueue() {
    return this.logsService.importFromQueue();
  }

  @Get(':datumOd/:datumDo')
  @ApiOperation({ summary: 'Logi med dvema datumoma (vključno)' })
  @ApiParam({ name: 'datumOd', example: '2026-12-01' })
  @ApiParam({ name: 'datumDo', example: '2026-12-31' })
  findBetween(@Param('datumOd') datumOd: string, @Param('datumDo') datumDo: string) {
    return this.logsService.findBetween(datumOd, datumDo);
  }

  @Delete()
  @ApiOperation({ summary: 'Izbriše vse shranjene loge' })
  removeAll() {
    return this.logsService.removeAll();
  }
}