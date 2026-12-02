# Tasks

## 1. Merge и конфликты

- [x] 1.1 Влить `upstream/dev` в локальную `dev`; проверить `git merge-base --is-ancestor upstream/dev dev`
- [ ] 1.2 Влить `dev` в `upstream-sync-0-29-2` merge-коммитом `Влить upstream tchiotludo/akhq 0.29.2 в release/ak-fork`; проверить состав конфликтов через `git status`
- [ ] 1.3 Разрешить `client/package.json`: версии upstream и зависимости форка; проверить отсутствие дублей и маркеров конфликтов
- [ ] 1.4 Перегенерировать `client/package-lock.json` через `npm install`; завершить merge и проверить `git diff --check` и отсутствие unmerged paths

## 2. Backend и авторизация

- [ ] 2.1 Выполнить `./gradlew compileJava compileTestJava -x installFrontend -x assembleFrontend` на JDK 25
- [ ] 2.2 Проверить `git grep` для `unrollGroups`, вызовов `ClaimProvider` и `groups`: новые проверки `TOPIC READ` не обходят `UserGroupsResolver`
- [ ] 2.3 Выполнить полный `./gradlew test -x installFrontend -x assembleFrontend` с Docker; добиться зелёного прогона либо доказать известные флейки сравнением с `dev`

## 3. Frontend

- [ ] 3.1 Выполнить `cd client && npm ci`
- [ ] 3.2 Выполнить `ESLINT_USE_FLAT_CONFIG=false npx eslint src`; новых ошибок относительно `dev` быть не должно
- [ ] 3.3 Выполнить `NODE_OPTIONS=--no-experimental-webstorage npx vitest run`
- [ ] 3.4 Выполнить `npm run build`

## 4. Проверка change и доставка

- [ ] 4.1 Выполнить `openspec validate upstream-sync-0-29-2 --strict`
- [ ] 4.2 После подтверждения пользователя запушить `upstream-sync-0-29-2`; дождаться зелёного workflow `Tests` в GitHub Actions
- [ ] 4.3 После отдельного подтверждения выполнить fast-forward `release/ak-fork` на ветку и пуш

## Workflow follow-up

- После доставки выполнить `openspec archive upstream-sync-0-29-2` и проверить архивированный change.
