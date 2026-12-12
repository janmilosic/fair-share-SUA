# Expense Service

Skupni stroški in kategorije. **Java 21 + Spring Boot 3.5**, baza **PostgreSQL**.
Avtorica: Liljana Trpkoska

- Port (na računalniku): `8083`, znotraj Dockerja: `expense-service:8080`
- Swagger UI: http://localhost:8083/swagger-ui.html
- OpenAPI: http://localhost:8083/openapi (JSON), http://localhost:8083/openapi.yaml

## Klici

| Metoda | Pot | Opis |
|---|---|---|
| GET | `/expenses?groupId=` | stroški skupine (kliče ga Balance Service) |
| GET | `/expenses/{id}` | en strošek |
| POST | `/expenses` | nov strošek (kliče ga List Service) |
| PUT | `/expenses/{id}` | urejanje stroška |
| DELETE | `/expenses/{id}` | izbris stroška |
| GET | `/categories?groupId=` | kategorije skupine (dodatno) |
| GET | `/expenses/groups?userId=` | skupine, v katerih ima uporabnik stroške (dodatno, kliče ga Balance) |
| POST | `/categories` | nova kategorija |
| PUT | `/categories/{id}` | preimenovanje kategorije |
| DELETE | `/categories/{id}` | izbris kategorije (stroški ostanejo brez kategorije) |

## Primer: nov strošek (`POST /expenses`)

```json
{
  "groupId": "1",
  "paidBy": "1",
  "amount": 30.00,
  "description": "Nakup v Mercatorju",
  "splitType": "EQUAL",
  "participants": ["1", "2", "3"]
}
```

- `splitType`: `EQUAL` (enakomerno, privzeto) ali `CUSTOM` (podaj `"shares": {"1": 20.00, "2": 10.00}`).
- Če `participants` manjka, se vzamejo vsi člani skupine iz Group Service.

## Povezava z drugimi storitvami

- **Kliče Group Service:** `GET /groups/{id}/members` – preveri, ali so plačnik in udeleženci člani skupine.
  V docker-compose je vklopljeno (`GROUP_SERVICE_ENABLED=true`).
- **Kličeta ga:** Balance Service (`GET /expenses?groupId=`) in List Service (`POST /expenses`).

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
curl -i -H "Authorization: Bearer <žeton>" -H "X-Correlation-ID: test123" "http://localhost:8083/..."
docker compose logs -f expense-service     # vrstica s "Correlation: test123"
```

Sporočila v vrsti: http://localhost:15672 → Queues → `fairshare-logs-queue` → Get messages.
