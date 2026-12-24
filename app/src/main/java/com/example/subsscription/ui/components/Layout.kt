package com.example.subsscription.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.subsscription.ui.theme.Ws

/** ระยะเว้นล่างให้พ้นแถบเมนูลอย */
val FloatingBarSpace = 120.dp

@Composable
fun GradientBackground(content: @Composable () -> Unit) {
    val c = Ws.colors
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))) { content() }
}

/** พื้นที่หน้าจอ: พื้นไล่สี เลื่อนได้ ระยะขอบ 20dp */
@Composable
fun ScreenColumn(
    snackbar: SnackbarHostState? = null,
    bottomSpace: Dp = FloatingBarSpace,
    content: @Composable ColumnScope.() -> Unit,
) {
    GradientBackground {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = bottomSpace),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
            if (snackbar != null) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomSpace))
        }
    }
}
