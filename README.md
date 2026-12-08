# ISXI-COUNTDOWN 2627

An interactive timetable for COUNTDOWN JAPAN 26/27. Pick the bands you want to see, then compare your schedule with your friends'. The interface is in Spanish. This is a fan project, not affiliated with the festival.

## Features

- Cover screen and a short story intro, then pick a nickname
- Timetable for Dec 26, 27, 29, 30 and 31, with romaji for Japanese names
- Artist card with description, start year, YouTube link and top songs
- A red OK stamp on each pick; overlapping shows can't both be picked
- "¡Compara!" unlocks once all 5 days are saved, and shows a match percentage per day
- Unsaved picks are kept in the browser

## Stack

Java 21, Spring Boot, PostgreSQL, and a single static page with no frontend dependencies.

## Database

Run once:

```sql
create schema if not exists main;

create table main.cdj_pick (
    id         bigint generated always as identity primary key,
    ip         varchar(45) not null unique,
    nickname   varchar(20) not null,
    picks      text        not null default '',
    token      varchar(36) unique,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create unique index cdj_pick_nickname_uq on main.cdj_pick (lower(nickname));
```

## Configuration

| Environment variable | Example |
|---|---|
| `countdown.datasource.url` | `jdbc:postgresql://host:5432/database` |
| `countdown.datasource.username` | |
| `countdown.datasource.password` | |
| `PORT` (optional) | `8080` |

## Run

Set the variables above, then:

```bash
mvn package
java -jar target/app.jar
```

Open http://localhost:8080. Tests run as part of `mvn package` and don't need a database.

### Docker / Dokploy

Use the `Dockerfile` build type and port `8080`.

## How people are identified

There are no accounts. A record belongs to the browser that holds its cookie, or otherwise to the visitor's IP address (one record per IP).

- People on the same network can end up editing the same record on their first visit.
- Behind Cloudflare, the IP comes from `CF-Connecting-IP`. The app trusts that header, so restrict the server to Cloudflare's IP ranges if spoofing matters.

## Updating the data

Both files are in `src/main/resources/static/`:

- `timetable.json`: per day, four stages (Earth, Galaxy, Cosmo, Moon), each show as `[start, minutes, name]`
- `artists.json`: keyed by the exact show name; `r` romaji, `d` description, `y` year, `yt` YouTube channel id, `s` songs

The timetable was transcribed by hand from the [official images](https://countdownjapan.jp/2627/timetable/), and show lengths are estimates. Artist details were gathered from Wikipedia, Wikidata, YouTube, Deezer and iTunes, and may contain mistakes.
