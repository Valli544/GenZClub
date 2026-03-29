package com.example.myapplication.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Role { STUDENT, ADMIN }
enum class ContributionStatus { PENDING, APPROVED, REJECTED }
enum class Level { BEGINNER, PRO, EXPERT }

enum class Rank(val displayName: String, val minEvents: Int) {
    BRONZE("Bronze", 0),
    SILVER("Silver", 5),
    GOLD("Gold", 10),
    PLATINUM("Platinum", 20),
    DIAMOND("Diamond", 35),
    MASTER("Master", 50),
    GRANDMASTER("Grandmaster", 75),
    LEGEND("Legend", 100),
    GOD_MODE("God Mode", 150);

    companion object {
        fun fromEvents(count: Int): Rank {
            return entries.filter { count >= it.minEvents }.maxByOrNull { it.minEvents } ?: BRONZE
        }
    }
}

data class Project(
    val title: String,
    val type: String, // Software, Hardware, Other
    val repoLink: String
)

data class Certificate(
    val eventName: String,
    val issuedDate: Long,
    val downloadUrl: String
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val email: String,
    val password: String = "password123",
    val role: Role = Role.STUDENT,
    
    // Detailed Profile Fields
    val rollNo: String = "",
    val mobileNumber: String = "",
    val technology: String = "", // e.g., Android, Web, IoT
    val profilePicUrl: String = "",
    val projects: List<Project> = emptyList(),
    val certificates: List<Certificate> = emptyList(),
    
    // Student specific
    val year: String = "", // 1st, 2nd, 3rd, 4th Year
    val branch: String = "", // CSE, ECE, ME, etc.
    
    // Admin specific
    val adminType: String = "", // HOD, Club Member
    val clubNumber: String = "",

    val domain: String = "",
    val totalPoints: Int = 0,
    val streak: Int = 0,
    val lastContributionTimestamp: Long = 0,
    val level: Level = Level.BEGINNER,
    val badges: List<String> = emptyList(),
    val attendedEventsCount: Int = 0
) {
    val rank: Rank get() = Rank.fromEvents(attendedEventsCount)
}

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String,
    val points: Int,
    val domain: String,
    val date: Long,
    val venue: String = "",
    val leadName: String = "",
    val leadNumber: String = "",
    val qrCode: String = "",
    val isPaid: Boolean = false,
    val fee: String = "Free"
)

@Entity(tableName = "contributions")
data class Contribution(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val eventId: Int? = null,
    val description: String,
    val proofUrl: String = "", // Image or text proof
    val points: Int,
    val status: ContributionStatus = ContributionStatus.PENDING,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ideas")
data class Idea(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val userName: String,
    val userRole: String,
    val title: String,
    val description: String,
    val imageUrl: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class TeamMember(
    val name: String = "",
    val rollNo: String = "",
    val branchYear: String = "",
    val email: String = "",
    val phoneNumber: String = ""
)

@Entity(tableName = "event_registrations")
data class EventRegistration(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val eventId: Int,
    val eventTitle: String,
    val userId: Int,
    val registrationType: String, // Solo, Duo, Squad
    val members: List<TeamMember>,
    val timestamp: Long = System.currentTimeMillis()
)
