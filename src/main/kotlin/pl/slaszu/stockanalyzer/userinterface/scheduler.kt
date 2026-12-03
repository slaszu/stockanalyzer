package pl.slaszu.stockanalyzer.userinterface

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import pl.slaszu.shared_kernel.infrastructure.stock.StockAnalyzerParams
import pl.slaszu.stockanalyzer.application.CloseAlerts
import pl.slaszu.stockanalyzer.application.CreateAlerts

val logger = KotlinLogging.logger { }

@Service
class Scheduler(
    val stockAnalyzerParams: StockAnalyzerParams,
    val createAlerts: CreateAlerts,
    val closeAlerts: CloseAlerts,
) {

    @Scheduled(cron = "0 * * * * *")
    fun runTest() {
        logger.info { "Scheduler:runTest do nothing" }
    }

    @Scheduled(cron = "0 0,15,30,45 9-17 * * MON-FRI")
    fun runCreateAlert() {
        if (stockAnalyzerParams.env != "prod") {
            logger.info { "Scheduler:runCreateAlert skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
            return
        }
        logger.info { "Scheduler:runCreateAlert" }
        this.createAlerts.run()
    }

    @Scheduled(cron = "15 5,20,35,50 9-17 * * MON-FRI")
    fun runCheckAlerts7() {
        if (stockAnalyzerParams.env != "prod") {
            logger.info { "Scheduler:runCheckAlerts7 skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
            return
        }
        logger.info { "Scheduler:runCheckAlerts 7 andClose=false" }
        this.closeAlerts.runForDaysAfter(7,true)
    }

//    @Scheduled(cron = "30 10,25,40,55 9-17 * * MON-FRI")
//    fun runCheckAlerts14() {
//        if (stockAnalyzerParams.env != "prod") {
//            logger.info { "Scheduler:runCheckAlerts14 skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
//            return
//        }
//        logger.info { "Scheduler:runCheckAndCloseAlerts 14 andClose=false" }
//        this.closeAlerts.runForDaysAfter(14)
//    }
//
//    @Scheduled(cron = "45 10,25,40,55 9-17 * * MON-FRI")
//    fun runCheckAlerts30AndClose() {
//        if (stockAnalyzerParams.env != "prod") {
//            logger.info { "Scheduler:runCheckAlerts30AndClose skipped (stockanalyzer.env=${stockAnalyzerParams.env})" }
//            return
//        }
//        logger.info { "Scheduler:runCheckAndCloseAlerts 30 andClose=true" }
//        this.closeAlerts.runForDaysAfter(30, true)
//    }
}
