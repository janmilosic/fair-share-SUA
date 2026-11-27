# Balance Service

Izračun dolgov, poenostavitev dolgov in poravnave. **Java 21 + Spring Boot 3.5**, baza **PostgreSQL**.
Avtorica: Liljana Trpkoska

- Port (na računalniku): `8084`, znotraj Dockerja: `balance-service:8080`
- Swagger UI: http://localhost:8084/swagger-ui.html
- OpenAPI: http://localhost:8084/openapi (JSON), http://localhost:8084/openapi.yaml

## Klici

| Metoda | Pot | Opis |
|---|---|---|
| GET | `/balances/{groupId}` | neto stanje vsakega člana (+ mu dolgujejo, − dolguje) |
| GET | `/balances/{groupId}/simplified` | poenostavljeni dolgovi: kdo komu plača |
| GET | `/settlements?groupId=` | poravnave skupine |
| POST | `/settlements` | zabeleži poravnavo (vračilo denarja) |
| POST | `/settlements/settle-all/{groupId}` | poravna vse dolgove po poenostavljenem načrtu |
| PUT | `/settlements/{id}` | urejanje poravnave |
| PUT | `/settlements/{id}/confirm` | prejemnik potrdi prejem denarja |
| DELETE | `/settlements/{id}` | izbris poravnave |
| DELETE | `/settlements?groupId=` | izbris vseh poravnav skupine |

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

- **Kliče Expense Service:** `GET /expenses?groupId=` – prebere stroške skupine.
