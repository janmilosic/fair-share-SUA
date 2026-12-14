import { AsyncLocalStorage } from 'node:async_hooks';

export const CORRELATION_HEADER = 'X-Correlation-ID';
export const correlationStorage = new AsyncLocalStorage<string>();

export function getCorrelationId(): string | undefined {
  return correlationStorage.getStore();
}