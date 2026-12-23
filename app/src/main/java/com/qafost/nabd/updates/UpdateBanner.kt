package com.qafost.nabd.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import kotlinx.coroutines.launch

/** The bar that appears the moment a newer release is found, on every screen. */
@Composable
fun UpdateBanner() {
    val latest = UpdateCenter.latest ?: return
    val progress = UpdateCenter.progress
    val c = NabdTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.card)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "في تحديث جديد ${latest.versionName}",
                    color = c.text,
                    fontFamily = Kufi,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Text(
                    if (progress != null) "بيتنزّل ${(progress * 100).toInt()}%" else "اضغط وحدّث من غير ما تفتح المتصفح",
                    color = c.dim,
                    fontFamily = Kufi,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                if (progress != null) "${(progress * 100).toInt()}%" else "حدّث",
                color = Pink,
                fontFamily = Kufi,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = progress == null) {
                        scope.launch { UpdateCenter.downloadAndInstall(context) }
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        if (UpdateCenter.status.isNotBlank()) {
            Text(UpdateCenter.status, color = c.dim, fontFamily = Kufi, fontSize = 11.sp)
        }
    }
}
