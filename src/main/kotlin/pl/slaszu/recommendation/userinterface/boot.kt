package pl.slaszu.recommendation.userinterface

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import pl.slaszu.recommendation.domain.RecommendationRepositoryFillService
import pl.slaszu.shared_kernel.infrastructure.stock.StockAnalyzerParams

@Configuration
class RecommendationBoot(
    private val stockAnalyzerParams: StockAnalyzerParams,
    private val recommendationRepositoryFillService: RecommendationRepositoryFillService
) {
    private val logger = KotlinLogging.logger { }

    @Bean
    @Order(1)
    fun createCollectionIfNotExists(): ApplicationRunner =
        ApplicationRunner {
            if (stockAnalyzerParams.env == "test") {
                logger.info { "RecommendationBoot:createCollectionIfNotExists skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
                return@ApplicationRunner
            }
            logger.info { "RecommendationBoot:createCollectionIfNotExists" }
            this.recommendationRepositoryFillService.createAndFillRepositoryIfNotExists()
        }
}