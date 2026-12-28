## Перечень ресурсов REST API

Внешний префикс всех путей — `/api`. Названия ресурсов во множественном числе, `kebab-case`, идентификаторы — в сегменте URL. Пагинация: `page` (с нуля), `size` (1–100). Фильтрация: query-параметры, перечисленные в OpenAPI.

| Сущность БД          | Ресурс API                |
| -------------------- | ------------------------- |
| `users`              | `/api/users`              |
| `landlords`          | `/api/landlords`          |
| `tenants`            | `/api/tenants`            |
| `flats`              | `/api/flats`              |
| `flat_media`         | `/api/flat-media`         |
| `contract_templates` | `/api/contract-templates` |
| `contracts`          | `/api/contracts`          |
| `rents`              | `/api/rents`              |
| `rent_amendments`    | `/api/rent-amendments`    |
| `payments`           | `/api/payments`           |
| `meters`             | `/api/meters`             |
| `meter_readings`     | `/api/meter-readings`     |
| `requests`           | `/api/requests`           |
| `notifications`      | `/api/notifications`      |

## Матрица операций

| Ресурс                    | GET список                    | GET по ID                          | POST                           | PUT                                | PATCH                                | DELETE                                |
| ------------------------- | ----------------------------- | ---------------------------------- | ------------------------------ | ---------------------------------- | ------------------------------------ | ------------------------------------- |
| `/api/users`              | `GET /api/users`              | `GET /api/users/{id}`              | `POST /api/users`              | `PUT /api/users/{id}`              | `PATCH /api/users/{id}`              | `DELETE /api/users/{id}`              |
| `/api/landlords`          | `GET /api/landlords`          | `GET /api/landlords/{id}`          | `POST /api/landlords`          | `PUT /api/landlords/{id}`          | `PATCH /api/landlords/{id}`          | `DELETE /api/landlords/{id}`          |
| `/api/tenants`            | `GET /api/tenants`            | `GET /api/tenants/{id}`            | `POST /api/tenants`            | `PUT /api/tenants/{id}`            | `PATCH /api/tenants/{id}`            | `DELETE /api/tenants/{id}`            |
| `/api/flats`              | `GET /api/flats`              | `GET /api/flats/{id}`              | `POST /api/flats`              | `PUT /api/flats/{id}`              | `PATCH /api/flats/{id}`              | `DELETE /api/flats/{id}`              |
| `/api/flat-media`         | `GET /api/flat-media`         | `GET /api/flat-media/{id}`         | `POST /api/flat-media`         | `PUT /api/flat-media/{id}`         | `PATCH /api/flat-media/{id}`         | `DELETE /api/flat-media/{id}`         |
| `/api/contract-templates` | `GET /api/contract-templates` | `GET /api/contract-templates/{id}` | `POST /api/contract-templates` | `PUT /api/contract-templates/{id}` | `PATCH /api/contract-templates/{id}` | `DELETE /api/contract-templates/{id}` |
| `/api/contracts`          | `GET /api/contracts`          | `GET /api/contracts/{id}`          | `POST /api/contracts`          | `PUT /api/contracts/{id}`          | `PATCH /api/contracts/{id}`          | `DELETE /api/contracts/{id}`          |
| `/api/rents`              | `GET /api/rents`              | `GET /api/rents/{id}`              | `POST /api/rents`              | `PUT /api/rents/{id}`              | `PATCH /api/rents/{id}`              | `DELETE /api/rents/{id}`              |
| `/api/rent-amendments` | `GET /api/rent-amendments` | `GET /api/rent-amendments/{id}` | `POST /api/rent-amendments` | Запрещено (409) | Запрещено (409) | Запрещено (409) |
| `/api/payments`           | `GET /api/payments`           | `GET /api/payments/{id}`           | `POST /api/payments`           | `PUT /api/payments/{id}`           | `PATCH /api/payments/{id}`           | `DELETE /api/payments/{id}`           |
| `/api/meters`             | `GET /api/meters`             | `GET /api/meters/{id}`             | `POST /api/meters`             | `PUT /api/meters/{id}`             | `PATCH /api/meters/{id}`             | `DELETE /api/meters/{id}`             |
| `/api/meter-readings`     | `GET /api/meter-readings`     | `GET /api/meter-readings/{id}`     | `POST /api/meter-readings`     | `PUT /api/meter-readings/{id}`     | `PATCH /api/meter-readings/{id}`     | `DELETE /api/meter-readings/{id}`     |
| `/api/requests`           | `GET /api/requests`           | `GET /api/requests/{id}`           | `POST /api/requests`           | `PUT /api/requests/{id}`           | `PATCH /api/requests/{id}`           | `DELETE /api/requests/{id}`           |
| `/api/notifications`      | `GET /api/notifications`      | `GET /api/notifications/{id}`      | `POST /api/notifications`      | `PUT /api/notifications/{id}`      | `PATCH /api/notifications/{id}`      | `DELETE /api/notifications/{id}`      |

## Переходы состояний

| Ресурс          | Возможные значения                            | Операция изменения                     |
| --------------- | --------------------------------------------- | -------------------------------------- |
| `flats`         | `available`, `rented`, `renovation`, `booked` | `PATCH /api/flats/{id}/status`         |
| `rents`         | `active`, `finished`, `terminated`, `pending` | `PATCH /api/rents/{id}/status`         |
| `payments`      | `pending`, `confirmed`                      | `PATCH /api/payments/{id}/confirm`    |
| `requests`      | `new`, `pending`, `done`, `rejected`          | `PATCH /api/requests/{id}/status`      |
| `notifications` | `pending`, `sent`, `failed`                   | `PATCH /api/notifications/{id}/status` |

Переходы не означают, что любое состояние разрешено из любого другого: бизнес-правила и полномочия определяются на этапе реализации; запрещённый переход — `409`. Повторный `PATCH` с тем же целевым состоянием не должен создавать новые сущности.

### Подтверждение платежей

- `POST /api/payments` — создаёт платёж со статусом `pending`, независимо от роли.
- `PATCH /api/payments/{id}/confirm` — подтверждает платёж; доступен только арендодателю соответствующей аренды. Повторное подтверждение не изменяет состояние.
- `GET /api/payments?status=pending` — фильтрация по статусу (совместима с остальными фильтрами).
- Поле `status` возвращается в ответах, но не изменяется через обычные POST, PUT, PATCH.

## Медиафайлы квартиры

- `POST /api/flat-media` — добавление медиафайла квартиры.
- Арендодатель может добавлять медиафайлы к принадлежащим ему квартирам.
- Арендатор может добавлять медиафайлы к квартире, которую арендует по договору со статусом `active`.
- `GET /api/flat-media?flat_id=1` — получение медиафайлов конкретной квартиры.
- `GET /api/flat-media?rent_id=1` — получение медиафайлов квартиры за период указанной аренды.
- Параметры `flat_id` и `rent_id` могут использоваться совместно. Если аренда не относится к указанной квартире, возвращается `400`.
- Принадлежность медиафайла к периоду аренды определяется по полю `created_at`, значение которого должно находиться в интервале от `start_at` до `end_at` включительно.

## Дополнительные соглашения

- `POST /api/rent-amendments` — создание дополнительного соглашения и применение изменений условий аренды.
- Создание соглашения доступно только арендодателю соответствующей активной аренды.
- Допускается изменение стоимости аренды, размера депозита, даты окончания и периодичности оплаты.
- Старые значения автоматически определяются системой, новые передаются в теле запроса.
- История изменений сохраняется в поле `changes` в формате JSON.
- Сохранение соглашения и обновление условий аренды выполняются в одной транзакции.
- Изменения вступают в силу сразу при создании соглашения.
- Изменение и удаление применённых соглашений запрещено. При соответствующем запросе возвращается `409`.
- Прямое изменение условий аренды через `PUT /api/rents/{id}` и `PATCH /api/rents/{id}` разрешено только для аренды со статусом `pending`.
- Удаление аренды, имеющей дополнительные соглашения, запрещено.