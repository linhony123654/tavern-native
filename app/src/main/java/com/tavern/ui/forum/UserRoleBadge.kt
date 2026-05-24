package com.tavern.ui.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val userRoleColors = mapOf(
    "普通用户" to Color(0xFF757575),
    "会员" to Color(0xFFF57C00),
    "超级会员" to Color(0xFF7B1FA2),
    "管理员" to Color(0xFFC62828)
)

val userRoleBgColors = mapOf(
    "普通用户" to Color(0xFFEEEEEE),
    "会员" to Color(0xFFFFF3E0),
    "超级会员" to Color(0xFFF3E5F5),
    "管理员" to Color(0xFFFFEBEE)
)

@Composable
fun UserRoleBadge(
    role: String,
    modifier: Modifier = Modifier
) {
    val textColor = userRoleColors[role] ?: Color(0xFF757575)
    val bgColor = userRoleBgColors[role] ?: Color(0xFFEEEEEE)
    Text(
        text = role,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = textColor,
        modifier = modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
}
