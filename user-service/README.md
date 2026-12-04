# User Service

Registracija, prijava (JWT) in uporabniški profili. **Python 3.13 + FastAPI**, baza **PostgreSQL**.

- Port (na računalniku): `8001`, znotraj Dockerja: `user-service:8080`
- Swagger UI: http://localhost:8001/docs
- OpenAPI: http://localhost:8001/openapi.json

## Klici

| Metoda | Pot | Opis | Žeton |
|---|---|---|---|
| POST | `/users` | registracija | |
| POST | `/auth/login` | prijava, vrne JWT | |
| GET | `/users/{id}` | profil uporabnika (kliče ga Group Service) | ✔ |
| GET | `/users?email=` | iskanje po e-pošti (za povabila) | ✔ |
| PUT | `/users/{id}` | urejanje profila (ime, e-pošta) – samo lasten račun | ✔ |
| PUT | `/users/{id}/password` | sprememba gesla – samo lasten račun | ✔ |
| DELETE | `/users/{id}` | izbris računa (prej preveri dolgove) – samo lasten račun | ✔ |
| DELETE | `/auth/session` | odjava (prekliče žeton) | ✔ |

Klici z ✔ potrebujejo glavo `Authorization: Bearer <accessToken>`. Brez žetona ali z neveljavnim,
potečenim ali preklicanim žetonom vrnejo `401`.

## JWT žeton

Podpisan s `HS256` in skupnim `JWT_SECRET` (iz `.env`), velja 60 minut. Vsebina:

```json
{ "sub": "1", "email": "simeon@example.com", "name": "Simeon", "jti": "...", "iat": 0, "exp": 0 }
```

- `sub` je ID uporabnika (kot string). Ostale storitve žeton preverijo same z istim `JWT_SECRET`.
- Ob odjavi se `jti` shrani med preklicane žetone. User Service tak žeton zavrne, ostale storitve
  ga sprejemajo do poteka.

## Povezava z drugimi storitvami

Pri vseh klicih se uporabnikov žeton posreduje naprej v glavi `Authorization`.

- **Kliče Group Service:** `GET /groups` (skupine uporabnika) in
  `DELETE /groups/{id}/members/{userId}` (ob izbrisu računa uporabnika odstrani iz skupin).
- **Kliče Balance Service:** `GET /balances/{groupId}` – pred izbrisom računa preveri, da uporabnik
  nima neporavnanih dolgov. Vklopi se z `BALANCE_SERVICE_ENABLED=true`.
- **Kliče ga:** Group Service (`GET /users/{id}`).

## Zagon

```bash
docker compose up --build user-db user-service
```
