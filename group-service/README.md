# Group Service

Skupine, člani in kode povabil. **Python 3.13 + FastAPI**, baza **PostgreSQL**.

- Port (na računalniku): `8002`, znotraj Dockerja: `group-service:8080`
- Swagger UI: http://localhost:8002/docs
- OpenAPI: http://localhost:8002/openapi.json

## Avtentikacija (JWT)

Vsi klici (razen `/health`) zahtevajo glavo `Authorization: Bearer <accessToken>`, ki ga vrne
User Service ob prijavi. Žeton se preveri lokalno s skupnim `JWT_SECRET` (podpis in čas poteka).
Prijavljeni uporabnik se vzame iz žetona (`sub`), zato ID uporabnika ni več v telesu zahtevka.

- `401` – manjka, neveljaven ali potekel žeton
- `403` – uporabnik ni član skupine oziroma ni lastnik

## Klici

| Metoda | Pot | Opis | Kdo |
|---|---|---|---|
| GET | `/groups` | skupine prijavljenega uporabnika | vsak |
| GET | `/groups/{id}` | podatki o skupini | član |
| GET | `/groups/{id}/members` | člani (kličejo ga Expense, Balance, List) | član |
| POST | `/groups` | nova skupina, prijavljeni uporabnik postane lastnik | vsak |
| POST | `/groups/join` | pridružitev s kodo povabila | vsak |
| PUT | `/groups/{id}` | urejanje imena in tipa | lastnik |
| PUT | `/groups/{id}/invite-code` | nova koda povabila | lastnik |
| DELETE | `/groups/{id}` | izbris skupine (izbriše tudi sezname pri List) | lastnik |
| DELETE | `/groups/{id}/members/{userId}` | izstop (sam sebe) ali odstranitev člana | član / lastnik |

Če skupino zapusti lastnik, lastništvo dobi najdlje prisoten član. Če odide zadnji član, se skupina izbriše.

## Primeri

Nova skupina (`POST /groups`):
```json
{ "name": "Stanovanje", "type": "stanovanje" }
```

Pridružitev (`POST /groups/join`):
```json
{ "inviteCode": "K7M2QX9A" }
```

Člani (`GET /groups/1/members`):
```json
[
  { "userId": 1, "role": "owner", "joinedAt": "2026-11-27T19:28:48Z" },
  { "userId": 2, "role": "member", "joinedAt": "2026-11-27T19:30:12Z" }
]
```

## Povezava z drugimi storitvami

Pri vseh klicih se uporabnikov žeton posreduje naprej v glavi `Authorization`.

- **Kliče User Service:** `GET /users/{id}` – preveri, ali uporabnik obstaja (nova skupina, pridružitev).
- **Kliče List Service:** `DELETE /groups/{groupId}/lists` – ob izbrisu skupine (`LIST_SERVICE_ENABLED`).
- **Kličejo ga:** Expense, Balance in List Service (`GET /groups/{id}/members`), User Service (`GET /groups`).
  Pri tem morajo posredovati uporabnikov žeton.
- Če druga storitev ne deluje, vrne `503`.

## Zagon

```bash
docker compose up --build user-db user-service group-db group-service
```
