import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { isValidObjectId, Model } from 'mongoose';
import type { AuthUser } from '../auth';
import { ExternalService } from './external.service';
import { Item } from './item.schema';
import { CreateItemDto, MarkBoughtDto } from './items.dto';
import { List } from './list.schema';

@Injectable()
export class ItemsService {
  constructor(
    @InjectModel(Item.name) private readonly itemModel: Model<Item>,
    @InjectModel(List.name) private readonly listModel: Model<List>,
    private readonly external: ExternalService,
  ) {}

  private async getList(listId: string) {
    if (!isValidObjectId(listId)) throw new NotFoundException('Seznam ne obstaja');
    const list = await this.listModel.findById(listId).lean();
    if (!list) throw new NotFoundException('Seznam ne obstaja');
    return list;
  }

  private async getItem(id: string) {
    if (!isValidObjectId(id)) throw new NotFoundException('Vnos ne obstaja');
    const item = await this.itemModel.findById(id);
    if (!item) throw new NotFoundException('Vnos ne obstaja');
    return item;
  }

  async findByList(listId: string) {
    await this.getList(listId);
    return this.itemModel.find({ listId }).lean();
  }

  async create(listId: string, dto: CreateItemDto, user: AuthUser) {
    const list = await this.getList(listId);
    if (dto.assignedTo) {
      const memberIds = await this.external.getGroupMemberIds(list.groupId, user.token);
      if (!memberIds.includes(dto.assignedTo)) {
        throw new BadRequestException('Oseba ni član skupine');
      }
    }
    return this.itemModel.create({ ...dto, listId });
  }

  async markBought(id: string, dto: MarkBoughtDto, user: AuthUser) {
    const item = await this.getItem(id);
    const list = await this.getList(item.listId);
    if (list.type !== 'shopping') {
      throw new BadRequestException('Vnos ni na nakupovalnem seznamu');
    }
    if (item.bought) throw new ConflictException('Izdelek je že kupljen');

    item.expenseId = await this.external.createExpense(
      {
        groupId: list.groupId,
        description: item.title,
        amount: dto.amount,
        paidBy: dto.paidBy,
      },
      user.token,
    );
    item.bought = true;
    return item.save();
  }

  async markDone(id: string) {
    const item = await this.getItem(id);
    const list = await this.getList(item.listId);
    if (list.type !== 'tasks') {
      throw new BadRequestException('Vnos ni na seznamu opravil');
    }
    item.done = true;
    return item.save();
  }

  async remove(id: string) {
    const item = await this.getItem(id);
    await item.deleteOne();
  }
}