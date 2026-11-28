import { Body, Controller, Delete, Get, HttpCode, Param, Post, Query } from '@nestjs/common';
import { CreateListDto } from './create-list.dto';
import { ListsService } from './lists.service';

@Controller()
export class ListsController {
  constructor(private readonly listsService: ListsService) {}

  @Get('groups/:groupId/lists')
  findByGroup(@Param('groupId') groupId: string, @Query('type') type?: string) {
    return this.listsService.findByGroup(groupId, type);
  }

  @Post('groups/:groupId/lists')
  create(@Param('groupId') groupId: string, @Body() dto: CreateListDto) {
    return this.listsService.create(groupId, dto);
  }

  @Delete('lists/:listId')
  @HttpCode(204)
  remove(@Param('listId') listId: string) {
    return this.listsService.remove(listId);
  }

  @Delete('groups/:groupId/lists')
  @HttpCode(204)
  removeByGroup(@Param('groupId') groupId: string) {
    return this.listsService.removeByGroup(groupId);
  }
}