import { IsInt, IsNotEmpty, IsOptional, IsPositive, IsString } from 'class-validator';

export class CreateItemDto {
  @IsString()
  @IsNotEmpty()
  title!: string;

  @IsOptional()
  @IsString()
  assignedTo?: string;
}

export class MarkBoughtDto {
  @IsInt()
  @IsPositive()
  amountCents!: number;

  @IsString()
  @IsNotEmpty()
  paidBy!: string;
}