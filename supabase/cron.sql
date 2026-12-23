-- Run ONCE in the Supabase SQL editor, after deploying the `build-radio` function.
-- Replace <PROJECT_REF> (the part before .supabase.co) and <CRON_SECRET> (a long random string;
-- the same value must be set as the function secret RADIO_CRON_SECRET).

create extension if not exists pg_cron;
create extension if not exists pg_net;

-- 17:00 UTC = 00:00 in Vietnam (UTC+7).
select cron.schedule(
  'build-radio-daily',
  '0 17 * * *',
  $$
  select net.http_post(
    url     := 'https://<PROJECT_REF>.supabase.co/functions/v1/build-radio',
    headers := jsonb_build_object(
      'Content-Type', 'application/json',
      'x-cron-secret', '<CRON_SECRET>'
    ),
    body    := '{}'::jsonb
  );
  $$
);

-- To remove it later:  select cron.unschedule('build-radio-daily');
