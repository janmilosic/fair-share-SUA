import { toast } from 'sonner';
import { api, setToken, clearToken } from './api';

export default function App() {
  const health = async () => {
    const res = await api<{ status: string }>('/list/health');
    toast.success(`List Service: ${res.status}`);
  };

  const notFound = () => api('/list/lists/abc/items').catch(() => {});

  const badToken = () => {
    setToken('to-ni-pravi-zeton');
    api('/user/users/1', { method: 'PUT', body: { name: 'Test' } }).catch(() => {});
  };

  return (
    <div style={{ padding: 32, display: 'flex', gap: 12 }}>
      <button onClick={health}>Health</button>
      <button onClick={notFound}>404</button>
      <button onClick={badToken}>Neveljaven žeton</button>
      <button onClick={clearToken}>Pobriši žeton</button>
    </div>
  );
}