# Словарь данных базы данных `rent`

Актуальное состояние прикладной схемы после миграций V1–V8. V3 наполняет таблицы тестовыми данными, V4 добавляет статус платежей, V5 — историю изменений допсоглашений, V6 — реестр имущества, V7 — медиафайлы заявок, V8 — приглашения арендаторов.

## 1. Описание таблиц и столбцов

| Таблица                | Столбец                | Тип                          | Описание                                                                            | Ограничения                                                                                  |
| ---------------------- | ---------------------- | ---------------------------- | ----------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| **users**              | `user_id`              | `bigint`                     | Уникальный идентификатор пользователя системы                                       | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **users**              | `role`                 | `user_role` (ENUM)           | Роль пользователя в системе (арендодатель или арендатор)                            | `NOT NULL`                                                                                   |
| **users**              | `email`                | `varchar(255)`               | Электронная почта пользователя (используется для входа)                             | `NOT NULL`, `UNIQUE`                                                                         |
| **users**              | `password_hash`        | `varchar(255)`               | Хэш пароля учётной записи                                                           | `NOT NULL`                                                                                   |
| **users**              | `full_name`            | `varchar(255)`               | Фамилия, имя и отчество пользователя                                                | `NOT NULL`                                                                                   |
| **users**              | `phone`                | `varchar(15)`                | Контактный номер телефона                                                           | `NULL`                                                                                       |
| **users**              | `created_at`           | `timestamptz`                | Дата и время регистрации пользователя                                               | `NOT NULL`, `DEFAULT now()`                                                                  |
| **landlords**          | `landlord_id`          | `bigint`                     | Уникальный идентификатор профиля арендодателя                                       | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **landlords**          | `user_id`              | `bigint`                     | Ссылка на базовую учётную запись пользователя                                       | `NOT NULL`, `UNIQUE`, `FK -> users(user_id)`, `ON DELETE CASCADE`                            |
| **landlords**          | `company_name`         | `varchar(255)`               | Наименование организации или ИП (если сдаёт юрлицо)                                 | `NULL`                                                                                       |
| **landlords**          | `notes`                | `text`                       | Дополнительные заметки об арендодателе                                              | `NULL`                                                                                       |
| **tenants**            | `tenant_id`            | `bigint`                     | Уникальный идентификатор профиля арендатора                                         | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **tenants**            | `user_id`              | `bigint`                     | Ссылка на базовую учётную запись пользователя                                       | `NOT NULL`, `UNIQUE`, `FK -> users(user_id)`, `ON DELETE CASCADE`                            |
| **tenants**            | `passport_data`        | `varchar(255)`               | Паспортные данные арендатора для оформления договора                                | `NULL`                                                                                       |
| **tenants**            | `notes`                | `text`                       | Дополнительные заметки об арендаторе                                                | `NULL`                                                                                       |
| **flats**              | `flat_id`              | `bigint`                     | Уникальный идентификатор объекта недвижимости (квартиры)                            | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **flats**              | `landlord_id`          | `bigint`                     | Идентификатор владельца (арендодателя) квартиры                                     | `NOT NULL`, `FK -> landlords(landlord_id)`, `ON DELETE RESTRICT`                             |
| **flats**              | `address`              | `varchar(250)`               | Полный почтовый адрес объекта недвижимости                                          | `NOT NULL`                                                                                   |
| **flats**              | `area`                 | `double precision`           | Общая площадь квартиры в квадратных метрах                                          | `NOT NULL`, `CHECK (area > 0)`                                                               |
| **flats**              | `rooms`                | `integer`                    | Количество жилых комнат                                                             | `NOT NULL`, `CHECK (rooms > 0)`                                                              |
| **flats**              | `floor`                | `integer`                    | Этаж расположения квартиры                                                          | `NULL`, `CHECK (floor IS NULL OR floor >= 0)`                                                |
| **flats**              | `cadastral_number`     | `varchar(25)`                | Кадастровый номер объекта недвижимости                                              | `NULL`                                                                                       |
| **flats**              | `status`               | `flat_status` (ENUM)         | Текущий статус доступности квартиры                                                 | `NOT NULL`, `DEFAULT 'available'`                                                            |
| **flats**              | `description`          | `varchar(1000)`              | Подробное описание квартиры, оснащения и условий                                    | `NULL`                                                                                       |
| **flats**              | `created_at`           | `timestamptz`                | Дата и время добавления квартиры в систему                                          | `NOT NULL`, `DEFAULT now()`                                                                  |
| **flat_media**         | `media_id`             | `bigint`                     | Уникальный идентификатор медиафайла объекта                                         | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **flat_media**         | `flat_id`              | `bigint`                     | Ссылка на квартиру, к которой относится фото или видео                              | `NOT NULL`, `FK -> flats(flat_id)`, `ON DELETE CASCADE`                                      |
| **flat_media**         | `file_url`             | `varchar(500)`               | Путь или URL-ссылка на файл в хранилище                                             | `NOT NULL`                                                                                   |
| **flat_media**         | `media_type`           | `media_type` (ENUM)          | Тип медиаконтента (изображение или видео)                                           | `NOT NULL`                                                                                   |
| **flat_media**         | `created_at`           | `timestamptz`                | Дата и время загрузки файла                                                         | `NOT NULL`, `DEFAULT now()`                                                                  |
| **flat_items**         | `item_id`              | `bigint`                     | Уникальный идентификатор позиции имущества                                          | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **flat_items**         | `flat_id`              | `bigint`                     | Квартира, к которой относится имущество                                             | `NOT NULL`, `FK -> flats(flat_id)`, `ON DELETE CASCADE`                                      |
| **flat_items**         | `name`                 | `varchar(255)`               | Наименование имущества                                                              | `NOT NULL`, `CHECK (btrim(name) <> '')`                                                      |
| **flat_items**         | `quantity`             | `integer`                    | Количество предметов                                                                | `NOT NULL`, `CHECK (quantity > 0)`                                                           |
| **flat_items**         | `condition`            | `text`                       | Текстовое описание текущего состояния имущества                                     | `NOT NULL`, `CHECK (btrim(condition) <> '')`                                                 |
| **flat_items**         | `photo_url`            | `varchar(500)`               | Ссылка на фотографию имущества                                                      | `NULL`                                                                                       |
| **flat_items**         | `description`          | `text`                       | Дополнительные характеристики и заметки                                             | `NULL`                                                                                       |
| **flat_items**         | `replacement_required` | `boolean`                    | Признак необходимости замены имущества                                              | `NOT NULL`, `DEFAULT false`                                                                  |
| **contract_templates** | `template_id`          | `bigint`                     | Уникальный идентификатор шаблона документа                                          | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **contract_templates** | `name`                 | `varchar(255)`               | Название шаблона документа                                                          | `NOT NULL`                                                                                   |
| **contract_templates** | `type`                 | `doc_type` (ENUM)            | Вид документа, для которого предназначен шаблон                                     | `NOT NULL`                                                                                   |
| **contract_templates** | `file_url`             | `varchar(500)`               | Ссылка на файл шаблона                                                              | `NOT NULL`                                                                                   |
| **contract_templates** | `owner_id`             | `bigint`                     | Владелец пользовательского шаблона (`NULL` для системных)                           | `NULL`, `FK -> landlords(landlord_id)`, `ON DELETE SET NULL`                                 |
| **contract_templates** | `version`              | `integer`                    | Номер версии шаблона                                                                | `NOT NULL`, `DEFAULT 1`, `CHECK (version > 0)`                                               |
| **contract_templates** | `created_at`           | `timestamptz`                | Дата и время создания шаблона                                                       | `NOT NULL`, `DEFAULT now()`                                                                  |
| **contracts**          | `contract_id`          | `bigint`                     | Уникальный идентификатор сформированного документа                                  | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **contracts**          | `name`                 | `varchar(255)`               | Название или номер документа                                                        | `NOT NULL`                                                                                   |
| **contracts**          | `doc_type`             | `doc_type` (ENUM)            | Тип документа (договор аренды, акт приёма-передачи, акт возврата или допсоглашение) | `NOT NULL`                                                                                   |
| **contracts**          | `file_url`             | `varchar(500)`               | Ссылка на подписанный или сгенерированный файл документа                            | `NOT NULL`                                                                                   |
| **contracts**          | `is_active`            | `boolean`                    | Признак актуальности документа                                                      | `NOT NULL`, `DEFAULT true`                                                                   |
| **contracts**          | `created_at`           | `timestamptz`                | Дата и время создания документа                                                     | `NOT NULL`, `DEFAULT now()`                                                                  |
| **rents**              | `rent_id`              | `bigint`                     | Уникальный идентификатор аренды                                                     | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **rents**              | `flat_id`              | `bigint`                     | Сдаваемая в аренду квартира                                                         | `NOT NULL`, `FK -> flats(flat_id)`, `ON DELETE RESTRICT`                                     |
| **rents**              | `tenant_id`            | `bigint`                     | Арендатор по договору; до принятия приглашения может отсутствовать                  | `NULL`, `FK -> tenants(tenant_id)`, `ON DELETE RESTRICT`, `chk_rent_tenant_required` |
| **rents**              | `contract_id`          | `bigint`                     | Ссылка на основной файл договора аренды                                             | `NULL`, `FK -> contracts(contract_id)`, `ON DELETE SET NULL`                                 |
| **rents**              | `handover_act_id`      | `bigint`                     | Ссылка на акт приёма-передачи квартиры при заселении                                | `NULL`, `FK -> contracts(contract_id)`, `ON DELETE SET NULL`                                 |
| **rents**              | `return_act_id`        | `bigint`                     | Ссылка на акт возврата квартиры при выезде                                          | `NULL`, `FK -> contracts(contract_id)`, `ON DELETE SET NULL`                                 |
| **rents**              | `start_at`             | `timestamptz`                | Дата начала срока аренды                                                            | `NOT NULL`                                                                                   |
| **rents**              | `end_at`               | `timestamptz`                | Дата окончания срока аренды                                                         | `NOT NULL`, `CHECK (end_at > start_at)`                                                      |
| **rents**              | `rent_amount`          | `numeric(15,2)`              | Размер арендной платы за период, указанный в rent_period                            | `NOT NULL`, `CHECK (rent_amount > 0)`                                                        |
| **rents**              | `deposit_amount`       | `numeric(15,2)`              | Сумма страхового депозита (залога)                                                  | `NULL`, `CHECK (deposit_amount IS NULL OR deposit_amount > 0)`                               |
| **rents**              | `status`               | `rent_status` (ENUM)         | Текущий статус договора аренды                                                      | `NOT NULL`, `DEFAULT 'pending'`                                                              |
| **rents**              | `rent_period`          | `rent_period` (ENUM)         | Периодичность арендной платы                                                        | `NOT NULL`                                                                                   |
| **rents**              | `invite_code_hash`     | `varchar(64)`                | Хеш SHA-256 одноразового кода приглашения (без хранения оригинального кода)         | `NULL`, `UNIQUE`, `chk_rent_invitation`                                                       |
| **rents**              | `invite_expires_at`    | `timestamptz`                | Момент окончания действия приглашения                                              | `NULL`, `chk_rent_invitation`                                                                |
| **rent_amendments**    | `amendment_id`         | `bigint`                     | Уникальный идентификатор дополнительного соглашения                                 | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **rent_amendments**    | `rent_id`              | `bigint`                     | Ссылка на аренду, условия которой изменяются                                        | `NOT NULL`, `FK -> rents(rent_id)`, `ON DELETE CASCADE`                                      |
| **rent_amendments**    | `contract_id`          | `bigint`                     | Ссылка на файл документа дополнительного соглашения                                 | `NULL`, `FK -> contracts(contract_id)`, `ON DELETE SET NULL`                                 |
| **rent_amendments**    | `change_date`          | `date`                       | Дата вступления изменений в силу                                                    | `NOT NULL`, `DEFAULT now()`                                                                  |
| **rent_amendments**    | `description`          | `text`                       | Краткое содержание вносимых изменений                                               | `NULL`                                                                                       |
| **rent_amendments**    | `changes`              | `jsonb`                      | История изменений условий аренды: старые и новые значения изменённых полей          | `NOT NULL`, `CHECK (jsonb_typeof(changes) = 'object')`                                       |
| **payments**           | `payment_id`           | `bigint`                     | Уникальный идентификатор финансовой операции                                        | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **payments**           | `rent_id`              | `bigint`                     | Ссылка на аренду, по которой зарегистрирован платёж                                 | `NOT NULL`, `FK -> rents(rent_id)`, `ON DELETE CASCADE`                                      |
| **payments**           | `payment_date`         | `date`                       | Фактическая дата совершения платежа                                                 | `NOT NULL`, `DEFAULT now()`                                                                  |
| **payments**           | `amount`               | `numeric(15,2)`              | Сумма платежа                                                                       | `NOT NULL`, `CHECK (amount > 0)`                                                             |
| **payments**           | `type`                 | `payment_type` (ENUM)        | Назначение платежа (аренда, залог, ремонт, штраф и др.)                             | `NOT NULL`                                                                                   |
| **payments**           | `direction`            | `payment_direction` (ENUM)   | Направление движения средств (приход или расход)                                    | `NOT NULL`, `CHECK chk_payment_direction` (см. раздел 3)                                     |
| **payments**           | `comment`              | `text`                       | Комментарий или назначение платежа                                                  | `NULL`                                                                                       |
| **payments**           | `status`               | `payment_status` (ENUM)      | Статус подтверждения платежа                                                        | `NOT NULL`, `DEFAULT 'pending'`                                                              |
| **meters**             | `meter_id`             | `bigint`                     | Уникальный идентификатор прибора учёта (счётчика)                                   | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **meters**             | `flat_id`              | `bigint`                     | Квартира, в которой установлен счётчик                                              | `NOT NULL`, `FK -> flats(flat_id)`, `ON DELETE CASCADE`                                      |
| **meters**             | `meter_type`           | `meter_type` (ENUM)          | Тип ресурса (электричество, холодная/горячая вода, газ)                             | `NOT NULL`                                                                                   |
| **meters**             | `serial_number`        | `varchar(100)`               | Заводской серийный номер прибора учёта                                              | `NOT NULL`, `UNIQUE`                                                                         |
| **meters**             | `verification_date`    | `date`                       | Дата следующей обязательной поверки счётчика                                        | `NULL`                                                                                       |
| **meter_readings**     | `reading_id`           | `bigint`                     | Уникальный идентификатор записи показаний счётчика                                  | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **meter_readings**     | `meter_id`             | `bigint`                     | Ссылка на прибор учёта                                                              | `NOT NULL`, `UNIQUE (meter_id, reading_date)`, `FK -> meters(meter_id)`, `ON DELETE CASCADE` |
| **meter_readings**     | `reading_date`         | `date`                       | Дата снятия показаний (не более одной записи в день на прибор)                      | `NOT NULL`, `DEFAULT now()`, `UNIQUE (meter_id, reading_date)`                               |
| **meter_readings**     | `value`                | `numeric(15,3)`              | Зафиксированное числовое значение показаний                                         | `NOT NULL`, `CHECK (value >= 0)`                                                             |
| **meter_readings**     | `photo_url`            | `varchar(500)`               | Ссылка на подтверждающее фото циферблата счётчика                                   | `NULL`                                                                                       |
| **meter_readings**     | `entered_by`           | `bigint`                     | Пользователь, внёсший показания в систему                                           | `NOT NULL`, `FK -> users(user_id)`, `ON DELETE RESTRICT`                                     |
| **requests**           | `request_id`           | `bigint`                     | Уникальный идентификатор обращения/заявки на обслуживание                           | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **requests**           | `flat_id`              | `bigint`                     | Квартира, к которой относится заявка                                                | `NOT NULL`, `FK -> flats(flat_id)`, `ON DELETE CASCADE`                                      |
| **requests**           | `tenant_id`            | `bigint`                     | Арендатор, к которому относится обращение                                                      | `NOT NULL`, `FK -> tenants(tenant_id)`, `ON DELETE CASCADE`                                  |
| **requests**           | `created_at`           | `timestamptz`                | Дата и время создания заявки                                                        | `NOT NULL`, `DEFAULT now()`                                                                  |
| **requests**           | `description`          | `text`                       | Описание проблемы или сути обращения                                                | `NOT NULL`                                                                                   |
| **requests**           | `status`               | `request_status` (ENUM)      | Текущий статус обработки заявки                                                     | `NOT NULL`, `DEFAULT 'new'`                                                                  |
| **requests**           | `resolved_at`          | `timestamptz`                | Дата и время закрытия (решения) заявки                                              | `NULL`                                                                                       |
| **request_media** | `media_id` | `bigint` | Уникальный идентификатор медиафайла заявки | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY` |
| **request_media** | `request_id` | `bigint` | Заявка, к которой относится медиафайл | `NOT NULL`, `FK -> requests(request_id)`, `ON DELETE CASCADE` |
| **request_media** | `file_url` | `varchar(500)` | Ссылка на фотографию или видео | `NOT NULL` |
| **request_media** | `media_type` | `media_type` (ENUM) | Тип медиафайла | `NOT NULL` |
| **request_media** | `created_at` | `timestamptz` | Дата и время добавления медиафайла | `NOT NULL`, `DEFAULT now()` |
| **notifications**      | `notification_id`      | `bigint`                     | Уникальный идентификатор уведомления                                                | `PRIMARY KEY`, `NOT NULL`, `GENERATED ALWAYS AS IDENTITY`                                    |
| **notifications**      | `user_id`              | `bigint`                     | Получатель уведомления                                                              | `NOT NULL`, `FK -> users(user_id)`, `ON DELETE CASCADE`                                      |
| **notifications**      | `type`                 | `notification_type` (ENUM)   | Тип уведомления                                                                     | `NOT NULL`                                                                                   |
| **notifications**      | `message`              | `text`                       | Текст уведомления                                                                   | `NOT NULL`                                                                                   |
| **notifications**      | `scheduled_at`         | `timestamptz`                | Запланированные дата и время отправки                                               | `NOT NULL`                                                                                   |
| **notifications**      | `sent_at`              | `timestamptz`                | Фактические дата и время отправки                                                   | `NULL`                                                                                       |
| **notifications**      | `status`               | `notification_status` (ENUM) | Статус отправки уведомления                                                         | `NOT NULL`, `DEFAULT 'pending'`                                                              |

## 2. Перечисления PostgreSQL

| Тип ENUM              | Допустимые значения                                               |
| --------------------- | ----------------------------------------------------------------- |
| `doc_type`            | `rent`, `act_handover`, `act_return`, `amendment`                 |
| `flat_status`         | `available`, `rented`, `renovation`, `booked`                     |
| `media_type`          | `picture`, `video`                                                |
| `meter_type`          | `electricity`, `water_cold`, `water_hot`, `gas`                   |
| `notification_status` | `pending`, `sent`, `failed`                                       |
| `notification_type`   | `payment`, `contract`, `meter`, `inspection`                      |
| `payment_direction`   | `income`, `expense`                                               |
| `payment_type`        | `rent`, `deposit`, `deposit_return`, `repair`, `penalty`, `other` |
| `rent_period`         | `hourly`, `daily`, `monthly`                                      |
| `rent_status`         | `active`, `finished`, `terminated`, `pending`                     |
| `request_status`      | `new`, `pending`, `done`, `rejected`                              |
| `user_role`           | `landlord`, `tenant`                                              |
| `payment_status`      | `pending`, `confirmed`                                            |

## 3. Дополнительные ограничения и бизнес-правила

- `one_active_rent_per_flat` — частичный уникальный индекс: не более одной аренды со статусом `active` на квартиру.
- `chk_payment_direction` — платежи типов `rent`, `deposit`, `penalty` допускают только `income`; `deposit_return` — только `expense`; `repair` и `other` допускают оба направления.
- `rent_amendments.changes` хранит JSONB-объект со старыми и новыми значениями. Для записей, существовавших до V5, допустим пустой объект; новые соглашения должны содержать хотя бы одно изменение (проверяется сервисом). Постоянного DEFAULT у колонки нет.
- `flat_items` содержит текущий реестр, а не историю состояний предметов. При удалении квартиры её реестр удаляется каскадно.
- Внешний ключ `rent_amendments.rent_id` сохраняет `ON DELETE CASCADE` на уровне БД. Запрет удаления аренды с допсоглашениями реализован в API, а не ограничением внешнего ключа.

- `request_media` хранит ссылки на фото и видео заявок; при удалении заявки связанные записи удаляются каскадно. Запрет изменения медиа и удаления закрытой заявки реализован в API, а не в ограничениях БД.

- `chk_rent_tenant_required`: `tenant_id IS NOT NULL OR status IN ('pending', 'terminated')`.
- `chk_rent_invitation`: оба поля приглашения равны NULL, либо оба заполнены при `tenant_id IS NULL AND status = 'pending'`.
- Срок действия приглашения (24 часа), принятие и отзыв проверяются сервисом; по истечении срока поля могут оставаться заполненными, пока код не отозван или не перевыпущен.
- `UNIQUE` для `rents.invite_code_hash` автоматически создаёт индекс, отдельный индекс не требуется.

## 4. Индексы

Первичные ключи и ограничения UNIQUE также создают индексы автоматически. Ниже перечислены дополнительно созданные индексы.

| Индекс                        | Таблица              | Столбец        | Вид                                      |
| ----------------------------- | -------------------- | -------------- | ---------------------------------------- |
| `one_active_rent_per_flat`    | `rents`              | `flat_id`      | Уникальный, только при `status = active` |
| `idx_amendments_rent`         | `rent_amendments`    | `rent_id`      | B-tree                                   |
| `idx_contracts_type`          | `contracts`          | `doc_type`     | B-tree                                   |
| `idx_flats_landlord`          | `flats`              | `landlord_id`  | B-tree                                   |
| `idx_flats_status`            | `flats`              | `status`       | B-tree                                   |
| `idx_rents_end_date`          | `rents`              | `end_at`       | B-tree                                   |
| `idx_rents_flat`              | `rents`              | `flat_id`      | B-tree                                   |
| `idx_rents_status`            | `rents`              | `status`       | B-tree                                   |
| `idx_rents_tenant`            | `rents`              | `tenant_id`    | B-tree                                   |
| `idx_meters_flat`             | `meters`             | `flat_id`      | B-tree                                   |
| `idx_meters_type`             | `meters`             | `meter_type`   | B-tree                                   |
| `idx_notifications_scheduled` | `notifications`      | `scheduled_at` | B-tree                                   |
| `idx_notifications_status`    | `notifications`      | `status`       | B-tree                                   |
| `idx_notifications_user`      | `notifications`      | `user_id`      | B-tree                                   |
| `idx_payments_date`           | `payments`           | `payment_date` | B-tree                                   |
| `idx_payments_dir`            | `payments`           | `direction`    | B-tree                                   |
| `idx_payments_rent`           | `payments`           | `rent_id`      | B-tree                                   |
| `idx_payments_type`           | `payments`           | `type`         | B-tree                                   |
| `idx_pmedia_flat`             | `flat_media`         | `flat_id`      | B-tree                                   |
| `idx_readings_date`           | `meter_readings`     | `reading_date` | B-tree                                   |
| `idx_readings_user`           | `meter_readings`     | `entered_by`   | B-tree                                   |
| `idx_requests_flat`           | `requests`           | `flat_id`      | B-tree                                   |
| `idx_requests_status`         | `requests`           | `status`       | B-tree                                   |
| `idx_requests_tenant`         | `requests`           | `tenant_id`    | B-tree                                   |
| `idx_templates_owner`         | `contract_templates` | `owner_id`     | B-tree                                   |
| `idx_templates_type`          | `contract_templates` | `type`         | B-tree                                   |
| `idx_users_role`              | `users`              | `role`         | B-tree                                   |
| `idx_flat_items_flat`         | `flat_items`         | `flat_id`      | B-tree                                   |
| `idx_request_media_request` | `request_media` | `request_id` | B-tree |

## 5. Триггеры

| Триггер                      | Таблица    | Событие                          | Действие                                                                                                         |
| ---------------------------- | ---------- | -------------------------------- | ---------------------------------------------------------------------------------------------------------------- |
| `trg_rent_status_change`     | `rents`    | AFTER INSERT OR UPDATE OF status | При `active` устанавливает квартире `rented`, при `finished` или `terminated` — `available`.                     |
| `trg_requests_status_change` | `requests` | BEFORE UPDATE                    | Для `done` и `rejected` устанавливает `resolved_at`, если оно ещё не заполнено; для других статусов очищает его. |
