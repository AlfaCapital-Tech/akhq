# Tasks

## 1. Merge и конфликты

- [x] 1.1 Влить `upstream/dev` в локальную `dev`; проверить `git merge-base --is-ancestor upstream/dev dev`
- [x] 1.2 Влить локальную `dev` в `task-13-upstream-sync` merge-коммитом `TASK-13: влить upstream tchiotludo/akhq в release/ak-fork`; проверить состав конфликтов через `git status`
- [x] 1.3 Объединить `build.gradle` и `client/package.json`, сохранив зависимости форка и версии upstream; проверить отсутствие дублей и маркеров конфликтов
- [x] 1.4 Разрешить `Sidebar.jsx` и `Topic.jsx`, сохранив upstream UI вместе с Access, счётчиком запросов, `TopicDataAccess` и Request Access; проверить `git diff --check`
- [x] 1.5 Перегенерировать `client/package-lock.json` через `npm install`; завершить merge и проверить `git diff --check` и отсутствие unmerged paths

## 2. Backend и авторизация

- [x] 2.1 Выполнить `JAVA_HOME=~/.jdks/corretto-25.0.3 ./gradlew compileJava compileTestJava -x installFrontend -x assembleFrontend`; исправить только ошибки совместимости форка
- [x] 2.2 Проверить `git grep` для `unrollGroups`, вызовов `ClaimProvider` и `groups`: новые MCP/search-пути не обходят `UserGroupsResolver`, новые операции topic data используют `TOPIC_DATA READ`
- [x] 2.3 Выполнить полный `./gradlew test -x installFrontend -x assembleFrontend` с Docker; добиться зелёного прогона либо доказать известные флейки сравнением с `dev`

## 3. Frontend

- [x] 3.1 Выполнить `cd client && npm ci`; проверить воспроизводимую установку обновлённого lock-файла
- [x] 3.2 Выполнить `ESLINT_USE_FLAT_CONFIG=false npx eslint src`; новых ошибок относительно `dev` быть не должно
- [x] 3.3 Выполнить `NODE_OPTIONS=--no-experimental-webstorage npx vitest run`; все тесты, включая Sidebar и TopicData, SHOULD пройти
- [x] 3.4 Выполнить `npm run build`; production-сборка должна завершиться успешно

## 4. Ручная регрессия форка

Не выполнялась: доставка 01.12 по решению пользователя на основании зелёного CI (run 46623573611, полный `./gradlew check`); сценарии ниже остаются для проверки на стенде.

- [ ] 4.1 На `docker-compose-local.yml` проверить запрос доступа к топику и префиксу, одобрение, появление доступа без перелогина, отзыв и исчезновение доступа без перелогина
- [ ] 4.2 Проверить письмо владельцу в Mailpit, диплинк на запрос и историю отозванных доступов
- [ ] 4.3 Проверить пункт Access и счётчик в новом sidebar, Access Management, онбординг и Request Access на странице топика; в консоли браузера не должно быть новых ошибок
- [ ] 4.4 При `akhq.access-management.enabled: false` проверить скрытый раздел Access, `404` на эндпоинтах форка и штатные права upstream

## 5. Проверка change и доставка

- [x] 5.1 Выполнить `openspec validate task-13-upstream-sync --strict`; change должен проходить валидацию с `skip_specs: true`
- [x] 5.2 После подтверждения пользователя запушить `task-13-upstream-sync`; дождаться зелёного workflow `Tests` в GitHub Actions — run 46623573611, success, 14m38s
- [x] 5.3 После отдельного подтверждения выполнить fast-forward `release/ak-fork` на задачную ветку и пуш; зафиксировать результат без дополнительных действий с окружением — 01.12, `2949a133a → c9b8a4b8f`

## 6. Довливание 0.29.1

- [x] 6.1 Влить свежий `upstream/dev` в локальную `dev` (`b5c384fd5`); проверить `git merge-base --is-ancestor upstream/dev dev`
- [x] 6.2 Влить `dev` в `task-13-upstream-sync` merge-коммитом `TASK-13: влить upstream tchiotludo/akhq 0.29.1 в release/ak-fork` (`4382bf0ca`); разрешить `.gitignore`, сохранив строки обеих сторон
- [x] 6.3 Проверить версии 0.29.1 в `build.gradle` и `client/package.json`, группу `reader` при сохранённом `default-group: admin`, `TOPIC_DATA READ` на исходном топике при копировании через `userGroupsResolver`
- [x] 6.4 Компиляция на JDK 25 зелёная; локальный полный тест остановлен на `startTestKafkaCluster` (таймаут Docker Hub, тесты не выполнялись); полный `./gradlew check` зелёный в CI — run 46623573611
- [x] 6.5 Frontend локально: `npm ci`, eslint (14 ошибок — штатный долг upstream, файлы идентичны `dev`), `npm run build` зелёные; vitest локально не запускался — `client/src` не менялся с зелёного прогона 3.3
- [x] 6.6 Повторить `openspec validate task-13-upstream-sync --strict`

## Workflow follow-up

- После доставки выполнить `openspec archive task-13-upstream-sync` и проверить архивированный change.
