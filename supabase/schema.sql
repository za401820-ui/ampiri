-- =====================================================================
-- أمبيري (Ampiri) - مخطط قاعدة بيانات Supabase الكامل (PostgreSQL + RLS)
-- يدعم:
--   1. حسابات أصحاب المولدات (Owner) مع مزامنة بدون إنترنت (Offline-first)
--   2. حسابات المشتركين (Subscriber) وربطهم بكود المولدة + رقم الهاتف
--   3. سجل الدفعات والوصولات والمصاريف (كاز، دهن، صيانة، رواتب)
--   4. تبليغات الأعطال من المشتركين أو صاحب المولدة
--   5. إشعارات الإطفاء والصيانة (عامة لكل المشتركين أو لمشترك محدد)
-- =====================================================================

create extension if not exists "pgcrypto";

-- دالة تحديث updated_at تلقائياً
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- توليد كود انضمام مميز للمولدة (6 أحرف/أرقام)
create or replace function public.generate_join_code()
returns text
language plpgsql
as $$
declare
  chars text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  result text := '';
  i int;
begin
  for i in 1..6 loop
    result := result || substr(chars, floor(random() * length(chars) + 1)::int, 1);
  end loop;
  return result;
end;
$$;

-- =====================================================================
-- 1. الملفات الشخصية (مرتبطة بـ auth.users)
-- =====================================================================
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  role text not null default 'owner' check (role in ('owner', 'subscriber')),
  full_name text not null default '',
  phone text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

-- إنشاء profile تلقائياً عند تسجيل مستخدم جديد
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, role, full_name, phone)
  values (
    new.id,
    coalesce(nullif(new.raw_user_meta_data->>'role', ''), 'owner'),
    coalesce(new.raw_user_meta_data->>'full_name', ''),
    coalesce(new.raw_user_meta_data->>'phone', '')
  )
  on conflict (id) do update
    set full_name = excluded.full_name,
        phone = excluded.phone,
        updated_at = now();
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- =====================================================================
-- 2. المولدات (Generators)
-- =====================================================================
create table if not exists public.generators (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  phone text not null default '',
  area text not null default '',
  standard_price_per_amp bigint not null default 10000,
  gold_price_per_amp bigint not null default 15000,
  currency_label text not null default 'د.ع',
  join_code text not null unique default public.generate_join_code(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_generators_updated_at on public.generators;
create trigger trg_generators_updated_at
  before update on public.generators
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 3. المشتركون (Subscribers)
-- =====================================================================
create table if not exists public.subscribers (
  id uuid primary key default gen_random_uuid(),
  generator_id uuid not null references public.generators(id) on delete cascade,
  local_id bigint,
  user_id uuid references auth.users(id) on delete set null,
  name text not null,
  phone text not null default '',
  amps int not null default 5 check (amps > 0),
  line_type text not null default 'standard' check (line_type in ('standard', 'gold')),
  breaker_number text not null default '',
  address text not null default '',
  notes text not null default '',
  custom_monthly_amount bigint,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (generator_id, local_id)
);

create index if not exists idx_subscribers_gen on public.subscribers(generator_id);
create index if not exists idx_subscribers_user on public.subscribers(user_id);
create index if not exists idx_subscribers_phone on public.subscribers(generator_id, phone);

drop trigger if exists trg_subscribers_updated_at on public.subscribers;
create trigger trg_subscribers_updated_at
  before update on public.subscribers
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 4. الدفعات والوصولات (Payments)
-- =====================================================================
create table if not exists public.payments (
  id uuid primary key default gen_random_uuid(),
  generator_id uuid not null references public.generators(id) on delete cascade,
  subscriber_id uuid references public.subscribers(id) on delete set null,
  subscriber_local_id bigint,
  local_id bigint,
  subscriber_name text not null,
  subscriber_phone text not null default '',
  month_key text not null,
  amount_paid bigint not null check (amount_paid > 0),
  expected_amount_snapshot bigint not null,
  amps_snapshot int not null,
  line_type_snapshot text not null default 'standard' check (line_type_snapshot in ('standard', 'gold')),
  unit_price_snapshot bigint not null,
  paid_at timestamptz not null default now(),
  note text not null default '',
  receipt_number text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (generator_id, local_id)
);

create index if not exists idx_payments_gen_month on public.payments(generator_id, month_key);
create index if not exists idx_payments_sub on public.payments(subscriber_id);

drop trigger if exists trg_payments_updated_at on public.payments;
create trigger trg_payments_updated_at
  before update on public.payments
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 5. المصاريف (Expenses - كاز، دهن، صيانة، رواتب)
-- =====================================================================
create table if not exists public.expenses (
  id uuid primary key default gen_random_uuid(),
  generator_id uuid not null references public.generators(id) on delete cascade,
  local_id bigint,
  month_key text not null,
  category text not null default 'diesel' check (category in ('diesel', 'oil', 'maintenance', 'salaries', 'other')),
  title text not null,
  amount bigint not null check (amount > 0),
  liters numeric(12,2),
  expense_at timestamptz not null default now(),
  note text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (generator_id, local_id)
);

create index if not exists idx_expenses_gen_month on public.expenses(generator_id, month_key);

drop trigger if exists trg_expenses_updated_at on public.expenses;
create trigger trg_expenses_updated_at
  before update on public.expenses
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 6. الأعطال والتبليغات (Faults)
-- =====================================================================
create table if not exists public.faults (
  id uuid primary key default gen_random_uuid(),
  generator_id uuid not null references public.generators(id) on delete cascade,
  subscriber_id uuid references public.subscribers(id) on delete set null,
  reported_by_user_id uuid references auth.users(id) on delete set null,
  local_id bigint,
  subscriber_name text not null default '',
  subscriber_phone text not null default '',
  title text not null,
  description text not null default '',
  priority text not null default 'normal' check (priority in ('urgent', 'normal')),
  status text not null default 'open' check (status in ('open', 'in_progress', 'resolved')),
  reported_at timestamptz not null default now(),
  resolved_at timestamptz,
  updated_at timestamptz not null default now(),
  unique (generator_id, local_id)
);

create index if not exists idx_faults_gen_status on public.faults(generator_id, status);

drop trigger if exists trg_faults_updated_at on public.faults;
create trigger trg_faults_updated_at
  before update on public.faults
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 7. الإشعارات (Notifications - إطفاء / صيانة / تذكير دفع / عام)
-- =====================================================================
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  generator_id uuid not null references public.generators(id) on delete cascade,
  target_subscriber_id uuid references public.subscribers(id) on delete cascade,
  local_id bigint,
  title text not null,
  body text not null default '',
  type text not null default 'general' check (type in ('outage', 'maintenance', 'payment_reminder', 'general')),
  scheduled_at timestamptz,
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  unique (generator_id, local_id)
);

create index if not exists idx_notifications_gen on public.notifications(generator_id, created_at desc);

-- =====================================================================
-- 8. رموز أجهزة الإشعارات (Device Tokens لـ FCM)
-- =====================================================================
create table if not exists public.device_tokens (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  generator_id uuid references public.generators(id) on delete cascade,
  fcm_token text not null unique,
  platform text not null default 'android',
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_device_tokens_updated_at on public.device_tokens;
create trigger trg_device_tokens_updated_at
  before update on public.device_tokens
  for each row execute function public.set_updated_at();

-- =====================================================================
-- 9. دوال مساعدة لصلاحيات RLS
-- =====================================================================
create or replace function public.is_generator_owner(p_gen_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.generators g
    where g.id = p_gen_id and g.owner_id = auth.uid()
  );
$$;

create or replace function public.is_generator_subscriber(p_gen_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.subscribers s
    where s.generator_id = p_gen_id
      and s.user_id = auth.uid()
      and s.is_active = true
  );
$$;

-- دالة ربط حساب المشترك بكود المولدة + رقم الهاتف
create or replace function public.link_subscriber_by_code(
  p_join_code text,
  p_phone text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_gen public.generators%rowtype;
  v_sub public.subscribers%rowtype;
  v_clean_phone text;
begin
  if auth.uid() is null then
    raise exception 'يرجى تسجيل الدخول أولاً';
  end if;

  select * into v_gen
  from public.generators
  where upper(join_code) = upper(trim(p_join_code))
  limit 1;

  if v_gen.id is null then
    raise exception 'كود المولدة غير صحيح';
  end if;

  v_clean_phone := regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g');
  -- مطابقة آخر 10 أرقام للتعامل مع 0770... أو +964770...
  select * into v_sub
  from public.subscribers
  where generator_id = v_gen.id
    and is_active = true
    and right(regexp_replace(phone, '[^0-9]', '', 'g'), 10) = right(v_clean_phone, 10)
    and length(v_clean_phone) >= 9
  limit 1;

  if v_sub.id is null then
    raise exception 'لم يتم العثور على مشترك بهذا الرقم في المولدة';
  end if;

  if v_sub.user_id is not null and v_sub.user_id <> auth.uid() then
    raise exception 'هذا الاشتراك مرتبط بحساب آخر بالفعل';
  end if;

  update public.subscribers
  set user_id = auth.uid(), updated_at = now()
  where id = v_sub.id;

  return jsonb_build_object(
    'generator_id', v_gen.id,
    'generator_name', v_gen.name,
    'generator_phone', v_gen.phone,
    'currency_label', v_gen.currency_label,
    'standard_price_per_amp', v_gen.standard_price_per_amp,
    'gold_price_per_amp', v_gen.gold_price_per_amp,
    'subscriber_id', v_sub.id,
    'subscriber_name', v_sub.name,
    'amps', v_sub.amps,
    'line_type', v_sub.line_type,
    'breaker_number', v_sub.breaker_number,
    'custom_monthly_amount', v_sub.custom_monthly_amount
  );
end;
$$;

-- =====================================================================
-- 10. سياسات الأمان Row Level Security (RLS)
-- =====================================================================
alter table public.profiles enable row level security;
alter table public.generators enable row level security;
alter table public.subscribers enable row level security;
alter table public.payments enable row level security;
alter table public.expenses enable row level security;
alter table public.faults enable row level security;
alter table public.notifications enable row level security;
alter table public.device_tokens enable row level security;

-- profiles
drop policy if exists "profiles_self_select" on public.profiles;
create policy "profiles_self_select" on public.profiles
  for select using (id = auth.uid());
drop policy if exists "profiles_self_update" on public.profiles;
create policy "profiles_self_update" on public.profiles
  for update using (id = auth.uid());

-- generators
drop policy if exists "generators_owner_all" on public.generators;
create policy "generators_owner_all" on public.generators
  for all using (owner_id = auth.uid()) with check (owner_id = auth.uid());
drop policy if exists "generators_subscriber_select" on public.generators;
create policy "generators_subscriber_select" on public.generators
  for select using (public.is_generator_subscriber(id));

-- subscribers
drop policy if exists "subscribers_owner_all" on public.subscribers;
create policy "subscribers_owner_all" on public.subscribers
  for all using (public.is_generator_owner(generator_id))
  with check (public.is_generator_owner(generator_id));
drop policy if exists "subscribers_self_select" on public.subscribers;
create policy "subscribers_self_select" on public.subscribers
  for select using (user_id = auth.uid());

-- payments
drop policy if exists "payments_owner_all" on public.payments;
create policy "payments_owner_all" on public.payments
  for all using (public.is_generator_owner(generator_id))
  with check (public.is_generator_owner(generator_id));
drop policy if exists "payments_subscriber_select" on public.payments;
create policy "payments_subscriber_select" on public.payments
  for select using (
    exists (
      select 1 from public.subscribers s
      where s.id = payments.subscriber_id and s.user_id = auth.uid()
    )
  );

-- expenses (لصاحب المولدة فقط)
drop policy if exists "expenses_owner_all" on public.expenses;
create policy "expenses_owner_all" on public.expenses
  for all using (public.is_generator_owner(generator_id))
  with check (public.is_generator_owner(generator_id));

-- faults
drop policy if exists "faults_owner_all" on public.faults;
create policy "faults_owner_all" on public.faults
  for all using (public.is_generator_owner(generator_id))
  with check (public.is_generator_owner(generator_id));
drop policy if exists "faults_subscriber_select" on public.faults;
create policy "faults_subscriber_select" on public.faults
  for select using (
    reported_by_user_id = auth.uid()
    or exists (
      select 1 from public.subscribers s
      where s.id = faults.subscriber_id and s.user_id = auth.uid()
    )
  );
drop policy if exists "faults_subscriber_insert" on public.faults;
create policy "faults_subscriber_insert" on public.faults
  for insert with check (
    public.is_generator_subscriber(generator_id)
    and reported_by_user_id = auth.uid()
  );

-- notifications
drop policy if exists "notifications_owner_all" on public.notifications;
create policy "notifications_owner_all" on public.notifications
  for all using (public.is_generator_owner(generator_id))
  with check (public.is_generator_owner(generator_id));
drop policy if exists "notifications_subscriber_select" on public.notifications;
create policy "notifications_subscriber_select" on public.notifications
  for select using (
    public.is_generator_subscriber(generator_id)
    and (
      target_subscriber_id is null
      or exists (
        select 1 from public.subscribers s
        where s.id = notifications.target_subscriber_id and s.user_id = auth.uid()
      )
    )
  );

-- device_tokens
drop policy if exists "device_tokens_self_all" on public.device_tokens;
create policy "device_tokens_self_all" on public.device_tokens
  for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- تفعيل Realtime للإشعارات والأعطال
alter publication supabase_realtime add table public.faults;
alter publication supabase_realtime add table public.notifications;
