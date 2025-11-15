FROM python:3.11-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

RUN apt-get update && apt-get install -y --no-install-recommends \
    && pip install --no-cache-dir fastapi uvicorn[standard] sentence-transformers numpy \
    && rm -rf /var/lib/apt/lists/*

# Zvolíme malý open-source model (multilingvální a malý)
ENV MODEL_NAME=sentence-transformers/all-MiniLM-L6-v2

# Pre-download model při build time → image je self-contained (offline)
RUN python -c "from sentence_transformers import SentenceTransformer; SentenceTransformer('${MODEL_NAME}')"

WORKDIR /app
COPY app.py /app/app.py

EXPOSE 8000
CMD ["uvicorn", "app:app", "--host=0.0.0.0", "--port=8000"]