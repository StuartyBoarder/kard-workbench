package io.github.stuartyboarder.kardworkbench.emv.internal

import com.github.devnied.emvnfccard.parser.EmvTemplate
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory

internal class EmvOperationsAdapter(
    private val log: CardLog,
    readerManager: ReaderManager = ReaderManagerFactory.readerManager(log),
) : EmvOperations {
    private val template: EmvTemplate =
        EmvTemplate
            .Builder()
            .setProvider(KardReaderProvider(readerManager))
            .setConfig(
                EmvTemplate
                    .Config()
                    .setContactLess(true)
                    .setReadAllAids(false)
                    .setReadTransactions(false)
                    .setReadAt(false)
                    .setReadCplc(false),
            ).setTerminal(TransitTerminal())
            .build()

    override fun readCard(): ReadEmvCardResult =
        runCatching {
            val start = System.currentTimeMillis()
            val emvCard = template.readEmvCard()
            val end = System.currentTimeMillis()
            log.logIf(LogItem.EMV) {
                line("PAN: ${emvCard.cardNumber}")
                line("Type: ${emvCard.type}")
                line("Read time: ${end - start}ms")
            }
            ReadEmvCardResult.Success(emvCard)
        }.getOrElse(::failure)

    private fun failure(e: Throwable) = ReadEmvCardResult.Failure(e.message ?: "Error reading EMV card")
}
