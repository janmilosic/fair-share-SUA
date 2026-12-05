import { useCallback, useEffect, useState, type SubmitEvent } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from '../auth';
import { GROUP_TYPES, membersLabel, typeLabel, type Group } from '../types';

export default function GroupsPage() {
  const { user } = useAuth();
  const [groups, setGroups] = useState<Group[] | null>(null);
  const [mode, setMode] = useState<'none' | 'create' | 'join'>('none');
  const [name, setName] = useState('');
  const [type, setType] = useState('stanovanje');
  const [code, setCode] = useState('');

  const load = useCallback(async () => {
    try {
      setGroups(await api<Group[]>('/group/groups'));
    } catch {
      setGroups([]);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const create = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    try {
      const group = await api<Group>('/group/groups', { method: 'POST', body: { name, type } });
      toast.success(`Skupina »${group.name}« je ustvarjena`);
      setName('');
      setMode('none');
      load();
    } catch {
      
    }
  };

  const join = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    try {
      const group = await api<Group>('/group/groups/join', {
        method: 'POST',
        body: { inviteCode: code.trim().toUpperCase() },
      });
      toast.success(`Pridružili ste se skupini »${group.name}«`);
      setCode('');
      setMode('none');
      load();
    } catch {
    
    }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Moje skupine</h1>
          <p>Pozdravljeni, {user?.name}. Tukaj so skupine, v katerih ste član.</p>
        </div>
        <div className="actions">
          <button className="secondary" onClick={() => setMode(mode === 'join' ? 'none' : 'join')}>
            Pridruži se
          </button>
          <button onClick={() => setMode(mode === 'create' ? 'none' : 'create')}>Nova skupina</button>
        </div>
      </div>

      {mode === 'create' && (
        <form className="card panel" onSubmit={create}>
          <h3>Nova skupina</h3>
          <div className="row">
            <input placeholder="Ime skupine, npr. Stanovanje Koper" value={name} onChange={(e) => setName(e.target.value)} required autoFocus />
            <select value={type} onChange={(e) => setType(e.target.value)}>
              {GROUP_TYPES.map((t) => (
                <option key={t.value} value={t.value}>{t.label}</option>
              ))}
            </select>
            <button>Ustvari</button>
          </div>
        </form>
      )}

      {mode === 'join' && (
        <form className="card panel" onSubmit={join}>
          <h3>Pridružite se skupini</h3>
          <p>Vpišite kodo povabila, ki ste jo dobili od lastnika skupine.</p>
          <div className="row">
            <input placeholder="npr. K7M2QX9A" value={code} onChange={(e) => setCode(e.target.value)} required autoFocus />
            <button>Pridruži se</button>
          </div>
        </form>
      )}

      {groups === null ? (
        <p className="muted">Nalagam ...</p>
      ) : groups.length === 0 ? (
        <div className="empty">
          Še niste v nobeni skupini. Ustvarite novo ali se pridružite s kodo povabila.
        </div>
      ) : (
        <div className="grid">
          {groups.map((g) => (
            <Link key={g.id} to={`/groups/${g.id}`} className="tile">
              <div className="tile-top">
                <h3>{g.name}</h3>
                {String(g.ownerId) === user?.id && <span className="badge">lastnik</span>}
              </div>
              <p>{typeLabel(g.type)} · {membersLabel(g.memberCount)}</p>
            </Link>
          ))}
        </div>
      )}
    </>
  );
}