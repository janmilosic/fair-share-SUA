import { randomUUID } from 'node:crypto';
import type { NextFunction, Request, Response } from 'express';
import { CORRELATION_HEADER, correlationStorage } from './correlation';
import { LogPublisher, SERVICE_NAME } from './log-publisher.service';

export function requestLogging(publisher: LogPublisher) {
  return (req: Request, res: Response, next: NextFunction) => {
    if (req.originalUrl.startsWith('/api') || req.originalUrl === '/health') return next();

    const correlationId = req.header(CORRELATION_HEADER) || randomUUID();
    const timestamp = new Date().toISOString();
    const start = performance.now();
    res.setHeader(CORRELATION_HEADER, correlationId);

    res.on('finish', () => {
      const status = res.statusCode;
      const user = (req as Request & { user?: { id: string } }).user;
      publisher.publish({
        timestamp,
        level: status >= 500 ? 'ERROR' : status >= 400 ? 'WARN' : 'INFO',
        service: SERVICE_NAME,
        method: req.method,
        url: `${req.protocol}://${req.get('host')}${req.originalUrl}`,
        correlationId,
        message: `Klic storitve ${req.method} ${req.path}`,
        status,
        durationMs: Math.round(performance.now() - start),
        userId: user?.id,
      });
    });

    correlationStorage.run(correlationId, next);
  };
}