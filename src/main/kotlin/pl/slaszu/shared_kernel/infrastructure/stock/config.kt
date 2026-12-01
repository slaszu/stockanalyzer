package pl.slaszu.shared_kernel.infrastructure.stock

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestTemplate

@ConfigurationProperties(prefix = "stock-api")
data class StockApiParams(val url: String) {

}

@ConfigurationProperties(prefix = "stockanalyzer")
data class StockAnalyzerParams(val env: String) {

}

@Configuration("stockBeans")
class Beans(val params: StockApiParams) {

    init {
        val logger = KotlinLogging.logger { }
        logger.debug { params }
    }


    @Bean
    fun getRestTemplate(): RestTemplate {
        return RestTemplate()
    }
}