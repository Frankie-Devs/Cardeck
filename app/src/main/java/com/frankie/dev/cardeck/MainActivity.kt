// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.frankie.dev.cardeck.transfer.CardTransferProtocol
import com.frankie.dev.cardeck.ui.CardeckApp
import com.frankie.dev.cardeck.ui.viewmodel.CardeckViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CardeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            CardeckApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            if (uri.scheme.equals(CardTransferProtocol.SCHEME, ignoreCase = true)) {
                viewModel.handleTransferQrPayload(uri.toString())
            } else {
                viewModel.requestImportCard(uri)
            }
        }
    }
}
