import { Body, Controller, Delete, Get, HttpCode, Param, Post, Put } from '@nestjs/common';
import { CreateItemDto, MarkBoughtDto } from './items.dto';
import { ItemsService } from './items.service';

@Controller()
export class ItemsController {
  constructor(private readonly itemsService: ItemsService) {}

  @Get('lists/:listId/items')
  findByList(@Param('listId') listId: string) {
    return this.itemsService.findByList(listId);
  }

  @Post('lists/:listId/items')
  create(@Param('listId') listId: string, @Body() dto: CreateItemDto) {
    return this.itemsService.create(listId, dto);
  }

  @Put('items/:id/bought')
  markBought(@Param('id') id: string, @Body() dto: MarkBoughtDto) {
    return this.itemsService.markBought(id, dto);
  }

  @Put('items/:id/done')
  markDone(@Param('id') id: string) {
    return this.itemsService.markDone(id);
  }

  @Delete('items/:id')
  @HttpCode(204)
  remove(@Param('id') id: string) {
    return this.itemsService.remove(id);
  }
}
