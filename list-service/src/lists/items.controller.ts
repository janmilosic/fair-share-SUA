import { Body, Controller, Delete, Get, HttpCode, Param, Post, Put } from '@nestjs/common';
import { CreateItemDto, MarkBoughtDto } from './items.dto';
import { ItemsService } from './items.service';
import { CurrentUser, type AuthUser } from '../auth';

@Controller()
export class ItemsController {
  constructor(private readonly itemsService: ItemsService) {}

  @Get('lists/:listId/items')
  findByList(@Param('listId') listId: string) {
    return this.itemsService.findByList(listId);
  }

  @Post('lists/:listId/items')
  create(
    @Param('listId') listId: string,
    @Body() dto: CreateItemDto,
    @CurrentUser() user: AuthUser,
  ) {
    return this.itemsService.create(listId, dto, user);
  }

  @Put('items/:id/bought')
  markBought(
    @Param('id') id: string,
    @Body() dto: MarkBoughtDto,
    @CurrentUser() user: AuthUser,
  ) {
    return this.itemsService.markBought(id, dto, user);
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
