# Tasks

## 1. Merge и конфликты

- [x] 1.1 Влить `upstream/dev` в локальную `dev`; проверить `git merge-base --is-ancestor upstream/dev dev`
- [x] 1.2 Влить `dev` в `upstream-sync-0-29-2` merge-коммитом `Влить upstream tchiotludo/akhq 0.29.2 в release/ak-fork`; конфликты только `client/package.json` и `client/package-lock.json`
- [x] 1.3 Разрешить `client/package.json`: версии upstream (`react-router-dom` 7.18.7) и `react-joyride` форка; маркеров конфликтов нет
- [x] 1.4 Перегенерировать `client/package-lock.json`: версия upstream + `npm install --package-lock-only`, отличие от `dev` — только дерево `react-joyride`; `git diff --check` чистый, unmerged paths нет

## 2. Backend и авторизация

- [x] 2.1 Выполнить `./gradlew compileJava compileTestJava -x installFrontend -x assembleFrontend` на JDK 25 — Gradle 9.9.2, `BUILD SUCCESSFUL`
- [x] 2.2 Проверить `git grep` для `unrollGroups`, вызовов `ClaimProvider` и `groups`: новых обращений нет, проверки `TOPIC READ` идут через `checkIfClusterAndResourceAllowed` → `getUserGroups()` → `UserGroupsResolver`; изменения `src/main/java` относительно `release/ak-fork` совпадают с upstream
- [x] 2.3 Полный прогон backend-тестов: локально не запускался по решению пользователя, полный `./gradlew check` зелёный в CI — run 46917138181

## 3. Frontend

- [x] 3.1 Выполнить `cd client && npm ci`
- [x] 3.2 Выполнить `ESLINT_USE_FLAT_CONFIG=false npx eslint src`: 14 ошибок — штатный долг upstream, файлы идентичны `dev`
- [x] 3.3 Выполнить `NODE_OPTIONS=--no-experimental-webstorage npx vitest run`: 206 из 211, те же 6 падений (Input, RadioGroup, Select, Table, 2× `formatDateTime`) на чистом `dev` и на `release/ak-fork` до merge — локальное окружение (Node 26, часовой пояс +03:00), не регрессия вливания
- [x] 3.4 Выполнить `npm run build`

## 4. Проверка change и доставка

- [x] 4.1 Выполнить `openspec validate upstream-sync-0-29-2 --strict`
- [x] 4.2 После подтверждения пользователя запушить `upstream-sync-0-29-2`; дождаться зелёного workflow `Tests` в GitHub Actions — run 46917138181 на `59dbf1cdf`, success, 14m19s
- [x] 4.3 После отдельного подтверждения выполнить fast-forward `release/ak-fork` на ветку и пуш — 02.12, `e8787d1fa → bfaf3991b`

## Workflow follow-up

- После доставки выполнить `openspec archive upstream-sync-0-29-2` и проверить архивированный change.
