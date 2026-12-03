# Tasks

## 1. Бэкенд

- [x] 1.1 Перевести username-методы `TopicAccessRepository` и `AccessRequestRepository` на `IgnoreCase`; обновить вызовы в `DatabaseClaimProvider` и `AccessManagementController`.
- [x] 1.2 `AccessManagementController.getCurrentUsername()` возвращает имя в нижнем регистре (`Locale.ROOT`) — нормализация `username` заявок/доступов и полей аудита `resolvedBy`/`grantedBy`/`revokedBy`.

## 2. Тесты

- [x] 2.1 `TopicAccessRepositoryTest`: поиск действующего доступа и дедуп-запросы находят запись в смешанном регистре по имени в нижнем регистре (топик и префикс).
- [x] 2.2 `AccessManagementControllerTest`: сценарии дельты — заявка от `CaseUser` сохраняется как `caseuser`; доступ виден при входе в другом регистре (`data-access`, `my-access`); `/requests/my` находит заявку другого регистра; дубликат `PENDING` в другом регистре даёт `409`; одобрение не создаёт дубликат доступа поверх legacy-записи в смешанном регистре; поля аудита в нижнем регистре.
- [x] 2.3 `DatabaseClaimProviderDynamicGroupsTest`: динамические группы строятся для записи в смешанном регистре при имени в нижнем регистре.

## 3. Проверка и доставка

- [x] 3.1 На JDK 25 запустить полный `./gradlew check`; все тесты зелёные. (frontend-задачи исключены: `:client:installPackageManager` падает из-за окружения — corepack отсутствует в Node 26; backend-check зелёный: 568 тестов, 0 падений)
- [x] 3.2 `openspec validate task-14-case-insensitive-username --strict` — ошибок и предупреждений нет.
- [x] 3.3 Коммиты `TASK-14: …`, пуш ветки `task-14-case-insensitive-username`, зелёный CI `Tests`, PR в `release/ak-fork`. (PR #1, CI run 47093652728 success 03.12.2026 11:22 UTC: 568 тестов, 563 прошли, 5 пропущены, 0 упали)