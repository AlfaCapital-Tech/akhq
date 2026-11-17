# Tasks

## 1. Merge и конфликты

- [x] 1.1 Влить `upstream/dev` в локальную `dev`; проверить `git merge-base --is-ancestor upstream/dev dev`
- [ ] 1.2 Влить локальную `dev` в `task-13-upstream-sync` merge-коммитом `TASK-13: влить upstream tchiotludo/akhq в release/ak-fork`; проверить состав конфликтов через `git status`
- [ ] 1.3 Объединить `build.gradle` и `client/package.json`, сохранив зависимости форка и версии upstream; проверить отсутствие дублей и маркеров конфликтов
- [ ] 1.4 Разрешить `Sidebar.jsx` и `Topic.jsx`, сохранив upstream UI вместе с Access, счётчиком запросов, `TopicDataAccess` и Request Access; проверить `git diff --check`
- [ ] 1.5 Перегенерировать `client/package-lock.json` через `npm install`; завершить merge и проверить `git diff --check` и отсутствие unmerged paths

## 2. Backend и авторизация

- [ ] 2.1 Выполнить `JAVA_HOME=~/.jdks/corretto-25.0.3 ./gradlew compileJava compileTestJava -x installFrontend -x assembleFrontend`; исправить только ошибки совместимости форка
- [ ] 2.2 Проверить `git grep` для `unrollGroups`, вызовов `ClaimProvider` и `groups`: новые MCP/search-пути не обходят `UserGroupsResolver`, новые операции topic data используют `TOPIC_DATA READ`
- [ ] 2.3 Выполнить полный `./gradlew test -x installFrontend -x assembleFrontend` с Docker; добиться зелёного прогона либо доказать известные флейки сравнением с `dev`

## 3. Frontend

- [ ] 3.1 Выполнить `cd client && npm ci`; проверить воспроизводимую установку обновлённого lock-файла
- [ ] 3.2 Выполнить `ESLINT_USE_FLAT_CONFIG=false npx eslint src`; новых ошибок относительно `dev` быть не должно
- [ ] 3.3 Выполнить `NODE_OPTIONS=--no-experimental-webstorage npx vitest run`; все тесты, включая Sidebar и TopicData, SHOULD пройти
- [ ] 3.4 Выполнить `npm run build`; production-сборка должна завершиться успешно

## 4. Ручная регрессия форка

- [ ] 4.1 На `docker-compose-local.yml` проверить запрос доступа к топику и префиксу, одобрение, появление доступа без перелогина, отзыв и исчезновение доступа без перелогина
- [ ] 4.2 Проверить письмо владельцу в Mailpit, диплинк на запрос и историю отозванных доступов
- [ ] 4.3 Проверить пункт Access и счётчик в новом sidebar, Access Management, онбординг и Request Access на странице топика; в консоли браузера не должно быть новых ошибок
- [ ] 4.4 При `akhq.access-management.enabled: false` проверить скрытый раздел Access, `404` на эндпоинтах форка и штатные права upstream

## 5. Проверка change и доставка

- [ ] 5.1 Выполнить `openspec validate task-13-upstream-sync --strict`; change должен проходить валидацию с `skip_specs: true`
- [ ] 5.2 После подтверждения пользователя запушить `task-13-upstream-sync`; дождаться зелёного workflow `Tests` в GitHub Actions
- [ ] 5.3 После отдельного подтверждения выполнить fast-forward `release/ak-fork` на задачную ветку и пуш; зафиксировать результат без дополнительных действий с окружением

## Workflow follow-up

- После доставки выполнить `openspec archive task-13-upstream-sync` и проверить архивированный change.
