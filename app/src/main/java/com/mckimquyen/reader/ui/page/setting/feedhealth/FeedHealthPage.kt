package com.mckimquyen.reader.ui.page.setting.feedhealth

import com.mckimquyen.reader.ui.page.setting.SelfSignedTrustSwitch
import android.app.Activity
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.mckimquyen.reader.R
import com.mckimquyen.reader.domain.model.feed.FeedErrorType
import com.mckimquyen.reader.ui.component.base.BaseScaffold
import com.mckimquyen.reader.ui.component.base.settingsPageContainerColor
import com.mckimquyen.reader.ui.component.base.FeedbackIconButton
import com.mckimquyen.reader.ui.theme.palette.onLight

@Composable
fun FeedHealthPage(
    navController: NavHostController,
    activity: Activity,
    viewModel: FeedHealthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    // Read so a change of an exception redraws the switches (the value itself comes from isSelfSignedTrusted below).
    @Suppress("UNUSED_VARIABLE") val trustVersion by viewModel.trustVersion.collectAsState()

    BaseScaffold(
        containerColor = settingsPageContainerColor(),
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
            ) {
                navController.popBackStack()
            }
        },
        content = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.feed_health_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.feed_health_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                if (uiState.items.isEmpty() && !uiState.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.feed_health_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }

                items(uiState.items, key = { it.feed.id }) { item ->
                    FeedHealthCard(
                        item = item,
                        onRetry = { viewModel.retryFeed(item.feed.id) },
                        trustSelfSigned = viewModel.isSelfSignedTrusted(item.feed.url),
                        onTrustSelfSignedChange = { viewModel.setSelfSignedTrusted(item.feed.id, item.feed.url, it) },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    )
}

@Composable
fun FeedHealthCard(
    item: FeedHealthItem,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    trustSelfSigned: Boolean = false,
    onTrustSelfSignedChange: (Boolean) -> Unit = {},
) {
    val isFailing = item.record?.isFailing == true
    val cardBg = if (isFailing) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        // Three lines: with the status badge beside it, one line cut a long source name to a few letters at a 1.3x system font. The URL below stays one line.
                        text = item.feed.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.feed.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FeedHealthStatusBadge(isFailing = isFailing, errorType = item.record?.lastErrorType)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Diagnostic information
            val lastSuccessStr = item.record?.lastSuccessTime?.let {
                DateUtils.getRelativeTimeSpanString(it).toString()
            } ?: stringResource(R.string.feed_health_never)

            Text(
                text = stringResource(R.string.feed_health_last_sync, lastSuccessStr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            item.record?.lastLatencyMs?.let { latency ->
                Text(
                    text = stringResource(R.string.feed_health_latency, latency),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isFailing && !item.record?.lastErrorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.record?.lastErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // The server's certificate was rejected: let the user allow this one host (and only it), then retry.
            if (item.record?.lastErrorType == FeedErrorType.CERTIFICATE) {
                Spacer(modifier = Modifier.height(8.dp))
                SelfSignedTrustSwitch(checked = trustSelfSigned, onCheckedChange = onTrustSelfSignedChange)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    enabled = !item.isRetrying,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    if (item.isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = stringResource(R.string.feed_health_retry_now),
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

/** One localized label per failing type; the raw enum name used to be printed in every language. */
@StringRes
internal fun feedErrorLabelRes(type: FeedErrorType?): Int = when (type) {
    FeedErrorType.HTTP -> R.string.feed_health_error_http
    FeedErrorType.PARSER -> R.string.feed_health_error_parser
    FeedErrorType.TIMEOUT -> R.string.feed_health_error_timeout
    FeedErrorType.NETWORK -> R.string.feed_health_error_network
    FeedErrorType.CERTIFICATE -> R.string.feed_health_error_certificate
    FeedErrorType.NONE, null -> R.string.feed_health_error_unknown
}

@Composable
private fun FeedHealthStatusBadge(
    isFailing: Boolean,
    errorType: FeedErrorType?,
) {
    val (badgeBg, badgeText, badgeColor) = if (isFailing) {
        Triple(
            MaterialTheme.colorScheme.errorContainer,
            stringResource(feedErrorLabelRes(errorType)),
            MaterialTheme.colorScheme.onErrorContainer
        )
    } else {
        Triple(
            Color(0xFFE8F5E9),
            stringResource(R.string.feed_health_healthy),
            Color(0xFF2E7D32)
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeBg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isFailing) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
            )
        }
    }
}
