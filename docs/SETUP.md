# Настройка и запуск

Ниже — путь от пустого Supabase-проекта до установленного APK. Все команды
приведены для Windows/PowerShell, потому что проект собирается на этой машине.

## 1. Supabase-проект

1. Зарегистрируйтесь на <https://supabase.com> и создайте проект.
2. В настройках проекта откройте **Authentication → Providers → Email** и
   отключите самостоятельную регистрацию пользователей
   (**Allow new users to sign up** = off).
3. Запомните:

   - `Project URL` — из **Project Settings → API**;
   - `anon public` — из **Project Settings → API**;
   - `Project Reference` — из адреса проекта.

`service_role` — секретный ключ. Его нельзя добавлять в APK, репозиторий или
передавать в чат.

## 2. Применить схему

Файл миграции:

`supabase/migrations/20261214000000_initial_schema.sql`.

Можно вставить его в **SQL Editor** Supabase и выполнить целиком. Альтернатива
для CLI:

```powershell
npx supabase login
npx supabase link --project-ref <project-ref>
npx supabase db push
```

Миграция создаёт:

- `profiles` — логин и роль (`owner` / `admin`);
- `admin_password_vault` — зашифрованные пароли администраторов;
- `draft_schedule` — общий черновик;
- `published_schedule` — опубликованное расписание.

RLS разрешает зрителям читать только `published_schedule`, а черновик —
только владельцу и администраторам.

## 3. Создать владельца

В **Authentication → Users** создайте пользователя:

- email: `<логин>@schedule.local`, например `owner@schedule.local`;
- пароль: не короче 6 символов;
- подтвердите пользователя (Confirm user / Auto Confirm).

Имя `<логин>` должно состоять из латиницы, цифр, `_`, `-` и точек, длина 3–32.
Придуманный логин и пароль владелец потом вводит в приложении.

После создания пользователя выполните в **SQL Editor**:

```sql
insert into public.profiles (id, username, role)
select id, 'owner', 'owner'
from auth.users
where email = 'owner@schedule.local'
on conflict (id) do update
set username = excluded.username,
    role = excluded.role;
```

Замените `owner` на свой логин. Владельца создают один раз; через приложение
он только создаёт администраторов.

## 4. Ключ хранилища паролей

Пароли администраторов шифруются AES-GCM. Ключ — 32 случайных байта в base64.
Сгенерировать его можно скриптом:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\generate-vault-key.ps1
```

Если PowerShell запрещает запуск скриптов, эта команда обходит политику только
для данного запуска. Альтернатива без скрипта:

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes)
```

Полученную строку сохраните в менеджере паролей и задайте как секрет функции:

```powershell
npx supabase secrets set PASSWORD_VAULT_KEY="<полученная-строка>" --project-ref <project-ref>
```

Если ключ потерять, старые пароли администраторов перестанут
расшифровываться; владелец сможет сбросить их заново. Менять ключ без
необходимости нельзя.

## 5. Развернуть Edge Functions

```powershell
npx supabase functions deploy admin --project-ref <project-ref>
npx supabase functions deploy publish-schedule --project-ref <project-ref>
```

Функция `admin`:

- `list` — владелец получает администраторов и их пароли;
- `create` — владелец создаёт администратора;
- `delete` — владелец удаляет администратора;
- `reset_password` — владелец задаёт новый пароль;
- `change_password` — владелец или администратор меняет свой пароль.

Функция `publish-schedule` копирует текущий черновик в опубликованное
расписание, проверяя ревизию, чтобы не затереть чужие правки.

## 6. Собрать APK

Нужен JDK 17/21; JDK 24/25 не подходит. Укажите путь к установленному JDK
(как проверить и исправить — в [LIVE_CHANGES.md](LIVE_CHANGES.md)):

```powershell
$env:JAVA_HOME = "<путь к JDK 21>"
$env:SUPABASE_URL = "https://<project-ref>.supabase.co"
$env:SUPABASE_ANON_KEY = "<anon public key>"
.\gradlew.bat :app:assembleDebug
```

Готовый файл:

`app/build/outputs/apk/debug/app-debug.apk`.

`SUPABASE_URL` и `SUPABASE_ANON_KEY` можно также положить в
`gradle.properties` как `supabase.url` и `supabase.anonKey`, но не коммитьте
в репозиторий значения для конкретного проекта, если не хотите их раскрывать.
`anon`-ключ всё равно попадает в APK, поэтому секретом не является.

## 7. Первый запуск

1. Установите APK на Android 8.0+.
2. При первом запуске Android попросит разрешение на уведомления.
3. Зритель сразу видит опубликованное расписание (пока оно пустое).
4. Нажмите «Войти» и войдите под владельцем.
5. Укажите дату начала семестра, добавьте пары/зачёты/практику и нажмите
   «Опубликовать».
6. Для уведомлений откройте «Настройки» и при необходимости разрешите точные
   будильники.
7. В разделе «Администраторы» владелец создаёт и удаляет администраторов,
   сбрасывает пароли и видит постоянный список паролей.

## 8. GitHub Releases

Когда репозиторий создан:

1. Поднимите `versionCode` и `versionName` в `app/build.gradle.kts`.
2. Соберите подписанный release APK:

   ```powershell
   .\gradlew.bat :app:assembleRelease
   ```

   Подпись берётся из `keystore/keystore.properties` и `keystore/release.jks`.
   Эти файлы исключены из Git. Если `keystore/keystore.properties` нет,
   `assembleRelease` соберёт неподписанный APK.

   Готовый файл:

   `app/build/outputs/apk/release/app-release.apk`.

3. Создайте GitHub Release и прикрепите APK как asset.

Подпись release-сборки и ключ подписи нужно хранить отдельно от APK (не в
репозитории). Если ключ потерян, обновить установленное приложение поверх
старого без удаления данных не получится.

## Проверка

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Если сборка не находит Android SDK, проверьте `local.properties`:

```properties
sdk.dir=C:/path/to/Android/Sdk
```

Не коммитьте `local.properties` и не присылайте `service_role` в чат.
