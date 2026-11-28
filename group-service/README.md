# Group Service

Skupine, člani in kode povabil. **Python 3.13 + FastAPI**, baza **PostgreSQL**.

- Port (na računalniku): `8002`, znotraj Dockerja: `group-service:8080`
- Swagger UI: http://localhost:8002/docs
- OpenAPI: http://localhost:8002/openapi.json

## Klici

| Metoda | Pot | Opis |
|---|---|---|
| GET | `/groups?userId=` | skupine uporabnika (brez parametra vse) |
| GET | `/groups/{id}` | podatki o skupini |
| GET | `/groups/{id}/members` | člani (kličejo ga Expense, Balance, List) |
| POST | `/groups` | nova skupina, ustvarjalec postane lastnik |
| POST | `/groups/join` | pridružitev s kodo povabila |
| PUT | `/groups/{id}` | urejanje imena in tipa |
| PUT | `/groups/{id}/invite-code` | nova koda povabila |
| DELETE | `/groups/{id}` | izbris skupine (izbriše tudi sezname pri List) |
| DELETE | `/groups/{id}/members/{userId}` | izstop ali odstranitev člana |

Če skupino zapusti lastnik, lastništvo dobi najdlje prisoten član. Če odide zadnji član, se skupina izbriše.

## Primeri

Nova skupina (`POST /groups`):
```json
{ "name": "Stanovanje", "type": "stanovanje", "ownerId": 1 }
```

Pridružitev (`POST /groups/join`):
```json
{ "inviteCode": "K7M2QX9A", "userId": 2 }
```

Člani (`GET /groups/1/members`):
```json
[
  { "userId": 1, "role": "owner", "joinedAt": "2026-11-27T19:28:48Z" },
  { "userId": 2, "role": "member", "joinedAt": "2026-11-27T19:30:12Z" }
]
```

## Povezava z drugimi storitvami

- **Kliče User Service:** `GET /users/{id}` – preveri, ali uporabnik obstaja (pri novi skupini in pridružitvi).
- **Kliče List Service:** `DELETE /groups/{groupId}/lists` – ob izbrisu skupine.
  Vklopi se z `LIST_SERVICE_ENABLED=true` (privzeto `false`).
- **Kličejo ga:** Expense, Balance in List Service (`GET /groups/{id}/members`), User Service (`GET /groups?userId=`).
- Če druga storitev ne deluje, vrne `503`.

## Zagon

```bash
docker compose up --build user-db user-service group-db group-service
```
