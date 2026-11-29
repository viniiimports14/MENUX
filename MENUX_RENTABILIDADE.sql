-- MENUX: rentabilidade historica, privada e opcional.
-- Execute integralmente no SQL Editor do Supabase. Transacao atomica.
begin;
alter table public.menux_checkout_order_items add column if not exists variant_id uuid;
create table if not exists public.menux_sale_cost_snapshots (
 item_id uuid primary key references public.menux_checkout_order_items(id) on delete cascade,
 restaurant_id uuid not null references public.restaurants(id) on delete cascade,
 order_id uuid not null references public.menux_checkout_orders(id) on delete cascade,
 fixed_cost numeric,
 packaging_cost numeric,
 addon_cost numeric,
 operational_cost numeric,
 fee_rate numeric,
 captured_at timestamptz not null default now(),
 complete boolean not null default false
);
create index if not exists menux_sale_cost_order_idx on public.menux_sale_cost_snapshots(restaurant_id,order_id);
alter table public.menux_sale_cost_snapshots enable row level security;
revoke all on public.menux_sale_cost_snapshots from public,anon,authenticated;
grant select on public.menux_sale_cost_snapshots to authenticated;
drop policy if exists menux_sale_cost_read on public.menux_sale_cost_snapshots;
create policy menux_sale_cost_read on public.menux_sale_cost_snapshots for select to authenticated
using(public.is_platform_admin() or public.can_manage_restaurant(restaurant_id));
-- Same units and loss conventions as menux-costs.js. NULL means unknown.
create or replace function public.menux_snapshot_recipe(p_cfg jsonb,p_key text)
returns jsonb language plpgsql immutable set search_path='' as $fn$
declare r jsonb; l jsonb; s jsonb; u text; lu text; ub text; lb text;
 mult numeric; lm numeric; qty numeric; loss numeric; price numeric; used numeric;
 yield_qty numeric; cost numeric; fixed numeric:=0; pack numeric:=0;
begin
 r:=p_cfg->'recipes'->p_key;
 if r is null or r->>'confirmed' is distinct from 'true' or jsonb_typeof(r->'lines') is distinct from 'array' then return null; end if;
 if jsonb_array_length(r->'lines')=0 then
   if r->>'zero'='true' then return jsonb_build_object('fixed',0,'pack',0); end if;
   return null;
 end if;
 yield_qty:=coalesce(nullif(r->>'yield','')::numeric,1);
 if yield_qty<=0 then return null; end if;
 for l in select value from jsonb_array_elements(r->'lines') loop
   select value into s from jsonb_array_elements(p_cfg->'supplies') where value->>'id'=l->>'supply';
   if s is null then return null; end if;
   u:=s->>'unit';lu:=l->>'unit';
   ub:=case u when 'kg' then 'g' when 'l' then 'ml' else u end;
   lb:=case lu when 'kg' then 'g' when 'l' then 'ml' else lu end;
   if ub is distinct from lb or ub is null or ub not in ('g','ml','un') then return null; end if;
   mult:=case when u in ('kg','l') then 1000 else 1 end;
   lm:=case when lu in ('kg','l') then 1000 else 1 end;
   qty:=(s->>'qty')::numeric;price:=(s->>'price')::numeric;used:=(l->>'qty')::numeric;
   loss:=coalesce((s->>'lossQty')::numeric,qty*coalesce((s->>'loss')::numeric,0)/100);
   if qty is null or price is null or used is null or qty<=loss or loss<0 or price<0 or used<=0 then return null; end if;
   cost:=price*used*lm/((qty-loss)*mult)/yield_qty;
   if s->>'category'='pack' then pack:=pack+cost; else fixed:=fixed+cost; end if;
 end loop;
 return jsonb_build_object('fixed',fixed,'pack',pack);
exception when others then return null;
end $fn$;
revoke all on function public.menux_snapshot_recipe(jsonb,text) from public,anon,authenticated;

create or replace function public.menux_capture_sale_cost()
returns trigger language plpgsql security definer set search_path='' as $fn$
declare c jsonb; recipe jsonb; opt jsonb; ar jsonb; portion jsonb;
 key text; ak text; oid text; factor numeric; fixed numeric; pack numeric;
 addons numeric:=0; op numeric; fee numeric; monthly numeric; volume numeric;
begin
 select config into c from public.menux_cost_profiles where restaurant_id=new.restaurant_id;
 if c is null then return new; end if;
 -- For legacy RPCs, only unambiguous base products can be costed.
 if new.variant_id is null and exists(select 1 from public.menux_product_variants v where v.restaurant_id=new.restaurant_id and v.product_id=new.product_id and v.active) then return new; end if;
 key:=case when new.variant_id is null then 'product:'||new.product_id::text else 'variant:'||new.variant_id::text end;
 recipe:=public.menux_snapshot_recipe(c,key);
 if recipe is null then return new; end if;
 fixed:=(recipe->>'fixed')::numeric;pack:=(recipe->>'pack')::numeric;
 if jsonb_typeof(new.options) is distinct from 'array' then return new; end if;
 for opt in select value from jsonb_array_elements(new.options) loop
   oid:=opt->>'item_id';
   if oid is null then return new; end if;
   -- UUID identifiers are assigned by the validated checkout, not by names.
   if (c->'recipes') ? ('option:'||oid) and (c->'recipes') ? ('legacy:'||oid) then return new; end if;
   ak:=case when (c->'recipes') ? ('option:'||oid) then 'option:'||oid else 'legacy:'||oid end;
   ar:=public.menux_snapshot_recipe(c,ak);portion:=c->'addonPortions'->ak;
   if ar is null or portion is null then return new; end if;
   factor:=case when portion->>'mode'='fixed' then nullif(portion->>'fixed','')::numeric when portion->>'mode'='variable' then nullif(portion->'perProduct'->>key,'')::numeric else null end;
   if factor is null or factor<=0 then return new; end if;
   addons:=addons+((ar->>'fixed')::numeric+(ar->>'pack')::numeric)*factor;
 end loop;
 monthly:=nullif(c->'expenses'->>'monthly','')::numeric;
 volume:=nullif(c->'expenses'->>'volume','')::numeric;
 if monthly>=0 and volume>0 then op:=monthly/volume; end if;
 fee:=nullif(c->'expenses'->>'fee','')::numeric;
 if fee is not null and (fee<0 or fee>50) then fee:=null; end if;
 insert into public.menux_sale_cost_snapshots(item_id,restaurant_id,order_id,fixed_cost,packaging_cost,addon_cost,operational_cost,fee_rate,complete)
 values(new.id,new.restaurant_id,new.order_id,fixed*new.quantity,pack*new.quantity,addons*new.quantity,op*new.quantity,fee/100,true)
 on conflict(item_id) do nothing;
 return new;
exception when others then
 -- Optional analytics must never prevent a valid order.
 raise warning 'MENUX cost snapshot unavailable for item %: %',new.id,sqlstate;
 return new;
end $fn$;
revoke all on function public.menux_capture_sale_cost() from public,anon,authenticated;
drop trigger if exists menux_capture_sale_cost on public.menux_checkout_order_items;
create trigger menux_capture_sale_cost after insert on public.menux_checkout_order_items
for each row execute function public.menux_capture_sale_cost();

-- Preserve existing checkout implementations, patch only validated IDs.
-- Abort the entire migration if an unexpected function version is found.
do $patch$
declare f record; d text; old text; replacement text; n integer:=0;
begin
 for f in select p.oid,p.proname from pg_catalog.pg_proc p join pg_catalog.pg_namespace ns on ns.oid=p.pronamespace
 where ns.nspname='public' and p.proname in ('menux_place_order_v3','menux_place_order_v4')
 loop
  d:=pg_get_functiondef(f.oid);
  if position('''item_id'', v_option_item->>''id''' in d)=0 then
   old:='''group'', v_group->>''title'',';
   replacement:='''group_id'', v_group->>''id'', ''item_id'', v_option_item->>''id'', ''group'', v_group->>''title'',';
   if (length(d)-length(replace(d,old,'')))/length(old)<>1 then raise exception 'Unexpected option definition: %',f.proname; end if;
   d:=replace(d,old,replacement);
  end if;
  if f.proname='menux_place_order_v4' and position('unit_price, options, variant_id)' in d)=0 then
   old:='(restaurant_id, order_id, product_id, product_name, quantity, unit_price, options)';
   if (length(d)-length(replace(d,old,'')))/length(old)<>1 then raise exception 'Unexpected item definition: %',f.proname; end if;
   d:=replace(d,old,'(restaurant_id, order_id, product_id, product_name, quantity, unit_price, options, variant_id)');
   old:='v_qty, v_unit, v_selected);';
   if (length(d)-length(replace(d,old,'')))/length(old)<>1 then raise exception 'Unexpected item values: %',f.proname; end if;
   d:=replace(d,old,'v_qty, v_unit, v_selected, CASE WHEN v_has_variants THEN v_variant_id ELSE NULL END);');
  end if;
  execute d;n:=n+1;
 end loop;
 if n<>2 then raise exception 'Expected exactly v3 and v4 checkout functions'; end if;
end $patch$;
commit;
