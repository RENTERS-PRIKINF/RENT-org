# Документация API

## Документы

- [Ресурсы и операции](resources.md)
- [Модель ошибок RFC 9457](errors.md)
- [Спецификация OpenAPI 3.0.3](openapi.yaml)
- [ADR 005 — Стиль взаимодействия API](../adr/005_api_style.md)

## Требования

- Node.js
- npm

Все команды выполняются из корня репозитория.

## Валидация спецификации (Swagger CLI)

```powershell
npx @apidevtools/swagger-cli validate docs/api/openapi.yaml
```

Ожидаемый результат:

```
docs/api/openapi.yaml is valid
```

## Просмотр документации (Redoc)

```powershell
npx http-server . -p 8090
```

Адрес документации:

http://localhost:8090/docs/api/redoc.html

Для загрузки библиотеки Redoc требуется подключение к интернету.

## Запуск mock-сервера (Prism)

```powershell
npx @stoplight/prism-cli mock docs/api/openapi.yaml
```

Адрес mock-сервера:

http://127.0.0.1:4010

Prism имитирует ответы API согласно спецификации, не сохраняет данные и не выполняет полноценную проверку JWT.

## Проверка mock-сервера

Запросы выполняются в отдельном терминале при запущенном Prism.

### Получение списка квартир (200)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats -H "Authorization: Bearer mock-token"
```

### Получение квартиры по ID (200)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats/1 -H "Authorization: Bearer mock-token"
```

### Фильтрация и пагинация (200)

```powershell
curl.exe -i "http://127.0.0.1:4010/api/flats?page=0&size=10&status=available" -H "Authorization: Bearer mock-token"
```

### Создание квартиры (201)

```powershell
$body = '{"landlord_id":1,"address":"ул. Ленина, 1","area":45.5,"rooms":2}'
$body | curl.exe -i -X POST http://127.0.0.1:4010/api/flats -H "Authorization: Bearer mock-token" -H "Content-Type: application/json" --data-binary '@-'
```

### Некорректный идентификатор (400 или 422)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats/abc -H "Authorization: Bearer mock-token"
```

### Отсутствие аутентификации (401)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats
```

### Имитация недостаточных прав (403)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats -H "Authorization: Bearer mock-token" -H "Prefer: code=403"
```

### Имитация отсутствующего ресурса (404)

```powershell
curl.exe -i http://127.0.0.1:4010/api/flats/999 -H "Authorization: Bearer mock-token" -H "Prefer: code=404"
```

Заголовок `Prefer` используется для выбора предусмотренного спецификацией ответа mock-сервера.
