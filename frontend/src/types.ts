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