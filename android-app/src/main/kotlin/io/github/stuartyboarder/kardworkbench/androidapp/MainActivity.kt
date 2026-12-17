package io.github.stuartyboarder.kardworkbench.androidapp

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import io.github.stuartyboarder.kardworkbench.android.api.androidNfcReaderManager
import io.github.stuartyboarder.kardworkbench.androidapp.databinding.ActivityMainBinding
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var nfcAdapter: NfcAdapter? = null

    private val readerCallback =
        NfcAdapter.ReaderCallback { tag ->
            val text = readTag(tag)
            runOnUiThread { binding.resultText.text = text }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        binding.statusText.text =
            if (nfcAdapter == null) getString(R.string.nfc_not_available) else getString(R.string.waiting_for_tag)
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableReaderMode(
            this,
            readerCallback,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null,
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    private fun readTag(tag: Tag): String {
        val readerManager = androidNfcReaderManager(tag)
        readerManager.connect("")
        val operations = EmvOperations(CardLog(), { ReaderMode.REAL }, readerManager)
        return formatNfcReadResult(operations.readCard())
    }
}
