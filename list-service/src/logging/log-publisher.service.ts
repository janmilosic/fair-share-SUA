import { Injectable, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { connect, Channel } from 'amqplib';

const EXCHANGE = 'fairshare-logs';
const QUEUE = 'fairshare-logs-queue';
const ROUTING_KEY = 'logs';
export const SERVICE_NAME = 'list-service';

type Connection = Awaited<ReturnType<typeof connect>>;

export interface LogEntry {
  timestamp: string;
  level: 'INFO' | 'WARN' | 'ERROR';
  service: string;
  method: string;
  url: string;
  correlationId: string;
  message: string;
  status?: number;
  durationMs?: number;
  userId?: string;
}

export function formatLine(e: LogEntry): string {
  const time = e.timestamp.replace('T', ' ').replace('Z', '').replace('.', ',');
  return `${time} ${e.level} ${e.url} Correlation: ${e.correlationId} [${e.service}] - <* ${e.message} *>`;
}

@Injectable()
export class LogPublisher implements OnModuleInit, OnModuleDestroy {
  private connection: Connection | null = null;
  private channel: Channel | null = null;
  private connecting: Promise<Channel | null> | null = null;
  private lastAttempt = 0;

  onModuleInit() {
    void this.getChannel();
  }

  async onModuleDestroy() {
    await this.connection?.close().catch(() => undefined);
  }

  publish(entry: LogEntry) {
    console.log(formatLine(entry));
    void this.getChannel().then((channel) => {
      channel?.publish(EXCHANGE, ROUTING_KEY, Buffer.from(JSON.stringify(entry)), {
        persistent: true,
        contentType: 'application/json',
      });
    });
  }

  private getChannel(): Promise<Channel | null> {
    if (this.channel) return Promise.resolve(this.channel);
    if (this.connecting) return this.connecting;
    if (Date.now() - this.lastAttempt < 5000) return Promise.resolve(null);

    this.lastAttempt = Date.now();
    this.connecting = this.connect().finally(() => (this.connecting = null));
    return this.connecting;
  }

  private async connect(): Promise<Channel | null> {
    const url =
      process.env.RABBITMQ_URL ??
      `amqp://${process.env.RABBITMQ_USER}:${process.env.RABBITMQ_PASSWORD}@localhost:5672`;
    try {
      const connection = await connect(url);
      connection.on('error', () => undefined);
      connection.on('close', () => {
        this.connection = null;
        this.channel = null;
      });

      const channel = await connection.createChannel();
      channel.on('error', () => undefined);
      channel.on('close', () => (this.channel = null));

      await channel.assertExchange(EXCHANGE, 'direct', { durable: true });
      await channel.assertQueue(QUEUE, { durable: true });
      await channel.bindQueue(QUEUE, EXCHANGE, ROUTING_KEY);

      this.connection = connection;
      this.channel = channel;
      return channel;
    } catch (e) {
      console.warn(`RabbitMQ ni dosegljiv, logi samo v konzolo: ${(e as Error).message}`);
      return null;
    }
  }
}