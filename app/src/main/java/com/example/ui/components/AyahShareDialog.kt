package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AyahEntity
import com.example.data.model.SurahBengaliNames
import com.example.data.model.SurahEntity
import com.example.data.model.toBengaliDigits
import com.example.share.AyahImageShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AyahShareImageDialog(
    surah: SurahEntity,
    ayah: AyahEntity,
    onSharePlainText: () -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember(surah.number, ayah.ayahNumber) { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }

    LaunchedEffect(surah.number, ayah.ayahNumber, ayah.textAr, ayah.textBn) {
        val bmp = withContext(Dispatchers.Default) {
            AyahImageShareHelper.renderAyahCardBitmap(
                context = context,
                surahNumber = surah.number,
                surahNameBn = SurahBengaliNames.displayName(surah.number, surah.nameBn),
                surahNameAr = surah.nameAr,
                ayahNumber = ayah.ayahNumber,
                textAr = ayah.textAr,
                textBn = ayah.textBn
            )
        }
        previewBitmap = bmp
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "আয়াত শেয়ার (${toBengaliDigits(surah.number)}:${toBengaliDigits(ayah.ayahNumber)})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val bmp = previewBitmap
                if (bmp == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "আয়াত শেয়ার প্রিভিউ ছবি",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Button(
                    onClick = {
                        val current = previewBitmap ?: return@Button
                        isSharing = true
                        scope.launch {
                            val title = "${surah.nameBn.ifBlank { "সূরা ${toBengaliDigits(surah.number)}" }} : আয়াত ${toBengaliDigits(ayah.ayahNumber)}"
                            AyahImageShareHelper.saveAndShareBitmap(
                                context = context,
                                bitmap = current,
                                surahNumber = surah.number,
                                ayahNumber = ayah.ayahNumber,
                                shareTitle = title
                            ).onFailure { err ->
                                onError(err.localizedMessage ?: "ছবি শেয়ার করা যায়নি।")
                            }
                            isSharing = false
                            onDismiss()
                        }
                    },
                    enabled = previewBitmap != null && !isSharing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_ayah_image_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ছবি হিসেবে শেয়ার করুন")
                }

                OutlinedButton(
                    onClick = {
                        onSharePlainText()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_ayah_text_button")
                ) {
                    Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("টেক্সট হিসেবে শেয়ার করুন")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
