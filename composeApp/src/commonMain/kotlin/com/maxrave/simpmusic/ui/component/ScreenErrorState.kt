package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.Error
import com.maxrave.simpmusic.ui.icon.Refresh
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.go_back
import simpmusic.composeapp.generated.resources.retry

/**
 * Reusable recoverable error / empty screen component with explicit Retry and Back actions so
 * content screens (Album, Podcast, MoreAlbums, Mood) never kick the user out silently or get stuck blank.
 */
@Composable
fun ScreenErrorState(
    message: String? = null,
    title: String = stringResource(Res.string.error),
    icon: ImageVector = SimpIcons.Error,
    forceDark: Boolean = false,
    onRetry: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (forceDark) Color.Black else MaterialTheme.colorScheme.background
    val contentColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryColor = if (forceDark) Color(0xB3FFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    val buttonContainer = if (forceDark) Color.White else MaterialTheme.colorScheme.onBackground
    val buttonContent = if (forceDark) Color.Black else MaterialTheme.colorScheme.background

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = secondaryColor,
                modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = typo().titleLarge,
                color = contentColor,
                textAlign = TextAlign.Center,
            )
            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = typo().bodyMedium,
                    color = secondaryColor,
                    textAlign = TextAlign.Center,
                )
            }
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = buttonContainer,
                            contentColor = buttonContent,
                        ),
                ) {
                    Icon(
                        imageVector = SimpIcons.Refresh,
                        contentDescription = null,
                        tint = buttonContent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.retry),
                        color = buttonContent,
                    )
                }
            }
            if (onBack != null) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
                ) {
                    Icon(
                        imageVector = SimpIcons.ArrowBackIosNew,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.go_back),
                        color = contentColor,
                    )
                }
            }
        }
    }
}
