import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
  ServiceUnavailableException,
  UnauthorizedException,
} from '@nestjs/common';
import { CORRELATION_HEADER, getCorrelationId } from '../logging/correlation';

@Injectable()
export class ExternalService {
  private readonly groupUrl = process.env.GROUP_SERVICE_URL ?? 'http://localhost:8002';
  private readonly expenseUrl = process.env.EXPENSE_SERVICE_URL ?? 'http://localhost:8083';

  private async request(url: string, token: string, init: RequestInit = {}) {
    const correlationId = getCorrelationId();
    let res: Response;
    try {
      res = await fetch(url, {
        ...init,
        headers: {
          ...init.headers,
          Authorization: `Bearer ${token}`,
          ...(correlationId && { [CORRELATION_HEADER]: correlationId }),
        },
        signal: AbortSignal.timeout(3000),
      });
    } catch {
      throw new ServiceUnavailableException(`Storitev ${new URL(url).host} ne odgovori`);
    }
    if (res.status === 401) throw new UnauthorizedException('Žeton ni veljaven');
    if (res.status === 403) throw new ForbiddenException('Niste član te skupine');
    return res;
  }

  async getGroupMemberIds(groupId: string, token: string): Promise<string[]> {
    const res = await this.request(`${this.groupUrl}/groups/${groupId}/members`, token);
    if (res.status === 404) throw new NotFoundException('Skupina ne obstaja');
    if (!res.ok) throw new ServiceUnavailableException('Group Service je vrnil napako');
    const members = (await res.json()) as { userId: number | string }[];
    return members.map((member) => String(member.userId));
  }

  async createExpense(
    data: { groupId: string; description: string; amount: number; paidBy: string },
    token: string,
  ): Promise<string> {
    const res = await this.request(`${this.expenseUrl}/expenses`, token, {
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