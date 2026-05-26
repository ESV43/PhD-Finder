package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phd_positions")
data class PhdPosition(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val university: String,
    val department: String,
    val location: String,
    val researchTopic: String,
    val fundingStatus: String, // "Fully Funded", "Partially Funded", "Self-Funded"
    val stipend: String,
    val source: String, // "LinkedIn", "FindAPhD", "Nature Careers", "ResearchGate"
    val deadline: String,
    val requirements: String, // Stringified list of requirements separated by pipe | or newline
    val description: String,
    val contactEmail: String,
    val postUrl: String,
    val scrapedAt: Long = System.currentTimeMillis(),
    val isSaved: Boolean = false,
    val applicationStatus: String = "None" // "None", "Saved", "In Progress", "Applied", "Interviewing", "Offered", "Rejected"
)
