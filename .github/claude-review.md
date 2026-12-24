# Правила ревью для anyforms-email-service (Spring Boot 3.2, Java 21, PostgreSQL, Flyway)

Этот файл читает Claude перед ревью PR (`.github/workflows/claude-review.yml`). Сюда же стоит дописывать
всё, на чём ревью ошиблось или что пропустило.

Сервис — общий отправщик писем для всех бэков anyforms: принимает письмо по HTTP, коммитит его в очередь
(`email_message`), фоновый `EmailQueueWorker` отправляет через провайдера. Денег в сервисе нет.

## Очередь и идемпотентность
- Дубль письма — главный риск. Идемпотентность — по паре `(client, idempotency_key)`: уникальный индекс
  `uq_email_message_idempotency` + `insert … on conflict do nothing` (`EmailMessageRepo.insertIfAbsent`).
  Тот же ключ с тем же телом → тот же `id` и `duplicate: true`, с другим телом → `409`. Любая новая точка
  постановки в очередь должна идти через `insertIfAbsent`, а не через `save`, и сравнивать `requestHash`.
- `requestHash` — SHA-256 канонического JSON `SendEmailRequest` (`EmailQueueServiceImpl.hash`). Новое поле
  в `SendEmailRequest` меняет хэш: повтор старого запроса после деплоя может получить `409` — отметь это.
- Рассылка (`enqueueBulk`) — ключ `bulk:<batchKey>:<адрес в нижнем регистре>`, всё одной транзакцией:
  кривой адрес или конфликт откатывает весь запрос. Лимит `MAX_BULK_RECIPIENTS = 2000`.
- Выборка на отправку — `lockDue` с `for update skip locked` и `locked_until`; статусы
  `QUEUED → SENDING → SENT | FAILED`. Изменение, после которого письмо может уйти дважды (два воркера,
  потеря `locked_until`, сброс `SENDING` в `QUEUED` после успешной отправки), — это 🔴.
- Ретраи — `EmailQueueWorker.RETRY_DELAYS` и `email.queue.max-attempts`; постоянная ошибка провайдера
  (`EmailDeliveryException.isPermanent`, 4xx кроме 429 у NotiSend) сразу в `FAILED`, повторять нельзя.

## Миграции Flyway
- Схема только через Flyway (`db/migration`), `ddl-auto=validate`. Уже выкаченную миграцию (есть в `main`)
  менять нельзя — только новая с номером больше последнего; проверь, что номер не занят в другой ветке.
- Частичные индексы `idx_email_message_due` / `idx_email_message_stale` завязаны на строковые значения
  статусов: переименование `EmailMessageStatus` ломает их и `lockDue`.
- Новая колонка `NOT NULL` без значения по умолчанию на непустой `email_message` упадёт.

## Время
- Сервис живёт в UTC: `Clock.systemUTC()` (`ClockConfig`), поля `Instant`, колонки `timestamptz`,
  `hibernate.jdbc.time_zone=UTC`. Время брать из инжектированного `Clock`, не `Instant.now()` —
  иначе тесты очереди не управляют временем. `LocalDateTime`/`ZoneId` — замечание.
- Кроны — с `zone = "UTC"` (как `EmailMessageCleanupTask`).

## Доступы
- Все `/api/**` — только с межсервисным токеном (`ServiceTokenFilter`: `X-Auth-Token` или `Bearer`,
  сравнение через `MessageDigest.isEqual`), всё прочее кроме health и swagger — `denyAll` в
  `WebSecurityConfig`. Новый путь вне `/api/**` или `permitAll` на `/api/**` — 🔴. Пустой токен в env
  должен закрывать доступ, а не открывать.
- Ключи провайдеров (Postbox/SES, NotiSend) — только в env, не в БД, логах и ответах API.
- Адреса получателей и HTML писем — персональные данные: не логировать тело письма, в логах — `id`.

## Шаблоны
- `TemplateRendererImpl`: `{{var}}` экранируется, `{{{var}}}` — как есть. Новый путь подстановки без
  экранирования или смена правил — риск HTML-инъекции в письмо. Переводы строк из темы убираются
  (защита от инъекции заголовков) — не убирать.

## Совместимость API
- Клиенты: `anyforms-back` (`EmailServiceHttpGateway`, `RemoteEmailDispatcher`, админка `/admin/email`
  через `AdminEmailServiceController`), `edu.anyforms-back` (`RemoteEmailService`),
  `anyforms-calculator-back` (`EmailServiceClient`, коды входа). Переименование или удаление поля в
  `dto/*`, смена кодов ответа (`200`/`400`/`404`/`409`) или заголовков `X-Client-Id` / `Idempotency-Key`
  ломает их — отметь, какие клиенты затронуты.

## Производительность
- Провайдеры вызываются последовательно в цикле воркера по пачке `email.queue.batch-size`; зависший вызов
  держит всю пачку в `SENDING` до `lock-seconds`. У NotiSend таймаут 30 с (`NotiSendEmailProvider.TIMEOUT`),
  у `SesV2Client` в `SesConfig` явных таймаутов нет — новый провайдер или правка клиента без таймаута — замечание.
- `findRecent` — только с `Pageable`; выборки `email_message` целиком в память — замечание.
- `enqueueBulk` делает до 2000 вставок в одной транзакции — не добавляй туда внешних вызовов.

## Тесты
- Новая логика очереди/идемпотентности без тестов — замечание 🟡. Тесты с живым Postgres
  (`*DbTest`, флаг `-DemailDb=true`) в CI идут; покрытие проверяет JaCoCo (порог в `pom.xml`).
