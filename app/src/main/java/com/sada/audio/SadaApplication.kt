package com.sada.audio

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.sada.audio.content.CachingDiscoverySource
import com.sada.audio.content.ChannelCatalogRepository
import com.sada.audio.content.ChannelContentRepository
import com.sada.audio.content.FeaturedArtistRepository
import com.sada.audio.content.GlobalSearchRepository
import com.sada.audio.content.HomeDiscoveryRepository
import com.sada.audio.content.HttpSignedManifestFetcher
import com.sada.audio.content.InnerTubeDiscoverySource
import com.sada.audio.content.IslamicAudioPreferencesRepository
import com.sada.audio.content.IslamicContentGateway
import com.sada.audio.content.RegistryRepository
import com.sada.audio.content.RegistryUpdater
import com.sada.audio.content.SadaSearchRepository
import com.sada.audio.data.artwork.ArtworkRepository
import com.sada.audio.data.local.SadaDatabase
import com.sada.audio.data.preferences.SadaPreferences
import com.sada.audio.data.remote.innertube.InnerTubeApiClient
import com.sada.audio.data.repository.MusicRepository
import com.sada.audio.downloads.DownloadManager
import com.sada.audio.playback.MusicPlayerManager
import com.sada.audio.ui.ImageLoaderConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-scoped graph.
 *
 * There is deliberately no account, analytics or remote config. The only network traffic is
 * the existing discovery/resolver provider, artwork, and optional registry updates when a
 * maintainer configures a signed manifest URL.
 */
class SadaApplication : Application(), ImageLoaderFactory {

    lateinit var database: SadaDatabase
        private set

    lateinit var preferences: SadaPreferences
        private set

    lateinit var artworkRepository: ArtworkRepository
        private set

    lateinit var registryRepository: RegistryRepository
        private set

    lateinit var gateway: IslamicContentGateway
        private set

    lateinit var searchRepository: SadaSearchRepository
        private set

    lateinit var channelCatalogRepository: ChannelCatalogRepository
        private set

    lateinit var audioPreferencesRepository: IslamicAudioPreferencesRepository
        private set

    lateinit var channelContentRepository: ChannelContentRepository
        private set

    lateinit var featuredArtistRepository: FeaturedArtistRepository
        private set

    lateinit var globalSearchRepository: GlobalSearchRepository
        private set

    lateinit var homeDiscoveryRepository: HomeDiscoveryRepository
        private set

    lateinit var registryUpdater: RegistryUpdater
        private set

    lateinit var musicRepository: MusicRepository
        private set

    lateinit var playerManager: MusicPlayerManager
        private set

    lateinit var downloadManager: DownloadManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        database = SadaDatabase.getInstance(this)
        preferences = SadaPreferences(this)
        artworkRepository = ArtworkRepository(this, database.trackDao())
        registryRepository = RegistryRepository(this, database.registryDao())
        gateway = IslamicContentGateway(registryRepository)
        channelCatalogRepository = ChannelCatalogRepository(this, preferences)
        audioPreferencesRepository = IslamicAudioPreferencesRepository(
            preferences = preferences,
            catalog = channelCatalogRepository
        )
        val innerTube = InnerTubeApiClient()
        val discoverySource = CachingDiscoverySource(InnerTubeDiscoverySource(innerTube))
        searchRepository = SadaSearchRepository(
            discovery = discoverySource,
            gateway = gateway,
            registry = registryRepository,
            suggestionSource = innerTube::getSuggestions,
            audioPreferences = audioPreferencesRepository,
            catalog = channelCatalogRepository
        )
        homeDiscoveryRepository = HomeDiscoveryRepository(
            discovery = discoverySource,
            gateway = gateway,
            preferences = preferences,
            audioPreferences = audioPreferencesRepository,
            catalog = channelCatalogRepository
        )
        channelContentRepository = ChannelContentRepository(
            client = innerTube,
            gateway = gateway,
            catalog = channelCatalogRepository,
            audioPreferences = audioPreferencesRepository
        )
        featuredArtistRepository = FeaturedArtistRepository(
            catalog = channelCatalogRepository,
            channelContent = channelContentRepository
        )
        globalSearchRepository = GlobalSearchRepository(
            searchRepository = searchRepository,
            catalog = channelCatalogRepository,
            audioPreferences = audioPreferencesRepository
        )
        registryUpdater = RegistryUpdater(
            repository = registryRepository,
            fetcher = HttpSignedManifestFetcher(),
            manifestUrl = BuildConfig.REGISTRY_MANIFEST_URL,
            publicKeyBase64 = BuildConfig.REGISTRY_PUBLIC_KEY
        )
        musicRepository = MusicRepository(database)
        playerManager = MusicPlayerManager(
            context = this,
            database = database,
            preferences = preferences,
            artworkRepository = artworkRepository,
            gateway = gateway,
            repository = musicRepository
        )
        downloadManager = DownloadManager(
            context = this,
            database = database,
            repository = musicRepository,
            streamResolver = playerManager.streamResolver,
            preferences = preferences,
            artworkRepository = artworkRepository,
            gateway = gateway
        )

        appScope.launch {
            channelCatalogRepository.load()
            gateway.updateVerifiedChannels(channelCatalogRepository.verifiedChannelIds())
        }
        appScope.launch {
            registryRepository.ensureSeeded()
            artworkRepository.restoreDownloadedArtwork()
            // Non-blocking, opt-in-at-build-time signed catalog check. A blank URL never
            // performs a request, so local-first builds have no content-policy traffic.
            if (BuildConfig.REGISTRY_MANIFEST_URL.isNotBlank() &&
                BuildConfig.REGISTRY_PUBLIC_KEY.isNotBlank()
            ) {
                runCatching { registryUpdater.update() }
            }
        }
    }

    override fun newImageLoader(): ImageLoader = ImageLoaderConfig.create(this)

    companion object {
        fun from(context: android.content.Context): SadaApplication =
            context.applicationContext as SadaApplication
    }
}
