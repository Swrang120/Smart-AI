create table if not exists public.smart_ai_coin_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  coin_delta integer not null check (coin_delta <> 0 and coin_delta between -100000 and 100000),
  reason text not null check (char_length(btrim(reason)) between 2 and 160),
  idempotency_key text,
  created_at timestamptz not null default now(),
  constraint smart_ai_coin_transactions_user_id_idempotency_key_key unique (user_id, idempotency_key)
);

create index if not exists smart_ai_coin_transactions_user_created_idx
  on public.smart_ai_coin_transactions (user_id, created_at desc);

alter table public.smart_ai_coin_transactions enable row level security;

drop policy if exists "Users read own Smart AI coin transactions" on public.smart_ai_coin_transactions;
create policy "Users read own Smart AI coin transactions"
  on public.smart_ai_coin_transactions
  for select to authenticated
  using ((select auth.uid()) = user_id);

revoke all on public.smart_ai_coin_transactions from anon, authenticated;
grant select on public.smart_ai_coin_transactions to authenticated;

create or replace function public.get_my_smart_ai_coin_balance()
returns bigint
language sql
stable
security invoker
set search_path = ''
as $$
  select coalesce(sum(t.coin_delta), 0)::bigint
  from public.smart_ai_coin_transactions as t
  where t.user_id = (select auth.uid());
$$;

revoke all on function public.get_my_smart_ai_coin_balance() from public, anon;
grant execute on function public.get_my_smart_ai_coin_balance() to authenticated;
