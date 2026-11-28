import { Injectable, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { isValidObjectId, Model } from 'mongoose';
import { CreateListDto } from './create-list.dto';
import { List } from './list.schema';

@Injectable()
export class ListsService {
  constructor(@InjectModel(List.name) private readonly listModel: Model<List>) {}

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
  }

  async removeByGroup(groupId: string) {
    await this.listModel.deleteMany({ groupId });
  }
}