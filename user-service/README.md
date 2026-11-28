# User Service

Registracija, prijava (JWT) in uporabniški profili. **Python 3.13 + FastAPI**, baza **PostgreSQL**.
Avtor: Simeon Jovanovski

- Port (na računalniku): `8081`, znotraj Dockerja: `user-service:8080`
- Swagger UI: http://localhost:8081/docs
- OpenAPI: http://localhost:8081/openapi.json

## Klici

| Metoda | Pot | Opis | Žeton |
|---|---|---|---|
| GET | `/users/{id}` | profil uporabnika (kliče ga Group Service) | |
| GET | `/users?email=` | iskanje po e-pošti (za povabila) | |
| POST | `/users` | registracija | |
| POST | `/auth/login` | prijava, vrne JWT | |
| PUT | `/users/{id}` | urejanje profila (ime, e-pošta) | ✔ |
| PUT | `/users/{id}/password` | sprememba gesla | ✔ |
| DELETE | `/users/{id}` | izbris računa (prej preveri dolgove) | ✔ |
| DELETE | `/auth/session` | odjava (prekliče žeton) | ✔ |

Klici z ✔ potrebujejo glavo `Authorization: Bearer <accessToken>` in delujejo samo za lasten račun.

## JWT žeton

Podpisan s `HS256` in skupnim `JWT_SECRET` (iz `.env`), velja 60 minut. Vsebina:

```json
{ "sub": "1", "email": "simeon@example.com", "name": "Simeon", "jti": "...", "iat": 0, "exp": 0 }
```

`sub` je ID uporabnika. Ostale storitve lahko žeton preverijo z istim `JWT_SECRET`.

## Povezava z drugimi storitvami

- **Kliče Group Service:** `GET /groups?userId=` (skupine uporabnika) in
  `DELETE /groups/{id}/members/{userId}` (ob izbrisu računa uporabnika odstrani iz skupin).
- **Kliče Balance Service:** `GET /balances/{groupId}` – pred izbrisom računa preveri, da uporabnik
  nima neporavnanih dolgov. Vklopi se z `BALANCE_SERVICE_ENABLED=true` (privzeto `false`).
- **Kliče ga:** Group Service (`GET /users/{id}`).

## Zagon

```bash
docker compose up --build user-service
```
