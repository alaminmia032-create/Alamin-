package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.toBengaliDigits
import com.example.ui.components.BrandLogoImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPrivacyScreen(
    branding: AppBrandingConfig,
    releaseInfo: AppReleaseInfoConfig,
    hasUpdateAvailable: Boolean,
    onShareApp: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenUpdateDownload: () -> Unit,
    onOpenContactEmail: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Text(
                        text = "প্রাইভেসি পলিসি ও অ্যাপ সম্পর্কে",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrandLogoImage(
                            logoUrl = branding.logoUrl,
                            contentDescription = branding.appName,
                            modifier = Modifier.size(72.dp)
                        )
                        Text(
                            text = branding.appName.ifBlank { stringResource(R.string.app_full_name) },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "ভার্সন: v${BuildConfig.VERSION_NAME} (কোড ${toBengaliDigits(BuildConfig.VERSION_CODE)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onShareApp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("শেয়ার")
                            }
                            Button(
                                onClick = onOpenFeedback,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_feedback_button")
                            ) {
                                Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ফিডব্যাক")
                            }
                        }
                    }
                }

                if (hasUpdateAvailable) {
                    PolicySectionCard(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "নতুন আপডেট পাওয়া গেছে (v${releaseInfo.latestVersionName.ifBlank { releaseInfo.latestVersionCode.toString() }})"
                    ) {
                        if (releaseInfo.updateMessage.isNotBlank()) {
                            Text(releaseInfo.updateMessage, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onOpenUpdateDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("about_update_download_button")
                        ) {
                            Text("আপডেট ডাউনলোড করুন")
                        }
                    }
                }

                PolicySectionCard(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "এই অ্যাপ কোন তথ্য ব্যবহার করে"
                ) {
                    BulletLine(
                        "Google লগইন (ঐচ্ছিক): আপনি স্বেচ্ছায় Google দিয়ে লগইন করলে Firebase Auth-এর মাধ্যমে আপনার UID, নাম, ইমেইল ও প্রোফাইল ছবি শুধু আপনার অ্যাকাউন্ট শনাক্ত করতে ও ক্লাউড সিঙ্কের জন্য ব্যবহৃত হয়। গেস্ট মোডে লগইন ছাড়াই পড়া যাবে।"
                    )
                    BulletLine(
                        "অবস্থান (Location): নামাজের সময়, কিবলার দিক এবং রমজানের সেহরি-ইফতারের সময় বের করার জন্য অনুমতি নিয়ে ফোনের GPS/নেটওয়ার্ক অবস্থান ব্যবহার করা হয়। এটি আমাদের Firestore ডেটাবেসে সংরক্ষণ করা হয় না; সময় হিসাব করতে api.aladhan.com-এ অক্ষাংশ/দ্রাঘিমাংশ পাঠানো হয়।"
                    )
                    BulletLine(
                        "বুকমার্ক ও শেষ পড়া জায়গা: লগইন করা থাকলে এগুলো Firebase Firestore-এ আপনার নিজস্ব UID-এর অধীনে ব্যক্তিগতভাবে সংরক্ষিত থাকে। Security Rules অনুযায়ী অন্য ব্যবহারকারী বা অ্যাডমিনও এগুলো পড়তে বা বদলাতে পারবেন না। লগইন ছাড়া এগুলো শুধু আপনার ফোনেই (Room/DataStore) থাকে।"
                    )
                    BulletLine(
                        "ফিডব্যাক: আপনি ফিডব্যাক পাঠালে আপনার UID, ধরন, বিষয়, বার্তা, অ্যাপ ভার্সন ও পাঠানোর সময় Firestore-এ জমা হয়। স্প্যাম ঠেকাতে ৬০ সেকেন্ডের বিরতির সময়চিহ্ন (rate limit) রাখা হয়। শুধুমাত্র নির্ধারিত অ্যাডমিন ফিডব্যাক পড়তে ও মুছতে পারবেন।"
                    )
                    BulletLine(
                        "কম্পাস সেন্সর ও নোটিফিকেশন: কিবলার দিক দেখাতে ফোনের কম্পাস/ম্যাগনেটোমিটার সেন্সর এবং দৈনিক/নামাজ/সেহরি-ইফতার রিমাইন্ডার ও অডিও প্লেব্যাকের জন্য নোটিফিকেশন অনুমতি ব্যবহৃত হয়।"
                    )
                }

                PolicySectionCard(
                    icon = Icons.Rounded.Storage,
                    title = "ডেটার উৎস ও অফলাইন সংরক্ষণ"
                ) {
                    BulletLine("কুরআনের আরবি (quran-uthmani), বাংলা অনুবাদ (bn.bengali), পারা ও অডিও (ar.alafasy): api.alquran.cloud থেকে একবার লোড হলে অফলাইনে পড়ার জন্য ফোনের Room ডেটাবেসে সংরক্ষিত থাকে।")
                    BulletLine("নামাজের সময়, হিজরি ক্যালেন্ডার ও রমজানের সময়সূচি: api.aladhan.com থেকে লোড ও ফোনে ক্যাশ করা হয়।")
                    BulletLine("অ্যাডমিন সেটিংস (অ্যাপের নাম, লোগো, থিম, হোম কার্ড, নোটিশ, দোয়া, কুইজ, ক্বারীর তালিকা, শেয়ার লিংক ও আপডেট তথ্য): Firebase Firestore থেকে লোড হয় এবং অফলাইনে দেখানোর জন্য ফোনের DataStore-এ শেষ সংরক্ষিত কপি রাখা হয়।")
                    BulletLine("তাসবিহ, ফন্ট সাইজ, রিমাইন্ডার ও আমদানিকৃত JSON ফাইল: শুধুমাত্র আপনার ফোনেই সংরক্ষিত থাকে।")
                }

                PolicySectionCard(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "ডেটা মোছার উপায়"
                ) {
                    BulletLine("বুকমার্ক মুছতে: অ্যাপের বুকমার্ক ট্যাব থেকে যেকোনো বুকমার্ক সরাসরি মুছে ফেলতে পারবেন।")
                    BulletLine("ফোনের সব ডেটা ও ডাউনলোড মুছতে: ফোনের Settings → Apps → এই অ্যাপ → Clear Data অথবা অ্যাপ আনইনস্টল করুন।")
                    BulletLine("Google অ্যাকাউন্ট ডেটা ও পাঠানো ফিডব্যাক সম্পূর্ণ মুছে ফেলার অনুরোধ করতে নিচের যোগাযোগের ইমেইলে আপনার অ্যাকাউন্টের ইমেইল উল্লেখ করে বার্তা পাঠান।")
                }

                PolicySectionCard(
                    icon = Icons.Rounded.Email,
                    title = "যোগাযোগ ও সহায়তা"
                ) {
                    val email = releaseInfo.contactEmail.trim()
                    if (email.isNotEmpty()) {
                        Text(
                            text = "গোপনীয়তা, ডেটা মোছার অনুরোধ বা যেকোনো প্রয়োজনে যোগাযোগ করুন:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onOpenContactEmail(email) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("about_contact_email_button")
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(email)
                        }
                    } else {
                        Text(
                            text = "যোগাযোগের ইমেইল এখনো যুক্ত করা হয়নি। অ্যাডমিন প্যানেলের 'শেয়ার ও আপডেট' ট্যাব থেকে যোগাযোগের ইমেইল যুক্ত করা যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PolicySectionCard(
                    icon = Icons.Rounded.Info,
                    title = "অ্যাপ সম্পর্কে"
                ) {
                    Text(
                        text = "এই অ্যাপটি পবিত্র কুরআন তেলাওয়াত, বাংলা অনুবাদ, পারা ভিত্তিক পাঠ, অডিও, হিফজ মোড, নামাজের সময়, কিবলা, তাসবিহ ও ইসলামিক টুলস এক জায়গায় সহজ ও অফলাইন-বান্ধবভাবে ব্যবহারের জন্য তৈরি। কুরআনের মূল আরবি ও অনুবাদ অ্যাপের অ্যাডমিন প্যানেল থেকেও পরিবর্তনযোগ্য নয়।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("•", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
