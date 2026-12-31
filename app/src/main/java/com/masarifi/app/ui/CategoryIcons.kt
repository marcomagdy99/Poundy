package com.masarifi.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Icon + tint per category, so a transaction is recognizable at a glance. */
fun categoryIcon(category: String): Pair<ImageVector, Color> = when (category) {
    "Groceries" -> Icons.Outlined.ShoppingCart to Color(0xFF16A34A)
    "Food", "Restaurants" -> Icons.Outlined.Restaurant to Color(0xFFEA580C)
    "Coffee" -> Icons.Outlined.Coffee to Color(0xFF92400E)
    "Delivery" -> Icons.Outlined.DeliveryDining to Color(0xFFDB2777)
    "Transport", "Car Care" -> Icons.Outlined.DirectionsCar to Color(0xFF2563EB)
    "Fuel" -> Icons.Outlined.LocalGasStation to Color(0xFFB45309)
    "Bills", "Installments" -> Icons.AutoMirrored.Outlined.ReceiptLong to Color(0xFF7C3AED)
    "Utilities" -> Icons.Outlined.Bolt to Color(0xFFCA8A04)
    "Mobile & Internet" -> Icons.Outlined.Wifi to Color(0xFF0891B2)
    "Subscriptions" -> Icons.Outlined.Subscriptions to Color(0xFF9333EA)
    "Shopping", "Clothes" -> Icons.Outlined.ShoppingBag to Color(0xFFDB2777)
    "Home", "Rent" -> Icons.Outlined.Home to Color(0xFF0F766E)
    "Health", "Personal Care" -> Icons.Outlined.HealthAndSafety to Color(0xFFDC2626)
    "Pharmacy" -> Icons.Outlined.LocalPharmacy to Color(0xFF059669)
    "Gym & Sports" -> Icons.Outlined.FitnessCenter to Color(0xFF4F46E5)
    "Entertainment" -> Icons.Outlined.Movie to Color(0xFF7C3AED)
    "Travel" -> Icons.Outlined.Flight to Color(0xFF0284C7)
    "Charity", "Family", "Gifts" -> Icons.Outlined.VolunteerActivism to Color(0xFFE11D48)
    "Education" -> Icons.Outlined.School to Color(0xFF2563EB)
    "Work", "Freelance" -> Icons.Outlined.Work to Color(0xFF475569)
    "Savings" -> Icons.Outlined.Savings to Color(0xFF059669)
    "Salary", "Bonus", "Cashback", "Refund" -> Icons.Outlined.Payments to Color(0xFF059669)
    "Certificate" -> Icons.Outlined.AccountBalance to Color(0xFF0E7490)
    "Transfer", "ATM Withdrawal" -> Icons.Outlined.SwapHoriz to Color(0xFF0E7490)
    else -> Icons.Outlined.Category to Color(0xFF64748B)
}

/** Crisp colorful emoji per category (falls back to Material vector if blank). */
fun categoryEmoji(category: String): String = when (category) {
    "Groceries" -> "🛒"
    "Food", "Restaurants" -> "🍽️"
    "Coffee" -> "☕"
    "Delivery" -> "🛵"
    "Transport" -> "🚗"
    "Car Care" -> "🔧"
    "Fuel" -> "⛽"
    "Bills" -> "🧾"
    "Installments" -> "📅"
    "Utilities" -> "⚡"
    "Mobile & Internet" -> "📶"
    "Subscriptions" -> "📺"
    "Shopping" -> "🛍️"
    "Clothes" -> "👕"
    "Home", "Rent" -> "🏠"
    "Health" -> "🏥"
    "Personal Care" -> "🧴"
    "Pharmacy" -> "💊"
    "Gym & Sports" -> "💪"
    "Entertainment" -> "🎬"
    "Travel" -> "✈️"
    "Charity" -> "🤲"
    "Family" -> "👨‍👩‍👧"
    "Gifts" -> "🎁"
    "Education" -> "🎓"
    "Work", "Freelance" -> "💼"
    "Savings" -> "🐷"
    "Salary" -> "💵"
    "Bonus" -> "🎉"
    "Cashback" -> "💸"
    "Refund" -> "↩️"
    "Certificate" -> "🏦"
    "Transfer" -> "🔄"
    "ATM Withdrawal" -> "🏧"
    else -> "📌"
}

@Composable
fun CategoryIconBadge(category: String, sizeDp: Int = 40, emoji: String = "") {
    val (icon, tint) = categoryIcon(category)
    val displayEmoji = emoji.ifBlank { categoryEmoji(category) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (displayEmoji.isNotBlank()) {
            Text(displayEmoji, fontSize = (sizeDp * 0.52f).sp)
        } else {
            Icon(icon, contentDescription = category, tint = tint, modifier = Modifier.size((sizeDp * 0.55f).dp))
        }
    }
}
