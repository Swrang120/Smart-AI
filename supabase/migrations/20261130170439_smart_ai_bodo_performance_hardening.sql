create index if not exists smart_ai_bodo_contributions_user_created_idx on public.smart_ai_bodo_contributions(user_id,created_at desc);
create index if not exists smart_ai_bodo_contributions_reviewer_idx on public.smart_ai_bodo_contributions(reviewer_id) where reviewer_id is not null;
drop policy if exists "Only app admins review Bodo contributions" on public.smart_ai_bodo_contributions;
create policy "Only app admins review Bodo contributions" on public.smart_ai_bodo_contributions for update to authenticated
using (((select auth.jwt())->'app_metadata'->>'role')='admin')
with check (((select auth.jwt())->'app_metadata'->>'role')='admin' and points_awarded=case when status='approved' then 10 else 0 end);