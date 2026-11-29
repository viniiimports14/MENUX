-- MENUX Custos e Precificação: armazenamento isolado e opcional.
begin;
create table if not exists public.menux_cost_profiles (
 restaurant_id uuid primary key references public.restaurants(id) on delete cascade,
 config jsonb not null default '{}'::jsonb check(jsonb_typeof(config)='object'),
 updated_at timestamptz not null default now()
);
alter table public.menux_cost_profiles enable row level security;
revoke all on public.menux_cost_profiles from public,anon,authenticated;
grant select,insert,update on public.menux_cost_profiles to authenticated;
drop policy if exists menux_cost_read on public.menux_cost_profiles;
create policy menux_cost_read on public.menux_cost_profiles for select to authenticated using((public.is_platform_admin() OR public.can_manage_restaurant(restaurant_id)));
drop policy if exists menux_cost_insert on public.menux_cost_profiles;
create policy menux_cost_insert on public.menux_cost_profiles for insert to authenticated with check((public.is_platform_admin() OR public.can_manage_restaurant(restaurant_id)));
drop policy if exists menux_cost_update on public.menux_cost_profiles;
create policy menux_cost_update on public.menux_cost_profiles for update to authenticated using((public.is_platform_admin() OR public.can_manage_restaurant(restaurant_id))) with check((public.is_platform_admin() OR public.can_manage_restaurant(restaurant_id)));
commit;
