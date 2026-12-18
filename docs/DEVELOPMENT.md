# Разработка: инструменты, запуск и архитектура

Это руководство — входная точка, если вы открываете проект впервые и хотите
работать с ним самостоятельно. Оно отвечает на три вопроса:

1. Что установить и как открыть проект.
2. Как собрать, запустить и проверить изменения.
3. Как устроен код и куда идти с типичной задачей.

Узкие темы вынесены в отдельные документы:

- [LIVE_CHANGES.md](LIVE_CHANGES.md) — как быстро видеть изменения: Live Edit,
  Apply Changes и Compose Preview;
- [SETUP.md](SETUP.md) — подробная настройка Supabase, владельца, функций и
  выпуск APK;
- [ARCHITECTURE.md](ARCHITECTURE.md) — краткое описание слоёв и потоков данных;
- [GLOSSARY.md](../GLOSSARY.md) — точные термины предметной области;
- [docs/adr/](adr/) — ключевые архитектурные решения.

## 1. Быстрый маршрут

Если машина уже настроена, всё сводится к этому:

```powershell
Set-Location A:\deepsession

# JDK 17/21, на котором запускается Gradle (не JDK 24/25)
$env:JAVA_HOME = "<путь к JDK 21>"

# URL и anon-ключ нужного Supabase-проекта (для разработки — отдельного)
$env:SUPABASE_URL = "https://<dev-project-ref>.supabase.co"
$env:SUPABASE_ANON_KEY = "<anon public key>"

.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Дальше:

1. Откройте папку `A:\deepsession` в Android Studio (не подпапку `app`).
2. В настройках Gradle выберите JDK 17 или 21. Встроенный JBR из
   Android Studio может быть версии 25 и не подойти — тогда нужен отдельный
   JDK 21 (см. [LIVE_CHANGES.md](LIVE_CHANGES.md), раздел 0).
3. Подключите телефон или запустите эмулятор и нажмите **Run**.
4. Для полноценной работы заведите отдельный Supabase-проект для разработки и
   примените к нему миграции и функции (раздел 7).
5. После изменения `SUPABASE_URL` или `SUPABASE_ANON_KEY` пересоберите и
   переустановите приложение: значения попадают в `BuildConfig` только при
   сборке.

## 2. Что это за проект

Android-приложение для ведения и публикации одного общего расписания: пар,
зачётов, экзаменов и практики.

- **Клиент:** Kotlin, Jetpack Compose, Material 3, один модуль `app`, минимум
  Android 8.0 (API 26).
- **Сервер:** Supabase — Postgres, Auth, RLS и Edge Functions на TypeScript.
- **Локально на устройстве:** Room (кэш опубликованного расписания и личная
  копия), DataStore (настройки уведомлений), `EncryptedSharedPreferences`
  (сессия редактора).
- **Уведомления:** локальные, через `AlarmManager`; сервер push не отправляет.
- **Распространение:** APK через GitHub Releases, без Google Play.

Пользователи делятся на роли:

| Роль | Вход | Что может |
| --- | --- | --- |
| Владелец | логин и пароль | всё, что может администратор, плюс создание/удаление администраторов, сброс их паролей и просмотр их списка |
| Администратор | логин и пароль | редактировать черновик и публиковать расписание |
| Зритель | не нужен | смотреть опубликованное расписание и вести личную копию на устройстве |

Один общий экземпляр расписания хранится в Supabase в строках с `id = 1`:
черновик и опубликованная версия — отдельные строки.

## 3. Инструменты и что ими делают

Минимум для сборки и запуска приложения:

| Инструмент | Зачем | Как проверить |
| --- | --- | --- |
| Git | история и ветки, GitHub | `git --version` |
| Android Studio | IDE, управление SDK и эмулятором, отладка | открывается без ошибок |
| JDK 17 или 21 (может понадобиться установить отдельно) | компиляция Kotlin/Java и запуск Gradle | `.\gradlew.bat --version` показывает JVM 17 или 21 |
| Android SDK: Platform 36, Build-Tools 36.0.0, Platform-Tools | библиотеки и утилиты Android | `platforms/android-36` есть в SDK |
| Android-устройство или эмулятор с API 26+ | запуск приложения | устройство видно Android Studio |

Для работы с серверной частью:

| Инструмент | Зачем | Как проверить |
| --- | --- | --- |
| Node.js (20+) и `npx` | запуск Supabase CLI без глобальной установки | `node --version`, `npx.cmd --version` |
| Supabase CLI | `link`, `db push`, `functions deploy`, `secrets set` | `npx.cmd supabase --version` |
| Аккаунт Supabase и проект | база, Auth, функции | проект виден в Dashboard |
| Deno 2.x | проверка, линт и тесты Edge Functions (как в CI) | `deno --version` |
| Docker Desktop | только для локального Supabase; для облачного не нужен | `docker --version` |

Официальные страницы для установки:

- Android Studio: <https://developer.android.com/studio>
- Git: <https://git-scm.com/>
- Node.js: <https://nodejs.org/>
- Deno: <https://deno.com/>
- Supabase: <https://supabase.com/>

Пояснения, которые чаще всего нужны новичку:

- **JDK vs Android SDK.** JDK — это Java-платформа, на которой работает
  компилятор и сам Gradle. Android SDK — набор библиотек и утилит Android
  (в том числе `adb` и `aapt2`). Android Studio поставляет собственный JDK —
  JBR, но его версия зависит от версии Studio: в Android Studio 2026.2.3 это
  JBR 25, который проекту не подходит. Используйте JDK 17 или 21; если
  подходящего встроенного JDK нет, установите JDK 21 отдельно.
- **Gradle wrapper.** В репозитории лежат `gradlew.bat` и `gradle/wrapper/`.
  Они скачивают и запускают нужную версию Gradle (8.13), поэтому глобально
  ставить Gradle не нужно. Всегда используйте `.\gradlew.bat` из корня
  проекта.
- **Node.js и `npx`.** Нужны только для команд Supabase CLI и проверок
  функций; для сборки APK не требуются.
- **Deno.** На нём написаны Edge Functions. Приложение собирается и работает
  без локального Deno; он нужен, чтобы прогнать те же проверки, что и CI.
- **PowerShell и `npx`.** В Windows `npx` может падать с ошибкой
  «выполнение сценариев отключено» из-за `npx.ps1`. Используйте `npx.cmd`
  вместо `npx` или разрешите запуск только для текущего окна:

  ```powershell
  Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
  ```

## 4. Что уже готово в этом рабочем пространстве

На момент последней проверки в `A:\deepsession` уже есть:

- Android Studio 2026.2.3 в `C:\Program Files\Android\Android Studio1`; её
  встроенный JBR 25.0.4.1 для этого проекта не подходит;
- Android SDK в `C:\Users\Eloni\AppData\Local\Android\Sdk`; `local.properties`
  (в Git не попадает) указывает на него. В SDK есть Build-Tools 36.0.0,
  Platform-Tools и Platform 37.0; для сборки проекта нужна ещё Platform 36 —
  при её отсутствии установите через SDK Manager;
- запущенный эмулятор `Pixel_7` (API 37); в SDK есть образ Android 37.2;
- Node.js v24.21.0;
- уже собранные отладочный и release APK в `app/build/outputs/apk/`;
- папка `keystore/` с файлами подписи (в Git не попадает);
- привязанный Supabase-проект в `supabase/.temp/linked-project.json`.

На что обратить внимание:

1. `JAVA_HOME` в системе указывает на JDK 25, а в Android Studio есть JDK 24/25.
   Для Gradle 8.13 + AGP 8.13.2 они не подходят: сборка с JDK 25 падает.
   Нужно установить JDK 21 и выбрать его для Gradle (как это сделать — в
   [LIVE_CHANGES.md](LIVE_CHANGES.md), раздел 0).
2. Глобального `deno` нет — он понадобится только для проверки функций.
3. `npx.ps1` заблокирован политикой PowerShell — используйте `npx.cmd`.
4. `supabase/.temp/linked-project.json` указывает на уже привязанный проект.
   Проверьте, какой это проект, прежде чем выполнять `supabase db push`:
   для экспериментов нужен отдельный dev-проект, а не рабочий.

## 5. Открыть проект в Android Studio

Если проект уже есть локально:

1. Запустите Android Studio.
2. **File → Open** и выберите папку `A:\deepsession` (корень, где лежит
   `settings.gradle.kts`).
3. Согласитесь доверять проекту. Начнётся Gradle Sync — первый запуск может
   занять несколько минут: скачиваются зависимости.
4. Проверьте JDK: **Settings → Build, Execution, Deployment → Build Tools →
   Gradle → Gradle JDK**. Выберите установленный JDK 21 (или 17). Встроенный
   JBR из Android Studio может быть версии 25 и не подойти; если сборка
   падает с ошибкой про Java-версию — см. [LIVE_CHANGES.md](LIVE_CHANGES.md).
5. Проверьте SDK: **Settings → Languages & Frameworks → Android SDK**.
   Должны быть установлены **Android SDK Platform 36**, **Android SDK
   Build-Tools 36.0.0**, **Android SDK Platform-Tools**. Android Studio сама
   создаст/обновит `local.properties` с путём к SDK.
6. Дождитесь окончания Sync. Ошибки Sync читайте в окне **Build** — обычно
   это неверный JDK, неверный путь к SDK или отсутствие интернета.

Если проекта ещё нет на новой машине:

```powershell
git clone https://github.com/EloniTest/study-schedule-android.git
cd study-schedule-android
```

### Телефон или эмулятор

- **Телефон:** включите «Параметры разработчика» и «Отладка по USB», подключите
  кабель, подтвердите разрешение на отладку. Устройство появится в списке
  запуска вверху Android Studio.
- **Эмулятор:** **Device Manager → Create Device** (например, Pixel 7) →
  выберите доступный системный образ API 36+ → завершите создание. На этой
  машине уже есть образ Android 37.2 и AVD `Pixel_7`.
- Запуск: выберите конфигурацию запуска для модуля `app`, устройство и нажмите
  **Run** (Shift+F10). Android Studio соберёт debug-вариант и установит его.

Без Supabase приложение всё равно запустится: откроется пустой экран зрителя,
а вход покажет, что сервер не настроен. Это нормально для первого запуска.

## 6. Сборка из терминала

Все команды выполняются из корня репозитория в PowerShell.

```powershell
Set-Location A:\deepsession
$env:JAVA_HOME = "<путь к JDK 21>"

# Проверка: должно быть Gradle 8.13 и JVM 17 или 21
.\gradlew.bat --version
```

### Адрес и ключ Supabase

Приложение берёт их из переменных окружения или из Gradle properties и
зашивает в `BuildConfig`:

```powershell
$env:SUPABASE_URL = "https://<project-ref>.supabase.co"
$env:SUPABASE_ANON_KEY = "<anon public key>"
```

Переменные из `$env:` действуют только до закрытия окна терминала. Чтобы не
повторять их каждый раз, положите значения в пользовательский файл Gradle
(он находится вне репозитория):

```properties
# %USERPROFILE%\.gradle\gradle.properties
supabase.url=https://<project-ref>.supabase.co
supabase.anonKey=<anon public key>
```

Переменные окружения имеют приоритет над properties. В репозиторный
`gradle.properties` рабочие значения не кладите.

Важно:

- `service_role` в приложение, репозиторий или чат передавать нельзя.
- `anon`-ключ не является секретом: он всё равно есть внутри APK. Защита
  данных обеспечивается RLS в Supabase.
- Значения `SUPABASE_*` читаются во время конфигурации Gradle. После
  изменения пересоберите APK и переустановите его; перезапуска приложения
  недостаточно.

### Команды Gradle

| Команда | Что делает |
| --- | --- |
| `.\gradlew.bat :app:testDebugUnitTest` | JUnit-тесты доменного слоя, быстрая проверка |
| `.\gradlew.bat :app:lintDebug` | Android Lint |
| `.\gradlew.bat :app:assembleDebug` | debug APK |
| `.\gradlew.bat :app:installDebug` | собрать и установить на подключённое устройство |
| `.\gradlew.bat :app:assembleRelease` | release APK (подписанный, если есть keystore) |

Готовые файлы:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

Если устройство подключено, но Android Studio не используется, установить
debug-сборку можно так:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Если `adb` не найден в PATH, запустите его из SDK:
`<путь к Android SDK>\platform-tools\adb.exe`. В текущем SDK это
`C:\Users\Eloni\AppData\Local\Android\Sdk\platform-tools\adb.exe`.

## 7. Supabase для разработки

Для полноценной проверки нужен Supabase. **Заведите отдельный проект для
разработки.** Использовать рабочий проект для экспериментов, публикаций и
удаления администраторов опасно: там находятся реальные данные и аккаунты.

### 7.1. Создать проект

1. Войдите на <https://supabase.com> и создайте проект (бесплатного тарифа
   достаточно). Выберите ближайший регион.
2. В настройках проекта (**Project Settings → API**) скопируйте:
   - `Project URL`;
   - `anon public` key.
3. В **Authentication → Providers → Email** отключите
   **Allow new users to sign up**. Самостоятельной регистрации в приложении
   нет: пользователей создаёт владелец или вы вручную в Dashboard.
4. `service_role` key — секрет. Он нужен только Edge Functions; в приложение,
   Git и чат его не добавляйте.

### 7.2. Применить миграции

В проекте две миграции. Их нужно применить по порядку:

1. `supabase/migrations/20261214000000_initial_schema.sql` — таблицы, триггеры,
   RLS и начальные строки `id = 1`;
2. `supabase/migrations/20261215000000_grant_service_role.sql` — права для
   `service_role`, без которых Edge Functions не смогут работать с таблицами.

Способ через CLI (рекомендуется для нового dev-проекта):

```powershell
npx.cmd supabase login
npx.cmd supabase link --project-ref <dev-project-ref>
npx.cmd supabase db push
```

Вместо CLI можно открыть **SQL Editor** и выполнить оба файла целиком, строго
в хронологическом порядке. После этого проверьте в **Table Editor**, что есть
таблицы `profiles`, `admin_password_vault`, `draft_schedule`,
`published_schedule` и в двух последних есть строка с `id = 1`.

> Если миграции когда-то были применены вручную через SQL Editor, а потом
> вы подключили CLI, `db push` может ругаться на историю миграций. В dev-проекте
> это лечится командой `npx.cmd supabase migration repair --status applied
> <timestamp>`. На рабочем проекте такие вещи делайте только с бэкапом.

### 7.3. Создать владельца

Владелец создаётся один раз вручную и дальше администраторов создаёт из
приложения.

1. **Authentication → Users → Add user** (или Create user):
   - email: `<логин>@schedule.local`, например `owner@schedule.local`;
   - пароль не короче 6 символов;
   - включите подтверждение пользователя (Auto Confirm / Confirm user).
2. В **SQL Editor** выполните [owner-setup.sql](../supabase/owner-setup.sql),
   заменив `owner` на свой логин:

```sql
insert into public.profiles (id, username, role)
select id, 'owner', 'owner'
from auth.users
where email = 'owner@schedule.local'
on conflict (id) do update
set username = excluded.username,
    role = excluded.role;
```

Логин в приложении — это не email, а `<логин>`: приложение само
преобразует его в `<логин>@schedule.local`. Допустимы латиница в нижнем
регистре, цифры, `_`, `-` и точки; длина 3–32 символа. Пароль — не короче
6 символов.

Проверить связку можно так:

```sql
select u.email, p.username, p.role
from auth.users u
join public.profiles p on p.id = u.id;
```

### 7.4. Ключ хранилища паролей

Пароли администраторов хранятся в `admin_password_vault` в зашифрованном
виде (AES-GCM). Ключ — 32 случайных байта в base64, он задаётся секретом
Edge Function `PASSWORD_VAULT_KEY`.

Сгенерировать ключ:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\generate-vault-key.ps1
```

Сохраните строку в менеджере паролей и задайте секрет:

```powershell
npx.cmd supabase secrets set PASSWORD_VAULT_KEY="<полученная-строка>" --project-ref <dev-project-ref>
```

Ключ нельзя менять без необходимости: после смены старые пароли
администраторов перестанут расшифровываться, и владельцу придётся сбрасывать
их заново.

### 7.5. Развернуть Edge Functions

```powershell
npx.cmd supabase functions deploy admin --project-ref <dev-project-ref>
npx.cmd supabase functions deploy publish-schedule --project-ref <dev-project-ref>
```

Если CLI требует Docker и падает на этапе сборки функции, добавьте флаг
`--use-api` (развёртывание через API Supabase без локального Docker):

```powershell
npx.cmd supabase functions deploy admin --project-ref <dev-project-ref> --use-api
```

`SUPABASE_URL` и `SUPABASE_SERVICE_ROLE_KEY` Supabase передаёт функциям
автоматически, а `PASSWORD_VAULT_KEY` вы задаёте вручную. Логи функций
смотрите в Dashboard: **Edge Functions → нужная функция → Logs**.

Что делают функции:

- **`admin`** — список администраторов с паролями (`list`), создание
  (`create`), удаление (`delete`), сброс пароля (`reset_password`) и смена
  собственного пароля (`change_password`);
- **`publish-schedule`** — копирует текущий черновик в опубликованное
  расписание, проверяя ревизию и наличие даты начала семестра.

### 7.6. Подключить приложение к проекту

Задайте `SUPABASE_URL` и `SUPABASE_ANON_KEY` dev-проекта (см. раздел 6),
пересоберите и установите приложение. Затем:

1. Зритель сразу увидит пустое расписание: в новом проекте ещё нечего
   публиковать.
2. Нажмите «Войти» и войдите под владельцем.
3. Укажите дату начала семестра, добавьте пару, зачёт/экзамен или практику.
4. Нажмите «Опубликовать». Опубликованная версия сохранится в
   `published_schedule`.
5. На Android 13+ разрешите уведомления, на Android 14+ при необходимости
   разрешите точные будильники в настройках устройства.
6. В разделе «Администраторы» проверьте создание администратора — это
   задействует кнопку, `admin`-функцию и ключ `PASSWORD_VAULT_KEY`.

### 7.7. Локальный Supabase

Для повседневной работы достаточно облачного dev-проекта. Локальный стек
(`npx.cmd supabase start`) требует Docker Desktop, а текущий манифест
приложения запрещает незашифрованный HTTP (`usesCleartextTraffic="false"`),
поэтому для запуска на эмуляторе против `http://10.0.2.2:...` понадобится
отдельная debug-конфигурация сети. Пока это не настроено, используйте
облачный dev-проект.

### 7.8. Безопасность и ограничения

- Бесплатный проект Supabase может приостановиться после 7 дней низкой
  активности; для dev-проекта это ожидаемо.
- `published_schedule` читают `anon` и `authenticated`; черновик — только
  владелец и администраторы через RLS-функцию `is_schedule_editor()`.
- `admin_password_vault` недоступна клиентам: к ней обращаются только Edge
  Functions с `service_role`.
- Не отключайте RLS и не выдавайте клиентские права на `admin_password_vault`.
- Подробности настройки и выпуска — в [SETUP.md](SETUP.md).

## 8. Структура репозитория

```text
A:\deepsession
├── app/                                # единственный Android-модуль
│   ├── build.gradle.kts                # зависимости, BuildConfig, подпись
│   ├── schemas/                        # экспортированная схема Room
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/                    # строки, темы, иконки
│       │   └── java/com/studyschedule/app/
│       │       ├── MainActivity.kt     # единственная Activity
│       │       ├── ScheduleApplication.kt
│       │       ├── core/
│       │       │   ├── AppContainer.kt # ручной DI
│       │       │   └── notify/         # AlarmManager, WorkManager, приёмники
│       │       ├── domain/             # чистые правила, без Android
│       │       │   ├── model/          # PairEntry, ScheduleDocument, ...
│       │       │   ├── ScheduleCalendar.kt
│       │       │   ├── ScheduleMerger.kt
│       │       │   ├── LocalCopyEditor.kt
│       │       │   ├── ScheduleValidator.kt
│       │       │   ├── NotificationModels.kt
│       │       │   └── NotificationPlanner.kt
│       │       ├── data/
│       │       │   ├── remote/         # SupabaseApi, DTO
│       │       │   ├── local/          # Room, EncryptedSharedPreferences
│       │       │   └── repository/     # Auth, Schedule, Settings, Admin
│       │       └── ui/
│       │           ├── schedule/       # экран расписания, ViewModel, формы
│       │           ├── auth/           # вход
│       │           ├── settings/       # настройки и аккаунт
│       │           ├── admin/          # администраторы
│       │           ├── components/     # общие поля форм
│       │           ├── theme/          # Material 3
│       │           ├── StudyScheduleApp.kt
│       │           └── ViewModelFactories.kt
│       └── test/java/.../domain/       # JUnit-тесты домена
├── supabase/
│   ├── migrations/
│   │   ├── 20261214000000_initial_schema.sql
│   │   └── 20261215000000_grant_service_role.sql
│   ├── functions/
│   │   ├── admin/index.ts
│   │   ├── publish-schedule/index.ts
│   │   ├── _shared/edge.ts             # авторизация вызовов функций
│   │   ├── _shared/vault.ts            # AES-GCM для паролей
│   │   └── .env.example
│   ├── config.toml
│   └── owner-setup.sql
├── docs/
│   ├── SETUP.md
│   ├── ARCHITECTURE.md
│   ├── DEVELOPMENT.md                  # этот файл
│   ├── adr/
│   └── agents/
├── scripts/generate-vault-key.ps1
├── gradle/libs.versions.toml           # версии зависимостей
├── gradlew.bat
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── README.md
└── .github/workflows/ci.yml
```

Что генерируется или хранится локально и в Git не попадает:

- `.android-sdk/` — SDK, лежащий внутри рабочего пространства;
- `.gradle/`, `.kotlin/`, `build/`, `app/build/` — кэши и результаты сборки;
- `local.properties` — путь к SDK;
- `keystore/` — ключ подписи и пароли;
- `.secrets/`, `.env`, `supabase/functions/.env`, `supabase/.temp/` — секреты
  и локальное состояние Supabase CLI;
- `*.apk`, `*.aab` — файлы сборки (они публикуются как asset GitHub Release).

Спецификации и задачи ведутся в Markdown по правилам из
[AGENTS.md](../AGENTS.md): `.scratch/<feature-slug>/spec.md` и
`.scratch/<feature-slug>/issues/NN-<slug>.md`. Сейчас эта папка пустая.

## 9. Архитектура

### 9.1. Слои

```text
ui (Compose, ViewModel) ──► data (SupabaseApi, Room, репозитории)
                                │
                                ▼
                       domain (модели и правила)
```

- **`domain`** — чистый Kotlin: модели расписания, календарные правила,
  слияние личной копии, валидация, расчёт уведомлений. Не знает про Android,
  Supabase и Room, поэтому проверяется обычными JUnit-тестами.
- **`data`** — всё общение с внешним миром: HTTP к Supabase (Ktor), хранение
  в Room, зашифрованная сессия, настройки в DataStore. Превращает JSON и DTO в
  доменные модели. Репозитории — единственное место, где читается/пишется
  хранилище.
- **`ui`** — Compose-экраны и ViewModel. Экран ничего не знает о сети и Room:
  он получает состояние и вызывает методы ViewModel. ViewModel вызывает
  репозитории и обновляет единое состояние.
- **`core`** — ручная сборка зависимостей (`AppContainer`) и Android-обвязка
  уведомлений. Это не бизнес-слой.

Правило: бизнес-правило (чётность недель, слияние правок, время
уведомлений) не должно жить в Compose или в ViewModel. Ему место в `domain`,
где его можно проверить тестом.

### 9.2. Запуск и внедрение зависимостей

```text
Android запускает ScheduleApplication
  └── создаёт AppContainer (SupabaseApi, Room, репозитории, ReminderManager)
        │
MainActivity
  └── берёт container у Application
        └── setContent { StudyScheduleTheme { StudyScheduleApp(container) } }
              └── NavHost и экраны
                    └── ViewModelProvider.Factory получает зависимости из container
```

- `MainActivity` — единственная Activity.
- `StudyScheduleApp` — Compose-навигация: маршруты `schedule`, `login`,
  `settings`, `admins`.
- `ViewModelFactories.kt` собирает ViewModel вручную из `AppContainer`.
  Hilt в проекте нет намеренно.

Если ViewModel или репозиторию нужна новая зависимость, её создают в
`AppContainer` и передают в фабрику или конструктор. Не создавайте
`SupabaseApi` или `AppDatabase` прямо внутри экрана.

В `ScheduleApplication.onCreate` также создаётся канал уведомлений, один раз
пересчитываются напоминания и ставятся периодические задачи WorkManager:
пересчёт будильников (12 часов) и синхронизация опубликованного расписания
(6 часов, только при подключённой сети, плюс запуск при старте приложения).

### 9.3. Состояние экрана расписания

`ScheduleViewModel` хранит одно состояние `ScheduleUiState` и отдаёт его в
Compose как `StateFlow`. В нём:

- `viewerDocument` — опубликованное расписание + личная копия;
- `publishedDocument` — последняя опубликованная версия;
- `draftDocument` — черновик редактора;
- `overlay` — локальные правки;
- `session`, `isEditor`, `isOwner`;
- флаги загрузки/сохранения/публикации и сообщения.

`displayDocument` выбирает, что показать:

- зрителю — `viewerDocument`;
- владельцу/администратору — черновик, либо опубликованную версию, если
  включён просмотр опубликованного.

От этого зависят `canEdit`, `hasUnpublishedChanges` и `hasLocalChanges`.
Изменения сериализуются `Mutex`, чтобы быстрые нажатия не перетирали друг
друга. При сохранении черновика передаётся ожидаемая ревизия; если на сервере
уже другая ревизия, приходит конфликт, и черновик перезагружается.

### 9.4. Два режима работы

**Зритель (без входа):**

```text
Supabase published_schedule (anon key)
  │  Ktor GET /rest/v1/published_schedule
  ▼
ScheduleRepository.syncPublished()
  ├── SupabaseApi → JSON
  └── Room: cached_schedule
        │
        ├── effectiveSchedule = ScheduleMerger.merge(cached, overlay)
        │        ▲
        │        └── Room: local_overlay (личные правки этого устройства)
        ▼
ScheduleViewModel → ScheduleScreen
```

- Правки зрителя складываются в `local_overlay` (изменённые, добавленные и
  удалённые записи) и на сервер не отправляются.
- Слияние всегда идёт от свежего опубликованного расписания: скрыть
  удалённое, заменить изменённое, добавить локальное.
- Если владелец удалил запись, локальная правка к ней перестаёт применяться.
- Уведомления зрителя считаются по эффективному расписанию (с его копией).

**Владелец/администратор (после входа):**

```text
AuthRepository.signIn()
  └── POST /auth/v1/token (логин → <логин>@schedule.local)
        └── GET /rest/v1/profiles → роль
              └── сессия в EncryptedSharedPreferences

редактирование:
  ScheduleRepository.saveDraft(document, expectedRevision)
    └── PATCH /rest/v1/draft_schedule?id=eq.1&revision=eq.<expectedRevision>
          └── revision увеличивается на 1; при несовпадении — конфликт

публикация:
  SupabaseApi.publish(expectedRevision)
    └── Edge Function publish-schedule (проверяет ревизию и semesterStart)
          └── published_schedule обновляется
                └── локальный кэш published
```

- Черновик и опубликованная версия — разные строки, поэтому редактор может
  спокойно готовить следующие изменения.
- Уведомления владельца и администратора строятся по опубликованной версии,
  а не по черновику.
- При смене пользователя ViewModel перезагружает черновик и сбрасывает
  выбранный режим просмотра.

### 9.5. Доменные правила

Модели лежат в `domain/model/ScheduleModels.kt`:

- `ScheduleDocument` — `semesterStart`, необязательный `semesterEnd`, списки
  `pairs`, `assessments`, `practices`;
- `PairEntry` — дисциплина, вид занятия, день недели (1 — понедельник,
  7 — воскресенье), время начала и окончания, кабинет, преподаватель,
  чётность (`ALL` / `ODD` / `EVEN`), переключатель уведомления;
- `AssessmentEntry` — зачёт/экзамен, дата, время, кабинет, преподаватель;
- `PracticeEntry` — практика с датами начала/окончания и местом.

Время хранится строками `HH:mm`, даты — `yyyy-MM-dd`, чтобы JSON был
предсказуемым. Всё время трактуется в `Europe/Moscow`.

Календарные правила (`ScheduleCalendar`):

- неделя начинается в понедельник;
- первая неделя семестра — неделя, содержащая дату начала семестра, она
  нечётная;
- пара активна, если дата в границах семестра, совпадает день недели и
  чётность подходит;
- отмен и переносов на конкретные даты нет.

Личная копия (`LocalOverlay`, `LocalCopyEditor`, `ScheduleMerger`):

- `modified*` — изменённые существующие записи;
- `added*` — добавленные локально;
- `deleted*Ids` — скрытые записи;
- порядок слияния: скрыть удалённые → заменить изменённые → добавить
  локальные.

Валидация полей — в `ScheduleValidator`: пустые обязательные поля, формат
времени и даты, конец позже начала, границы семестра.

### 9.6. Локальное хранилище

- **Room** (`AppDatabase`, `ScheduleDao`):
  - `cached_schedule` — JSON последнего опубликованного расписания, ревизия,
    дата публикации;
  - `local_overlay` — JSON личной копии;
  - схема экспортируется в `app/schemas/`.
- **DataStore** (`SettingsRepository`): настройки уведомлений — включены ли
  они, за сколько минут предупреждать о паре, за сколько часов — о
  зачёте/экзамене, за сколько дней — о практике и во сколько.
- **EncryptedSharedPreferences** (`AuthSessionStore`): токены и роль
  редактора. Master key хранится в Android Keystore, значения шифруются AES.
- `android:allowBackup="false"` — локальные данные не копируются через
  резервное копирование ОС.

### 9.7. Уведомления

Всё локально, сервер push не отправляет.

- `NotificationPlanner` — чистый расчёт триггеров на 30 дней вперёд
  (максимум 60): пары с учётом чётности, зачёты/экзамены, практика.
  Для пары создаются два напоминания: за N минут до начала и в момент
  окончания.
- Значения по умолчанию: пара — за 15 минут; зачёт/экзамен — за 3 часа;
  практика — за 2 дня в 00:00 МСК. Их можно менять в настройках. Значения
  по умолчанию продублированы в `NotificationModels` и `SettingsRepository` —
  при изменении правьте оба места.
- `NotificationScheduler` отменяет старые будильники и ставит новые через
  `AlarmManager`: точные, если есть разрешение, иначе неточные с возможной
  задержкой.
- `AlarmReceiver` показывает уведомление; `BootReceiver` пересчитывает
  будильники после перезагрузки; `ReminderManager` выбирает источник
  расписания (эффективное для зрителя, опубликованное для редактора).
- `RescheduleNotificationsWorker` (каждые 12 часов) и `SyncPublishedWorker`
  (каждые 6 часов с сетью) поддерживают актуальность.

Ограничения Android:

- на Android 13+ нужно разрешение `POST_NOTIFICATIONS`;
- на Android 14+ — доступ к точным будильникам (`SCHEDULE_EXACT_ALARM`);
- если приложение принудительно остановлено, система может не доставить
  будильник;
- энергосбережение может задерживать неточные будильники.

### 9.8. Серверная часть (Supabase)

Таблицы:

| Таблица | Назначение |
| --- | --- |
| `profiles` | `id` пользователя Auth, логин `username`, роль `owner`/`admin` |
| `admin_password_vault` | зашифрованный AES-GCM пароль администратора |
| `draft_schedule` | одна строка `id = 1`: JSON-документ и `revision` |
| `published_schedule` | одна строка `id = 1`: JSON-документ, `revision`, `published_at` |

Доступ:

- `published_schedule` читают `anon` и `authenticated`;
- `draft_schedule` читают и меняют только владелец/администратор (через
  `is_schedule_editor()`);
- `profiles` — только своя строка для `authenticated`;
- `admin_password_vault` клиентам недоступна; к ней обращаются только Edge
  Functions с `service_role`.

Аккаунты:

- логин — не email; в Supabase Auth он детерминированно превращается в
  `<username>@schedule.local`. То же правило проверяется в клиенте и в
  `admin`-функции — при изменении регулярного выражения правьте оба места;
- самостоятельная регистрация отключена;
- владелец создаётся один раз вручную, администраторов создаёт он из
  приложения.

Пароли администраторов:

- хранятся в `admin_password_vault` как AES-GCM-шифртекст, потому что владелец
  должен видеть постоянный список;
- ключ — секрет `PASSWORD_VAULT_KEY`;
- расшифровка доступна только действию `list`, которое проверяет роль
  владельца;
- потеря ключа означает необходимость сброса паролей.

Публикация:

- идёт только через Edge Function `publish-schedule`, а не прямым PATCH из
  приложения;
- проверяет, что ревизия черновика совпадает с ожидаемой;
- не публикует документ без `semesterStart`;
- копирует документ в `published_schedule` целиком.

### 9.9. Ключевые ограничения MVP

- Одно общее расписание на приложение, без нескольких групп.
- Нет отмен и переносов на конкретные даты.
- Уведомления локальные, без push и серверной доставки.
- Нет Google Play: APK ставится вручную. Приложение проверяет стабильные GitHub
  Releases и открывает страницу нового релиза в браузере.
- `anon`-ключ находится в APK; настоящая защита — RLS и Edge Functions.

## 10. Как менять проект

Общий порядок:

1. Прочитайте [GLOSSARY.md](../GLOSSARY.md) и ADR по теме.
2. Найдите место в коде: начните с модели или экрана, затем идите к
   ViewModel/репозиторию.
3. Если меняется правило — сначала добавьте/обновите тест в `domain`.
4. Меняйте сервер только если затронуты таблицы, RLS или функции.
5. Соберите и запустите, проверьте сценарий руками.
6. Прогоните тесты и lint (раздел 11).

### 10.1. Типичные задачи

| Что нужно | Куда идти |
| --- | --- |
| Текст, вёрстка, новый экран | `ui/`, `StudyScheduleApp.kt`, `ViewModelFactories.kt` |
| Поле в паре/зачёте/практике | `domain/model/ScheduleModels.kt`, формы в `ui/schedule/EntryDialogs.kt`, отображение в `ScheduleScreen.kt` |
| Правило чётности, недели, семестра | `domain/ScheduleCalendar.kt` + тесты `ScheduleCalendarTest` |
| Личная копия и слияние | `domain/LocalCopyEditor.kt`, `ScheduleMerger.kt`, `ui/schedule/ScheduleViewModel.kt` |
| Валидация формы | `domain/ScheduleValidator.kt`, формы `EntryDialogs.kt` |
| Время и текст уведомлений | `domain/NotificationPlanner.kt`, `NotificationModels.kt`, `SettingsRepository.kt` + тесты |
| HTTP-запросы, Auth, Edge Functions | `data/remote/SupabaseApi.kt`, `data/repository/AuthRepository.kt`, `AdminRepository.kt` |
| Доступ к данным расписания | `data/repository/ScheduleRepository.kt`, `data/local/ScheduleDao.kt` |
| Схема БД, RLS, права | новая миграция в `supabase/migrations/` |
| Логика публикации | `supabase/functions/publish-schedule/index.ts` |
| Администраторы и пароли | `supabase/functions/admin/index.ts`, `AuthRepository`, `AdminRepository` |
| Настройки, сессия | `SettingsRepository`, `AuthSessionStore` |
| Порядок запуска, WorkManager | `ScheduleApplication.kt`, `core/notify/` |
| Зависимости и версии | `gradle/libs.versions.toml`, `app/build.gradle.kts` |

### 10.2. Пример: добавить поле в пару

Допустим, хотим поле «Примечание» у пары. Это хороший пример сквозного
изменения, которое почти не затрагивает сервер.

1. В `PairEntry` добавьте поле **с значением по умолчанию**, чтобы старые
   JSON-документы продолжали читаться:

   ```kotlin
   val note: String = "",
   ```

2. В `newPairForm()` в `EntryDialogs.kt` заполните значение по умолчанию
   (`note = ""`). Если поле участвует в редактировании, допишите его в
   состояние формы и в сохранение.
3. В форме пары добавьте текстовое поле (можно по образцу `room`/`teacher`).
4. Если поле нужно показывать в списке — обновите `ScheduleScreen.kt`.
5. Если оно обязательное — добавьте проверку в `ScheduleValidator.validatePair`.
6. Если поле влияет на расписание (например, время), обновите
   `ScheduleCalendar`/`NotificationPlanner` и тесты в
   `app/src/test/java/com/studyschedule/app/domain/`.

Миграция SQL **не нужна**: документ целиком хранится в `jsonb`, а `Room`
также держит JSON-строку. Edge Function публикации проверяет только
`semesterStart`; она не отклоняет новые поля. Но не удаляйте и не
переименовывайте существующие поля без значения по умолчанию и без плана
миграции данных: старые записи перестанут декодироваться.

### 10.3. Новый экран

1. Создайте пакет в `ui/` с Compose-экраном и ViewModel по образцу
   `ui/settings/`.
2. Зависимости добавьте в `AppContainer` (если нужны новые).
3. Фабрику ViewModel добавьте в `ViewModelFactories.kt`.
4. Маршрут — в `StudyScheduleApp.kt`: константа и `composable(...)`.
5. Состояние экрана держите в `StateFlow`; работу выполняйте в
   `viewModelScope`; ошибки показывайте в состоянии, а не только логируйте.

### 10.4. Серверные изменения

- **Новая таблица/колонка/политика.** Создайте новую миграцию с более новым
  timestamp в имени; не редактируйте уже применённые миграции. Добавьте RLS и
  `grant` для нужных ролей. Если таблицей пользуется Edge Function, выдайте
  права `service_role`. Примените миграцию на dev-проекте через
  `npx.cmd supabase db push`.
- **Изменение Edge Function.** Правьте `supabase/functions/...`, проверяйте
  через Deno (раздел 11), разворачивайте
  `npx.cmd supabase functions deploy <имя> --project-ref <ref>` и смотрите
  логи в Dashboard. Помните, что клиент и сервер должны одинаково проверять
  логин и права.
- **Локальная схема Room.** Если меняется структура таблиц (а не JSON внутри
  документа), увеличьте `version` в `AppDatabase`, добавьте `Migration` и
  экспортируйте новую схему в `app/schemas/`. Без миграции приложение упадёт
  на существующей базе.

### 10.5. Изменение настроек по умолчанию

Например, чтобы пара предупреждала за 30 минут вместо 15:

- `NotificationModels.kt` — `NotificationSettings.pairLeadMinutes = 30`;
- `SettingsRepository.kt` — значение по умолчанию для
  `KEY_PAIR_LEAD_MINUTES` (`30`).

Пользователь, который уже менял настройки на устройстве, сохранит своё
значение; новое значение по умолчанию применится к новым установкам/сбросу
данных.

## 11. Тесты и проверки

### Android

```powershell
$env:JAVA_HOME = "<путь к JDK 21>"

.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

Тестами покрыты правила чётности и недель, слияние личной копии, расчёт
уведомлений и операции локальной копии. Это обычные JUnit-тесты в
`app/src/test/java/com/studyschedule/app/domain/`; Android-эмулятор для них
не нужен. Инструментальных тестов (`androidTest`) в проекте сейчас нет.

### Edge Functions

```powershell
deno check supabase/functions/admin/index.ts supabase/functions/publish-schedule/index.ts
deno lint supabase/functions
deno test --allow-env supabase/functions/_shared/vault_test.ts
deno fmt --check supabase/functions
```

Для этих команд нужен установленный Deno 2.x. В CI используются те же
команды.

### CI

`.github/workflows/ci.yml` запускается на push в `main` и на pull request:

- Android: JDK 21, Platform 36, Build-Tools 36.0.0, затем
  `testDebugUnitTest` и `lintDebug`;
- Edge Functions: Deno 2.x, `deno check`, `deno lint`, тест vault и
  `deno fmt --check`.

CI **не собирает APK и не разворачивает функции**. Сборку APK и релиз
выполняйте локально.

### Ручная проверка перед коммитом

Минимальный набор:

1. Зритель без входа видит опубликованное расписание.
2. Личная копия: добавление, изменение и удаление записи сохраняются после
   перезапуска приложения.
3. Владелец входит, редактирует черновик, публикует; зритель после
   синхронизации видит изменения.
4. Конфликт ревизий: два редактора одновременно меняют черновик — второй
   получает сообщение о конфликте и перезагружает черновик.
5. Уведомление о паре/зачёте/практике приходит или корректно планируется.
6. Выход из аккаунта возвращает зрительский режим.

## 12. Git и релиз

### Ежедневная работа

```powershell
git status
git pull
git switch -c feature/<короткое-имя>
# ... правки ...
git add <файлы>
git commit -m "Краткое описание изменения"
git push -u origin feature/<короткое-имя>
```

Коммитьте исходники, миграции, тесты и документацию. Не коммитьте APK,
`local.properties`, `keystore/`, `.env`, `.secrets/` — они уже в
`.gitignore`. Если сомневаетесь, проверьте `git status` перед `git add`.

Спецификации и задачи можно вести в `.scratch/<feature-slug>/` по правилам
из [AGENTS.md](../AGENTS.md) и
[docs/agents/issue-tracker.md](agents/issue-tracker.md).

### Release APK

1. Поднимите `versionCode` (целое, только вверх) и `versionName` в
   `app/build.gradle.kts`.
2. Соберите:

   ```powershell
   .\gradlew.bat :app:assembleRelease
   ```

   Подпись берётся из `keystore/keystore.properties` и `keystore/release.jks`.
   Если файла свойств нет, получится неподписанный APK.
3. Создайте GitHub Release и прикрепите
   `app/build/outputs/apk/release/app-release.apk` как asset.

Ключ подписи и пароли храните отдельно от репозитория и от APK. Если ключ
потерян, обновить установленное приложение поверх старого без удаления
данных не получится. Подробнее — в [SETUP.md](SETUP.md) и
[keystore/README.md](../keystore/README.md).

## 13. Отладка и частые проблемы

| Симптом | Причина | Что сделать |
| --- | --- | --- |
| `SDK location not found` | нет `local.properties` или неверный путь | открыть проект в Android Studio и указать SDK; проверить `sdk.dir`; установить Platform 36 |
| Ошибка компиляции про версию class file / JDK (`What went wrong: 25.0.4.1` и подобное) | Gradle запущен на несовместимом JDK 24/25 | установить JDK 21 и выбрать его в Gradle JDK; задать `JAVA_HOME` на JDK 17/21 |
| `npx.ps1 ... выполнение сценариев отключено` | политика PowerShell | использовать `npx.cmd` или `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` |
| Приложение пишет «Supabase не настроен» | `BuildConfig` собрана с пустыми URL/ключом | задать `SUPABASE_URL`/`SUPABASE_ANON_KEY`, пересобрать и переустановить APK |
| Вход: `Invalid login credentials` | неверный логин/пароль или пользователь не подтверждён | проверить email `<логин>@schedule.local`, пароль, Auto Confirm; проверить строку в `profiles` |
| Вход: «нет роли администратора» | у пользователя нет строки `profiles` или роль не owner/admin | выполнить `owner-setup.sql`/назначить роль; проверить SQL-запрос из раздела 7.3 |
| Зритель видит пустое расписание | в `published_schedule` ещё нечего показывать | войти владельцем, добавить записи и опубликовать; проверить строку в Table Editor |
| Публикация падает с 404/500 | функция не развёрнута или нет прав `service_role` | развернуть функции; убедиться, что применена вторая миграция; смотреть Logs |
| Публикация: «Черновик уже изменился» | ревизия на сервере новее локальной | перезагрузить черновик; не редактировать в двух окнах одновременно |
| Владелец не может создать администратора | не задан `PASSWORD_VAULT_KEY`, функция не развёрнута | задать секрет, развернуть `admin`, проверить логи |
| Release APK не подписан | нет `keystore/keystore.properties` | восстановить файлы ключа; без них ставить только debug |
| Уведомления не приходят | нет разрешения, точные будильники запрещены, приложение принудительно остановлено | выдать разрешения в настройках Android; проверить на реальном устройстве; перезапустить приложение |
| `supabase db push` конфликтует с историей | миграции применялись вручную в SQL Editor | в dev-проекте `npx.cmd supabase migration repair --status applied <timestamp>` |
| Локальный Supabase не отвечает по HTTP | манифест запрещает cleartext | использовать облачный dev-проект или отдельную debug-настройку сети |
| Сборка прошла, но изменений нет в приложении | установлен старый APK | `.\gradlew.bat :app:installDebug` или Run из Android Studio |

Полезные приёмы:

- **Logcat в Android Studio** покажет исключения и сообщения Android; фильтр
  по процессу `com.studyschedule.app`.
- **Supabase Dashboard → Table Editor** — быстрый способ посмотреть
  `published_schedule`, `draft_schedule`, `profiles` без SQL.
- **Edge Functions → Logs** — ошибки серверной логики, включая отсутствие
  секрета или неверную роль.
- Локальные данные приложения очищаются через «Настройки Android → Apps →
  Расписание → Storage → Clear storage» или переустановкой; личная копия после
  этого пропадает.
- При проблеме с Gradle приложите полный вывод команды из раздела 6, а не
  только последнюю строку.

## 14. Что читать дальше

- [SETUP.md](SETUP.md) — настройка Supabase и выпуск APK с нуля.
- [LIVE_CHANGES.md](LIVE_CHANGES.md) — Live Edit, Apply Changes, Compose
  Preview и внешние правки.
- [ARCHITECTURE.md](ARCHITECTURE.md) — краткая карта слоёв и решений.
- [GLOSSARY.md](../GLOSSARY.md) — точные термины: «пара», «личная копия»,
  «зритель» и т. д.
- [docs/adr/](adr/) — почему выбраны Supabase, локальные уведомления,
  зашифрованное хранилище паролей.
- [docs/agents/issue-tracker.md](agents/issue-tracker.md) — как вести
  спецификации и задачи.
- `.github/workflows/ci.yml` — что именно проверяет CI.
