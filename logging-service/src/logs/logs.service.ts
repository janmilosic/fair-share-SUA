import { BadRequestException, Injectable, ServiceUnavailableException } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { connect, GetMessage } from 'amqplib';
import { And, LessThan, MoreThanOrEqual, Repository } from 'typeorm';
import { Log } from './log.entity';

const EXCHANGE = 'fairshare-logs';
const QUEUE = 'fairshare-logs-queue';
const ROUTING_KEY = 'logs';

@Injectable()
export class LogsService {
  constructor(@InjectRepository(Log) private readonly logs: Repository<Log>) {}

  async importFromQueue() {
    const url =
      process.env.RABBITMQ_URL ??
      `amqp://${process.env.RABBITMQ_USER}:${process.env.RABBITMQ_PASSWORD}@localhost:5672`;

    let connection;
    try {
      connection = await connect(url);
    } catch {
      throw new ServiceUnavailableException('RabbitMQ ni dosegljiv');
    }

    try {
      const channel = await connection.createChannel();
      await channel.assertExchange(EXCHANGE, 'direct', { durable: true });
      await channel.assertQueue(QUEUE, { durable: true });
      await channel.bindQueue(QUEUE, EXCHANGE, ROUTING_KEY);

      const entries: Partial<Log>[] = [];
      let skipped = 0;
      let last: GetMessage | false = false;
      let msg: GetMessage | false;

      while ((msg = await channel.get(QUEUE, { noAck: false }))) {
        last = msg;
        const entry = this.parse(msg.content.toString());
        if (entry) entries.push(entry);
        else skipped++;
      }

      if (!last) return { imported: 0, skipped: 0 };

      if (entries.length) await this.logs.save(entries, { chunk: 500 });
      channel.ack(last, true); // potrdi vsa sporočila do zadnjega
      return { imported: entries.length, skipped };
    } finally {
      await connection.close();
    }
  }

  findBetween(datumOd: string, datumDo: string) {
    const start = this.parseDate(datumOd);
    const end = this.parseDate(datumDo);
    end.setUTCDate(end.getUTCDate() + 1); // datumDo je vključen
    if (start >= end) throw new BadRequestException('datumOd mora biti pred ali enak datumDo');

    return this.logs.find({
      where: { timestamp: And(MoreThanOrEqual(start), LessThan(end)) },
      order: { timestamp: 'ASC' },
    });
  }

  async removeAll() {
    const result = await this.logs.createQueryBuilder().delete().execute();
    return { deleted: result.affected ?? 0 };
  }

  private parse(raw: string): Partial<Log> | null {
    try {
      const d = JSON.parse(raw);
      const timestamp = new Date(d.timestamp);
      if (Number.isNaN(timestamp.getTime()) || !d.level || !d.service || !d.correlationId) {
        return null;
      }
      return {
        timestamp,
        level: d.level,
        service: d.service,
        method: d.method ?? '',
        url: d.url ?? '',
        correlationId: d.correlationId,
        message: d.message ?? '',
        status: d.status ?? null,
        durationMs: d.durationMs ?? null,
        userId: d.userId != null ? String(d.userId) : null,
        error: d.error != null ? String(d.error) : null,
      };
    } catch {
      return null;
    }
  }

  private parseDate(value: string) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      throw new BadRequestException(`Neveljaven datum "${value}", pričakovan format YYYY-MM-DD`);
    }
    const date = new Date(`${value}T00:00:00Z`);
    if (Number.isNaN(date.getTime())) {
      throw new BadRequestException(`Neveljaven datum "${value}"`);
    }
    return date;
  }
}