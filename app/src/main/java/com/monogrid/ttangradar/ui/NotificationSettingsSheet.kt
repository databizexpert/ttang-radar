package com.monogrid.ttangradar.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.monogrid.ttangradar.data.NotificationSettings
import com.monogrid.ttangradar.data.ReportInterval
import com.monogrid.ttangradar.notify.DealCheckScheduler

/**
 * 알림/리포팅 설정 바텀시트 (Material 3 컴포넌트 기반 Dialog).
 *  · 리포팅 주기: 30분 / 1시간(기본) / 3시간 / 6시간 / 끄기
 *  · 방해 금지 시간대: ON/OFF + 시작 시각 ~ 종료 시각 (자정 걸침 지원)
 *  · 변경 즉시 SharedPreferences 저장 + WorkManager 주기 작업 재예약
 */
@Composable
fun NotificationSettingsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { NotificationSettings(context) }

    var interval by remember { mutableStateOf(settings.interval) }
    var dndEnabled by remember { mutableStateOf(settings.dndEnabled) }
    var dndStart by remember { mutableStateOf(settings.dndStartMinute) }
    var dndEnd by remember { mutableStateOf(settings.dndEndMinute) }
    var hasPermission by remember { mutableStateOf(hasNotificationPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    fun requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Android 12 이하: 시스템 알림 설정 화면으로 이동
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun selectInterval(option: ReportInterval) {
        interval = option
        settings.interval = option
        DealCheckScheduler.apply(context, forceUpdate = true)
        if (option.minutes != null && !hasPermission) {
            requestPermission()
        }
    }

    fun updateDndEnabled(enabled: Boolean) {
        dndEnabled = enabled
        settings.dndEnabled = enabled
    }

    fun updateDndStart(minuteOfDay: Int) {
        dndStart = minuteOfDay
        settings.dndStartMinute = minuteOfDay
    }

    fun updateDndEnd(minuteOfDay: Int) {
        dndEnd = minuteOfDay
        settings.dndEndMinute = minuteOfDay
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "알림 · 리포팅 설정",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) {
                            Text("완료", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "새 땡처리 딜이 등록되면 백그라운드에서 확인해 알려드려요.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(14.dp))

                    // ── 1. 리포팅 주기 ──────────────────────────────────────────
                    SectionLabel("리포팅 주기")
                    ReportInterval.entries.forEach { option ->
                        val selected = option == interval
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectInterval(option) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { selectInterval(option) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (option) {
                                        ReportInterval.HOUR1 -> "${option.label} (기본)"
                                        else -> option.label
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = intervalDescription(option),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (interval.minutes != null && !hasPermission) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "알림 권한이 꺼져 있어요",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "권한을 허용해야 새 딜 알림이 표시됩니다.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = { requestPermission() }) {
                                    Text("알림 허용", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // ── 2. 방해 금지 시간대 ────────────────────────────────────
                    SectionLabel("리포팅 꺼둘 시간 (방해 금지 시간대)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "방해 금지 시간 사용",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (dndEnabled) {
                                    "이 시간에는 알림을 보내지 않고, 끝난 뒤 새 딜을 모아 알려드려요."
                                } else {
                                    "꺼져 있으면 24시간 언제든 알림을 보내요."
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dndEnabled,
                            onCheckedChange = { updateDndEnabled(it) }
                        )
                    }

                    if (dndEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TimeButton(
                                label = "시작 시각",
                                value = NotificationSettings.formatMinute(dndStart),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showTimePicker(context, dndStart) { picked -> updateDndStart(picked) }
                                }
                            )
                            Text(
                                text = "~",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TimeButton(
                                label = "종료 시각",
                                value = NotificationSettings.formatMinute(dndEnd),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showTimePicker(context, dndEnd) { picked -> updateDndEnd(picked) }
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = dndRangeSummary(dndStart, dndEnd),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // ── 안내 ───────────────────────────────────────────────────
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "· 리포팅은 Android WorkManager가 백그라운드에서 실행하며, 배터리 절약 모드·제조사 정책에 따라 실제 알림 시각이 다소 늦어질 수 있어요.",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "· 처음 확인된 딜은 기준으로만 저장하고, 그다음부터 새로 등록된 딜을 알려드려요.",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "· 방해 금지 시간대는 자정을 넘는 구간(예: 23:00 ~ 07:00)도 그대로 적용됩니다.",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("설정 적용 완료", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun TimeButton(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun intervalDescription(option: ReportInterval): String = when (option) {
    ReportInterval.MIN30 -> "30분마다 피드를 확인해 새 딜을 알려드려요"
    ReportInterval.HOUR1 -> "1시간마다 확인 — 가장 균형 잡힌 기본 설정"
    ReportInterval.HOUR3 -> "3시간마다 확인"
    ReportInterval.HOUR6 -> "6시간마다 확인 (알림이 적어요)"
    ReportInterval.OFF -> "백그라운드 확인과 알림을 모두 끕니다"
}

private fun dndRangeSummary(startMinute: Int, endMinute: Int): String {
    if (startMinute == endMinute) {
        return "시작과 종료 시각이 같아 꺼둘 시간이 없습니다. 시각을 다르게 지정해 주세요."
    }
    val start = NotificationSettings.formatMinute(startMinute)
    val end = NotificationSettings.formatMinute(endMinute)
    return if (startMinute > endMinute) {
        "매일 $start ~ 다음 날 $end 까지 알림을 보내지 않습니다 (자정 걸침)."
    } else {
        "매일 $start ~ $end 까지 알림을 보내지 않습니다."
    }
}

private fun showTimePicker(context: Context, initialMinuteOfDay: Int, onPicked: (Int) -> Unit) {
    val hour = initialMinuteOfDay / 60
    val minute = initialMinuteOfDay % 60
    val dialog = TimePickerDialog(
        context,
        { _, hourOfDay, minuteOfHour ->
            onPicked(hourOfDay * 60 + minuteOfHour)
        },
        hour,
        minute,
        true
    )
    dialog.show()
}

private fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}
