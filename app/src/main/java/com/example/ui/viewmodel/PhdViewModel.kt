package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.GeminiScraperRepository
import com.example.data.PhdPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PhdViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val phdDao = db.phdDao()
    private val repository = GeminiScraperRepository(phdDao)

    // User search & filter parameters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFundingFilter = MutableStateFlow("All")
    val selectedFundingFilter: StateFlow<String> = _selectedFundingFilter.asStateFlow()

    // Scrape states
    private val _isScraping = MutableStateFlow(false)
    val isScraping: StateFlow<Boolean> = _isScraping.asStateFlow()

    private val _terminalLogs = MutableStateFlow<List<String>>(emptyList())
    val terminalLogs: StateFlow<List<String>> = _terminalLogs.asStateFlow()

    private val _scrapingTopic = MutableStateFlow("")
    val scrapingTopic: StateFlow<String> = _scrapingTopic.asStateFlow()

    // Load ALL scraped positions from DB & filter reactively
    val positionsFeed: StateFlow<List<PhdPosition>> = combine(
        phdDao.getAllPositions(),
        _searchQuery,
        _selectedFundingFilter
    ) { allList, query, funding ->
        allList.filter { pos ->
            val matchesQuery = query.isEmpty() || 
                pos.title.contains(query, ignoreCase = true) ||
                pos.university.contains(query, ignoreCase = true) ||
                pos.researchTopic.contains(query, ignoreCase = true) ||
                pos.location.contains(query, ignoreCase = true)
            
            val matchesFunding = funding == "All" || pos.fundingStatus.equals(funding, ignoreCase = true)
            
            matchesQuery && matchesFunding
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Saved/Applied applications tracking state
    val trackedPositions: StateFlow<List<PhdPosition>> = phdDao.getSavedAndTrackedPositions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active detail position selected for details popup
    private val _selectedPosition = MutableStateFlow<PhdPosition?>(null)
    val selectedPosition: StateFlow<PhdPosition?> = _selectedPosition.asStateFlow()

    init {
        // Pre-populate some starter research positions if database is completely empty so users don't start with a blank screen
        viewModelScope.launch(Dispatchers.IO) {
            phdDao.getAllPositions().first().let { currentList ->
                if (currentList.isEmpty()) {
                    // Prepopulate 3 typical starters
                    val starters = listOf(
                        PhdPosition(
                            title = "PhD Position in Foundation Models and Agentic AI",
                            university = "Stanford University",
                            department = "Informatics & AI Division",
                            location = "Stanford, USA",
                            researchTopic = "Machine Learning",
                            fundingStatus = "Fully Funded",
                            stipend = "$44,500/yr + full tuition wafer + comprehensive health benefits",
                            source = "LinkedIn",
                            deadline = "2026-11-15",
                            requirements = "MSc in CS/Stats/Data Science | Publication in NeurIPS/ICML is highly regarded | Exceptional quantitative base",
                            description = "This research project investigates modern methods of grounding LLM agent actions to real world state estimators. The fully-funded candidate will operate with dedicated high-performance clusters and enjoy rich industry networking with top AI labs.",
                            contactEmail = "ai-grad@cs.stanford.edu",
                            postUrl = "https://linkedin.com/jobs/stanford-agentic"
                        ),
                        PhdPosition(
                            title = "Doctoral Assistant in Quantum Algorithms & Error Correction",
                            university = "ETH Zurich",
                            department = "Department of Physics",
                            location = "Zurich, Switzerland",
                            researchTopic = "Quantum Computing",
                            fundingStatus = "Fully Funded",
                            stipend = "CHF 53,200/year (100% researcher scale equivalent)",
                            source = "FindAPhD",
                            deadline = "2026-10-01",
                            requirements = "Excellent Master degree in Physics or Quantum Information | Demonstrated background with Qiskit simulations | Mathematical rigour",
                            description = "Investigate optimal syndrome decoding methods on surface code lattices under multi-qubit correlated environments. Join a state-of-the-art quantum ecosystem with regular access to cryo-laboratories and academic partner assemblies.",
                            contactEmail = "physics-phd@ethz.ch",
                            postUrl = "https://findaphd.com/eth-quantum"
                        ),
                        PhdPosition(
                            title = "Research Fellowship in Single-Cell Cancer Bioinformatics",
                            university = "University of Cambridge",
                            department = "Sanger Institute",
                            location = "Cambridge, United Kingdom",
                            researchTopic = "Bioinformatics",
                            fundingStatus = "Fully Funded",
                            stipend = "£22,000 net/year stipend + college residence credit",
                            source = "Nature Careers",
                            deadline = "2026-09-10",
                            requirements = "Master in Bioinformatics, Genomics, or Biostatistics | Proficient in R/Bioconductor and Python | Experience with single-cell RNA datasets",
                            description = "Pioneer computational modeling methods to study cellular heterogeneities in resistant solid-state cancer tissues. The doctoral candidate will be integrated in active medical research boards across the UK.",
                            contactEmail = "sanger-admissions@cam.ac.uk",
                            postUrl = "https://nature.com/careers/cambridge-bioinformatics"
                        )
                    )
                    phdDao.insertPositions(starters)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFundingFilter(funding: String) {
        _selectedFundingFilter.value = funding
    }

    fun selectPosition(position: PhdPosition?) {
        _selectedPosition.value = position
    }

    fun toggleSaved(position: PhdPosition) {
        viewModelScope.launch(Dispatchers.IO) {
            val updatedSaved = !position.isSaved
            phdDao.setSaved(position.id, updatedSaved)
            
            // If it is toggled saved, check and potentially elevate its status
            if (updatedSaved && position.applicationStatus == "None") {
                phdDao.updateApplicationStatus(position.id, "Saved")
            } else if (!updatedSaved && position.applicationStatus == "Saved") {
                phdDao.updateApplicationStatus(position.id, "None")
            }
            
            // Sync with current detail focus if selected
            _selectedPosition.value?.let { current ->
                if (current.id == position.id) {
                    _selectedPosition.value = current.copy(
                        isSaved = updatedSaved,
                        applicationStatus = if (updatedSaved && current.applicationStatus == "None") "Saved" else current.applicationStatus
                    )
                }
            }
        }
    }

    fun updateApplicationStatus(position: PhdPosition, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            phdDao.updateApplicationStatus(position.id, status)
            
            // If changed to None AND is saved, keep saved. If not saved, remove entirely if and when custom query is run
            // Let's also sync state details:
            _selectedPosition.value?.let { current ->
                if (current.id == position.id) {
                    _selectedPosition.value = current.copy(applicationStatus = status)
                }
            }
        }
    }

    fun scrapePositions(topic: String, funding: String) {
        if (topic.isBlank() || _isScraping.value) return
        
        viewModelScope.launch(Dispatchers.IO) {
            _isScraping.value = true
            _scrapingTopic.value = topic
            _terminalLogs.value = emptyList()
            
            repository.triggerScraper(topic, funding).collect { logLine ->
                _terminalLogs.update { currentLogs ->
                    currentLogs + logLine
                }
            }
            _isScraping.value = false
        }
    }

    fun clearScrapedFeed() {
        viewModelScope.launch(Dispatchers.IO) {
            phdDao.clearScrapedPositions()
        }
    }

    fun addCustomPosition(
        title: String,
        university: String,
        department: String,
        location: String,
        researchTopic: String,
        fundingStatus: String,
        stipend: String,
        deadline: String,
        requirements: String,
        description: String,
        contactEmail: String,
        postUrl: String,
        initialStatus: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val custom = PhdPosition(
                title = title,
                university = university,
                department = department,
                location = location,
                researchTopic = researchTopic,
                fundingStatus = fundingStatus,
                stipend = stipend,
                source = "Custom Add",
                deadline = if (deadline.isBlank()) "None" else deadline,
                requirements = requirements,
                description = description,
                contactEmail = contactEmail,
                postUrl = postUrl,
                isSaved = initialStatus == "Saved",
                applicationStatus = initialStatus
            )
            phdDao.insertPosition(custom)
        }
    }
}
