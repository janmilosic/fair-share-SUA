import { Injectable, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { isValidObjectId, Model } from 'mongoose';
import { CreateListDto } from './create-list.dto';
import { List } from './list.schema';
import { Item } from './item.schema';

@Injectable()
export class ListsService {
    constructor(
    @InjectModel(List.name) private readonly listModel: Model<List>,
    @InjectModel(Item.name) private readonly itemModel: Model<Item>,
  ) {}

  findByGroup(groupId: string, type?: string) {
    const filter: Record<string, string> = { groupId };
    if (type) filter.type = type;
    return this.listModel.find(filter).lean();
  }

  create(groupId: string, dto: CreateListDto) {
    return this.listModel.create({ ...dto, groupId });
  }

  async remove(listId: string) {
    if (!isValidObjectId(listId)) throw new NotFoundException('Seznam ne obstaja');
    const deleted = await this.listModel.findByIdAndDelete(listId);
    if (!deleted) throw new NotFoundException('Seznam ne obstaja');
    await this.itemModel.deleteMany({ listId });
  }

  async removeByGroup(groupId: string) {
    const lists = await this.listModel.find({ groupId }, { _id: 1 }).lean();
    const listIds = lists.map((list) => list._id.toString());
    await this.itemModel.deleteMany({ listId: { $in: listIds } });
    await this.listModel.deleteMany({ groupId });
  }
}