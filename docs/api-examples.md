# Примеры запросов API

Регистрация:

```http
POST /api/auth/register
Content-Type: application/json

{"fullName":"Анна Иванова","email":"anna@example.org","phone":"+7 900 000-00-00","password":"secure-pass-1"}
```

Ответ содержит JWT `token`. Перед защищённым запросом:

```http
Authorization: Bearer <token>
```

Оформление заказа:

```http
POST /api/orders
Content-Type: application/json
Authorization: Bearer <token>

{"items":[{"productId":1,"quantity":2}]}
```

Фильтры каталога комбинируются в одном запросе:

```http
GET /api/products?q=корм&categoryId=1&brandId=1&minPrice=500&maxPrice=2500&inStock=true
```
