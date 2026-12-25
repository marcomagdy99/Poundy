package com.masarifi.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.masarifi.app.ui.tr

private data class OnboardPage(
    val title: String,
    val body: String,
    val icon: ImageVector
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = listOf(
        OnboardPage(
            title = tr("Welcome to Poundy", "أهلاً بك في Poundy", "Willkommen bei Poundy", "Bienvenue sur Poundy"),
            body = tr(
                "Track Egyptian banks, mobile wallets, prepaid cards, cash, gold, silver, and bills in one place.",
                "تابع البنوك المصرية والمحافظ والكروت والكاش والذهب والفضة والفواتير في مكان واحد.",
                "Verwalte ägyptische Banken, Wallets, Karten, Bargeld, Gold, Silber und Rechnungen an einem Ort.",
                "Suivez vos banques égyptiennes, portefeuilles, cartes, espèces, or, argent et factures au même endroit."
            ),
            icon = Icons.Outlined.AccountBalanceWallet
        ),
        OnboardPage(
            title = tr("Auto-Track SMS & Apps", "تتبع الرسايل والتطبيقات تلقائياً", "SMS & Apps automatisch erfassen", "Suivi auto des SMS et applis"),
            body = tr(
                "In More > Settings, grant SMS & Notification Access (on Samsung Android 13+, tap Open App Info > ⋮ > Allow restricted settings first).",
                "من الإعدادات فعّل صلاحية الرسايل والإشعارات (في سامسونج Android 13+ افتح App Info > ⋮ > Allow restricted settings الأول).",
                "Aktiviere in den Einstellungen SMS- & Benachrichtigungszugriff (Samsung Android 13+: zuerst App-Info > ⋮ > Eingeschränkte Einstellungen zulassen).",
                "Dans les Paramètres, activez l'accès SMS et Notifications (Samsung Android 13+ : Infos appli > ⋮ > Autoriser les paramètres restreints)."
            ),
            icon = Icons.Outlined.NotificationsActive
        ),
        OnboardPage(
            title = tr("Private & Safe", "خصوصية وأمان كامل", "Privat & Sicher", "Privé et sécurisé"),
            body = tr(
                "Everything stays on your phone with Biometric Lock, Privacy Mode screenshot protection, and optional AES-256 encrypted backups.",
                "كل بياناتك على موبايلك بس مع قفل البصمة ووضع الخصوصية وباكاب مشفّر اختياري بـ AES-256.",
                "Alles bleibt auf deinem Gerät mit Biometrie-Sperre, Datenschutzmodus und optionalen AES-256-Backups.",
                "Tout reste sur votre téléphone avec verrouillage biométrique, mode confidentialité et sauvegardes AES-256 optionnelles."
            ),
            icon = Icons.Outlined.Lock
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onFinish) { Text(tr("Skip", "تخطي", "Überspringen", "Passer")) }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { idx ->
                val page = pages[idx]
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            page.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        page.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        page.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(if (pagerState.currentPage == i) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == i) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (pagerState.currentPage == pages.lastIndex) tr("Get Started", "ابدأ الآن", "Los geht's", "Commencer") else tr("Next", "التالي", "Weiter", "Suivant"))
            }
        }
    }
}
