import { IsIn, IsNotEmpty, IsString } from 'class-validator';

export class CreateListDto {
  @IsString()
  @IsNotEmpty()
  name!: string;

  @IsIn(['shopping', 'tasks'])
  type!: 'shopping' | 'tasks';
}