export type Group = {
  id: number;
  name: string;
  type: string;
  inviteCode: string;
  ownerId: number;
  memberCount: number;
  createdAt: string;
};

export const GROUP_TYPES = [
  { value: 'stanovanje', label: 'Stanovanje' },
  { value: 'potovanje', label: 'Potovanje' },
  { value: 'zabava', label: 'Zabava' },
  { value: 'drugo', label: 'Drugo' },
];

export const typeLabel = (type: string) =>
  GROUP_TYPES.find((t) => t.value === type)?.label ?? type;

export const membersLabel = (n: number) =>
  `${n} ${n === 1 ? 'član' : n === 2 ? 'člana' : n <= 4 ? 'člani' : 'članov'}`;

export type Member = { userId: string; role: string; name: string };

export type ShoppingList = {
  _id: string;
  groupId: string;
  name: string;
  type: 'shopping' | 'tasks';
};

export type Item = {
  _id: string;
  listId: string;
  title: string;
  bought: boolean;
  done: boolean;
  assignedTo: string | null;
  expenseId: string | null;
};