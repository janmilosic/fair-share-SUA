import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { jwtDecode } from 'jwt-decode';
import { toast } from 'sonner';
import { api, clearToken, getToken, setToken } from './api';

type TokenPayload = { sub: string | number; name?: string; exp?: number };
export type User = { id: string; name: string };

function userFromToken(token: string | null): User | null {
  if (!token) return null;
  try {
    const payload = jwtDecode<TokenPayload>(token);
    if (payload.exp && payload.exp * 1000 < Date.now()) {
      clearToken();
      toast.error('Seja je potekla. Prijavite se znova.');
      return null;
    }
    return { id: String(payload.sub), name: payload.name ?? 'uporabnik' };
  } catch {
    clearToken();
    return null;
  }
}

type AuthContextValue = {
  user: User | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(() => userFromToken(getToken()));

  useEffect(() => {
    const onLogout = () => setUser(null);
    window.addEventListener('auth:logout', onLogout);
    return () => window.removeEventListener('auth:logout', onLogout);
  }, []);

  const login = async (email: string, password: string) => {
    const res = await api<{ accessToken: string }>('/user/auth/login', {
      method: 'POST',
      body: { email, password },
    });
    setToken(res.accessToken);
    setUser(userFromToken(res.accessToken));
  };

  const logout = () => {
    api('/user/auth/session', { method: 'DELETE' }).catch(() => {});
    clearToken();
    setUser(null);
  };

  return <AuthContext.Provider value={{ user, login, logout }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth mora biti znotraj AuthProvider');
  return ctx;
}