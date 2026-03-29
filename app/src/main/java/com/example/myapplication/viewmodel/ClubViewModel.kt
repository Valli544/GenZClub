package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.ClubRepository
import com.example.myapplication.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class ClubViewModel(private val repository: ClubRepository) : ViewModel() {

    val users: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val events: StateFlow<List<Event>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val contributions: StateFlow<List<Contribution>> = repository.allContributions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val ideas: StateFlow<List<Idea>> = repository.allIdeas
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val registrations: StateFlow<List<EventRegistration>> = repository.allRegistrations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isDarkMode = MutableStateFlow<Boolean?>(null) // null means follow system
    val isDarkMode: StateFlow<Boolean?> = _isDarkMode.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _aiResponse = MutableStateFlow("")
    val aiResponse: StateFlow<String> = _aiResponse.asStateFlow()

    fun toggleTheme(darkMode: Boolean?) {
        _isDarkMode.value = darkMode
    }

    fun clearAiResponse() {
        _aiResponse.value = ""
    }

    fun askBot(prompt: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            // Simulate AI response
            kotlinx.coroutines.delay(1500)
            _aiResponse.value = when {
                prompt.contains("event", ignoreCase = true) -> "You can find all upcoming events in the Events tab. We have workshops and seminars regularly!"
                prompt.contains("point", ignoreCase = true) -> "You earn points by attending events and submitting contributions. Check your profile for your current score."
                prompt.contains("idea", ignoreCase = true) -> "Got a cool idea? Submit it in the Ideas section so the community can see it!"
                else -> "I'm here to help with any questions about our club activities, events, or your points!"
            }
            _isAiLoading.value = false
        }
    }

    fun login(email: String, password: String): Boolean {
        val user = users.value.find { 
            it.email.trim().equals(email.trim(), ignoreCase = true) && 
            it.password.trim() == password.trim() 
        }
        if (user != null) {
            _currentUser.value = user
            return true
        }
        return false
    }

    fun logout() {
        _currentUser.value = null
    }

    fun addEvent(event: Event) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertEvent(event)
        }
    }

    fun submitContribution(contribution: Contribution) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertContribution(contribution)
        }
    }

    fun addIdea(title: String, description: String, imageUrl: String = "") {
        val user = _currentUser.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertIdea(
                Idea(
                    userId = user.id,
                    userName = user.name,
                    userRole = if (user.role == Role.ADMIN) user.adminType else "Student",
                    title = title,
                    description = description,
                    imageUrl = imageUrl
                )
            )
        }
    }

    fun registerForEvent(registration: EventRegistration) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertRegistration(registration)
        }
    }

    fun updateContributionStatus(contributionId: Int, status: ContributionStatus) {
        viewModelScope.launch(Dispatchers.IO) {
            val contributionList = repository.allContributions.first()
            val contribution = contributionList.find { it.id == contributionId } ?: return@launch
            repository.updateContribution(contribution.copy(status = status))

            if (status == ContributionStatus.APPROVED) {
                updateUserPoints(contribution.userId, contribution.points)
                
                // If it was an event attendance, add a certificate
                if (contribution.eventId != null) {
                    val eventList = repository.allEvents.first()
                    val event = eventList.find { it.id == contribution.eventId }
                    if (event != null) {
                        addCertificateToUser(contribution.userId, event)
                    }
                }
            }
        }
    }

    private suspend fun addCertificateToUser(userId: Int, event: Event) {
        val user = repository.getUserById(userId) ?: return
        val newCertificate = Certificate(
            eventName = event.title,
            issuedDate = System.currentTimeMillis(),
            downloadUrl = "https://example.com/certificates/${event.id}_${userId}.pdf"
        )
        val updatedCertificates = user.certificates + newCertificate
        repository.updateUser(user.copy(certificates = updatedCertificates))
        
        if (_currentUser.value?.id == userId) {
            _currentUser.value = repository.getUserById(userId)
        }
    }

    private suspend fun updateUserPoints(userId: Int, points: Int) {
        val user = repository.getUserById(userId) ?: return
        val now = System.currentTimeMillis()
        val newStreak = calculateNewStreak(user.lastContributionTimestamp, now, user.streak)
        repository.updateUser(
            user.copy(
                totalPoints = user.totalPoints + points,
                streak = newStreak,
                lastContributionTimestamp = now
            )
        )
        
        // Refresh currentUser if it's the one being updated
        if (_currentUser.value?.id == userId) {
            _currentUser.value = repository.getUserById(userId)
        }
    }

    private fun calculateNewStreak(lastTime: Long, currentTime: Long, currentStreak: Int): Int {
        if (lastTime == 0L) return 1
        val diffDays = TimeUnit.MILLISECONDS.toDays(currentTime - lastTime)
        return when (diffDays) {
            0L -> currentStreak
            1L -> currentStreak + 1
            else -> 1
        }
    }

    fun updateProfile(updatedUser: User) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateUser(updatedUser)
            if (_currentUser.value?.id == updatedUser.id) {
                _currentUser.value = updatedUser
            }
        }
    }

    fun processQrScan(qrContent: String) {
        // QR format: EVENT_ID:POINTS
        val parts = qrContent.split(":")
        if (parts.size == 2) {
            val eventId = parts[0].toIntOrNull()
            val points = parts[1].toIntOrNull()
            val user = _currentUser.value
            
            if (eventId != null && points != null && user != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    val eventList = repository.allEvents.first()
                    val event = eventList.find { it.id == eventId }
                    // QR Scan is auto-approved attendance
                    repository.insertContribution(
                        Contribution(
                            userId = user.id,
                            eventId = eventId,
                            description = "Attended Event: ${event?.title ?: "Unknown"}",
                            points = points,
                            status = ContributionStatus.APPROVED
                        )
                    )
                    updateUserPoints(user.id, points)
                    if (event != null) {
                        addCertificateToUser(user.id, event)
                    }
                }
            }
        }
    }

    // Initial seeding if database is empty
    fun seedDataIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentUsers = repository.allUsers.first()
            if (currentUsers.isEmpty()) {
                val initialUsers = listOf(
                    User(
                        id = 1,
                        name = "John Doe",
                        email = "student@college.edu",
                        password = "password",
                        role = Role.STUDENT,
                        rollNo = "21CS101",
                        mobileNumber = "+91 9876543210",
                        technology = "Android Development (Kotlin), Firebase",
                        year = "3rd Year",
                        branch = "CSE",
                        projects = listOf(
                            Project("Club Portal App", "Software", "https://github.com/johndoe/club-portal"),
                            Project("Smart Home IoT", "Hardware", "https://github.com/johndoe/iot-home")
                        ),
                        certificates = emptyList(),
                        domain = "Android",
                        totalPoints = 1250,
                        streak = 12
                    ),
                    User(
                        id = 2,
                        name = "Dr. Smith",
                        email = "hod@college.edu",
                        password = "admin",
                        role = Role.ADMIN,
                        adminType = "HOD",
                        branch = "CSE"
                    ),
                    User(
                        id = 3,
                        name = "Club Member",
                        email = "club@college.edu",
                        password = "club",
                        role = Role.ADMIN,
                        adminType = "Club Member",
                        clubNumber = "C001"
                    )
                )
                initialUsers.forEach { repository.insertUser(it) }
                
                val initialEvents = listOf(
                    Event(1, "Android Workshop", "Master Jetpack Compose and modern Android UI development.", 50, "Tech", System.currentTimeMillis() + 86400000, isPaid = true, fee = "₹100"),
                    Event(2, "Design Seminar", "Master UI/UX principles for modern applications.", 40, "Media", System.currentTimeMillis() + 172800000, isPaid = false, fee = "Free"),
                    Event(3, "Web Dev Hackathon", "A 24-hour challenge to build innovative web solutions.", 100, "Tech", System.currentTimeMillis() + 259200000, isPaid = true, fee = "₹200"),
                    Event(4, "AI & Machine Learning 101", "Introduction to artificial intelligence and its real-world applications.", 60, "Tech", System.currentTimeMillis() + 345600000, isPaid = false, fee = "Free"),
                    Event(5, "Cloud Computing Workshop", "Explore AWS and Azure cloud infrastructure.", 75, "Tech", System.currentTimeMillis() + 432000000, isPaid = true, fee = "₹150"),
                    Event(6, "IoT Hands-on Session", "Connect hardware with software in this practical IoT workshop.", 80, "Tech", System.currentTimeMillis() + 518400000, isPaid = true, fee = "₹250"),
                    Event(7, "Open Source Contribution Day", "Learn how to contribute to major open source projects.", 50, "Tech", System.currentTimeMillis() + 604800000, isPaid = false, fee = "Free")
                )
                initialEvents.forEach { repository.insertEvent(it) }

                val initialIdeas = listOf(
                    Idea(
                        userId = 1,
                        userName = "John Doe",
                        userRole = "Student",
                        title = "AI Study Assistant",
                        description = "A mobile app that uses AI to summarize long lectures and provide quick quizzes."
                    ),
                    Idea(
                        userId = 2,
                        userName = "Dr. Smith",
                        userRole = "HOD",
                        title = "Department Management Portal",
                        description = "Streamlining student requests and faculty approvals in one centralized dashboard."
                    )
                )
                initialIdeas.forEach { repository.insertIdea(it) }
            }
        }
    }
}

class ClubViewModelFactory(private val repository: ClubRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClubViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ClubViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
