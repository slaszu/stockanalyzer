package pl.slaszu.recommendation.infrastructure

import kotlinx.datetime.LocalDate
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import pl.slaszu.recommendation.domain.StockProvider
import pl.slaszu.recommendation.domain.StockVector
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto
import pl.slaszu.shared_kernel.domain.toUri
import pl.slaszu.shared_kernel.infrastructure.stock.StockApiParams

@Service
class RecommendationStockProvider(
    private val restClient: RestClient,
    private val params: StockApiParams
) : StockProvider {

    override fun getLastStockPriceList(stockCode: String, dateTo: LocalDate): Array<StockPriceDto> {
        return restClient.get()
            .uri(params.url.toUri("/stocks/prices/$stockCode/to/$dateTo?qty=${StockVector.VECTOR_SIZE}"))
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }
}