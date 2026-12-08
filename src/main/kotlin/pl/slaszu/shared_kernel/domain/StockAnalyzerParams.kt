package pl.slaszu.shared_kernel.domain

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "stockanalyzer")
data class StockAnalyzerParams(val env: String)