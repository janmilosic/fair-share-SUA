import { toast } from 'sonner';

const TOKEN_KEY = 'fairshare_token';

export const getToken = () => localStorage.getItem(TOKEN_KEY);
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

function errorMessage(data: unknown): string | null {
  if (!data || typeof data !== 'object') return null;
  const d = data as Record<string, unknown>;
  const message = d.detail ?? d.message ?? d.error;
  if (typeof message === 'string') return message;
  if (Array.isArray(message)) {
    return message
      .map((m) => (typeof m === 'string' ? m : (m as { msg?: string }).msg ?? ''))
      .join(', ');
  }
  return null;
}

export async function api<T>(
  path: string,
  options: { method?: string; body?: unknown } = {},
): Promise<T> {
  const token = getToken();
  const headers: Record<string, string> = { 'X-Correlation-ID': crypto.randomUUID() };
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers['Authorization'] = `Bearer ${token}`;

  let res: Response;
  try {
    res = await fetch(`/api${path}`, {
      method: options.method ?? 'GET',
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch {
    toast.error('Strežnik ni dosegljiv');
    throw new ApiError(0, 'Strežnik ni dosegljiv');
  }

  const data = res.status === 204 ? null : await res.json().catch(() => null);

  if (res.status === 401 && token) {
    clearToken();
    toast.error('Seja je potekla ali žeton ni veljaven. Prijavite se znova.');
    window.dispatchEvent(new Event('auth:logout'));
    throw new ApiError(401, 'Neveljaven žeton');
  }

  if (!res.ok) {
    const message = errorMessage(data) ?? `Napaka ${res.status}`;
    toast.error(message);
    throw new ApiError(res.status, message);
  }

  return data as T;
}