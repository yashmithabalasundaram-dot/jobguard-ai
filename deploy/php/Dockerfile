FROM php:8.2-apache

RUN apt-get update && apt-get install -y --no-install-recommends \
    libzip-dev unzip curl \
    && docker-php-ext-install pdo_mysql mysqli opcache \
    && a2enmod rewrite headers \
    && rm -rf /var/lib/apt/lists/*

# Configure PHP upload and execution limits for resume PDFs & Vault documents
RUN { \
    echo "upload_max_filesize=20M"; \
    echo "post_max_size=25M"; \
    echo "memory_limit=256M"; \
    echo "max_execution_time=60"; \
    echo "display_errors=Off"; \
    echo "log_errors=On"; \
} > /usr/local/etc/php/conf.d/jobguard-prod.ini

WORKDIR /var/www/html
COPY backend/ /var/www/html/backend/
COPY python_backend/ /var/www/html/python_backend/

# Ensure private vault & resume upload dirs exist and are owned by www-data
RUN mkdir -p /var/www/html/backend/uploads/vault /var/www/html/backend/uploads/resumes \
    && chown -R www-data:www-data /var/www/html/backend/uploads \
    && chmod -R 750 /var/www/html/backend/uploads

EXPOSE 80
