package com.jhss9747.vibranthabits.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.jhss9747.vibranthabits.MainActivity
import com.jhss9747.vibranthabits.R
import com.jhss9747.vibranthabits.data.AppDatabase
import com.jhss9747.vibranthabits.data.AppSettings
import com.jhss9747.vibranthabits.data.UserStats

class HabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AppDatabase.getDatabase(context).habitDao()
        
        provideContent {
            val unfinishedImportantCount by dao.getUnfinishedImportantTasksCount().collectAsState(initial = 0)
            val completedCount by dao.getCompletedTasksCount().collectAsState(initial = 0)
            val totalCount by dao.getTotalTasksCount().collectAsState(initial = 0)
            val remainingCount by dao.getRemainingTasksCount().collectAsState(initial = 0)
            val settings by dao.getSettings().collectAsState(initial = AppSettings())
            val stats by dao.getUserStats().collectAsState(initial = UserStats())
            
            val threshold = settings?.completionThreshold ?: 1
            val opacity = settings?.widgetOpacity ?: 1.0f
            val isDone = unfinishedImportantCount == 0 && completedCount >= threshold

            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            
            // 시간별 배경색 설정
            val bgColor = when {
                currentHour == 0 -> Color.White
                currentHour < 7 -> Color(0xFFF5F5F5) // Very Light Gray
                currentHour < 13 -> Color(0xFFE8F5E9) // Very Light Green
                currentHour < 18 -> Color(0xFFFFF8E1) // Very Light Amber
                currentHour < 22 -> Color(0xFFFBE9E7) // Very Light Deep Orange
                else -> Color(0xFFFFEBEE) // Very Light Red
            }

            // 시간별 텍스트 색상 설정
            val statusColor = when {
                currentHour < 7 -> Color.Gray
                currentHour < 13 -> Color(0xFF4CAF50)
                currentHour < 18 -> Color(0xFFFFB300)
                currentHour < 22 -> Color(0xFFFF5722)
                else -> Color.Red
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(bgColor.copy(alpha = opacity))
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                // 1. 캐릭터 이미지 레이어 (중간 레이어)
                // TODO: 실제 캐릭터 이미지가 생기면 아래 주석을 해제하고 R.drawable.character_image 로 변경하세요.
                /*
                Image(
                    provider = ImageProvider(R.drawable.ic_launcher_foreground), // 임시 이미지
                    contentDescription = "Character",
                    modifier = GlanceModifier
                        .size(100.dp)
                        .absolutePadding(bottom = 0.dp, right = 0.dp) // 우측 하단 배치 예시
                )
                */

                // 2. 글자 레이어 (최상단 레이어)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val streak = stats?.currentStreak ?: 0
                    Text(
                        text = "${streak}일째",
                        style = TextStyle(
                            color = ColorProvider(if (streak > 0) Color(0xFFFFD600) else Color.Gray),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp
                        )
                    )
                    Spacer(GlanceModifier.height(8.dp))

                    if (totalCount == 0) {
                        Text(
                            text = "일정을 추가해주세요",
                            style = TextStyle(
                                color = ColorProvider(Color.Gray),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                    } else if (isDone) {
                        Text(
                            text = "오늘 할 일은 끝났어요! 🎉",
                            style = TextStyle(
                                color = ColorProvider(Color.Red),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                    } else {
                        Text(
                            text = "$completedCount / $totalCount",
                            style = TextStyle(
                                color = ColorProvider(statusColor),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp
                            )
                        )
                        if (unfinishedImportantCount > 0) {
                            Spacer(GlanceModifier.height(8.dp))
                            Text(
                                text = "⚠️ 중요한 일 ${unfinishedImportantCount}개 남음",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFE65100)),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
