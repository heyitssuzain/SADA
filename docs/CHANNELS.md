# Verified Islamic channel directory

SADA ships a bundled directory of **121 official YouTube channels** at
`app/src/main/assets/catalog/islamic_channels.json`. The app uses stable channel ids
(`UC…`), never display names alone, for follows, channel pages and verified-channel trust.

## What is in the directory

| Group | Count |
| --- | ---: |
| Reciters & naat artists (`NAAT`, `NASHEED`) | 17 |
| Scholars (`SCHOLAR`) | 42 |
| Qur'an reciters (`QURAN`) | 19 |
| Organisations & media (`ORGANIZATION`) | 43 |
| **Total** | **121** |

The directory also carries language, country, official URL, artwork URL, a `featured`
flag for Hafiz Tahir Qadri and a `network` marker for the 14 Dawat-e-Islami channels.
Views in `ChannelDirectory` are filters, not exclusive labels: reciters, organisations,
scholars, Qur'an, international and Dawat-e-Islami.

## How a channel was verified

Each accepted entry resolved to the official channel page by **exact channel id and
handle**. Guessed handles, search look-alikes and fan channels were rejected and are not
in the asset. The verification date is stored with the entry.

Verification means:

- this exact channel id and handle resolve to the named official page; and
- SADA will trust uploads from this id for verified-channel filtering and ranking.

It does **not** mean:

- every upload by the channel has been reviewed doctrinally;
- a recording is approved for offline saving; or
- a channel is endorsed as the only representative of a scholar or school.

A signed registry rejection or suspension for an exact video still wins over verified
channel trust.

## Known unavailable entries

Some widely known channels could not be verified with an exact official handle/id during
this build (for example `@MadaniChannel`, `@DarawateIslamiArabic`, `@HiTechIslamicNaat`,
`@SeekersGuidance`, `@BilalPhilips`, `@OmarSuleiman`, `@HamzaYusuf`, `@SaudiQuranTV` and
`@ARYQtv`). They are intentionally absent rather than added as unverified guesses. A
candidate named "official madani channel61" was rejected as a look-alike.

## Updating the directory

1. Verify an official channel id and handle on YouTube.
2. Add a complete `IslamicChannel` object with `channelId`, `name`, `handle`, `url`,
   `category`, `language`, `country`, `artworkUrl`, `verified`, `source` and
   `verifiedAt`.
3. Keep ids stable. Never reuse a channel id for a different channel.
4. A local override can be supplied through `SadaPreferences.channelCatalogOverride`;
   malformed or empty JSON is ignored and the bundled asset is used.

## Personal audio preferences

`IslamicAudioPreferences` (see `content/IslamicAudioPreferences.kt`) stores the twelve
discovery categories, followed reciters/scholars/channels, muted and blocked channels,
and discovery filters. Filtering and ranking are pure functions
(`AudioPreferenceFilter`) so Home, Search, global search and channel pages apply the same
rules:

1. blocked/muted channels are removed;
2. disabled categories are removed;
3. optional `only followed`, `hide unverified`, `include new discoveries` and
   `include other verified` rules are applied;
4. followed recordings rank before other verified channels, then new discoveries.

The settings are local. They do not change the provider account or subscription state.

## Channel pages and popularity

Channel uploads are read through the existing key-less WEB InnerTube `browse` endpoint.
Only provider-returned data is shown. A “Popular” list appears only when the provider
returned real view counts; otherwise recent uploads are shown. SADA does not invent a
popularity number, view count, publication date or recording.

## Offline library limits

Download eligibility is still controlled by the existing registry authorization. A
verified channel does not grant offline permission. Dynamic discoveries remain
streaming-only unless an exact recording has an explicit offline grant. Unsupported
downloads stay disabled and no platform restriction is bypassed.
