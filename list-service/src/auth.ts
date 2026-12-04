import {
  CanActivate,
  createParamDecorator,
  ExecutionContext,
  Injectable,
  SetMetadata,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { JwtService } from '@nestjs/jwt';

export type AuthUser = { id: string; name: string; token: string };

// @Public() označi klice, ki ne zahtevajo žetona (npr. /health)
const IS_PUBLIC = 'isPublic';
export const Public = () => SetMetadata(IS_PUBLIC, true);

// @CurrentUser() v kontrolerju vrne prijavljenega uporabnika
export const CurrentUser = createParamDecorator(
  (_: unknown, ctx: ExecutionContext): AuthUser => ctx.switchToHttp().getRequest().user,
);

@Injectable()
export class JwtAuthGuard implements CanActivate {
  constructor(
    private readonly jwt: JwtService,
    private readonly reflector: Reflector,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (isPublic) return true;

    const request = context.switchToHttp().getRequest();
    const [type, token] = (request.headers.authorization ?? '').split(' ');
    if (type !== 'Bearer' || !token) {
      throw new UnauthorizedException('Manjka žeton (Authorization: Bearer ...)');
    }

    try {
      const payload = await this.jwt.verifyAsync<{ sub: string; name?: string }>(token, {
        secret: process.env.JWT_SECRET,
        algorithms: ['HS256'],
      });
      request.user = { id: String(payload.sub), name: payload.name ?? '', token };
      return true;
    } catch (err) {
      const expired = err instanceof Error && err.name === 'TokenExpiredError';
      throw new UnauthorizedException(expired ? 'Žeton je potekel' : 'Neveljaven žeton');
    }
  }
}