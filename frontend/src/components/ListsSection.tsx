import { useCallback, useEffect, useState, type SubmitEvent } from 'react';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from '../auth';
import type { Item, Member, ShoppingList } from '../types';

type Props = { groupId: number; members: Member[] };

export default function ListsSection({ groupId, members }: Props) {
  const { user } = useAuth();
  const [lists, setLists] = useState<ShoppingList[]>([]);
  const [selected, setSelected] = useState<string | null>(null);
  const [items, setItems] = useState<Item[]>([]);
  const [listName, setListName] = useState('');
  const [listType, setListType] = useState<'shopping' | 'tasks'>('shopping');
  const [title, setTitle] = useState('');
  const [assignee, setAssignee] = useState('');
  const [buying, setBuying] = useState<string | null>(null);
  const [amount, setAmount] = useState('');

  const current = lists.find((l) => l._id === selected) ?? null;
  const nameOf = (id: string | null) => members.find((m) => m.userId === id)?.name ?? id;

  const loadLists = useCallback(async () => {
    const data = await api<ShoppingList[]>(`/list/groups/${groupId}/lists`).catch(() => []);
    setLists(data);
    setSelected((prev) => prev ?? data[0]?._id ?? null);
  }, [groupId]);

  const loadItems = useCallback(async () => {
    if (!selected) return;
    setItems(await api<Item[]>(`/list/lists/${selected}/items`).catch(() => []));
  }, [selected]);

  useEffect(() => {
    loadLists();
  }, [loadLists]);

  useEffect(() => {
    loadItems();
  }, [loadItems]);

  const createList = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    try {
      const list = await api<ShoppingList>(`/list/groups/${groupId}/lists`, {
        method: 'POST',
        body: { name: listName, type: listType },
      });
      setListName('');
      setSelected(list._id);
      loadLists();
    } catch {

    }
  };

  const deleteList = async (listId: string) => {
    if (!confirm('Izbrišem seznam z vsemi vnosi?')) return;
    try {
      await api(`/list/lists/${listId}`, { method: 'DELETE' });
      toast.success('Seznam je izbrisan');
      setSelected(null);
      loadLists();
    } catch {

    }
  };

  const addItem = async (e: SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await api(`/list/lists/${selected}/items`, {
        method: 'POST',
        body: { title, ...(assignee ? { assignedTo: assignee } : {}) },
      });
      setTitle('');
      setAssignee('');
      loadItems();
    } catch {

    }
  };

  const buy = async (e: SubmitEvent<HTMLFormElement>, itemId: string) => {
    e.preventDefault();
    try {
      await api(`/list/items/${itemId}/bought`, {
        method: 'PUT',
        body: { amount: Number(amount), paidBy: user!.id },
      });
      toast.success('Kupljeno. Strošek je dodan med stroške skupine.');
      setBuying(null);
      setAmount('');
      loadItems();
    } catch {

    }
  };

  const markDone = async (itemId: string) => {
    try {
      await api(`/list/items/${itemId}/done`, { method: 'PUT' });
      loadItems();
    } catch {

    }
  };

  const removeItem = async (itemId: string) => {
    try {
      await api(`/list/items/${itemId}`, { method: 'DELETE' });
      loadItems();
    } catch {

    }
  };

  return (
    <div className="split">
      <aside className="card side">
        <h3>Seznami</h3>
        {lists.length === 0 && <p>Še ni seznamov.</p>}
        {lists.map((l) => (
          <button
            key={l._id}
            className={`list-link ${l._id === selected ? 'active' : ''}`}
            onClick={() => setSelected(l._id)}
          >
            <span>{l.name}</span>
            <span className="badge">{l.type === 'shopping' ? 'nakupi' : 'opravila'}</span>
          </button>
        ))}
        <form onSubmit={createList} className="stack">
          <input placeholder="Nov seznam" value={listName} onChange={(e) => setListName(e.target.value)} required />
          <select value={listType} onChange={(e) => setListType(e.target.value as 'shopping' | 'tasks')}>
            <option value="shopping">Nakupovalni seznam</option>
            <option value="tasks">Seznam opravil</option>
          </select>
          <button>Dodaj seznam</button>
        </form>
      </aside>

      <section className="card">
        {!current ? (
          <p>Izberite ali ustvarite seznam.</p>
        ) : (
          <>
            <div className="section-head">
              <h3>{current.name}</h3>
              <button className="secondary" onClick={() => deleteList(current._id)}>Izbriši seznam</button>
            </div>

            <form onSubmit={addItem} className="row">
              <input
                placeholder={current.type === 'shopping' ? 'Kaj je treba kupiti?' : 'Kaj je treba narediti?'}
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
              />
              {current.type === 'tasks' && (
                <select value={assignee} onChange={(e) => setAssignee(e.target.value)}>
                  <option value="">Nihče</option>
                  {members.map((m) => (
                    <option key={m.userId} value={m.userId}>{m.name}</option>
                  ))}
                </select>
              )}
              <button>Dodaj</button>
            </form>

            {items.length === 0 ? (
              <p>Seznam je prazen.</p>
            ) : (
              <ul className="items">
                {items.map((it) => {
                  const finished = current.type === 'shopping' ? it.bought : it.done;
                  return (
                    <li key={it._id} className={finished ? 'finished' : ''}>
                      <span className="item-title">{it.title}</span>
                      {it.assignedTo && <span className="badge">{nameOf(it.assignedTo)}</span>}
                      {finished && (
                        <span className="badge done">{current.type === 'shopping' ? 'kupljeno' : 'opravljeno'}</span>
                      )}
                      <div className="item-actions">
                        {!finished && current.type === 'shopping' &&
                          (buying === it._id ? (
                            <form className="row" onSubmit={(e) => buy(e, it._id)}>
                              <input
                                className="amount"
                                type="number"
                                step="0.01"
                                min="0.01"
                                placeholder="€"
                                value={amount}
                                onChange={(e) => setAmount(e.target.value)}
                                required
                                autoFocus
                              />
                              <button>Potrdi</button>
                              <button type="button" className="secondary" onClick={() => setBuying(null)}>Prekliči</button>
                            </form>
                          ) : (
                            <button className="secondary" onClick={() => { setBuying(it._id); setAmount(''); }}>
                              Kupljeno
                            </button>
                          ))}
                        {!finished && current.type === 'tasks' && (
                          <button className="secondary" onClick={() => markDone(it._id)}>Opravljeno</button>
                        )}
                        <button className="secondary icon" title="Izbriši" onClick={() => removeItem(it._id)}>×</button>
                      </div>
                    </li>
                  );
                })}
              </ul>
            )}
          </>
        )}
      </section>
    </div>
  );
}