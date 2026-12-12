# Balance Service

Izračun dolgov, poenostavitev dolgov in poravnave. **Java 21 + Spring Boot 3.5**, baza **PostgreSQL**.
Avtorica: Liljana Trpkoska

- Port (na računalniku): `8084`, znotraj Dockerja: `balance-service:8080`
- Swagger UI: http://localhost:8084/swagger-ui.html
- OpenAPI: http://localhost:8084/openapi (JSON), http://localhost:8084/openapi.yaml

## Klici

| Metoda | Pot | Opis |
|---|---|---|
| GET | `/balances/{groupId}` | kdo komu koliko dolguje (stanje članov + nakazila) |
| GET | `/balances/users/{userId}` | skupno stanje uporabnika (kliče ga User Service) |
| GET | `/settlements?groupId=` | zgodovina poravnav |
| POST | `/settlements` | zabeleži vračilo dolga |
| POST | `/reminders` | opomnik dolžniku (samo če res dolguje) |
| PUT | `/settlements/{id}` | popravek zneska |
| PUT | `/settlements/{id}/confirm` | prejemnik potrdi vračilo |
| DELETE | `/settlements/{id}` | izbris poravnave |
| DELETE | `/reminders/{id}` | izbris opomnika |

Dodatni klici: `GET /balances/{groupId}/simplified`, `POST /settlements/settle-all/{groupId}`,
`DELETE /settlements?groupId=`, `GET /reminders?userId=`.

## Primer: poravnava (`POST /settlements`)

```json
{
  "groupId": "1",
  "fromUser": "2",
  "toUser": "1",
  "amount": 10.00
}
```

## Kako se računa

Neto stanje člana = kar je plačal − njegov delež vseh stroškov + vrnjene poravnave − prejete poravnave.

Poenostavitev: največji dolžnik plača največjemu upniku, dokler niso vsi na 0.
Primer: A dolguje B 10 €, B dolguje C 10 € → A plača C 10 € (1 nakazilo namesto 2).

## Povezava z drugimi storitvami

- **Kliče Expense Service:** `GET /expenses?groupId=` (stroški skupine) in `GET /expenses/groups?userId=` (skupine uporabnika).
- **Kliče Group Service:** `GET /groups/{id}/members` – pri `GET /balances/{groupId}` pokaže tudi člane brez stroškov.
- **Kliče ga User Service:** `GET /balances/users/{userId}` – pred izbrisom računa preveri `hasDebts`.

## Logiranje (naloga 4)

Pravila so v [LOGGING.md](../LOGGING.md). Koda je v paketu `logging`:

| Razred | Naloga |
|---|---|
| `CorrelationLoggingFilter` | vzame `X-Correlation-ID` ali ustvari nov UUID, ga da v MDC in v odgovor, po zahtevku zapiše en log |
| `CorrelationIdInterceptor` | pri klicih drugih storitev (RestClient) doda `X-Correlation-ID` |
| `LogPublisher` | izpiše vrstico v konzolo in pošlje JSON v RabbitMQ (persistent, v ozadju); če RabbitMQ ne dela, samo konzola |
| `RabbitLogConfig` | deklarira exchange `fairshare-logs`, queue `fairshare-logs-queue` in binding `logs` |

Preizkus:

```
curl -i -H "Authorization: Bearer <žeton>" -H "X-Correlation-ID: test123" "http://localhost:8084/..."
docker compose logs -f balance-service     # vrstica s "Correlation: test123"
```

Sporočila v vrsti: http://localhost:15672 → Queues → `fairshare-logs-queue` → Get messages.
