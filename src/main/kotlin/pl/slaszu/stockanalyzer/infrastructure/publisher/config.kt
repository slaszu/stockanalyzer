package pl.slaszu.stockanalyzer.infrastructure.publisher

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.redouane59.twitter.TwitterClient
import io.github.redouane59.twitter.dto.tweet.*
import io.github.redouane59.twitter.signature.TwitterCredentials
import org.springframework.aot.hint.MemberCategory
import org.springframework.aot.hint.RuntimeHints
import org.springframework.aot.hint.RuntimeHintsRegistrar
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.ImportRuntimeHints
import org.springframework.context.annotation.Primary
import pl.slaszu.shared_kernel.domain.StockAnalyzerParams
import pl.slaszu.stockanalyzer.domain.publisher.Publisher


@ConfigurationProperties(prefix = "twitter-config")
data class TwitterConfig(
    val apiKey: String,
    val apiSecretKey: String,
    val accessToken: String,
    val accessTokenSecret: String
)

@Configuration("twitterBeans")
@ImportRuntimeHints(TwitterRuntimeHints::class)
class Beans {

    @Bean
    fun getTwitterClient(twitterConfig: TwitterConfig): TwitterClient {

        val logger = KotlinLogging.logger { }
        logger.debug { twitterConfig.toString() }

        val credentials = TwitterCredentials.builder()
            .apiKey(twitterConfig.apiKey)
            .accessToken(twitterConfig.accessToken)
            .apiSecretKey(twitterConfig.apiSecretKey)
            .accessTokenSecret(twitterConfig.accessTokenSecret)
            .build()

        return TwitterClient(credentials)
    }

    @Bean
    @Primary
    fun getPublisher(
        stockAnalyzerParams: StockAnalyzerParams,
        twitterPublisher: TwitterPublisher,
        testPublisher: TestPublisher
    ): Publisher {
        if (stockAnalyzerParams.env == "prod") {
            return twitterPublisher
        } else {
            return testPublisher
        }
    }

}

class TwitterRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        val jacksonTypes = listOf(
            // Media upload response, including the optional asynchronous processing fields.
            UploadMediaResponse::class.java,
            UploadMediaProcessingInfo::class.java,
            UploadMediaProcessingError::class.java,
            // postTweet() request body. These types also use Lombok builders.
            TweetParameters::class.java,
            TweetParameters.TweetParametersBuilder::class.java,
            TweetParameters.Media::class.java,
            TweetParameters.Media.MediaBuilder::class.java,
            TweetParameters.Poll::class.java,
            TweetParameters.Poll.PollBuilder::class.java,
            TweetParameters.Reply::class.java,
            TweetParameters.Reply.ReplyBuilder::class.java,
            Geo::class.java,
            ReplySettings::class.java,
            // postTweet() deserializes its response into TweetV2.
            TweetV2::class.java,
            TweetV2.TweetV2Builder::class.java,
            TweetV2.TweetData::class.java,
            TweetV2.TweetData.TweetDataBuilder::class.java,
            TweetV2.Includes::class.java,
            TweetV2.Includes.IncludesBuilder::class.java,
            TweetV2.ReferencedTweetDTO::class.java,
            TweetV2.TweetPublicMetricsDTO::class.java,
            TweetV2.EntitiesV2::class.java,
            TweetV2.BaseEntityV2::class.java,
            TweetV2.TextBaseEntityV2::class.java,
            TweetV2.UrlEntityV2::class.java,
            TweetV2.HashtagEntityV2::class.java,
            TweetV2.UserMentionEntityV2::class.java,
            TweetV2.CashtagEntityV2::class.java,
            TweetV2.MediaEntityV2::class.java,
            TweetV2.Place::class.java,
            TweetV2.Place.Geo::class.java,
            TweetV2.MediaPublicMetricsDTO::class.java,
            TweetV2.Variant::class.java,
        )

        jacksonTypes.forEach { type ->
            hints.reflection().registerType(
                type,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.DECLARED_FIELDS,
                MemberCategory.INVOKE_DECLARED_METHODS,
            )
        }
    }
}
