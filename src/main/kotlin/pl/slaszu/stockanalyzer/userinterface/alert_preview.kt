package pl.slaszu.stockanalyzer.userinterface

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.HtmlUtils
import pl.slaszu.shared_kernel.domain.alert.AlertModel
import pl.slaszu.shared_kernel.domain.roundTo
import pl.slaszu.stockanalyzer.application.CreateAlerts

@RestController
class AlertPreviewController(
    private val createAlerts: CreateAlerts
) {

    @Operation(
        summary = "Podgląd treści alertu dla spółki (bez wysyłania do X.com)",
        description = "Generuje podgląd HTML alertu i wykresu na podstawie ostatnich danych dla podanego stock_code. " +
                "Pomija warunki signalsChecker.hasAll() oraz shouldBePublish(), nie zapisuje alertu w bazie, " +
                "nie tworzy posta na blogu i nie wysyła niczego do X.com."
    )
    @GetMapping("/api/stocks/{stockCode}/alert-preview", produces = [MediaType.TEXT_HTML_VALUE])
    fun previewAlert(
        @Parameter(description = "Kod spółki (np. CDR, PKO)", example = "CDR")
        @PathVariable stockCode: String
    ): String {
        val preview = createAlerts.previewTweet(stockCode)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Nie znaleziono spółki lub notowań dla stock_code=$stockCode"
            )

        val escapedText = HtmlUtils.htmlEscape(preview.tweetText)
        val escapedName = HtmlUtils.htmlEscape(preview.stockName)
        val escapedCode = HtmlUtils.htmlEscape(preview.stockCode)
        val signalsText = if (preview.signals.isEmpty()) {
            "brak"
        } else {
            HtmlUtils.htmlEscape(preview.signals.joinToString(", "))
        }

        val chartSection = when {
            preview.chartPngBase64 != null ->
                """<img src="data:image/png;base64,${preview.chartPngBase64}" alt="Wykres $escapedCode" style="max-width:100%;height:auto;border:1px solid #ddd;border-radius:8px;" />"""

            preview.chartError != null ->
                """<p style="color:#b00020;"><strong>Błąd generowania wykresu:</strong> ${HtmlUtils.htmlEscape(preview.chartError)}</p>"""

            else -> ""
        }

        return """
            <!DOCTYPE html>
            <html lang="pl">
            <head>
              <meta charset="UTF-8" />
              <title>Podgląd tweeta - $escapedCode</title>
              <style>
                body { font-family: system-ui, -apple-system, sans-serif; max-width: 840px; margin: 24px auto; padding: 0 16px; color: #111; }
                .tweet { border: 1px solid #cfd9de; border-radius: 12px; padding: 16px; background: #fff; }
                .tweet pre { white-space: pre-wrap; font-family: inherit; font-size: 16px; margin: 0 0 16px 0; }
                .meta { margin-top: 16px; padding: 12px; background: #f5f8fa; border-radius: 8px; font-size: 14px; }
                .badge { display: inline-block; padding: 2px 8px; border-radius: 12px; font-size: 12px; font-weight: 600; background: #e8f5e9; color: #2e7d32; }
                .badge.false { background: #ffebee; color: #c62828; }
              </style>
            </head>
            <body>
              <h2>Podgląd tweeta: $escapedName ($escapedCode)</h2>
              <p><em>Tryb podglądu — wiadomość NIE została wysłana do X.com ani zapisana w bazie.</em></p>
              <div class="tweet">
                <pre>$escapedText</pre>
                $chartSection
              </div>
              <div class="meta">
                <div><strong>Cena z dnia ${HtmlUtils.htmlEscape(preview.priceDate)}:</strong> ${preview.price} PLN</div>
                <div><strong>signalsChecker.hasAll():</strong> <span class="badge ${preview.hasAllSignals}">${preview.hasAllSignals}</span></div>
                <div><strong>Wykryte sygnały:</strong> $signalsText</div>
                <div><strong>alert.shouldBePublish():</strong> <span class="badge ${preview.shouldBePublish}">${preview.shouldBePublish}</span></div>
                <div><strong>Predykcje:</strong> ${
            if (preview.predictions.isEmpty()) "brak" else HtmlUtils.htmlEscape(
                preview.predictions.entries.joinToString(", ") { "${it.key} dni: ${it.value.roundTo(2)}%" })
        }</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    @Operation(
        summary = "Wymusza publikację alertu dla spółki (wysyła do X.com)",
        description = "Wymusza publikację alertu dla podanego stock_code, niezależnie od warunków signalsChecker.hasAll() oraz shouldBePublish(). " +
                "Tworzy wpis na blogu, zapisuje alert w bazie i wysyła wiadomość do X.com."
    )
    @GetMapping("/api/stocks/{stockCode}/force-publish-alert", produces = [MediaType.APPLICATION_JSON_VALUE])

    fun forcePublishAlert(
        @Parameter(description = "Kod spółki (np. CDR, PKO)", example = "CDR")
        @PathVariable stockCode: String
    ): AlertModel? {

        val alert = createAlerts.forcePublishAlertForStockCode(stockCode)
            ?: throw ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Nie udało się wymusić publikacji alertu dla stock_code=$stockCode"
            )

        return alert
    }
}
