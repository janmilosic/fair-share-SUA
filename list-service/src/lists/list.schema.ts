import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';

@Schema({ timestamps: true, versionKey: false })
export class List {
  @Prop({ required: true, index: true })
  groupId!: string;

  @Prop({ required: true })
  name!: string;

  @Prop({ required: true, enum: ['shopping', 'tasks'], type: String })
  type!: 'shopping' | 'tasks';
}

export const ListSchema = SchemaFactory.createForClass(List);