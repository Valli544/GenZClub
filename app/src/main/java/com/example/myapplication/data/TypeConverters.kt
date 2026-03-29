package com.example.myapplication.data

import androidx.room.TypeConverter
import com.example.myapplication.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromRole(role: Role): String = role.name

    @TypeConverter
    fun toRole(role: String): Role = Role.valueOf(role)

    @TypeConverter
    fun fromContributionStatus(status: ContributionStatus): String = status.name

    @TypeConverter
    fun toContributionStatus(status: String): ContributionStatus = ContributionStatus.valueOf(status)

    @TypeConverter
    fun fromLevel(level: Level): String = level.name

    @TypeConverter
    fun toLevel(level: String): Level = Level.valueOf(level)

    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(",")

    @TypeConverter
    fun toStringList(value: String): List<String> = if (value.isEmpty()) emptyList() else value.split(",")

    @TypeConverter
    fun fromProjectList(value: List<Project>): String = gson.toJson(value)

    @TypeConverter
    fun toProjectList(value: String): List<Project> {
        val listType = object : TypeToken<List<Project>>() {}.type
        return gson.fromJson(value, listType) ?: emptyList()
    }

    @TypeConverter
    fun fromCertificateList(value: List<Certificate>): String = gson.toJson(value)

    @TypeConverter
    fun toCertificateList(value: String): List<Certificate> {
        val listType = object : TypeToken<List<Certificate>>() {}.type
        return gson.fromJson(value, listType) ?: emptyList()
    }

    @TypeConverter
    fun fromTeamMemberList(value: List<TeamMember>): String = gson.toJson(value)

    @TypeConverter
    fun toTeamMemberList(value: String): List<TeamMember> {
        val listType = object : TypeToken<List<TeamMember>>() {}.type
        return gson.fromJson(value, listType) ?: emptyList()
    }
}
