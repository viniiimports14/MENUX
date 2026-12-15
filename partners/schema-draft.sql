-- MENUX Partners: draft migration, not applied to production.
create table public.menux_partners (
 user_id uuid primary key references auth.users(id),
 full_name text not null check(length(full_name) between 2 and 120),
 whatsapp text not null check(whatsapp ~ '^[0-9]{11}$'),
 instagram text not null,
 pix_key text not null,
 referral_code text not null unique default upper(replace(gen_random_uuid()::text,'-','')),
 status text not null default 'pending' check(status in ('pending','active','suspended')),
 commission_percent numeric(5,2) not null default 0 check(commission_percent between 0 and 100),
 terms_version text not null check(terms_version='1.0'),
 created_at timestamptz not null default now()
);
create table public.menux_partner_referrals (
 restaurant_id uuid primary key references public.restaurants(id),
 partner_id uuid not null references public.menux_partners(user_id),
 created_at timestamptz not null default now()
);
create table public.menux_partner_commissions (
 payment_id uuid primary key references public.menux_subscription_payments(id),
 partner_id uuid not null references public.menux_partners(user_id),
 restaurant_id uuid not null references public.restaurants(id),
 received_amount numeric not null check(received_amount>0),
 rate numeric(5,2) not null check(rate between 0 and 100),
 commission_amount numeric not null check(commission_amount>=0),
 created_at timestamptz not null default now(),
 settled_at timestamptz
);
alter table public.menux_partners enable row level security;
alter table public.menux_partner_referrals enable row level security;
alter table public.menux_partner_commissions enable row level security;
revoke all on public.menux_partners,public.menux_partner_referrals,public.menux_partner_commissions from anon,authenticated;
grant select on public.menux_partners,public.menux_partner_referrals,public.menux_partner_commissions to authenticated;
grant insert(user_id,full_name,whatsapp,instagram,pix_key,terms_version) on public.menux_partners to authenticated;
grant update(full_name,whatsapp,instagram,pix_key,status,commission_percent) on public.menux_partners to authenticated;
create policy partner_read on public.menux_partners for select to authenticated using(user_id=auth.uid() or public.is_platform_admin());
create policy partner_register on public.menux_partners for insert to authenticated with check(user_id=auth.uid() and status='pending' and commission_percent=0 and not public.is_platform_admin() and not exists(select 1 from public.restaurant_members where user_id=auth.uid()));
create policy partner_admin_update on public.menux_partners for update to authenticated using(public.is_platform_admin()) with check(public.is_platform_admin());
create policy referral_read on public.menux_partner_referrals for select to authenticated using(partner_id=auth.uid() or public.is_platform_admin());
create policy commission_read on public.menux_partner_commissions for select to authenticated using(partner_id=auth.uid() or public.is_platform_admin());
-- Payment and attribution integration must be reviewed against actual confirmation RPCs,
-- including reversals and existing triggers, before any production deployment.
