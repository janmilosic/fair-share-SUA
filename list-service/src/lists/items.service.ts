import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { isValidObjectId, Model } from 'mongoose';
import { CreateItemDto, MarkBoughtDto } from './items.dto';
import { Item } from './item.schema';
import { List } from './list.schema';

@Injectable()
export class ItemsService {
  constructor(
    @InjectModel(Item.name) private readonly itemModel: Model<Item>,
    @InjectModel(List.name) private readonly listModel: Model<List>,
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

  async create(listId: string, dto: CreateItemDto) {
    await this.getList(listId);
    return this.itemModel.create({ ...dto, listId });
  }

  async markBought(id: string, dto: MarkBoughtDto) {
    const item = await this.getItem(id);
    const list = await this.getList(item.listId);
    if (list.type !== 'shopping') {
      throw new BadRequestException('Vnos ni na nakupovalnem seznamu');
    }
    if (item.bought) throw new ConflictException('Izdelek je že kupljen');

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