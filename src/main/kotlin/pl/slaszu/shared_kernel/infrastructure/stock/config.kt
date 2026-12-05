package pl.slaszu.shared_kernel.infrastructure.stock

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient
import pl.slaszu.shared_kernel.domain.stock.StockDto
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto
import java.time.Duration

@ConfigurationProperties(prefix = "stock-api")
data class StockApiParams(
    val url: String,
    val username: String? = null,
    val password: String? = null
) {
    override fun toString(): String =
        "StockApiParams(url='$url', username='$username', password='***')"
}

@ConfigurationProperties(prefix = "stockanalyzer")
data class StockAnalyzerParams(val env: String)

@Configuration("stockBeans")
@RegisterReflectionForBinding(StockDto::class, StockPriceDto::class)
class Beans(private val params: StockApiParams) {

    private val logger = KotlinLogging.logger { }

    init {
        logger.debug { params }
    }

    @Bean
    fun stockApiRestClient(builder: RestClient.Builder): RestClient {
        val requestFactory = SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(Duration.ofSeconds(5))
            setReadTimeout(Duration.ofSeconds(15))
        }

        val configuredBuilder = builder
            .requestFactory(requestFactory)
            .baseUrl(params.url)

        val user = params.username
        val password = params.password
        if (!user.isNullOrBlank() && !password.isNullOrEmpty()) {
            configuredBuilder.defaultHeaders { headers ->
                headers.setBasicAuth(user, password)
            }
        }

        return configuredBuilder.build()
    }
}