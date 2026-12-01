# Note for the web repo: reverse geocoding drop-off spots

**Status (2026-11-26): implemented locally in both repos, not deployed.** (Written for Mapbox first; the provider is now Nominatim, see Provider.) Web: migration `20261126120000_place_name.sql`, `_shared/geocode.ts`, `track-set-location`, dashboard display, pgTAP `place_name.test.sql`. Rider app: `place_name` read and shown. Remaining: push the migration and deploy the function. No secret is needed for Nominatim.

From the rider app. The app does not call any geocoder. It only reads columns, so all of this lives in `FikaWeb`.

## Problem

A customer can drop a pin and leave `landmark` empty. Nobody then has a place name: the rider sees only a pin, and the dashboard shows nothing. Findings in `FikaWeb`:

- `LocationStep.svelte:142`: picking a Mapbox search result runs only `center = r.at`. The result's `name` and `place_formatted` are discarded.
- `track_set_location` and the `track-set-location` edge function write `dest_lat`, `dest_lng` and the typed `landmark`, nothing else.
- `rider_mark_delivered(save_lat, save_lng)` saves coordinates only.

## Change

1. New column `place_name text check (length(place_name) <= 160)` on `orders` and `customers`. Do not write into `landmark`: that is the customer's own words and the rider relies on it.
2. In `track-set-location`, after validating the input, reverse geocode `(lat, lng)` once and pass the result to `track_set_location` as a new `p_place_name` parameter. Geocoder failure or timeout (2 s) must not fail the request: save the pin with `place_name = null`.
3. The function always geocodes the final pin itself. Never trust a name sent by the client, including the search result the customer picked.
4. Copy `place_name` to `customers.place_name` wherever `saved_lat/lng` are updated today, so a returning customer's saved spot keeps its name.
5. Add `place_name` to `rider_history`. Check `20261112150000_api_grants.sql`: if column grants are explicit, grant `select (place_name)` on `orders` and `customers` to `authenticated`. Rider RLS already limits which rows they see.
6. Dashboard: show `place_name` under the pin and next to `landmark`.
7. Not in scope: spots a rider saves through `rider_mark_delivered(save_lat, save_lng)` get no `place_name`. The customer link already requires a location, so this is rare.

Rider app change after this ships (mobile repo, small): add `place_name` to the `orders` select and show it above the landmark on the delivery detail card.

## SQL sketch (new migration, never edit applied ones)

```sql
alter table public.orders    add column place_name text check (length(place_name) <= 160);
alter table public.customers add column place_name text check (length(place_name) <= 160);

-- track_set_location: add p_place_name text default null, and in the update:
--   dest_lat = p_lat, dest_lng = p_lng, landmark = ..., place_name = nullif(trim(coalesce(p_place_name, '')), '')
-- Recreate with create or replace and keep execute granted to service_role only, as today.
```

Tests (mandatory): pgTAP proves shop A's rider cannot read shop B's `place_name`; an edge function test covers geocoder failure still saving the pin.

## Provider

**Decided: OSM Nominatim** (changed from Mapbox on 2026-11-26: Mapbox returned only town or suburb names for Kenyan pins). `_shared/geocode.ts` calls `nominatim.openstreetmap.org/reverse` at zoom 18 with the User-Agent `Fika/1.0 (fika.co.ke)` and builds `road, neighbourhood, town`. It runs once, server-side, on "Deliver here"; dragging never geocodes. Public Nominatim allows about 1 request a second, which is fine at current volume. Credit "OpenStreetMap contributors" where names are shown (not done yet). Mapbox stays for maps, search and Directions.

The comparison that led here, kept for reference. Volume is about 10 orders a day per shop, so cost is negligible on every option and a coordinate cache is not worth building yet (a returning customer already reuses `saved_lat/lng`). Storage rights and Kenyan estate-level data quality decide it:

| Provider | Kenya data | Can we store the name? | Notes |
| --- | --- | --- | --- |
| Google Geocoding | Likely best (estates, businesses) | No. Terms allow `place_id` long term and lat/lng for 30 days, not addresses. Results are also meant to be shown on a Google map, and the web uses Mapbox. | Would force a call on every view. |
| Mapbox Geocoding | Reported weaker in Kenya | Only with `permanent=true`, billed separately. Verify current plan terms. | Already in the project. |
| OSM via Nominatim or Photon | Unknown for Nakuru, to be tested | Yes (ODbL, attribute OpenStreetMap). Public Nominatim wants max 1 request a second, a real User-Agent, and cached results, which fits this volume. | Free. Self-host or move to a paid host later. |

If Mapbox names are poor in Nakuru, the fallback is OSM Nominatim (free, storable), not Google. Provider terms above are from memory: verify before shipping.

## Privacy

`place_name` next to a customer's phone and pin is personal data under Kenya's Data Protection Act 2019. Do not reuse it for advertising or share it across shops without a separate legal review and consent. Keep it tenant-scoped like the rest of the row.
