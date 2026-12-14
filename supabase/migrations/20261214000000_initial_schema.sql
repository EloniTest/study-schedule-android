-- Базовые таблицы приложения «Расписание».
-- Один общий экземпляр расписания: строки draft_schedule и published_schedule
-- всегда имеют id = 1.

create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    username text not null unique,
    role text not null check (role in ('owner', 'admin')),
    created_at timestamptz not null default now()
);

create table if not exists public.admin_password_vault (
    user_id uuid primary key references auth.users (id) on delete cascade,
    ciphertext text not null,
    updated_at timestamptz not null default now()
);

create table if not exists public.draft_schedule (
    id integer primary key check (id = 1),
    document jsonb not null default
        '{"semesterStart":"","semesterEnd":null,"pairs":[],"assessments":[],"practices":[]}'::jsonb,
    revision integer not null default 0,
    updated_at timestamptz not null default now()
);

create table if not exists public.published_schedule (
    id integer primary key check (id = 1),
    document jsonb not null default
        '{"semesterStart":"","semesterEnd":null,"pairs":[],"assessments":[],"practices":[]}'::jsonb,
    revision integer not null default 0,
    published_at timestamptz
);

insert into public.draft_schedule (id) values (1)
on conflict (id) do nothing;

insert into public.published_schedule (id) values (1)
on conflict (id) do nothing;

create or replace function public.touch_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists draft_schedule_touch_updated_at on public.draft_schedule;
create trigger draft_schedule_touch_updated_at
before update on public.draft_schedule
for each row execute function public.touch_updated_at();

drop trigger if exists admin_password_vault_touch_updated_at on public.admin_password_vault;
create trigger admin_password_vault_touch_updated_at
before update on public.admin_password_vault
for each row execute function public.touch_updated_at();

create or replace function public.is_schedule_editor()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.profiles
        where id = auth.uid()
          and role in ('owner', 'admin')
    );
$$;

alter table public.profiles enable row level security;
alter table public.admin_password_vault enable row level security;
alter table public.draft_schedule enable row level security;
alter table public.published_schedule enable row level security;

drop policy if exists "profile self read" on public.profiles;
create policy "profile self read"
on public.profiles
for select
to authenticated
using (id = auth.uid());

drop policy if exists "draft read editor" on public.draft_schedule;
create policy "draft read editor"
on public.draft_schedule
for select
to authenticated
using (public.is_schedule_editor());

drop policy if exists "draft update editor" on public.draft_schedule;
create policy "draft update editor"
on public.draft_schedule
for update
to authenticated
using (public.is_schedule_editor())
with check (public.is_schedule_editor());

drop policy if exists "published read public" on public.published_schedule;
create policy "published read public"
on public.published_schedule
for select
to anon, authenticated
using (true);

grant usage on schema public to anon, authenticated;
grant select on public.published_schedule to anon, authenticated;
grant select on public.profiles to authenticated;
grant select, update on public.draft_schedule to authenticated;
grant execute on function public.is_schedule_editor() to authenticated;

revoke all on public.admin_password_vault from anon, authenticated;
revoke all on public.profiles from anon;

-- Владелец создаётся один раз через Supabase Dashboard или вручную.
-- После создания auth-пользователя выполните:
--
-- insert into public.profiles (id, username, role)
-- select id, '<username>', 'owner'
-- from auth.users
-- where email = '<username>@schedule.local';
