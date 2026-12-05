import { useCallback, useEffect, useState, type SubmitEvent } from 'react';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from '../auth';
import { dateLabel, eur, type Expense, type Member } from '../types';

type Props = { groupId: string; members: Member[] };

export default function ExpensesSection({ groupId, members }: Props) {
  const { user } = useAuth();
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [description, setDescription] = useState('');
  const [amount, setAmount] = useState('');
  const [paidBy, setPaidBy] = useState(user?.id ?? '');

  const nameOf = (id: string) => members.find((m) => m.userId === id)?.name ?? `Uporabnik ${id}`;

  const load = useCallback(async () => {
    const data = await api<Expense[]>(`/expense/expenses?groupId=${groupId}`).catch(() => []);
    setExpenses([...data].sort((a, b) => b.createdAt.localeCompare(a.createdAt)));
  }, [groupId]);

  useEffect(() => {
    load();
  }, [load]);

  const add = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    try {
      await api('/expense/expenses', {
        method: 'POST',
        body: { groupId, description, amount: Number(amount), paidBy, splitType: 'EQUAL' },
      });
      toast.success('Strošek je dodan');
      setDescription('');
      setAmount('');
      load();
    } catch {
 
    }
  };

  const remove = async (id: number) => {
    if (!confirm('Izbrišem strošek?')) return;
    try {
      await api(`/expense/expenses/${id}`, { method: 'DELETE' });
      load();
    } catch {

    }
  };

  const total = expenses.reduce((sum, x) => sum + Number(x.amount), 0);

  return (
    <div className="stack-lg">
      <form className="card" onSubmit={add}>
        <h3>Nov strošek</h3>
        <div className="row">
          <input placeholder="Opis, npr. Čistila" value={description} onChange={(e) => setDescription(e.target.value)} required />
          <input className="amount" type="number" step="0.01" min="0.01" placeholder="€" value={amount} onChange={(e) => setAmount(e.target.value)} required />
          <select value={paidBy} onChange={(e) => setPaidBy(e.target.value)}>
            {members.map((m) => (
              <option key={m.userId} value={m.userId}>Plačal: {m.name}</option>
            ))}
          </select>
          <button>Dodaj</button>
        </div>
        <p>Znesek se enakomerno razdeli med vse člane skupine.</p>
      </form>

      <div className="card">
        <div className="section-head">
          <h3>Stroški</h3>
          <span className="muted">Skupaj {eur(total)}</span>
        </div>
        {expenses.length === 0 ? (
          <p>Še ni stroškov.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Opis</th>
                <th>Plačal</th>
                <th>Datum</th>
                <th className="num">Znesek</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {expenses.map((x) => (
                <tr key={x.id}>
                  <td>
                    {x.description}
                    <div className="sub">Razdeljeno med {x.shares.length}</div>
                  </td>
                  <td>{nameOf(x.paidBy)}</td>
                  <td>{dateLabel(x.createdAt)}</td>
                  <td className="num">{eur(x.amount)}</td>
                  <td className="num">
                    <button className="secondary icon" title="Izbriši" onClick={() => remove(x.id)}>×</button>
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