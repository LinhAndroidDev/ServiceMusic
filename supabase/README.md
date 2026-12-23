# Live radio on Supabase

The app plays radio stations "live": everyone tuned in to a station hears the same song at the
same second. Supabase holds the one shared schedule so all devices agree.

- `public.radio_stations`: one row per station with its ordered `songs` and `program_started_at`.
  The app computes what is on air as `(server time - program_started_at) mod (total length)`.
- `public.server_time()`: the app uses it to correct a wrong phone clock.
- Edge Function `build-radio`: reads the catalog from Firestore, builds the stations and writes
  the table. A station keeps its order and start time while its set of songs does not change.
- `pg_cron` calls the function every day at 00:00 Vietnam time.

The app reads with the public key only. If Supabase is not configured or not reachable it falls
back to building stations on the device (still in sync between devices with the same catalog).

## App configuration

Add to `local.properties` (git-ignored):

```
SUPABASE_URL=https://<project-ref>.supabase.co
SUPABASE_ANON_KEY=<publishable or anon key>
```

Never put the secret / service_role key in the app.

## One-time setup

1. **Table and function.** In the dashboard SQL Editor, run
   `migrations/20261224000000_radio_stations.sql`.

2. **Deploy the Edge Function** with the Supabase CLI, from the repository root:

   ```sh
   brew install supabase/tap/supabase
   supabase login
   supabase link --project-ref <project-ref>
   supabase functions deploy build-radio --no-verify-jwt
   ```

   `--no-verify-jwt` is required: pg_cron calls it with `x-cron-secret` instead of a JWT.
   If the CLI says it cannot find `supabase/config.toml`, run `supabase init` once first.

3. **Secrets.** Still from the repository root (values are read from `app/google-services.json`
   and never typed by hand):

   ```sh
   export RADIO_CRON_SECRET="$(openssl rand -hex 32)"
   supabase secrets set \
     FIREBASE_PROJECT_ID="$(grep -m1 '"project_id"' app/google-services.json | sed 's/.*: "\(.*\)".*/\1/')" \
     FIREBASE_API_KEY="$(grep -m1 '"current_key"' app/google-services.json | sed 's/.*: "\(.*\)".*/\1/')" \
     RADIO_CRON_SECRET="$RADIO_CRON_SECRET"
   ```

4. **Fill the table now** (same terminal, so `RADIO_CRON_SECRET` is still set):

   ```sh
   curl -X POST "https://<project-ref>.supabase.co/functions/v1/build-radio" \
     -H "x-cron-secret: $RADIO_CRON_SECRET"
   ```

   It answers with the number of stations built, e.g. `{"stations":16,...}`.

5. **Daily schedule.** Print the secret with `echo $RADIO_CRON_SECRET`, then in the SQL Editor
   run `cron.sql` after replacing `<PROJECT_REF>` and `<CRON_SECRET>`.

## Checking

```sh
curl "https://<project-ref>.supabase.co/rest/v1/radio_stations?select=id,name,program_started_at" \
  -H "apikey: <publishable key>"
```

Function logs: Dashboard → Edge Functions → build-radio → Logs.
