package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PhdPosition
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PhdViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_activity_scaffold")
                ) { innerPadding ->
                    PhdAppContent(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun PhdAppContent(
    modifier: Modifier = Modifier,
    viewModel: PhdViewModel = viewModel()
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Scrape Console, 1 = Explore Feed, 2 = Tracker

    val isScraping by viewModel.isScraping.collectAsStateWithLifecycle()
    val terminalLogs by viewModel.terminalLogs.collectAsStateWithLifecycle()
    val feedPositions by viewModel.positionsFeed.collectAsStateWithLifecycle()
    val trackedPositions by viewModel.trackedPositions.collectAsStateWithLifecycle()
    val selectedPosition by viewModel.selectedPosition.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFundingFilter by viewModel.selectedFundingFilter.collectAsStateWithLifecycle()

    var showAddCustomDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Header Area
            AcademicHeader()

            // Dynamic Tabs Row Design
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("navigation_tabs")
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Scrape & Simulate", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Icon(Icons.Default.Refresh, contentDescription = "Scrape Console") },
                    modifier = Modifier.testTag("tab_scrape")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Explore Feed (${feedPositions.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Icon(Icons.Default.List, contentDescription = "Explore Feed") },
                    modifier = Modifier.testTag("tab_feed")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("My Tracker (${trackedPositions.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Icon(Icons.Default.Check, contentDescription = "Tracker") },
                    modifier = Modifier.testTag("tab_tracker")
                )
            }

            // Core Page Rendering Layer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> ScrapeConsoleScreen(
                        viewModel = viewModel,
                        isScraping = isScraping,
                        terminalLogs = terminalLogs,
                        onNavigateToFeed = { activeTab = 1 }
                    )
                    1 -> ExploreFeedScreen(
                        viewModel = viewModel,
                        feedPositions = feedPositions,
                        searchQuery = searchQuery,
                        selectedFundingFilter = selectedFundingFilter,
                        onPositionClick = { viewModel.selectPosition(it) }
                    )
                    2 -> ApplicationsTrackerScreen(
                        viewModel = viewModel,
                        trackedPositions = trackedPositions,
                        onPositionClick = { viewModel.selectPosition(it) }
                    )
                }
            }
        }

        // Floating Action Button to Add Custom Position
        FloatingActionButton(
            onClick = { showAddCustomDialog = true },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_custom_position_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add custom PhD application candidate")
        }

        // Position details Modal overlay
        selectedPosition?.let { position ->
            PhdDetailsDialog(
                position = position,
                onDismiss = { viewModel.selectPosition(null) },
                onToggleSaved = { viewModel.toggleSaved(position) },
                onStatusChange = { viewModel.updateApplicationStatus(position, it) }
            )
        }

        // Custom vacancy manual adder dialog
        if (showAddCustomDialog) {
            AddCustomPositionDialog(
                onDismiss = { showAddCustomDialog = false },
                onConfirm = { custom ->
                    viewModel.addCustomPosition(
                        title = custom.title,
                        university = custom.university,
                        department = custom.department,
                        location = custom.location,
                        researchTopic = custom.researchTopic,
                        fundingStatus = custom.fundingStatus,
                        stipend = custom.stipend,
                        deadline = custom.deadline,
                        requirements = custom.requirements,
                        description = custom.description,
                        contactEmail = custom.contactEmail,
                        postUrl = custom.postUrl,
                        initialStatus = custom.initialStatus
                    )
                    Toast.makeText(context, "Added PhD vacancy successfully!", Toast.LENGTH_SHORT).show()
                    showAddCustomDialog = false
                    activeTab = 2 // Relocate to tracker directly
                }
            )
        }
    }
}

@Composable
fun AcademicHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "ScholarHunt",
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "PhD Finder • Scraped 2m ago",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "JD",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ==================== TAB 0: SCRAPE & SIMULATE TERMINAL ====================

@Composable
fun ScrapeConsoleScreen(
    viewModel: PhdViewModel,
    isScraping: Boolean,
    terminalLogs: List<String>,
    onNavigateToFeed: () -> Unit
) {
    var subjectQuery by remember { mutableStateOf("Machine Learning") }
    var chosenFunding by remember { mutableStateOf("Fully Funded") }
    val subjectsList = listOf("Machine Learning", "Quantum Computing", "Bioinformatics", "Neuroscience", "Environmental Sciences")
    val scope = rememberCoroutineScope()
    val terminalListState = rememberLazyListState()

    // Slide down to newest logs line live
    LaunchedEffect(terminalLogs.size) {
        if (terminalLogs.isNotEmpty()) {
            terminalListState.animateScrollToItem(terminalLogs.size - 1)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("scrape_console_view")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Target Research Parameter",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Research Topic Focus:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Simple select list chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectsList.take(3).forEach { sub ->
                            FilterChip(
                                selected = subjectQuery == sub,
                                onClick = { subjectQuery = sub },
                                label = { Text(sub, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectsList.drop(3).forEach { sub ->
                            FilterChip(
                                selected = subjectQuery == sub,
                                onClick = { subjectQuery = sub },
                                label = { Text(sub, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = subjectQuery,
                        onValueChange = { subjectQuery = it },
                        label = { Text("Custom Research Area") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Query focus") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_topic_field")
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Funding Eligibility Filter:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Fully Funded", "Partially Funded", "Self-Funded").forEach { fund ->
                            val isSelected = chosenFunding == fund
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { chosenFunding = fund }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fund,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.scrapePositions(subjectQuery, chosenFunding)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScraping) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        enabled = !isScraping && subjectQuery.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("trigger_scraping_btn")
                    ) {
                        if (isScraping) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Crawling & Structuring Live...")
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Execute Real-Time Scraping Session")
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Visual Web Console Traces",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (terminalLogs.isNotEmpty() && !isScraping) {
                    TextButton(
                        onClick = { onNavigateToFeed() },
                        modifier = Modifier.testTag("jump_to_feed_btn")
                    ) {
                        Text("View Scraped Outputs", fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Terminal Log Console View Mock
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF070A13))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                if (terminalLogs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Terminal awaiting execution...\nSelect a topic above to query sources like LinkedIn, FindAPhD, & Nature Careers.",
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                } else {
                    LazyColumn(
                        state = terminalListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(terminalLogs) { log ->
                            val color = when {
                                log.contains("[SUCCESS]") -> Color(0xFF10B981)
                                log.contains("[ERROR]") -> Color(0xFFF43F5E)
                                log.contains("[WARN]") -> Color(0xFFF59E0B)
                                log.contains("[AI]") -> Color(0xFF818CF8)
                                else -> Color(0xFF38BDF8)
                            }
                            Text(
                                text = log,
                                color = color,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==================== TAB 1: EXPLORE DISCOVER FEED ====================

@Composable
fun ExploreFeedScreen(
    viewModel: PhdViewModel,
    feedPositions: List<PhdPosition>,
    searchQuery: String,
    selectedFundingFilter: String,
    onPositionClick: (PhdPosition) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explore_feed_view")
    ) {
        // Filters & Searching Panel
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("Search by university, topic, city...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search input") },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Delete, contentDescription = "Clear search query")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_field_explore")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Fast Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Filters decoration",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    listOf("All", "Fully Funded", "Partially Funded", "Self-Funded").forEach { opt ->
                        val isSel = selectedFundingFilter == opt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(30.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    1.dp,
                                    if (isSel) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                    RoundedCornerShape(30.dp)
                                )
                                .clickable { viewModel.updateFundingFilter(opt) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = opt,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Action header (Feed cleanup / stats)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aggregated Openings (${feedPositions.size} found)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
                if (feedPositions.isNotEmpty()) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        onClick = { viewModel.clearScrapedFeed() },
                        modifier = Modifier.testTag("clear_feed_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Purge Unsaved", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Empty Status placeholder
        if (feedPositions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No open PhD positions matches research parameters.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try clearing search filters or head to the 'Scrape & Simulate' module to fetch new live positions from LinkedIn and FindAPhD.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(feedPositions) { position ->
                PhdPositionCard(
                    position = position,
                    onClick = { onPositionClick(position) },
                    onToggleSaved = { viewModel.toggleSaved(position) }
                )
            }
        }
    }
}

@Composable
fun PhdPositionCard(
    position: PhdPosition,
    onClick: () -> Unit,
    onToggleSaved: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp), // 3xl RoundedCorners from design HTML
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() }
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                RoundedCornerShape(24.dp)
            )
            .testTag("phd_position_card_outer")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Meta Row Source & Funding
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Funding status badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.onPrimary) // #381E72 background
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = position.fundingStatus.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = MaterialTheme.colorScheme.primary // #D0BCFF text
                    )
                }

                // Source label with dot indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Source: ${position.source}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant // #938F99
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                when (position.source) {
                                    "LinkedIn" -> Color(0xFF3B82F6) // blue-500
                                    else -> Color(0xFF22C55E) // green-500
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Details
            Text(
                text = position.title,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${position.university} • ${position.location}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant // #CAC4D0
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom interactivity panel matching layout patterns in HTML (avatars/initials + button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stacked research/applicant avatar indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (position.university.length >= 2) position.university.take(2).uppercase() else "UN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (position.researchTopic.length >= 2) position.researchTopic.take(2).uppercase() else "PH",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Interaction Action controls: View Details button & save heart
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onToggleSaved() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (position.isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save target vacancy bookmark",
                            tint = if (position.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Transparent)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            .clickable { onClick() }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "View Details",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary // #D0BCFF text
                        )
                    }
                }
            }
        }
    }
}

// ==================== TAB 2: TRACKER APPS ====================

@Composable
fun ApplicationsTrackerScreen(
    viewModel: PhdViewModel,
    trackedPositions: List<PhdPosition>,
    onPositionClick: (PhdPosition) -> Unit
) {
    // Splits tracked applications into stages
    val savedStage = trackedPositions.filter { it.applicationStatus == "Saved" }
    val progressStage = trackedPositions.filter { it.applicationStatus == "In Progress" }
    val appliedStage = trackedPositions.filter { it.applicationStatus == "Applied" }
    val offerStage = trackedPositions.filter { it.applicationStatus == "Interviewing" || it.applicationStatus == "Offered" || it.applicationStatus == "Rejected" }

    var selectedStageIndex by remember { mutableStateOf(0) } // 0 = Saved, 1 = Preparing, 2 = Applied, 3 = Outcomes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tracker_board_view")
    ) {
        // Tracker stats mini banner
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                TrackerMiniStat("Saved", savedStage.size, MaterialTheme.colorScheme.secondary)
                TrackerMiniStat("Drafting", progressStage.size, MaterialTheme.colorScheme.tertiary)
                TrackerMiniStat("Applied", appliedStage.size, MaterialTheme.colorScheme.primary)
                TrackerMiniStat("Active/Outcomes", offerStage.size, MaterialTheme.colorScheme.primary)
            }
        }

        // Subcategory selection row tabs
        TabRow(
            selectedTabIndex = selectedStageIndex,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            val stages = listOf("Saved", "In Progress", "Applied", "Outcomes")
            stages.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedStageIndex == idx,
                    onClick = { selectedStageIndex = idx },
                    text = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        val activeList = when (selectedStageIndex) {
            0 -> savedStage
            1 -> progressStage
            2 -> appliedStage
            else -> offerStage
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeList.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No applications inside this stage.",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "Locate listings in the 'Explore Feed' and update their tracking stages inside the detail panel.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            } else {
                items(activeList) { position ->
                    TrackerPositionRow(
                        position = position,
                        onClick = { onPositionClick(position) }
                    )
                }
            }
        }
    }
}

@Composable
fun TrackerMiniStat(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            fontWeight = FontWeight.Black,
            fontSize = 17.sp,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
        )
    }
}

@Composable
fun TrackerPositionRow(
    position: PhdPosition,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() }
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                RoundedCornerShape(10.dp)
            )
            .testTag("tracker_row_item")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = position.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${position.university} • ${position.location}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                // Stage indicator pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = position.applicationStatus,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Deadline warning pill
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Deadline",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                )
                Text(
                    text = position.deadline,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ==================== DIALOG 1: PhD VACANCY DETAILS MODAL ====================

@Composable
fun PhdDetailsDialog(
    position: PhdPosition,
    onDismiss: () -> Unit,
    onToggleSaved: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    RoundedCornerShape(16.dp)
                )
                .testTag("phd_details_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = position.university,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = position.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }

                    IconButton(
                        onClick = { onDismiss() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("close_details_dialog")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Close details modal", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Quick stats meta container
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DetailSpecRow("Topic Focus", position.researchTopic)
                                DetailSpecRow("Funding Status", position.fundingStatus)
                                DetailSpecRow("Stipend Value", position.stipend)
                                DetailSpecRow("Location", position.location)
                                DetailSpecRow("Deadline", position.deadline)
                                DetailSpecRow("Scrape Source", position.source)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Status updating board
                    item {
                        Text(
                            text = "Aspirant Applications Status:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val statuses = listOf("Saved", "In Progress", "Applied", "Interviewing", "Offered")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            statuses.forEach { st ->
                                val isAct = position.applicationStatus == st
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isAct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { onStatusChange(st) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = st,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAct) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Description text block
                    item {
                        Text(
                            text = "Research Project Abstract",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = position.description,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Requirements split list
                    item {
                        Text(
                            text = "Academic Prerequisites & Requirements",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val requirementsList = position.requirements.split("|")
                        requirementsList.forEach { req ->
                            if (req.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    Text(
                                        text = req.trim(),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(10.dp))

                // Bottom CTA controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Contact Prof implicit mail button
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:")
                                putExtra(Intent.EXTRA_EMAIL, arrayOf(position.contactEmail))
                                putExtra(Intent.EXTRA_SUBJECT, "Inquiry: ${position.title}")
                                putExtra(Intent.EXTRA_TEXT, "Dear Admissions Board / Professor,\n\nI am writing to express my strong interest in the open PhD position: '${position.title}' at ${position.university}.\n\nKind regards,\n[My Name]")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "No email client app found.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Contact Labs", fontSize = 12.sp)
                    }

                    // Visit listing simulation button
                    Button(
                        onClick = {
                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(position.postUrl))
                            try {
                                context.startActivity(browserIntent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Cannot open browser link.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply Online", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSpecRow(label: String, valText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Text(
            text = valText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ==================== DIALOG 2: ADD CUSTOM PhD CANDIDATE ====================

data class CustomPhdInput(
    val title: String,
    val university: String,
    val department: String,
    val location: String,
    val researchTopic: String,
    val fundingStatus: String,
    val stipend: String,
    val deadline: String,
    val requirements: String,
    val description: String,
    val contactEmail: String,
    val postUrl: String,
    val initialStatus: String
)

@Composable
fun AddCustomPositionDialog(
    onDismiss: () -> Unit,
    onConfirm: (CustomPhdInput) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var university by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("Machine Learning") }
    var funding by remember { mutableStateOf("Fully Funded") }
    var stipend by remember { mutableStateOf("$35,000 / year + tuition waiver") }
    var deadline by remember { mutableStateOf("2026-12-15") }
    var requirements by remember { mutableStateOf("MSc Degree | Strong coding skills | English IELTS 7+") }
    var description by remember { mutableStateOf("Custom academic position focusing on state-of-the-art developments.") }
    var contact by remember { mutableStateOf("prof@university.edu") }
    var url by remember { mutableStateOf("https://university.edu") }
    var trackerStatus by remember { mutableStateOf("Saved") }

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    RoundedCornerShape(16.dp)
                )
                .testTag("add_custom_position_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Add Custom PhD Position",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Vacancy/Project Title *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_title_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = university,
                            onValueChange = { university = it },
                            label = { Text("University/Institute Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = department,
                            onValueChange = { department = it },
                            label = { Text("Faculty/Department") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location (e.g. Zurich, Switzerland)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Research Topic (e.g. Bioinformatics)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Funding Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Fully Funded", "Partially Funded", "Self-Funded").forEach { fund ->
                                val isSel = funding == fund
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { funding = fund }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = fund,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = stipend,
                            onValueChange = { stipend = it },
                            label = { Text("Stipend/Salary Rate") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = deadline,
                            onValueChange = { deadline = it },
                            label = { Text("Deadline (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = requirements,
                            onValueChange = { requirements = it },
                            label = { Text("Requirements (separate by '|')") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Brief Description") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it },
                            label = { Text("Contact Professor Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("Post/Information URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Add to Tracker as:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Saved", "In Progress", "Applied").forEach { st ->
                                val isSel = trackerStatus == st
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { trackerStatus = st }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = st,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dismiss_custom_dialog_btn")
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            onConfirm(
                                CustomPhdInput(
                                    title = title,
                                    university = university,
                                    department = department,
                                    location = location,
                                    researchTopic = topic,
                                    fundingStatus = funding,
                                    stipend = stipend,
                                    deadline = deadline,
                                    requirements = requirements,
                                    description = description,
                                    contactEmail = contact,
                                    postUrl = url,
                                    initialStatus = trackerStatus
                                )
                            )
                        },
                        enabled = title.isNotBlank() && university.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_custom_dialog_btn")
                    ) {
                        Text("Add Vacancy")
                    }
                }
            }
        }
    }
}
