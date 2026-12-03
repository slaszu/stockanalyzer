package pl.slaszu.stockanalyzer.infrastructure.stock

import kotlinx.datetime.LocalDate
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import pl.slaszu.shared_kernel.domain.stock.StockDto
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto
import pl.slaszu.stockanalyzer.domain.stock.StockProvider

@Service
class StockProviderRestClient(
    @Qualifier("stockApiRestClient")
    private val restClient: RestClient
) : StockProvider {

    override fun getStockCodeList(): Array<StockDto> {
        return restClient.get()
            .uri("/stocks")
            .retrieve()
            .body(Array<StockDto>::class.java)
            ?: emptyArray()
    }

    override fun getStockPriceList(stockCode: String): Array<StockPriceDto> {
        return restClient.get()
            .uri("/stocks/prices/{stockCode}?qty={qty}", stockCode, 400)
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }

    override fun getLastStockPriceList(stockCode: String, dateTo: LocalDate): Array<StockPriceDto> {
        return restClient.get()
            .uri("/stocks/prices/{stockCode}/to/{dateTo}?qty={qty}", stockCode, dateTo, 400)
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }
}