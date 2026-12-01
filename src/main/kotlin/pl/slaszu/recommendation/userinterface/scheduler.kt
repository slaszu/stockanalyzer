package pl.slaszu.recommendation.userinterface

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import pl.slaszu.recommendation.domain.RecommendationRepositoryFillService
import pl.slaszu.shared_kernel.infrastructure.stock.StockAnalyzerParams

@Service
class SchedulerRecommendation(
    val stockAnalyzerParams: StockAnalyzerParams,
    val recommendationRepositoryFillService: RecommendationRepositoryFillService
) {

    private val logger = KotlinLogging.logger { }

    @Scheduled(cron = "0 * * * * *")
    fun runTest() {
        logger.info { "SchedulerRecommendation:runTest do nothing" }
    }

    @Scheduled(cron = "0 * * * * *")
    fun runCreateRecommendationDb() {
        if (stockAnalyzerParams.env != "prod") {
            logger.info { "SchedulerRecommendation:runCreateRecommendationDb skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
            return
        }
        logger.info { "SchedulerRecommendation:runCreateRecommendationDb" }
        this.recommendationRepositoryFillService.createAndFillRepositoryIfNotExists()
    }
}
