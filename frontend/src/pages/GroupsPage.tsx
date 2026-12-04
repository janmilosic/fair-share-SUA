import { useAuth } from '../auth';

export default function GroupsPage() {
  const { user } = useAuth();
  return (
    <div className="card">
      <h1>Pozdravljeni, {user?.name}</h1>
      <p>Tukaj bodo vaše skupine.</p>
    </div>
  );
}