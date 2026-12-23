# «Лапки» — интернет-магазин зоотоваров

Учебный проект по ТЗ RU.TUSUR.2442020-01 90 01. Полный стек: Angular + TypeScript, REST API на Kotlin/Spring Boot, PostgreSQL и Docker Compose. Backend использует **встроенный Apache Tomcat из Spring Boot** — отдельный Apache HTTP Server/Tomcat контейнер не устанавливается. Nginx во frontend-контейнере только раздаёт собранную Angular-страницу и проксирует `/api` в Spring Boot.

## Запуск в Docker

Требуются Docker Engine и Docker Compose v2.

```bash
cp .env.example .env
# Измените DB_PASSWORD и JWT_SECRET в .env
# JWT_SECRET должен содержать не менее 32 случайных символов
docker compose up -d --build
```

Откройте приложение: <http://localhost:8088> (порт можно поменять через `APP_PORT`). При первом старте Spring Boot создаёт схему и демонстрационные записи. Проверка API: <http://localhost:8088/api/health>.

Панель администрирования доступна после входа. Начальная учётная запись для локальной демонстрации:

- email: `admin@petshop.local`
- пароль: `admin12345`

**Перед развёртыванием не оставляйте демонстрационный пароль.** Измените пароль администратора и секреты в `.env`; demo-администратор создаётся только если такой email ещё отсутствует. База сохраняется в Docker volume `postgres_data`.

Остановка без удаления данных: `docker compose down`. Полная очистка, включая БД: `docker compose down -v`.

### Необязательный pgAdmin

pgAdmin доступен в дополнительном профиле:

```bash
docker compose --profile tools up -d --build
```

URL: <http://localhost:5050>. Вход: `admin@petshop.local` / значение `PGADMIN_DEFAULT_PASSWORD` из compose. Подключение к PostgreSQL внутри Docker-сети: host `db`, port `5432`, database/user `petshop`, пароль из `.env`.

## Реализовано

- Гостевой просмотр каталога, поиск, фильтры по категории, бренду, диапазону цены и наличию.
- Регистрация и вход; BCrypt-хеширование паролей; JWT; роли `CLIENT`/`ADMIN`. Гость — неаутентифицированный пользователь.
- Клиентская корзина, оформление заказа с проверкой и атомарным списанием остатков, история заказов.
- Отзывы с рейтингом 1–5, публикация только после модерации администратора.
- Админ-панель: товары (создать/изменить/удалить), категории и бренды, пользователи/назначение ролей, изменение статусов заказов, модерация отзывов.
- CSV- и PDF-отчёты по продажам, остаткам и клиентам (в PDF встроен шрифт с поддержкой кириллицы).
- API возвращает JSON; Angular-клиент формирует HTML-интерфейс. Каталог, справочники, демо-товары и администратор добавляются при первом запуске.

## REST API (основные маршруты)

| Метод | Маршрут | Доступ |
|---|---|---|
| `POST` | `/api/auth/register`, `/api/auth/login` | публичный |
| `GET` | `/api/products`, `/api/products/{id}`, `/api/categories`, `/api/brands` | публичный |
| `GET` | `/api/products/{id}/reviews` | публичный, только опубликованные отзывы |
| `POST` | `/api/orders`, `/api/reviews` | клиент |
| `GET` | `/api/orders/my` | клиент |
| `GET/POST/PUT/DELETE` | `/api/admin/products[/{id}]` | администратор |
| `GET/POST/PUT/DELETE` | `/api/admin/categories`, `/api/admin/brands` | администратор |
| `GET`, `PUT` | `/api/admin/users`, `/api/admin/users/{id}/role?role=CLIENT\|ADMIN` | администратор |
| `GET`, `PATCH` | `/api/admin/orders`, `/api/admin/orders/{id}/status` | администратор |
| `GET`, `PATCH` | `/api/admin/reviews`, `/api/admin/reviews/{id}/moderate?approved=true` | администратор |
| `GET` | `/api/admin/reports/{sales\|stock\|customers}.{csv\|pdf}` | администратор |

Для защищённых запросов передавайте `Authorization: Bearer <token>`. Пример фильтра каталога: `GET /api/products?q=корм&categoryId=1&minPrice=500&maxPrice=2000&inStock=true`.

## Структура

```text
backend/       Kotlin, Spring Boot 3, Spring Security, Spring Data JPA, embedded Tomcat
frontend/      Angular 19, TypeScript, адаптивный интерфейс
Dockerfile     сборка backend/frontend в multi-stage образах
docker-compose.yml   PostgreSQL, Spring API, web-клиент (+ optional pgAdmin)
```

## Резервное копирование

```bash
docker compose exec -T db pg_dump -U petshop petshop > petshop-backup.sql
cat petshop-backup.sql | docker compose exec -T db psql -U petshop -d petshop
```

Для защиты данных включите регулярный вынос дампов за пределы хоста и храните секреты отдельно от репозитория. Публичные изображения демо-каталога загружаются по URL; в реальном развёртывании следует использовать собственное файловое хранилище.

## Приёмочная проверка

1. `docker compose up -d --build`; дождитесь состояния `healthy` у `db` и запуска `backend`.
2. Откройте каталог без входа: поиск и фильтры должны выдавать товары.
3. Зарегистрируйте клиента; положите доступный товар в корзину, оформите заказ; проверьте его в «Мои заказы» и уменьшение остатка.
4. Создайте отзыв клиента; войдите администратором и одобрите отзыв; убедитесь, что он доступен через `/api/products/{id}/reviews`.
5. В панели администратора создайте/измените товар, категорию и бренд; измените статус заказа и роль тестового пользователя.
6. Скачайте каждую пару CSV/PDF отчётов; проверьте содержимое и отображение кириллицы в PDF.
7. Перезапустите контейнеры (`docker compose restart`): данные должны сохраниться в `postgres_data`.

## Ограничения прототипа

Оплата, интеграция со службой доставки, SMTP, полноценная пагинация каталога, миграции БД и генерация PDF с фирменным макетом не входят в текущий учебный объём. Каталог фильтруется сервером по загруженным записям. Перед промышленной эксплуатацией следует добавить миграции Flyway, rate limiting, ротацию секретов, HTTPS и аудит административных действий.
