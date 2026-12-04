import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { api } from '../api';
import { membersLabel, typeLabel, type Group } from '../types';

export default function GroupPage() {
  const { id } = useParams();
  const [group, setGroup] = useState<Group | null>(null);

  useEffect(() => {
    api<Group>(`/group/groups/${id}`).then(setGroup).catch(() => {});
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

      <div className="empty">Tukaj bodo seznami, stroški in dolgovi skupine.</div>
    </>
  );
}