package pl.slaszu.stockanalyzer.infrastructure.stock

import kotlinx.datetime.LocalDate
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import pl.slaszu.shared_kernel.domain.stock.StockDto
import pl.slaszu.shared_kernel.domain.stock.StockPriceDto
import pl.slaszu.shared_kernel.domain.toUri
import pl.slaszu.shared_kernel.infrastructure.stock.StockApiParams
import pl.slaszu.stockanalyzer.domain.stock.StockProvider

@Service
class StockProviderRestClient(
    private val restClient: RestClient,
    private val params: StockApiParams
) : StockProvider {

    override fun getStockCodeList(): Array<StockDto> {
        return restClient.get()
            .uri(params.url.toUri("/stocks"))
            .retrieve()
            .body(Array<StockDto>::class.java)
            ?: emptyArray()
    }

    override fun getStockPriceList(stockCode: String): Array<StockPriceDto> {
        return restClient.get()
            .uri(params.url.toUri("/stocks/prices/$stockCode?qty=400"))
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }

    override fun getLastStockPriceList(stockCode: String, dateTo: LocalDate): Array<StockPriceDto> {
        return restClient.get()
            .uri(params.url.toUri("/stocks/prices/$stockCode/to/$dateTo?qty=400"))
            .retrieve()
            .body(Array<StockPriceDto>::class.java)
            ?: emptyArray()
    }
}