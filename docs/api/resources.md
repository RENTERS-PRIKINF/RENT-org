## Перечень ресурсов REST API

Внешний префикс всех путей — `/api`. Названия ресурсов во множественном числе, `kebab-case`, идентификаторы — в сегменте URL. Пагинация: `page` (с нуля, по умолчанию 0), `size` (положительное число, по умолчанию 20; по спецификации — до 100, верхняя граница пока не проверяется всеми контроллерами). Фильтрация: query-параметры, перечисленные в OpenAPI; совместное применение фильтров зависит от реализации ресурса.

| Сущность БД          | Ресурс API                |
| -------------------- | ------------------------- |
| `users`              | `/api/users`              |
| `landlords`          | `/api/landlords`          |
| `tenants`            | `/api/tenants`            |
| `flats`              | `/api/flats`              |
| `flat_media`         | `/api/flat-media`         |
| `flat_items`         | `/api/flat-items`         |
| `contract_templates` | `/api/contract-templates` |
| `contracts`          | `/api/contracts`          |
| `rents`              | `/api/rents`              |
| `rent_amendments`    | `/api/rent-amendments`    |
| `payments`           | `/api/payments`           |
| `meters`             | `/api/meters`             |
| `meter_readings`     | `/api/meter-readings`     |
| `requests`           | `/api/requests`           |
| `request_media`      | `/api/request-media`      |
| `notifications`      | `/api/notifications`      |

## Матрица операций

| Ресурс                    | GET список                      | GET по ID                          | POST                           | PUT                                | PATCH                                | DELETE                                |
| ------------------------- | ------------------------------- | ---------------------------------- | ------------------------------ | ---------------------------------- | ------------------------------------ | ------------------------------------- |
| `/api/users`              | `GET /api/users`                | `GET /api/users/{id}`              | `POST /api/users`              | `PUT /api/users/{id}`              | `PATCH /api/users/{id}`              | `DELETE /api/users/{id}`              |
| `/api/landlords`          | `GET /api/landlords`            | `GET /api/landlords/{id}`          | `POST /api/landlords`          | `PUT /api/landlords/{id}`          | `PATCH /api/landlords/{id}`          | `DELETE /api/landlords/{id}`          |
| `/api/tenants`            | `GET /api/tenants`              | `GET /api/tenants/{id}`            | `POST /api/tenants`            | `PUT /api/tenants/{id}`            | `PATCH /api/tenants/{id}`            | `DELETE /api/tenants/{id}`            |
| `/api/flats`              | `GET /api/flats`                | `GET /api/flats/{id}`              | `POST /api/flats`              | `PUT /api/flats/{id}`              | `PATCH /api/flats/{id}`              | `DELETE /api/flats/{id}`              |
| `/api/flat-media`         | `GET /api/flat-media`           | `GET /api/flat-media/{id}`         | `POST /api/flat-media`         | `PUT /api/flat-media/{id}`         | `PATCH /api/flat-media/{id}`         | `DELETE /api/flat-media/{id}`         |
| `/api/flat-items`         | `GET /api/flat-items?flat_id=1` | `GET /api/flat-items/{id}`         | `POST /api/flat-items`         | `PUT /api/flat-items/{id}`         | `PATCH /api/flat-items/{id}`         | `DELETE /api/flat-items/{id}`         |
| `/api/contract-templates` | `GET /api/contract-templates`   | `GET /api/contract-templates/{id}` | `POST /api/contract-templates` | `PUT /api/contract-templates/{id}` | `PATCH /api/contract-templates/{id}` | `DELETE /api/contract-templates/{id}` |
| `/api/contracts`          | `GET /api/contracts`            | `GET /api/contracts/{id}`          | `POST /api/contracts`          | `PUT /api/contracts/{id}`          | `PATCH /api/contracts/{id}`          | `DELETE /api/contracts/{id}`          |
| `/api/rents`              | `GET /api/rents`                | `GET /api/rents/{id}`              | `POST /api/rents`              | `PUT /api/rents/{id}`              | `PATCH /api/rents/{id}`              | `DELETE /api/rents/{id}`              |
| `/api/rent-amendments`    | `GET /api/rent-amendments`      | `GET /api/rent-amendments/{id}`    | `POST /api/rent-amendments`    | Запрещено (409)                    | Запрещено (409)                      | Запрещено (409)                       |
| `/api/payments`           | `GET /api/payments`             | `GET /api/payments/{id}`           | `POST /api/payments`           | `PUT /api/payments/{id}`           | `PATCH /api/payments/{id}`           | `DELETE /api/payments/{id}`           |
| `/api/meters`             | `GET /api/meters`               | `GET /api/meters/{id}`             | `POST /api/meters`             | `PUT /api/meters/{id}`             | `PATCH /api/meters/{id}`             | `DELETE /api/meters/{id}`             |
| `/api/meter-readings`     | `GET /api/meter-readings`       | `GET /api/meter-readings/{id}`     | `POST /api/meter-readings`     | `PUT /api/meter-readings/{id}`     | `PATCH /api/meter-readings/{id}`     | `DELETE /api/meter-readings/{id}`     |
| `/api/requests`           | `GET /api/requests`             | `GET /api/requests/{id}`           | `POST /api/requests`           | `PUT /api/requests/{id}`           | `PATCH /api/requests/{id}`           | `DELETE /api/requests/{id}`           |
| `/api/request-media`      | `GET /api/request-media?request_id=1` | `GET /api/request-media/{id}` | `POST /api/request-media` | — | — | `DELETE /api/request-media/{id}` |
| `/api/notifications`      | `GET /api/notifications`        | `GET /api/notifications/{id}`      | `POST /api/notifications`      | `PUT /api/notifications/{id}`      | `PATCH /api/notifications/{id}`      | `DELETE /api/notifications/{id}`      |

## Переходы состояний

| Ресурс          | Возможные значения                            | Операция изменения                     |
| --------------- | --------------------------------------------- | -------------------------------------- |
| `flats`         | `available`, `rented`, `renovation`, `booked` | `PATCH /api/flats/{id}/status`         |
| `rents`         | `active`, `finished`, `terminated`, `pending` | `PATCH /api/rents/{id}/status`         |
| `payments`      | `pending`, `confirmed`                        | `PATCH /api/payments/{id}/confirm`     |
| `requests`      | `new`, `pending`, `done`, `rejected`          | `PATCH /api/requests/{id}/status`      |
| `notifications` | `pending`, `sent`, `failed`                   | `PATCH /api/notifications/{id}/status` |

Допустимые переходы через указанные операции:

- Квартиры: `available → rented, booked, renovation`; `booked → rented, available, renovation`; `renovation → available`. Из `rented` прямые переходы запрещены; статус квартиры также изменяется триггером при изменении статуса аренды.
- Аренды: `pending → active, terminated`; `active → finished, terminated`. Завершённые и расторгнутые аренды не имеют дальнейших переходов.
- Платежи: `pending → confirmed`.
- Заявки: `new → pending, rejected`; `pending → done, rejected`. Из конечных статусов переходы запрещены. Здесь `new` — значение ENUM в БД; в исходном Java-коде ему соответствует `new_`, маппинг выполняется через RequestStatusConverter и ColumnTransformer; в JSON используется `new`.
- Уведомления: `pending → sent, failed`.

Запрещённый переход возвращает `409`. Повторная установка текущего статуса квартиры, аренды или подтверждённого платежа не изменяет состояние. Для заявок и уведомлений повторная установка текущего статуса через специальный endpoint также отклоняется (`409`).

## Подтверждение платежей

- `POST /api/payments` — создаёт платёж со статусом `pending` независимо от того, кто его создал: арендодатель своей аренды или арендатор соответствующей аренды.
- `PATCH /api/payments/{id}/confirm` — подтверждает платёж; доступен только арендодателю соответствующей аренды. Повторное подтверждение не изменяет состояние.
- `GET /api/payments?status=pending` — фильтрация по статусу (совместима с остальными фильтрами).
- Поле `status` возвращается в ответах, но не изменяется через обычные POST, PUT, PATCH.
- Изменение и удаление платежей доступны арендодателю соответствующей аренды.

## Медиафайлы квартиры

- `POST /api/flat-media` — добавление медиафайла квартиры.
- Арендодатель может добавлять медиафайлы к принадлежащим ему квартирам.
- Арендатор может добавлять медиафайлы к квартире, которую арендует по договору со статусом `active`.
- `GET /api/flat-media?flat_id=1` — получение медиафайлов конкретной квартиры.
- `GET /api/flat-media?rent_id=1` — получение медиафайлов квартиры за период указанной аренды.
- Параметры `flat_id` и `rent_id` могут использоваться совместно. Если аренда не относится к указанной квартире, возвращается `400`.
- Принадлежность медиафайла к периоду аренды определяется по полю `created_at`, значение которого должно находиться в интервале от `start_at` до `end_at` включительно. Автор и назначение медиафайла отдельно не фиксируются.
- Если указанный `rent_id` не существует, возвращается `404`.

## Дополнительные соглашения

- `POST /api/rent-amendments` — создание дополнительного соглашения и применение изменений условий аренды.
- Создание соглашения доступно только арендодателю соответствующей активной аренды.
- Допускается изменение стоимости аренды, размера депозита, даты окончания и периодичности оплаты.
- Старые значения автоматически определяются системой, новые передаются в теле запроса.
- История фактически изменённых условий сохраняется в поле `changes` типа JSONB; старое и новое значения хранятся под ключами `old` и `new`. Передавать старые значения не требуется.
- Сохранение соглашения и обновление условий аренды выполняются в одной транзакции.
- Изменения вступают в силу сразу при создании соглашения. `change_date` назначается текущей датой сервера; если клиент передаёт дату, она должна совпадать с текущей. Пустое соглашение или соглашение без фактических изменений возвращает `400`. Если передан `contract_id`, документ должен иметь тип `amendment`.
- Изменение и удаление применённых соглашений запрещено. При соответствующем запросе возвращается `409`.
- Прямое изменение `flat_id`, `tenant_id`, `start_at`, `end_at`, `rent_amount`, `deposit_amount` и `rent_period` через `PUT /api/rents/{id}` и `PATCH /api/rents/{id}` разрешено только для аренды со статусом `pending`. Для других статусов фактическое изменение этих полей возвращает `409`; остальные поля и допустимые переходы статусов не блокируются этой проверкой.
- Удаление аренды, имеющей дополнительные соглашения, через `DELETE /api/rents/{id}` запрещено (`409`). На уровне БД каскадное удаление не отменено.

## Учёт имущества квартиры

- `GET /api/flat-items?flat_id=1` — список имущества конкретной квартиры с пагинацией. `flat_id` обязателен.
- `GET /api/flat-items/{id}` — получение конкретной позиции имущества.
- Просмотр доступен владельцу квартиры или арендатору с активной арендой этой квартиры.
- `POST /api/flat-items`, `PUT /api/flat-items/{id}`, `PATCH /api/flat-items/{id}`, `DELETE /api/flat-items/{id}` доступны только арендодателю соответствующей квартиры.
- При создании и полной замене обязательны `flat_id`, `name`, `quantity` и `condition`. Количество должно быть положительным, текстовые наименование и состояние — непустыми.
- `photo_url` и `description` необязательны. `replacement_required` по умолчанию false при создании или полной замене. При PATCH непереданные поля и null игнорируются; для очистки необязательных полей используется PUT.
- Изменение квартиры, к которой относится позиция, запрещено (`400`).
- Реестр хранит текущее состояние имущества; отдельная история по каждому предмету пока отсутствует.

## Заявки арендаторов

- `GET /api/requests` — список доступных заявок с пагинацией и фильтрами `flat_id`, `tenant_id`, `status`. Применяется первый переданный фильтр по этому приоритету. Арендодатель видит только заявки по своим квартирам, арендатор — только собственные заявки.
- `GET /api/requests/{id}` — получение заявки по ID с проверкой принадлежности; доступно и после закрытия.
- `POST /api/requests` — создание заявки арендодателем своей квартиры или арендатором от своего имени. Требуется активная аренда указанной квартиры указанным арендатором; при её отсутствии — `409`. Обязательны `flat_id`, `tenant_id`, непустое `description`. Статус назначается автоматически: `new`.
- `PUT /api/requests/{id}`, `PATCH /api/requests/{id}`, `PATCH /api/requests/{id}/status`, `DELETE /api/requests/{id}` доступны только арендодателю соответствующей квартиры. PUT изменяет описание; PATCH — описание и/или статус. Принадлежность заявки (flat_id и tenant_id) неизменна; для PUT оба идентификатора обязательны и должны совпадать с текущими. Для PATCH отсутствующие поля и null игнорируются.
- Допустимые переходы: `new → pending, rejected`; `pending → done, rejected`. При завершении или отклонении заполняется `resolved_at`. Закрытую заявку нельзя изменять или удалять через API заявок (`409`).
- Удаление открытой заявки удаляет записи её медиа каскадно. Ограничения на удаление закрытых заявок реализованы в сервисе, а не в ограничениях внешних ключей БД.

## Медиафайлы заявок

- `GET /api/request-media?request_id=1` — список медиа конкретной заявки с пагинацией. `request_id` обязателен.
- `GET /api/request-media/{id}` — получение конкретного медиа. Просмотр доступен владельцу квартиры или указанному в заявке арендатору независимо от статуса заявки.
- `POST /api/request-media` — добавление ссылки на фотографию или видео владельцем квартиры либо указанным в заявке арендатором. Обязательны `request_id`, непустой `file_url` длиной до 500 символов, `media_type` (`picture`, `video`).
- `DELETE /api/request-media/{id}` — удаление записи медиа только арендодателем соответствующей квартиры.
- Добавление и удаление медиа разрешены лишь для статусов `new`, `pending`; для закрытых заявок возвращается `409`. PUT и PATCH не реализованы.
- Проверка статуса и изменение медиа, а также изменение статуса заявки выполняются транзакционно с блокировкой заявки.
- В БД хранятся ссылки на файлы, не сами файлы. Удаление записи не означает физического удаления файла из хранилища.

## Аутентификация и разграничение доступа

| Операция                  | Назначение                            | Успешный ответ |
| ------------------------- | ------------------------------------- | -------------- |
| `POST /api/auth/register` | Регистрация пользователя              | `201`          |
| `POST /api/auth/login`    | Вход по email и паролю, получение JWT | `200`          |

Эти операции не требуют Bearer-токена. Для остальных прикладных ресурсов требуется заголовок `Authorization: Bearer <token>`. Отсутствие действительного токена возвращает `401`, недостаточные права — `403`.

По текущей конфигурации Spring Security операции POST, PUT, PATCH и DELETE требуют роли арендодателя; исключения — публичная аутентификация и POST платежей, медиа квартиры, заявок и медиа заявок, которые также доступны арендаторам после проверки принадлежности. Для операций с имуществом, создания допсоглашений, заявок и медиа заявок действуют проверки принадлежности, описанные выше. Не все ранее реализованные GET-операции проверяют принадлежность объектов конкретному пользователю; общее разграничение доступа ещё требует доработки.

## Особенности фильтрации

- `flats` и `contract-templates` поддерживают совместное применение указанных в OpenAPI фильтров.
- `payments` поддерживает совместное применение `rent_id`, `type`, `direction` и `status`.
- `flat-media` поддерживает `flat_id` и `rent_id` с проверкой их совместимости.
- `flat-items` требует `flat_id`.
- `request-media` требует `request_id`.
- `requests` всегда ограничивает выборку доступными пользователю заявками.
- В текущих реализациях других ресурсов некоторые фильтры имеют приоритет: `users` — role, затем email; `rents` — flat_id, tenant_id, contract_id, status; `rent-amendments` — rent_id, contract_id; `meters` — flat_id, meter_type; `requests` — flat_id, tenant_id, status; `notifications` — user_id, type, status. При передаче нескольких таких фильтров используется первый указанный по перечисленному приоритету.

