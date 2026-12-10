package com.example.jazzlibraryktroomjpcompose.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.jazzlibraryktroomjpcompose.ui.main.MainScreen
import com.example.jazzlibraryktroomjpcompose.ui.tos.TosScreen
import com.example.jazzlibraryktroomjpcompose.ui.tos.TosViewModel
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.example.jazzlibraryktroomjpcompose.ui.theme.Dimens

@Composable
fun RootNavigation() {
    val tosViewModel: TosViewModel = hiltViewModel()
    val isTosAccepted by tosViewModel.isTosAccepted.collectAsState()

    var showTosDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isTosAccepted) {
        if (isTosAccepted == false) {
            //delay(500)
            showTosDialog = true
        }
    }

    // Keep the app gated while acceptance is unknown, while ToS is required,
    // and during the dialog's exit animation.
    val consentGateActive = isTosAccepted != true || showTosDialog

    BackHandler(enabled = consentGateActive) {
        // Do not allow Back to bypass the required consent screen.
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (consentGateActive) {
                        Modifier.clearAndSetSemantics { }
                    } else {
                        Modifier
                    }
                )
        ) {
            MainScreen()
        }

        if (consentGateActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { }
                    )
            )
        }

        if (showTosDialog) {
            TosScreen(
                viewModel = tosViewModel,
                onAccept = {
                    // Called after the acceptance is saved and the dialog fades out.
                    showTosDialog = false
                }
            )
        }
    }
}