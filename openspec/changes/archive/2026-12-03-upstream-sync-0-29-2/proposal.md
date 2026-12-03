# Proposal

## Why

Вышел AKHQ 0.29.2 — через день после вливания 0.29.1. В нём два security-исправления авторизации по топикам, на которых строится управление доступами форка, и исправление Connect. Вливание не даёт форку отстать от upstream.

## What Changes

- Upstream 0.29.2 (8 коммитов после последнего вливания) вливается через `dev` в `release/ak-fork` merge-коммитами, без rebase
- Security: список consumer group'ов топика требует `TOPIC READ` на топике (#3487), обновление offsets группы — `TOPIC READ` на каждом топике из запроса (#3488); проверка идёт через `getUserGroups()`/`UserGroupsResolver`, поэтому учитывает динамические группы форка
- Connect: чтение коннекторов повторяется, пока Kafka Connect в rebalance (#3462)
- Обновляются Gradle-зависимости, Gradle wrapper, frontend-зависимости, helm chart и демо-материалы документации
- Требования к поведению форка не меняются; проверяется их сохранение после обновления upstream

## Capabilities

### New Capabilities

Нет: изменения принадлежат upstream и не добавляют отдельную capability форка.

### Modified Capabilities

Нет: требования существующих спек не меняются.

## Impact

- Merge: конфликты только в `client/package.json` и `client/package-lock.json`; `build.gradle`, контроллеры и Connect сливаются автоматически
- Права: пользователи с доступом к consumer group без `TOPIC READ` на её топиках больше не меняют offsets этих топиков и не видят группы топика — штатное поведение upstream
- Сборка: JDK 25, обновлённый Gradle wrapper; требуются backend и frontend тесты
- Прод: пуш в `release/ak-fork` выполняется только после отдельного подтверждения пользователя
