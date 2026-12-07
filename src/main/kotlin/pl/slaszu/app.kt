package pl.slaszu

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.info.BuildProperties
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling
import pl.slaszu.blog.infrastructure.BloggerConfig
import pl.slaszu.recommendation.infrastructure.QdrantConfig
import pl.slaszu.shared_kernel.domain.alert.AlertRepository
import pl.slaszu.shared_kernel.infrastructure.stock.StockAnalyzerParams
import pl.slaszu.shared_kernel.infrastructure.stock.StockApiParams
import pl.slaszu.stockanalyzer.infrastructure.publisher.TwitterConfig

@SpringBootApplication
@EnableMongoRepositories
@EnableConfigurationProperties(
    StockApiParams::class, TwitterConfig::class, QdrantConfig::class, StockAnalyzerParams::class, BloggerConfig::class
)
@EnableScheduling
@EnableAsync
class App

fun main(args: Array<String>) {
    runApplication<App>(*args)

    println("Hello world")
}

@Configuration
class ProdBeans {

    @Bean
    @Order(2)
    fun testMongoConnection(
        stockAnalyzerParams: StockAnalyzerParams,
        buildProperty: BuildProperties,
        alertRepo: AlertRepository,
        @Value("\${spring.mongodb.uri}") mongoUrl: String
    ): ApplicationRunner {
        return ApplicationRunner {

            if (stockAnalyzerParams.env == "test") {
                println("testMongoConnection skipped (stockanalyzer.env=${stockAnalyzerParams.env})")
                return@ApplicationRunner
            }

            buildProperty.forEach {
                println("${it.key} => ${it.value}")
            }
            println(stockAnalyzerParams)

            println("$mongoUrl")
            val findAll = alertRepo.findAll()
            println("Mongo test, alert models find ${findAll.size} qty")
        }
    }
}