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
  Vklopi se z `GROUP_SERVICE_ENABLED=true` (privzeto `false`, dokler Group Service ni narejen).
- **Kličeta ga:** Balance Service (`GET /expenses?groupId=`) in List Service (`POST /expenses`).
