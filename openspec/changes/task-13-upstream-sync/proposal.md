# Proposal

## Why

Форк отстаёт от upstream `tchiotludo/akhq` на 38 коммитов с последнего вливания 03.10. Вышел AKHQ 0.29.0 с исправлениями поиска, списков топиков и Connect, UI и зависимостей, включая security-обновления. Синхронизация сейчас ограничивается пятью конфликтами и не даёт отставанию нарасти.

## What Changes

- Upstream 0.29.0 вливается через `dev` в `release/ak-fork` merge-коммитами, без rebase
- В форк приходят структурированный поиск сообщений с AND/OR и regex, read-only MCP-инструменты, исправления последних записей топиков, Connect и UI
- Обновляются Micronaut до 5.2.6, Kafka до 4.4.0, Confluent до 8.4.1, Gradle и frontend-зависимости
- При разрешении конфликтов сохраняются Access Management, онбординг, Request Access, история отзывов и уведомления форка
- Требования к поведению форка не меняются; проверяется их сохранение после обновления upstream

## Capabilities

### New Capabilities

Нет: новые возможности принадлежат upstream и не добавляют отдельную capability форка.

### Modified Capabilities

Нет: требования существующих спек не меняются.

## Impact

- Merge: `build.gradle`, `client/package.json`, `client/package-lock.json`, `Sidebar.jsx`, `Topic.jsx`; остальные изменения upstream сливаются автоматически
- Код форка: access-management UI, динамические группы, JPA/Flyway, уведомления и онбординг проверяются на совместимость с новыми версиями
- Сборка: JDK 25, Gradle 9.8.2, Vitest 5; требуются backend и frontend тесты
- Прод: пуш в `release/ak-fork` выполняется только после отдельного подтверждения пользователя
