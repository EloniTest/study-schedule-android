-- Supabase Edge Functions use the service_role client for account management,
-- publishing and reading the password vault. The service role bypasses RLS,
-- but it still needs explicit table privileges on a new project.

grant usage on schema public to service_role;
grant all privileges on table public.profiles to service_role;
grant all privileges on table public.admin_password_vault to service_role;
grant all privileges on table public.draft_schedule to service_role;
grant all privileges on table public.published_schedule to service_role;
