-- Замените owner на свой логин.
-- Пользователь Auth должен быть создан в Supabase Dashboard с email
-- owner@schedule.local (или другим логином с тем же правилом).
insert into public.profiles (id, username, role)
select id, 'owner', 'owner'
from auth.users
where email = 'owner@schedule.local'
on conflict (id) do update
set username = excluded.username,
    role = excluded.role;

