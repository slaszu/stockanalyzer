package pl.slaszu.recommendation.infrastructure

import kotlinx.datetime.LocalDate
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import pl.slaszu.recommendation.domain.StockProvider
import pl.slaszu.recommendation.domain.StockVector
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto

@Service
class RecommendationStockProvider(
    @Qualifier("stockApiRestClient")
    private val restClient: RestClient
) : StockProvider {

    override fun getLastStockPriceList(stockCode: String, dateTo: LocalDate): Array<StockPriceDto> {
        return restClient.get()
            .uri(
                "/stocks/prices/{stockCode}/to/{dateTo}?qty={qty}",
                stockCode,
                dateTo,
                StockVector.VECTOR_SIZE
            )
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }
}