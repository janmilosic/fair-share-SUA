import { Column, Entity, Index, PrimaryGeneratedColumn } from 'typeorm';

@Entity('logs')
export class Log {
  @PrimaryGeneratedColumn()
  id!: number;

  @Index()
  @Column({ type: 'timestamptz' })
  timestamp!: Date;

  @Column({ length: 5 })
  level!: string;

  @Column()
  service!: string;

  @Column({ length: 10 })
  method!: string;

  @Column('text')
  url!: string;

  @Index()
  @Column()
  correlationId!: string;

  @Column('text')
  message!: string;

  @Column({ type: 'int', nullable: true })
  status!: number | null;

  @Column({ type: 'double precision', nullable: true })
  durationMs!: number | null;

  @Column({ type: 'varchar', nullable: true })
  userId!: string | null;

  @Column({ type: 'text', nullable: true })
  error!: string | null;
}