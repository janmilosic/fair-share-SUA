import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await login(email, password);
      navigate('/');
    } catch {
      // napako je že prikazal toast v api.ts
    } finally {
      setLoading(false);
    }
  };

  return (
<div className="auth">
      <img src="/logo.png" alt="FairShare" className="auth-logo" />
      <form className="card" onSubmit={onSubmit}>
        <h1>Prijava</h1>
        <input type="email" placeholder="E-pošta" value={email} onChange={(e) => setEmail(e.target.value)} required />
        <input type="password" placeholder="Geslo" value={password} onChange={(e) => setPassword(e.target.value)} required />
        <button disabled={loading}>{loading ? 'Prijavljam ...' : 'Prijava'}</button>
        <p>Nimate računa? <Link to="/register">Registracija</Link></p>
      </form>
    </div>
  );
}