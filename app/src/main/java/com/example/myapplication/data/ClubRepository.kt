package com.example.myapplication.data

import com.example.myapplication.model.*
import kotlinx.coroutines.flow.Flow

class ClubRepository(private val clubDao: ClubDao) {
    val allUsers: Flow<List<User>> = clubDao.getAllUsers()
    val allEvents: Flow<List<Event>> = clubDao.getAllEvents()
    val allContributions: Flow<List<Contribution>> = clubDao.getAllContributions()
    val allIdeas: Flow<List<Idea>> = clubDao.getAllIdeas()
    val allRegistrations: Flow<List<EventRegistration>> = clubDao.getAllRegistrations()

    suspend fun insertUser(user: User) = clubDao.insertUser(user)
    suspend fun insertEvent(event: Event) = clubDao.insertEvent(event)
    suspend fun insertContribution(contribution: Contribution) = clubDao.insertContribution(contribution)
    suspend fun updateContribution(contribution: Contribution) = clubDao.updateContribution(contribution)
    suspend fun updateUser(user: User) = clubDao.updateUser(user)
    suspend fun getUserById(id: Int): User? = clubDao.getUserById(id)
    suspend fun insertIdea(idea: Idea) = clubDao.insertIdea(idea)
    suspend fun insertRegistration(registration: EventRegistration) = clubDao.insertRegistration(registration)
}
