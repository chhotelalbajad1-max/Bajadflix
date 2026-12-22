package com.example.data.local

/**
 * Curated safe sample fixtures so BAJAD FLIX boots immediately with a complete cinema catalog,
 * multi-season series, timed SRT/VTT subtitle tracks, and open CC sample video streams.
 */
object SampleCatalogSeeder {

    private const val STREAM_BLAZE = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
    private const val STREAM_SINTEL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
    private const val STREAM_ELEPHANTS = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
    private const val STREAM_BUNNY = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    private const val STREAM_JOYRIDE = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val STREAM_ESCAPES = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"

    fun sampleMedia(): List<MediaEntity> = listOf(
        MediaEntity(
            id = "solaris-eclipse",
            title = "SOLARIS ECLIPSE",
            type = "MOVIE",
            releaseYear = 2026,
            runtimeMinutes = 142,
            rating = 8.9,
            maturityRating = "PG-13",
            genresCsv = "Sci-Fi,Thriller,Drama",
            synopsis = "Aboard the last deep-orbit observatory circling a dying ringed giant, mission archivist Maya Rao intercepts a distress frequency recorded forty years in the future.",
            castCsv = "Ananya Verma,Devon Brooks,Kenji Takahashi,Nadia Okafor",
            director = "Rohan Kulkarni",
            videoUrl = STREAM_BLAZE,
            trailerUrl = STREAM_JOYRIDE,
            codecLabel = "H.265 · HDR10",
            resolutionLabel = "4K UHD",
            isFeatured = true,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "solaris",
            accentHex = 0xFFE50914,
            audioTracksCsv = "English · Atmos 5.1,Hindi · Stereo,Director Commentary",
            qualityOptionsCsv = "Auto,2160p,1080p,720p,480p",
            filePathHint = "movies/solaris-eclipse-2026/Solaris.Eclipse.2026.2160p.mkv"
        ),
        MediaEntity(
            id = "monsoon-nocturne",
            title = "MONSOON NOCTURNE",
            type = "MOVIE",
            releaseYear = 2025,
            runtimeMinutes = 118,
            rating = 8.6,
            maturityRating = "R",
            genresCsv = "Crime,Noir,Mystery",
            synopsis = "During the heaviest July storm in fifty years, a night-shift forensic sound engineer traces a missing jazz saxophonist through rain-drenched docklands and back-alley recording booths.",
            castCsv = "Kabir Malhotra,Claire Bennett,Farhan Siddiqui",
            director = "Meera Nair",
            videoUrl = STREAM_SINTEL,
            trailerUrl = STREAM_ESCAPES,
            codecLabel = "H.264 · 10-bit",
            resolutionLabel = "1080p",
            isFeatured = false,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "monsoon",
            accentHex = 0xFFFF3341,
            audioTracksCsv = "English · 5.1,Hindi · 5.1",
            qualityOptionsCsv = "Auto,1080p,720p,480p",
            filePathHint = "movies/monsoon-nocturne-2025/Monsoon.Nocturne.2025.mp4"
        ),
        MediaEntity(
            id = "vermilion-keep",
            title = "VERMILION KEEP",
            type = "SERIES",
            releaseYear = 2026,
            runtimeMinutes = 52,
            rating = 9.1,
            maturityRating = "TV-MA",
            genresCsv = "Drama,Action,Adventure",
            synopsis = "At the cliffside citadel guarding the last caravan pass, three estranged heirs must forge an unlikely truce before winter closes the basalt canyon and rival banners arrive.",
            castCsv = "Vikram Rathore,Soraia Mendes,Tariq Al-Mansoor,Elena Novak",
            director = "Arjun Deshmukh",
            videoUrl = STREAM_ELEPHANTS,
            trailerUrl = STREAM_JOYRIDE,
            codecLabel = "VP9 · HDR",
            resolutionLabel = "4K UHD",
            isFeatured = false,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "vermilion",
            accentHex = 0xFFF5A623,
            audioTracksCsv = "English · 5.1,Hindi · 5.1,Urdu · Stereo",
            qualityOptionsCsv = "Auto,1080p,720p,480p",
            filePathHint = "series/vermilion-keep/Season 01/"
        ),
        MediaEntity(
            id = "zero-sector",
            title = "ZERO SECTOR",
            type = "MOVIE",
            releaseYear = 2025,
            runtimeMinutes = 129,
            rating = 8.4,
            maturityRating = "PG-13",
            genresCsv = "Sci-Fi,Action,Cyberpunk",
            synopsis = "A high-altitude courier hired to deliver an offline decryption ledger across a blackout metropolis realizes every drone grid in the skyline is hunting the package—not her.",
            castCsv = "Riya Sharma,Lucas Meyer,Hana Sato",
            director = "Siddharth Bose",
            videoUrl = STREAM_BUNNY,
            trailerUrl = STREAM_ESCAPES,
            codecLabel = "H.265 · AAC",
            resolutionLabel = "1080p",
            isFeatured = false,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "circuit",
            accentHex = 0xFF22C55E,
            audioTracksCsv = "English · 5.1,Japanese · Stereo",
            qualityOptionsCsv = "Auto,1080p,720p,480p",
            filePathHint = "movies/zero-sector-2025/Zero.Sector.2025.webm"
        ),
        MediaEntity(
            id = "night-signal",
            title = "NIGHT SIGNAL",
            type = "SERIES",
            releaseYear = 2024,
            runtimeMinutes = 46,
            rating = 8.7,
            maturityRating = "TV-14",
            genresCsv = "Mystery,Sci-Fi,Thriller",
            synopsis = "Every Tuesday at 03:17 AM, amateur radio operators across coastal towns catch a crisp broadcast describing events that won't happen until dawn.",
            castCsv = "Neha Kapoor,Owen Gallagher,Priya Menon",
            director = "Devika Iyer",
            videoUrl = STREAM_BLAZE,
            trailerUrl = STREAM_JOYRIDE,
            codecLabel = "H.264 · Stereo",
            resolutionLabel = "1080p",
            isFeatured = false,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "solaris",
            accentHex = 0xFFE50914,
            audioTracksCsv = "English · 5.1,Hindi · Stereo",
            qualityOptionsCsv = "Auto,1080p,720p,480p",
            filePathHint = "series/night-signal/Season 01/"
        ),
        MediaEntity(
            id = "iron-harbor",
            title = "IRON HARBOR",
            type = "SERIES",
            releaseYear = 2025,
            runtimeMinutes = 49,
            rating = 8.2,
            maturityRating = "TV-MA",
            genresCsv = "Crime,Drama,Noir",
            synopsis = "When a decommissioned cargo freighter drifts silently into an automated port, a veteran customs inspector uncovers a decades-old ledger tying city councilors to ghost shipments.",
            castCsv = "Sameer Joshi,Marta Kowalska,David Chen",
            director = "Imran Qureshi",
            videoUrl = STREAM_SINTEL,
            trailerUrl = STREAM_ESCAPES,
            codecLabel = "H.265 · 5.1",
            resolutionLabel = "1080p",
            isFeatured = false,
            isVisible = true,
            sourceKind = "SEEDED",
            localFileUri = null,
            artworkKey = "monsoon",
            accentHex = 0xFFF5A623,
            audioTracksCsv = "English · 5.1,Hindi · 5.1",
            qualityOptionsCsv = "Auto,1080p,720p,480p",
            filePathHint = "series/iron-harbor/Season 01/"
        )
    )

    fun sampleEpisodes(): List<EpisodeEntity> = listOf(
        // VERMILION KEEP S1 & S2
        EpisodeEntity("vk-s1-e1", "vermilion-keep", 1, 1, "Ash at the Gate", 51, "The citadel beacon dims on the eve of the envoy's arrival, forcing Zoya to seal the upper ridge.", STREAM_ELEPHANTS, null),
        EpisodeEntity("vk-s1-e2", "vermilion-keep", 1, 2, "Salt & Iron", 49, "A ledger hidden inside the well tower exposes a secret pact signed thirty winters earlier.", STREAM_SINTEL, null),
        EpisodeEntity("vk-s1-e3", "vermilion-keep", 1, 3, "Lanterns of Basalt", 54, "As the canyon storm peaks, rival outriders negotiate by signal fire across the chasm.", STREAM_BLAZE, null),
        EpisodeEntity("vk-s2-e1", "vermilion-keep", 2, 1, "The Eastern Pass", 56, "Spring thaw unlocks a forgotten pass—and awakens a garrison thought lost forever.", STREAM_BUNNY, null),
        EpisodeEntity("vk-s2-e2", "vermilion-keep", 2, 2, "Crown of Smoke", 53, "An uneasy summit fractures when the courier's sealed dispatch arrives empty.", STREAM_ELEPHANTS, null),
        // NIGHT SIGNAL S1
        EpisodeEntity("ns-s1-e1", "night-signal", 1, 1, "03:17 AM", 46, "A coastal lighthouse volunteer records an impossible weather bulletin from tomorrow morning.", STREAM_BLAZE, null),
        EpisodeEntity("ns-s1-e2", "night-signal", 1, 2, "Shortwave Ghost", 45, "Triangulating the transmitter leads two skeptics to a flooded railway relay shed.", STREAM_SINTEL, null),
        EpisodeEntity("ns-s1-e3", "night-signal", 1, 3, "Dead Carrier", 48, "The broadcast goes silent for the first time in nine years right as a blackout hits the bay.", STREAM_ELEPHANTS, null),
        // IRON HARBOR S1
        EpisodeEntity("ih-s1-e1", "iron-harbor", 1, 1, "Berth Nine", 49, "An unregistered container vessel drops anchor under fog with its transponder erased.", STREAM_SINTEL, null),
        EpisodeEntity("ih-s1-e2", "iron-harbor", 1, 2, "Manifest Zero", 50, "Customs seals match a crate listed as destroyed during the 2016 shipyard fire.", STREAM_BUNNY, null)
    )

    fun sampleSubtitles(): List<SubtitleTrackEntity> = listOf(
        SubtitleTrackEntity(
            id = "sub-solaris-en",
            mediaId = "solaris-eclipse",
            langCode = "en",
            label = "English (CC)",
            format = "VTT",
            rawContent = """
                WEBVTT

                00:00:01.000 --> 00:00:05.000
                [Low orbital hum resonating through the glass deck]

                00:00:05.500 --> 00:00:10.500
                MAYA: Station control, do you read beacon four on the horizon?

                00:00:11.000 --> 00:00:16.500
                CONTROL: Negative, Maya. That frequency has been dark since 2019.

                00:00:17.000 --> 00:00:23.000
                MAYA: Then someone just answered us from the rings.

                00:00:24.000 --> 00:00:30.000
                [Signal telemetry pulses rapidly across the console]

                00:00:31.000 --> 00:00:37.000
                MAYA: Lock onto the carrier wave. Archive every frame.
            """.trimIndent()
        ),
        SubtitleTrackEntity(
            id = "sub-solaris-hi",
            mediaId = "solaris-eclipse",
            langCode = "hi",
            label = "Hindi (SRT)",
            format = "SRT",
            rawContent = """
                1
                00:00:01,000 --> 00:00:05,000
                [अंतरिक्ष केंद्र के कांच के डेक में धीमी गूंज]

                2
                00:00:05,500 --> 00:00:10,500
                माया: स्टेशन कंट्रोल, क्या आपको क्षितिज पर बीकन चार मिल रहा है?

                3
                00:00:11,000 --> 00:00:16,500
                कंट्रोल: नहीं माया, वह फ़्रीक्वेंसी 2019 से बंद है।

                4
                00:00:17,000 --> 00:00:23,000
                माया: तो फिर छल्लों के पार से किसी ने अभी जवाब दिया है।
            """.trimIndent()
        ),
        SubtitleTrackEntity(
            id = "sub-monsoon-en",
            mediaId = "monsoon-nocturne",
            langCode = "en",
            label = "English (SRT)",
            format = "SRT",
            rawContent = """
                1
                00:00:01,000 --> 00:00:05,500
                [Heavy monsoon rain drumming on corrugated tin roofs]

                2
                00:00:06,000 --> 00:00:11,000
                KABIR: Play the reel again. Right behind the saxophone solo.

                3
                00:00:11,500 --> 00:00:16,500
                CLAIRE: That isn't static. That's the harbor ferry bell.
            """.trimIndent()
        ),
        SubtitleTrackEntity(
            id = "sub-vermilion-en",
            mediaId = "vermilion-keep",
            langCode = "en",
            label = "English (CC)",
            format = "VTT",
            rawContent = """
                WEBVTT

                00:00:01.000 --> 00:00:06.000
                [Wind howling across the basalt canyon]

                00:00:06.500 --> 00:00:12.000
                ZOYA: Light the high brazier before sunset.

                00:00:12.500 --> 00:00:18.500
                TARIQ: If we do, every rider south of the river will see us.
            """.trimIndent()
        ),
        SubtitleTrackEntity(
            id = "sub-zero-en",
            mediaId = "zero-sector",
            langCode = "en",
            label = "English (VTT)",
            format = "VTT",
            rawContent = """
                WEBVTT

                00:00:01.000 --> 00:00:05.000
                [Distant hover-traffic sweeping through neon fog]

                00:00:05.500 --> 00:00:10.500
                DISPATCH: Drop zone changed to Sector Zero rooftop.

                00:00:11.000 --> 00:00:16.500
                RIYA: Tell them the sky grid went hot two minutes ago.
            """.trimIndent()
        )
    )

    fun sampleSeedProgress(): List<WatchProgressEntity> = listOf(
        WatchProgressEntity(
            userId = "guest",
            mediaId = "solaris-eclipse",
            episodeId = null,
            positionMs = 42_000L,
            durationMs = 734_000L,
            updatedAt = System.currentTimeMillis() - 3_600_000L
        ),
        WatchProgressEntity(
            userId = "guest",
            mediaId = "vermilion-keep",
            episodeId = "vk-s1-e1",
            positionMs = 195_000L,
            durationMs = 653_000L,
            updatedAt = System.currentTimeMillis() - 7_200_000L
        )
    )
}
