import { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../auth';

export default function Layout() {
  const { user, logout } = useAuth();
  const [theme, setTheme] = useState(document.documentElement.dataset.theme ?? 'light');

  const toggleTheme = () => {
    const next = theme === 'dark' ? 'light' : 'dark';
    document.documentElement.dataset.theme = next;
    localStorage.setItem('fairshare_theme', next);
    setTheme(next);
  };

  return (
    <>
      <header className="navbar">
        <div className="navbar-inner">
          <NavLink to="/" className="navbar-logo">
            <img src="/logo.png" alt="FairShare" />
          </NavLink>
          <nav className="navbar-links">
            <NavLink to="/" end>Skupine</NavLink>
          </nav>
          <div className="navbar-user">
            <button className="secondary icon" onClick={toggleTheme} title="Preklopi temo">
              {theme === 'dark' ? '☀' : '☾'}
            </button>
            <span>{user?.name}</span>
            <button className="secondary" onClick={logout}>Odjava</button>
          </div>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </>
  );
}