# FairShare

Aplikacija za deljenje stroškov, nakupov in opravil v skupini.
Projekto delo pri predmetu Storitveno usmerjene arhitekture.

## Razdelitev dela

- **Jan Milošič:** List Service, Frontend
- **Simeon Jovanovski:** User Service, Group Service
- **Liljana Trpkoska:** Expense Service, Balance Service

## Kaj vključuje

| Del | Tehnologija | Baza | Naslov |
| --- | --- | --- | --- |
| User Service | Python, FastAPI | PostgreSQL | http://localhost:8001/docs |
| Group Service | Python, FastAPI | PostgreSQL | http://localhost:8002/docs |
| Expense Service | Java, Spring Boot | PostgreSQL | http://localhost:8083/swagger-ui.html |
| Balance Service | Java, Spring Boot | PostgreSQL | http://localhost:8084/swagger-ui.html |
| List Service | Node.js, NestJS | MongoDB | http://localhost:8005/api |
| Frontend | React, Vite, TypeScript | / | http://localhost:5173 |

Vsaka storitev ima svojo bazo in se z drugimi pogovarja prek REST.
Prijava izda žeton JWT, ki ga vse storitve preverijo in posredujejo pri medsebojnih klicih.

## Zagon

Za zagon sta potrebna Docker in Node.js.

```bash
cp .env.example .env
docker compose up -d --build

cd frontend
npm install
npm run dev
```

Aplikacija je dostopna na: http://localhost:5173.

## Končna različica

Frontend bo v končni različici zapakiran v Docker, skupaj z API Gatewayem, ki aplikacijo streže in usmerja zahteve `/api/...` na posamezne storitve. 
Celoten sistem se bo zagnal z enim ukazom (`docker compose up -d --build`), brez ločenega zagona frontenda.
