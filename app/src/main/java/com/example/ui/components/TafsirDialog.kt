package com.example.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight

@Composable
fun TafsirSourceRequiredDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "যাচাইকৃত তাফসীর উৎস প্রয়োজন",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "আপনার নির্দেশনা অনুযায়ী এই অ্যাপে নিজে থেকে কোনো তাফসীর লেখা বা অনুমান করা হয়নি।\n\nতাফসীর যুক্ত করতে দয়া করে একটি যাচাইকৃত তাফসীর API লিংক বা JSON ফাইল সরবরাহ করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("tafsir_dialog_ok_button")
            ) {
                Text("বুঝেছি")
            }
        }
    )
}
