# Majhna slika: python alpine, brez predpomnilnika pip, zagon kot navaden uporabnik
FROM python:3.13-alpine

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1

WORKDIR /app

# najprej samo odvisnosti -> Docker jih predpomni in ne nameša ob vsaki spremembi kode
COPY requirements.txt .
RUN pip install -r requirements.txt

RUN adduser -D -H app
COPY --chown=app:app app ./app
USER app

EXPOSE 8080
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8080"]
