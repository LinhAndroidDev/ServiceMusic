-- Live radio: one row per station, holding the ordered program the app plays in sync.
--
-- The Edge Function `build-radio` (service role) writes this table; the app only reads it
-- with the public key. "What is on air" is computed on the device from
--   (server time - program_started_at) mod (sum of song durations)
-- so everyone reading the same row hears the same song at the same time.

create table if not exists public.radio_stations (
  id                  text primary key,
  sort_order          int  not null default 0,
  name                text not null,
  description         text not null default '',
  source              text not null check (source in ('TOP', 'CATEGORY', 'SINGER', 'MOOD')),
  source_id           text not null default '',
  cover_url           text not null default '',
  badge_url           text not null default '',
  sleep_timer_minutes int  not null default 0,
  -- Start of the first loop. The app plays songs[0] at this instant, then songs[1], ... forever.
  program_started_at  timestamptz not null,
  -- Ordered array of {id,title,nameSinger,thumbnailUrl,audioUrl,lyricUrl,durationSec,
  -- categoryId,categoryName,views}.
  songs               jsonb not null,
  updated_at          timestamptz not null default now()
);

alter table public.radio_stations enable row level security;

-- Anyone with the public (publishable/anon) key may read. Nobody but the service role may write.
drop policy if exists "radio_stations are public" on public.radio_stations;
create policy "radio_stations are public"
  on public.radio_stations for select
  to anon, authenticated
  using (true);

-- The app asks the server for the time to correct a wrong device clock.
create or replace function public.server_time()
returns timestamptz
language sql
stable
as $$ select now() $$;

grant execute on function public.server_time() to anon, authenticated;
