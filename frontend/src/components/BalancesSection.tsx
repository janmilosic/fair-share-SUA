import { useCallback, useEffect, useState } from 'react';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from '../auth';
import { dateLabel, eur, type Balance, type Member, type Settlement, type Transfer } from '../types';

type Props = { groupId: string; members: Member[] };

export default function BalancesSection({ groupId, members }: Props) {
  const { user } = useAuth();
  const [balance, setBalance] = useState<Balance | null>(null);
  const [settlements, setSettlements] = useState<Settlement[]>([]);

  const nameOf = (id: string) => members.find((m) => m.userId === id)?.name ?? `Uporabnik ${id}`;

  const load = useCallback(async () => {
    const [b, s] = await Promise.all([
      api<Balance>(`/balance/balances/${groupId}`).catch(() => null),
      api<Settlement[]>(`/balance/settlements?groupId=${groupId}`).catch(() => []),
    ]);
    setBalance(b);
    setSettlements(s);
  }, [groupId]);

  useEffect(() => {
    load();
  }, [load]);

  const settle = async (t: Transfer) => {
    try {
      await api('/balance/settlements', {
        method: 'POST',
        body: { groupId, fromUser: t.fromUser, toUser: t.toUser, amount: Number(t.amount) },
      });
      toast.success('Poravnava je zabeležena');
      load();
    } catch {
    
    }
  };

  const confirmReceived = async (id: number) => {
    try {
      await api(`/balance/settlements/${id}/confirm`, { method: 'PUT' });
      toast.success('Prejem denarja je potrjen');
      load();
    } catch {
  
    }
  };

  if (!balance) return <p className="muted">Nalagam ...</p>;

  const sign = (n: number) => (n > 0 ? 'positive' : n < 0 ? 'negative' : 'muted');

  return (
    <div className="split-even">
      <div className="card">
        <h3>Stanje članov</h3>
        <ul className="items">
          {balance.balances.map((b) => (
            <li key={b.userId}>
              <span className="item-title">{nameOf(b.userId)}</span>
              <span className={sign(Number(b.balance))}>
                {Number(b.balance) > 0 ? '+' : ''}{eur(b.balance)}
              </span>
            </li>
          ))}
        </ul>
        <p>Pozitivno: drugi temu članu dolgujejo. Negativno: član dolguje drugim.</p>
      </div>

      <div className="card">
        <h3>Kdo komu plača</h3>
        {balance.transfers.length === 0 ? (
          <p>Vsi dolgovi so poravnani.</p>
        ) : (
          <ul className="items">
            {balance.transfers.map((t, i) => (
              <li key={i}>
                <span className="item-title">
                  <strong>{nameOf(t.fromUser)}</strong> → <strong>{nameOf(t.toUser)}</strong>
                </span>
                <span>{eur(t.amount)}</span>
                {t.fromUser === user?.id && (
                  <div className="item-actions">
                    <button onClick={() => settle(t)}>Poravnaj</button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="card full">
        <h3>Zgodovina poravnav</h3>
        {settlements.length === 0 ? (
          <p>Še ni poravnav.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Kdo</th>
                <th>Komu</th>
                <th>Datum</th>
                <th className="num">Znesek</th>
                <th className="num">Stanje</th>
              </tr>
            </thead>
            <tbody>
              {settlements.map((s) => (
                <tr key={s.id}>
                  <td>{nameOf(s.fromUser)}</td>
                  <td>{nameOf(s.toUser)}</td>
                  <td>{dateLabel(s.createdAt)}</td>
                  <td className="num">{eur(s.amount)}</td>
                  <td className="num">
                    {s.confirmed ? (
                      <span className="badge">potrjeno</span>
                    ) : s.toUser === user?.id ? (
                      <button className="secondary" onClick={() => confirmReceived(s.id)}>Potrdi prejem</button>
                    ) : (
                      <span className="badge done">čaka na potrditev</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}