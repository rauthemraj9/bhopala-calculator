package com.bhopala.hishob.ui.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.SyncStatus
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.ClayRedSoft
import com.bhopala.hishob.ui.theme.EarthyAmber
import com.bhopala.hishob.ui.theme.EarthyAmberSoft
import com.bhopala.hishob.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudAccountCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val isConfigured by vm.cloudConfigured.collectAsState()
    val user by vm.cloudUser.collectAsState()
    val syncState by vm.syncState.collectAsState()

    val signInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.completeGoogleSignIn(result.data) { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "साइन इन रद्द केले (अतिथी मोड सुरू आहे)", Toast.LENGTH_SHORT).show()
        }
    }

    val (badgeBg, badgeFg, badgeLabel) = when (syncState.status) {
        SyncStatus.SYNCED -> Triple(primarySoft, primary, "सिंक झाले")
        SyncStatus.SYNCING -> Triple(primarySoft, primary, "सिंक सुरू")
        SyncStatus.OFFLINE_PENDING -> Triple(EarthyAmberSoft, EarthyAmber, "ऑफलाइन")
        SyncStatus.ERROR -> Triple(ClayRedSoft, ClayRed, "अडचण")
        SyncStatus.NOT_CONFIGURED -> Triple(EarthyAmberSoft, EarthyAmber, "सेटअप बाकी")
        SyncStatus.GUEST -> Triple(CardWhite, TextMuted, "अतिथी मोड")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(AppIcons.Cloud, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
                    Text("Google खाते / क्लाउड बॅकअप", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        color = badgeFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (user == null) {
                Text(
                    text = if (isConfigured) {
                        "साइन इन ऐच्छिक आहे. साइन इन न करता अतिथी म्हणून वापरल्यास सर्व डेटा तुमच्या फोनवर सुरक्षित राहील. साइन इन केल्यास डेटा ऑफलाइन चालेल आणि इंटरनेट आल्यावर आपोआप Firebase वर जतन होईल."
                    } else {
                        "सध्या सर्व डेटा तुमच्या फोनवर सुरक्षित ऑफलाइन आहे. Google साइन इन आणि क्लाउड सिंक चालू करण्यासाठी Firebase ची google-services.json फाइल जोडणे बाकी आहे."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Button(
                    onClick = {
                        val intent = vm.getGoogleSignInIntent()
                        if (intent != null) {
                            signInLauncher.launch(intent)
                        } else {
                            Toast.makeText(
                                context,
                                "Firebase सेटअप (google-services.json) बाकी आहे — सध्या अतिथी मोडमध्ये डेटा फोनवर सुरक्षित आहे.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isConfigured) "Google ने साइन इन करा" else "Google साइन इन (सेटअप बाकी)",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(user!!.displayName, fontWeight = FontWeight.Bold)
                    if (user!!.email.isNotBlank()) {
                        Text(user!!.email, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    }
                    Text(syncState.message, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                    if (syncState.lastSyncedAt > 0L) {
                        Text(
                            text = "शेवटचे सिंक: ${formatSyncTime(syncState.lastSyncedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            vm.syncNowManual { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = syncState.status != SyncStatus.SYNCING,
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (syncState.status == SyncStatus.SYNCING) "सिंक सुरू..." else "आता सिंक करा")
                    }
                    OutlinedButton(
                        onClick = {
                            vm.signOutGoogle {
                                Toast.makeText(context, "साइन आउट झाले — तुमचा डेटा फोनवर सुरक्षित आहे", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text("साइन आउट", color = ClayRed)
                    }
                }
            }
        }
    }
}

private fun formatSyncTime(millis: Long): String {
    return runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ROOT).format(Date(millis))
    }.getOrDefault("")
}
