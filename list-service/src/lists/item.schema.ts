import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';

@Schema({ timestamps: true, versionKey: false })
export class Item {
  @Prop({ required: true, index: true })
  listId!: string;

  @Prop({ required: true })
  title!: string;

  @Prop({ default: false })
  bought!: boolean;

  @Prop({ default: false })
  done!: boolean;

  @Prop({ type: String, default: null })
  assignedTo!: string | null;

  @Prop({ type: String, default: null })
  expenseId!: string | null;
}

export const ItemSchema = SchemaFactory.createForClass(Item);