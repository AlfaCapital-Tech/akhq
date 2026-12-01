# Proposal

## Why

Форк отстаёт от upstream `tchiotludo/akhq` на 45 коммитов с последнего вливания 03.10. Вышли AKHQ 0.29.0 и 0.29.1 с исправлениями поиска, списков топиков и Connect, UI и зависимостей, включая security-обновления. Синхронизация не даёт отставанию нарасти; 0.29.1 довлит вторым merge-коммитом в ту же ветку.

## What Changes

- Upstream 0.29.0 и 0.29.1 вливаются через `dev` в `release/ak-fork` merge-коммитами, без rebase
- В форк приходят структурированный поиск сообщений с AND/OR и regex, read-only MCP-инструменты, исправления последних записей топиков, Connect и UI
- Security 0.29.1: восстановлена дефолтная группа `reader` (#3441) и копирование топика требует `TOPIC_DATA READ` на исходном топике (#3486); проверка идёт через `getUserGroups()`/`UserGroupsResolver`, `default-group: admin` форка сохранён
- Обновляются Micronaut до 5.2.6, Kafka до 4.4.0, Confluent до 8.4.1, Gradle и frontend-зависимости; документация upstream переезжает с vuepress на astro starlight
- При разрешении конфликтов сохраняются Access Management, онбординг, Request Access, история отзывов и уведомления форка
- Требования к поведению форка не меняются; проверяется их сохранение после обновления upstream

## Capabilities

### New Capabilities

Нет: новые возможности принадлежат upstream и не добавляют отдельную capability форка.

### Modified Capabilities

Нет: требования существующих спек не меняются.

## Impact

- Merge 0.29.0: `build.gradle`, `client/package.json`, `client/package-lock.json`, `Sidebar.jsx`, `Topic.jsx`; остальные изменения upstream сливаются автоматически
- Merge 0.29.1: конфликт только в `.gitignore` (строки форка и `docs/dist`, `docs/.astro` сохранены обе); `build.gradle`, `application.yml` и контроллеры сливаются автоматически
- Код форка: access-management UI, динамические группы, JPA/Flyway, уведомления и онбординг проверяются на совместимость с новыми версиями
- Сборка: JDK 25, Gradle 9.8.2, Vitest 5; требуются backend и frontend тесты
- Прод: пуш в `release/ak-fork` выполняется только после отдельного подтверждения пользователя
