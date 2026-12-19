package com.rote.app.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rote.app.R
import com.rote.app.data.Quote
import com.rote.app.data.QuoteRepository
import com.rote.app.data.SettingsStore
import com.rote.app.ui.theme.LocalRoteColors
import com.rote.app.ui.theme.LocalRoteType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current

    val chosen = remember {
        val repo = QuoteRepository(context)
        val store = SettingsStore(context)
        val last = runCatching { runBlocking { store.lastQuoteFlow.first() } }.getOrNull()
        val index = repo.randomIndex(last)
        val quote = repo.quoteAt(index)
        SplashQuote(index = index, quote = quote, sourceLine = repo.sourceLine(quote))
    }

    LaunchedEffect(Unit) {
        runCatching { SettingsStore(context).setLastQuoteIndex(chosen.index) }
    }

    var fading by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Longer quotes stay a little longer so there is time to read them.
        val displayMillis = 3000L + chosen.quote.text.length * 40L
        delay(displayMillis)
        fading = true
        delay(320)
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (fading) 0f else 1f,
        animationSpec = tween(300),
        label = "splashAlpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!finished) {
                    finished = true
                    onFinished()
                }
            }
    ) {
        // Golden-ratio composition: the logo's centre sits on the upper golden point (0.382 H),
        // and the quote starts one logo-height / phi below the logo's bottom edge.
        val logoSize = 160.dp
        val logoCenterY = maxHeight * 0.382f
        val quoteTop = logoCenterY + logoSize / 2 + logoSize / 1.618f
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = logoCenterY - logoSize / 2)
                .size(logoSize)
                .alpha(contentAlpha)
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = quoteTop)
                .fillMaxWidth()
                .padding(horizontal = 36.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val quoteStyle = type.quote.copy(
                fontSize = type.quote.fontSize * 0.8f,
                lineHeight = type.quote.lineHeight * 0.8f
            )
            val sourceStyle = type.quoteSource.copy(
                fontSize = type.quoteSource.fontSize * 0.9f,
                lineHeight = type.quoteSource.lineHeight * 0.9f
            )
            Text(
                text = chosen.quote.text,
                style = quoteStyle,
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = chosen.sourceLine,
                style = sourceStyle,
                color = colors.onBackground.copy(alpha = 0.58f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class SplashQuote(
    val index: Int,
    val quote: Quote,
    val sourceLine: String
)
