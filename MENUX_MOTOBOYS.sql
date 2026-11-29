begin;
create table if not exists public.menux_couriers (
 id uuid primary key default gen_random_uuid(),
 restaurant_id uuid not null references public.restaurants(id) on delete cascade,
 name text not null check (char_length(btrim(name)) between 2 and 120),
 phone text not null check (phone ~ '^55[0-9]{11}$'),
 created_at timestamptz not null default now(),
 unique(restaurant_id,phone)
);
alter table public.menux_couriers enable row level security;
revoke all on public.menux_couriers from public,anon,authenticated;
grant select,insert,update,delete on public.menux_couriers to authenticated;
drop policy if exists menux_couriers_manage on public.menux_couriers;
create policy menux_couriers_manage on public.menux_couriers for all to authenticated
using(public.is_platform_admin() or public.can_manage_restaurant(restaurant_id))
with check(public.is_platform_admin() or public.can_manage_restaurant(restaurant_id));
commit;