import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { Item, ItemSchema } from './item.schema';
import { ItemsController } from './items.controller';
import { ItemsService } from './items.service';
import { List, ListSchema } from './list.schema';
import { ListsController } from './lists.controller';
import { ListsService } from './lists.service';
import { ExternalService } from './external.service';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: List.name, schema: ListSchema },
      { name: Item.name, schema: ItemSchema },
    ]),
  ],
  controllers: [ListsController, ItemsController],
  providers: [ListsService, ItemsService, ExternalService],
})
export class ListsModule {}