FROM python:3.14-slim

ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt \
    && groupadd --system --gid 10001 bakery \
    && useradd --system --uid 10001 --gid bakery bakery \
    && mkdir -p /data/media /app/staticfiles \
    && chown -R bakery:bakery /data /app/staticfiles
COPY . .
USER bakery
RUN DJANGO_DEBUG=1 python manage.py collectstatic --noinput
EXPOSE 8443
CMD ["sh", "-c", "python manage.py migrate --noinput && exec gunicorn --bind 0.0.0.0:8443 --certfile /run/tls/cert.pem --keyfile /run/tls/key.pem bakery.wsgi:application"]
