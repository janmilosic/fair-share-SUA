import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from '../auth';

export default function RegisterPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      await api('/user/users', { method: 'POST', body: { name, email, password } });
      await login(email, password);
      toast.success(`Dobrodošli, ${name}!`);
      navigate('/');
    } catch {
      // napako je že prikazal toast
    } finally {
      setLoading(false);
    }
  };

  return (    
    <div className="auth">
      <img src="/logo.png" alt="FairShare" className="auth-logo" />
      <form className="card" onSubmit={onSubmit}>
        <h1>Registracija</h1>
        <input placeholder="Ime" value={name} onChange={(e) => setName(e.target.value)} required />
        <input type="email" placeholder="E-pošta" value={email} onChange={(e) => setEmail(e.target.value)} required />
        <input type="password" placeholder="Geslo (vsaj 6 znakov)" value={password} onChange={(e) => setPassword(e.target.value)} minLength={6} required />
        <button disabled={loading}>{loading ? 'Ustvarjam ...' : 'Ustvari račun'}</button>
        <p>Že imate račun? <Link to="/login">Prijava</Link></p>
      </form>
    </div>

  );
}