# Модель данных

```mermaid
erDiagram
  APP_USER ||--o{ CUSTOMER_ORDER : places
  APP_USER ||--o{ REVIEW : writes
  CATEGORY ||--o{ PRODUCT : classifies
  BRAND ||--o{ PRODUCT : manufactures
  CUSTOMER_ORDER ||--|{ ORDER_ITEM : contains
  PRODUCT ||--o{ ORDER_ITEM : included_in
  PRODUCT ||--o{ REVIEW : receives

  APP_USER { bigint id PK string full_name string email UK string phone string password_hash enum role }
  CATEGORY { bigint id PK string name UK string description }
  BRAND { bigint id PK string name UK string country string description }
  PRODUCT { bigint id PK string name string description decimal price int stock string image_url bigint category_id FK bigint brand_id FK }
  CUSTOMER_ORDER { bigint id PK bigint customer_id FK timestamp created_at enum status decimal total }
  ORDER_ITEM { bigint id PK bigint order_id FK bigint product_id FK int quantity decimal unit_price }
  REVIEW { bigint id PK bigint customer_id FK bigint product_id FK int rating string text timestamp created_at boolean approved }
```

`UserRole` и `OrderStatus` в приложении представлены enum-типами, сохраняемыми строками. Пароль хранится в BCrypt-хеше. `OrderItem.unitPrice` — цена на момент заказа, поэтому изменение текущей цены товара не меняет ранее оформленный заказ. `Review.approved=false` — отзыв скрыт до модерации. Схема создаётся Hibernate на первом запуске (`ddl-auto: update`); для промышленного использования следует добавить версионируемые миграции.
