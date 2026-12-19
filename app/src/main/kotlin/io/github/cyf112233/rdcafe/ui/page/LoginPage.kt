package io.github.cyf112233.rdcafe.ui.page

import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.asString
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.LoginUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.LoginViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Report
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LoginPage(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LoginViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { LoginViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()

    LaunchedEffect(state) {
        if (state is LoginUiState.Success) {
            onLoggedIn()
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.login_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when (val current = state) {
                LoginUiState.Preparing -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        InfiniteProgressIndicatorCompat(size = 28.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.login_preparing),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                    }
                }

                is LoginUiState.Error -> {
                    LoginErrorContent(
                        message = if (current.error != null) {
                            stringResource(R.string.login_prepare_failed, current.error.asString())
                        } else {
                            stringResource(R.string.login_complete_failed)
                        },
                        onRetry = viewModel::start,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                is LoginUiState.PageError -> {
                    LoginErrorContent(
                        message = stringResource(R.string.login_page_failed, current.message),
                        onRetry = viewModel::start,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                LoginUiState.Success -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        InfiniteProgressIndicatorCompat(size = 28.dp)
                    }
                }

                is LoginUiState.Authorize -> {
                    val url = current.url
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = stringResource(R.string.login_hint),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                        key(url) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { context ->
                                    WebView(context).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                                val cookies = CookieManager.getInstance()
                                                    .getCookie("https://rhythm.cafe")
                                                viewModel.onWebPageFinished(pageUrl.orEmpty(), cookies)
                                            }

                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: WebResourceError?,
                                            ) {
                                                if (request?.isForMainFrame == true) {
                                                    viewModel.onWebPageError(error?.description?.toString().orEmpty())
                                                }
                                            }
                                        }
                                        loadUrl(url)
                                    }
                                },
                                onRelease = { webView ->
                                    webView.stopLoading()
                                    webView.destroy()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = MiuixIcons.Report,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = colors.error,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = colors.onBackgroundVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                color = colors.primary,
                contentColor = colors.onPrimary,
            ),
        ) {
            Text(stringResource(R.string.login_retry), fontWeight = FontWeight.Medium)
        }
    }
}

