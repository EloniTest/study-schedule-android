# Архитектура

Цель — чтобы проект можно было читать и сопровождать без знания всех деталей
Android и Supabase. Поэтому здесь один модуль `app`, ручная сборка зависимостей
и явные слои.

## Слои

```text
app/src/main/java/com/studyschedule/app/
├── MainActivity.kt          — единственная Activity, запускает Compose
├── ScheduleApplication.kt   — AppContainer, каналы, WorkManager
├── core/
│   ├── AppContainer.kt      — ручной DI
│   └── notify/              — AlarmManager, WorkManager, приёмники
├── domain/
│   ├── model/               — PairEntry, AssessmentEntry, PracticeEntry, ...
│   ├── ScheduleCalendar.kt  — недели, чётность, начало/конец семестра
│   ├── ScheduleMerger.kt    — наложение личной копии
│   ├── LocalCopyEditor.kt   — добавление/изменение/удаление личных правок
│   ├── NotificationPlanner.kt
│   └── ScheduleValidator.kt
├── data/
│   ├── remote/              — Supabase REST/Auth/Edge Functions
│   ├── local/               — Room, зашифрованная сессия
│   └── repository/          — Auth, Schedule, Settings, Admin
└── ui/
    ├── schedule/            — экран расписания, ViewModel, формы
    ├── auth/                — вход
    ├── settings/            — настройки и аккаунт
    ├── admin/               — управление администраторами
    └── theme/               — Material 3
```

Направление зависимостей: `ui → data → domain`. Domain не знает про Android,
Supabase и Room; его можно проверять обычными JUnit-тестами.

## Поток экрана расписания

```text
ScheduleScreen
   │  state / actions
   ▼
ScheduleViewModel
   │
   ├── AuthRepository.session ──→ режим зрителя / редактора
   ├── ScheduleRepository
   │      ├── Room: cached_schedule + local_overlay
   │      └── Supabase: published/draft + publish
   └── ReminderManager ──→ NotificationPlanner ──→ AlarmManager
```

`ScheduleViewModel` держит одно состояние `ScheduleUiState`. В нём есть:

- `viewerDocument` — опубликованное + личная копия;
- `publishedDocument` — последняя опубликованная версия;
- `draftDocument` — черновик редактора;
- `overlay` — личные правки;
- `session`, `isEditor`, `isOwner`;
- флаги загрузки/сохранения и сообщения.

Экран выбирает `displayDocument`: зрителю показывается `viewerDocument`,
редактору — черновик или опубликованное (переключатель в верхней панели).

## Режимы

### Пользователь

- Вход не нужен.
- `published_schedule` читается анонимно через Supabase REST.
- Результат кэшируется в Room.
- Локальные правки лежат в `local_overlay` и никогда не отправляются на сервер.
- `ScheduleMerger` накладывает их на свежее опубликованное расписание.
- Уведомления строятся по эффективному расписанию (с личной копией).

### Владелец и администратор

- Входят по логину/паролю; `profiles.role` определяет права.
- Черновик читается и сохраняется через PostgREST, с проверкой
  `revision`, чтобы два администратора не затёрли изменения друг друга.
- Публикация идёт через Edge Function `publish-schedule`.
- Уведомления редактора строятся по опубликованной версии, а не по черновику.

## Личная копия

`LocalOverlay` хранит:

- `modified*` — изменённые существующие записи;
- `added*` — локально добавленные записи;
- `deleted*Ids` — скрытые записи.

Правило слияния в `ScheduleMerger`:

1. Взять опубликованные записи.
2. Скрыть удалённые локально.
3. Заменить изменённые локально.
4. Добавить локальные.

Если владелец удалил запись, локальная правка к ней не применяется — записи
больше нет. Личная копия привязана к устройству.

## Время и недели

- Всё время трактуется в `Europe/Moscow`.
- Неделя начинается в понедельник.
- Первая неделя — неделя, содержащая дату начала семестра; она нечётная.
- У пары есть режим: каждую неделю, только нечётные, только чётные.
- У семестра обязательна дата начала; дата окончания необязательна.
- Отмен и переносов на конкретные даты в MVP нет.

## Уведомления

`NotificationPlanner` — чистый расчёт будущих напоминаний на 30 дней:

- пары с учётом дня недели и чётности;
- зачёты и экзамены;
- практика.

`NotificationScheduler` отменяет старые будильники и ставит новые через
`AlarmManager`:

- при наличии разрешения — точные;
- иначе — неточные, с возможной задержкой.

`AlarmReceiver` показывает уведомление. `BootReceiver` пересчитывает будильники
после перезагрузки. `RescheduleNotificationsWorker` делает это периодически.
`SyncPublishedWorker` забирает опубликованное расписание, когда есть сеть.

## Supabase

### Таблицы

| Таблица | Назначение |
| --- | --- |
| `profiles` | `id` пользователя Auth, `username`, `role` |
| `admin_password_vault` | `user_id`, зашифрованный пароль администратора |
| `draft_schedule` | одна строка `id=1`: JSON-документ и ревизия |
| `published_schedule` | одна строка `id=1`: JSON-документ, ревизия, дата |

### Доступ

- `published_schedule` читают `anon` и `authenticated`.
- `draft_schedule` читают и меняют только владелец/администратор через
  `is_schedule_editor()`.
- `profiles` — только своя строка для `authenticated`.
- `admin_password_vault` недоступна клиентам; к ней обращаются только
  Edge Functions с `service_role`.

### Аккаунты

Логин — не email. Для Supabase Auth он детерминированно превращается в
`<username>@schedule.local`; те же правила проверяются в Edge Functions.
Самостоятельная регистрация отключена. Владельца создают один раз вручную,
дальше он создаёт администраторов из приложения.

### Пароли администраторов

Владелец должен видеть постоянный список. Поэтому пароли администраторов
хранятся не как хеш, а как AES-GCM-шифртекст. Ключ — секрет функции
`PASSWORD_VAULT_KEY`; расшифровка доступна только действию `list`, которое
проверяет роль владельца. Это осознанный компромисс: потеря ключа требует
сброса паролей, а компрометация сервера/ключа раскрывает их.

## Конфигурация

`SUPABASE_URL` и `SUPABASE_ANON_KEY` передаются при сборке через переменные
окружения или Gradle properties и попадают в `BuildConfig`. `service_role`
в приложение не попадает.

## Решения

- [ADR-0001: роли и одно общее расписание](adr/0001-roli-i-obshchee-raspisanie.md)
- [ADR-0002: личные копии и уведомления](adr/0002-lichnye-kopii.md)
- [ADR-0003: Supabase, Android и GitHub Releases](adr/0003-tehnologii.md)
- [ADR-0004: зашифрованное хранилище паролей](adr/0004-hranilishche-paroley.md)
