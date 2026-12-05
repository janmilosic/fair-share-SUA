import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { api } from '../api';
import ListsSection from '../components/ListsSection';
import { membersLabel, typeLabel, type Group, type Member } from '../types';
import BalancesSection from '../components/BalancesSection';
import ExpensesSection from '../components/ExpensesSection';

type Tab = 'lists' | 'expenses' | 'balances';

export default function GroupPage() {
  const { id } = useParams();
  const [group, setGroup] = useState<Group | null>(null);
  const [members, setMembers] = useState<Member[]>([]);
  const [tab, setTab] = useState<Tab>('lists');

  useEffect(() => {
    api<Group>(`/group/groups/${id}`).then(setGroup).catch(() => {});

    api<{ userId: number; role: string }[]>(`/group/groups/${id}/members`)
      .then((list) =>
        Promise.all(
          list.map(async (m) => {
            const u = await api<{ name: string }>(`/user/users/${m.userId}`).catch(() => null);
            return { userId: String(m.userId), role: m.role, name: u?.name ?? `Uporabnik ${m.userId}` };
          }),
        ),
      )
      .then(setMembers)
      .catch(() => {});
  }, [id]);

  if (!group) return <p className="muted">Nalagam ...</p>;

  const copyCode = async () => {
    await navigator.clipboard.writeText(group.inviteCode);
    toast.success('Koda povabila je kopirana');
  };

  return (
    <>
      <Link to="/" className="back">← Vse skupine</Link>
      <div className="page-header">
        <div>
          <h1>{group.name}</h1>
          <p>{typeLabel(group.type)} · {membersLabel(group.memberCount)}</p>
        </div>
        <div className="invite">
          <span>Koda povabila</span>
          <code>{group.inviteCode}</code>
          <button className="secondary" onClick={copyCode}>Kopiraj</button>
        </div>
      </div>

      <div className="members">
        {members.map((m) => (
          <span key={m.userId} className="chip">
            {m.name}{m.role === 'owner' && ' · lastnik'}
          </span>
        ))}
      </div>

      <div className="tabs">
        <button className={`tab ${tab === 'lists' ? 'active' : ''}`} onClick={() => setTab('lists')}>Seznami</button>
        <button className={`tab ${tab === 'expenses' ? 'active' : ''}`} onClick={() => setTab('expenses')}>Stroški</button>
        <button className={`tab ${tab === 'balances' ? 'active' : ''}`} onClick={() => setTab('balances')}>Dolgovi</button>
      </div>

      {tab === 'lists' && <ListsSection groupId={group.id} members={members} />}
      {tab === 'expenses' && <ExpensesSection groupId={String(group.id)} members={members} />}
      {tab === 'balances' && <BalancesSection groupId={String(group.id)} members={members} />}
    </>
  );
}