package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.model.Rank
import com.example.myapplication.viewmodel.ClubViewModel

@Composable
fun DashboardScreen(viewModel: ClubViewModel, onExploreEvents: () -> Unit) {
    val currentUser by viewModel.currentUser.collectAsState()
    
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                currentUser?.let { user ->
                    WelcomeHeader(
                        name = user.name,
                        points = user.totalPoints,
                        rank = user.rank
                    )
                }
            }

            item {
                SectionTitle("Rank Progression System")
                Spacer(modifier = Modifier.height(12.dp))
                RankSystemRow(currentRank = currentUser?.rank ?: Rank.BRONZE)
            }
            
            item {
                SectionTitle("Your Stats")
                Spacer(modifier = Modifier.height(16.dp))
                currentUser?.let { user ->
                    StatsGrid(streak = user.streak, rankName = user.rank.displayName)
                }
            }
            
            item {
                SectionTitle("Recent Achievements")
                Spacer(modifier = Modifier.height(16.dp))
                AchievementsRow()
            }
            
            item {
                SectionTitle("Quick Actions")
                Spacer(modifier = Modifier.height(16.dp))
                ActionButtons(onExploreEvents = onExploreEvents)
            }
        }
    }
}

@Composable
fun RankSystemRow(currentRank: Rank) {
    val ranks = Rank.entries
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(ranks) { rank ->
            RankBadge(
                rank = rank,
                isUnlocked = rank.minEvents <= currentRank.minEvents,
                isCurrent = rank == currentRank
            )
        }
    }
}

@Composable
fun RankBadge(rank: Rank, isUnlocked: Boolean, isCurrent: Boolean) {
    val badgeColor = when (rank) {
        Rank.BRONZE -> Color(0xFFCD7F32)
        Rank.SILVER -> Color(0xFFC0C0C0)
        Rank.GOLD -> Color(0xFFD4AF37)
        Rank.PLATINUM -> Color(0xFFE5E4E2)
        Rank.DIAMOND -> Color(0xFFB9F2FF)
        Rank.MASTER -> Color(0xFF9370DB)
        Rank.GRANDMASTER -> Color(0xFFFF4500)
        Rank.LEGEND -> Color(0xFFFFD700)
        Rank.GOD_MODE -> Color(0xFF00FFFF)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(90.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(70.dp)
                .background(
                    if (isUnlocked) badgeColor.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f),
                    CircleShape
                )
                .border(
                    width = if (isCurrent) 3.dp else 1.dp,
                    color = if (isUnlocked) badgeColor else Color.Gray.copy(alpha = 0.5f),
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = when {
                    rank.minEvents >= 150 -> Icons.Default.Whatshot
                    rank.minEvents >= 100 -> Icons.Default.AutoAwesome
                    rank.minEvents >= 50 -> Icons.Default.MilitaryTech
                    else -> Icons.Default.WorkspacePremium
                },
                contentDescription = null,
                tint = if (isUnlocked) badgeColor else Color.Gray,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = rank.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (isUnlocked) MaterialTheme.colorScheme.onBackground else Color.Gray
        )
        Text(
            text = "${rank.minEvents}+ Evts",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun WelcomeHeader(name: String, points: Int, rank: Rank) {
    val gradient = Brush.verticalGradient(
        colors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
    )
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome back,",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CURRENT RANK",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = rank.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "$points PTS",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun StatsGrid(streak: Int, rankName: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        DashboardCard("Streak", "$streak Days", Icons.Default.LocalFireDepartment, Modifier.weight(1f))
        DashboardCard("Badge", rankName, Icons.Default.Verified, Modifier.weight(1f))
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
fun AchievementsRow() {
    val items = listOf("First Login", "Contributor", "Active Member")
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items) { achievement ->
            Surface(
                modifier = Modifier.size(width = 120.dp, height = 80.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(achievement, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun ActionButtons(onExploreEvents: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        EngineeringButton("Explore Events", onExploreEvents, Modifier.weight(1f))
    }
}

@Composable
fun DashboardCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(110.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column {
                Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun EngineeringButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, isSecondary: Boolean = false) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSecondary) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
            contentColor = if (isSecondary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
        ),
        border = if (isSecondary) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Text(text = text.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}
