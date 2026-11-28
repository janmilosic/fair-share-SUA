import {
  BadRequestException,
  Injectable,
  NotFoundException,
  ServiceUnavailableException,
} from '@nestjs/common';

@Injectable()
export class ExternalService {
  private readonly groupUrl = process.env.GROUP_SERVICE_URL ?? 'http://localhost:8002';
  private readonly expenseUrl = process.env.EXPENSE_SERVICE_URL ?? 'http://localhost:8083';

  private async request(url: string, init?: RequestInit) {
    try {
      return await fetch(url, { ...init, signal: AbortSignal.timeout(3000) });
    } catch {
      throw new ServiceUnavailableException(`Storitev ${new URL(url).host} ne odgovori`);
    }
  }

  async getGroupMemberIds(groupId: string): Promise<string[]> {
    const res = await this.request(`${this.groupUrl}/groups/${groupId}/members`);
    if (res.status === 404) throw new NotFoundException('Skupina ne obstaja');
    if (!res.ok) throw new ServiceUnavailableException('Group Service je vrnil napako');
    const members = (await res.json()) as { userId: number | string }[];
    return members.map((member) => String(member.userId));
  }

  async createExpense(data: {
    groupId: string;
    description: string;
    amount: number;
    paidBy: string;
  }): Promise<string> {
    const res = await this.request(`${this.expenseUrl}/expenses`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data),
    });
    if (res.status >= 400 && res.status < 500) {
      throw new BadRequestException('Expense Service je zavrnil strošek');
    }
    if (!res.ok) throw new ServiceUnavailableException('Expense Service je vrnil napako');
    const expense = (await res.json()) as { id: number | string };
    return String(expense.id);
  }
}