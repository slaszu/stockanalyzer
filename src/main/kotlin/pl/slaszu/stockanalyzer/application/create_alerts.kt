package pl.slaszu.stockanalyzer.application

import io.github.oshai.kotlinlogging.KLogger
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import pl.slaszu.blog.application.BlogPostForAlert
import pl.slaszu.recommendation.application.RecommendationForAlert
import pl.slaszu.shared_kernel.domain.alert.AlertModel
import pl.slaszu.shared_kernel.domain.alert.AlertRepository
import pl.slaszu.shared_kernel.domain.stock.StockDto
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto
import pl.slaszu.stockanalyzer.domain.alert.AlertService
import pl.slaszu.stockanalyzer.domain.chart.ChartBuilder
import pl.slaszu.stockanalyzer.domain.chart.ChartPoint
import pl.slaszu.stockanalyzer.domain.chart.ChartProvider
import pl.slaszu.stockanalyzer.domain.publisher.Publisher
import pl.slaszu.stockanalyzer.domain.stock.StockProvider
import pl.slaszu.stockanalyzer.domain.stockanalyzer.Signal
import pl.slaszu.stockanalyzer.domain.stockanalyzer.SignalCheckerSimple
import pl.slaszu.stockanalyzer.domain.stockanalyzer.SignalProvider
import pl.slaszu.stockanalyzer.domain.stockanalyzer.SignalsChecker
import java.time.LocalDateTime
import java.util.*

data class TweetPreview(
    val stockCode: String,
    val stockName: String,
    val price: Float,
    val priceDate: String,
    val tweetText: String,
    val chartPngBase64: String?,
    val chartError: String?,
    val signals: List<String>,
    val hasAllSignals: Boolean,
    val shouldBePublish: Boolean,
    val predictions: Map<Int, Float>,
)

@Service
class CreateAlerts(
    private val stockProvider: StockProvider,
    private val signalProvider: SignalProvider,
    private val alertRepo: AlertRepository,
    private val alertService: AlertService,
    private val chartProvider: ChartProvider,
    private val publisher: Publisher,
    private val recommendationForAlert: RecommendationForAlert,
    private val blogPostForAlert: BlogPostForAlert,
    private val logger: KLogger = KotlinLogging.logger { }
) {
    fun run() {
        val stockCodeList = this.stockProvider.getStockCodeList().also {
            logger.debug { "StockCodeList has ${it.size} qty" }
        }
        val date = LocalDateTime.now()
        val activeAlerts = this.alertRepo.findAlertsActiveBeforeThatDate(date)


        stockCodeList.filter {
            !it.code.isNullOrBlank() // remove if code is null or blank
        }.filter {
            val find = activeAlerts.find { alert ->
                alert.stockCode == it.code
            }
            find == null// remove if active alert for code exists
        }.also {
            logger.debug { "StockCodeList has ${it.size} qty after filter" }
        }.forEach {
            val stockPriceList = this.stockProvider.getStockPriceList(it.code!!)
            val signals = this.signalProvider.getSignals(stockPriceList)
            val signalsChecker = SignalsChecker(signals)
            if (!signalsChecker.hasAll()) {
                logger.debug { "Stock ${it.code} has not all signals, skip" }
                return@forEach
            }

            logger.debug { "Stock ${it.code} has all signals, processing" }

            val alertModel = this.createAlertForStockCode(
                stockCode = it,
                price = stockPriceList.first().price,
                signals = signals
            )

            this.saveAlertAndPublishIfNeeded(alertModel, stockPriceList)
        }
    }

    private fun createAlertForStockCode(stockCode: StockDto, price: Float, signals: Array<Signal>): AlertModel {
        var alertModel = this.alertService.createAlert(
            stock = stockCode,
            price = price,
            signals = signals.map { signal ->
                signal.type.toString()
            }
        )

        alertModel = alertModel.copy(
            predictions = this.recommendationForAlert.getPredictionsMap(alertModel)
        )

        return alertModel
    }

    private fun saveAlertAndPublishIfNeeded(
        alertModelBefore: AlertModel,
        stockPriceList: Array<StockPriceDto>,
        forcePublish: Boolean = false
    ): AlertModel {
        logger.info { "Saving alert: $alertModelBefore" }

        var alertModel = alertModelBefore
        val signalCheckerSimple = SignalCheckerSimple(alertModel.signals)

        if (forcePublish || (alertModel.shouldBePublish() && signalCheckerSimple.hasAll())) {
            logger.info { "Create blog post..." }

            alertModel = alertModel.copy(
                blogLink = this.blogPostForAlert.createNewPost(alertModel)
            )

            logger.debug { "Created tweeter post" }
            alertModel = alertModel.copy(
                tweetId = this.publishAlertAndGetId(alertModel, stockPriceList, forcePublish)
            )
        }

        alertService.persistAlert(alertModel)
        logger.info { "Saved: $alertModel" }

        return alertModel
    }

    fun forcePublishAlertForStockCode(stockCode: String): AlertModel? {
        val stock = this.stockProvider.getStockCodeList()
            .firstOrNull { !it.code.isNullOrBlank() && it.code.equals(stockCode, ignoreCase = true) }
            ?: return null

        val stockPriceList = this.stockProvider.getStockPriceList(stock.code!!)
        if (stockPriceList.isEmpty()) {
            return null
        }

        val signals = this.signalProvider.getSignals(stockPriceList)
        val alertModel = this.createAlertForStockCode(
            stockCode = stock,
            price = stockPriceList.first().price,
            signals = signals
        )

        return this.saveAlertAndPublishIfNeeded(alertModel, stockPriceList, forcePublish = true)
    }

    fun previewTweet(stockCode: String): TweetPreview? {
        val stock = this.stockProvider.getStockCodeList()
            .firstOrNull { !it.code.isNullOrBlank() && it.code.equals(stockCode, ignoreCase = true) }
            ?: return null

        val stockPriceList = this.stockProvider.getStockPriceList(stock.code!!)
        if (stockPriceList.isEmpty()) {
            return null
        }

        val signals = this.signalProvider.getSignals(stockPriceList)
        val signalsChecker = SignalsChecker(signals)

        val alertModel = this.createAlertForStockCode(
            stockCode = stock,
            price = stockPriceList.first().price,
            signals = signals
        )

        val title = this.buildTweetTitle(alertModel)
        val desc = this.buildTweetDescription(alertModel)
        val tweetText = this.publisher.checkText("$title\n$desc")

        var chartPng: ByteArray? = null
        var chartError: String? = null
        try {
            chartPng = ChartBuilder.create(this.chartProvider) {
                this.alert = alertModel
                this.buyPoint = ChartPoint(stockPriceList.first(), alertModel.getBuyPrice(), title)
                this.stockPriceList = stockPriceList
            }.getPng()
        } catch (e: Throwable) {
            logger.error(e) { "Failed to generate preview chart for ${stock.code}" }
            chartError = "${e::class.java.simpleName}: ${e.message}"
        }

        return TweetPreview(
            stockCode = alertModel.stockCode,
            stockName = alertModel.stockName,
            price = alertModel.getBuyPrice(),
            priceDate = stockPriceList.first().date.toString(),
            tweetText = tweetText,
            chartPngBase64 = chartPng?.let { Base64.getEncoder().encodeToString(it) },
            chartError = chartError,
            signals = alertModel.signals,
            hasAllSignals = signalsChecker.hasAll(),
            shouldBePublish = alertModel.shouldBePublish(),
            predictions = alertModel.predictions,
        )
    }

    private fun buildTweetTitle(alert: AlertModel): String = alert.getTitle()

    private fun buildTweetDescription(alert: AlertModel): String =
        alert.getPredicationText() +
                "#${alert.stockCode} #${alert.stockName} #gpwApiSignals"

    private fun publishAlertAndGetId(alert: AlertModel, priceList: Array<StockPriceDto>, forcePublish: Boolean = false): String {

        val pngByteArray = ChartBuilder.create(this.chartProvider) {
            this.alert = alert
            this.buyPoint = ChartPoint(priceList.first(), alert.getBuyPrice(), alert.getTitle())
            this.stockPriceList = priceList
        }.getPng()

        // tweet alert
        return this.publisher.publish(
            pngByteArray,
            this.buildTweetTitle(alert).let { if (forcePublish) "$it [MANUAL]" else it },
            this.buildTweetDescription(alert)
        )
    }
}