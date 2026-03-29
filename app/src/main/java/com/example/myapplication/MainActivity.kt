package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.model.Role
import com.example.myapplication.ui.screens.*
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.ClubViewModel
import com.example.myapplication.viewmodel.ClubViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ClubViewModel by viewModels {
        ClubViewModelFactory((application as ClubApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Move seeding to background thread to prevent UI hang
        lifecycleScope.launch(Dispatchers.IO) {
            viewModel.seedDataIfEmpty()
        }

        setContent {
            val userDarkMode by viewModel.isDarkMode.collectAsState()
            val systemDarkMode = isSystemInDarkTheme()
            val darkMode = userDarkMode ?: systemDarkMode

            MyApplicationTheme(darkTheme = darkMode) {
                val currentUser by viewModel.currentUser.collectAsState()

                if (currentUser == null) {
                    LoginScreen(viewModel = viewModel, onLoginSuccess = { /* Managed by State */ })
                } else {
                    MainScreen(viewModel)
                }
            }
        }
    }
}

sealed class AppScreen(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : AppScreen("dashboard", "Home", Icons.Default.Home)
    object Events : AppScreen("events", "Events", Icons.Default.DateRange)
    object Leaderboard : AppScreen("leaderboard", "Ranking", Icons.AutoMirrored.Filled.List)
    object Idea : AppScreen("idea", "Idea", Icons.Default.Lightbulb)
    object AdminDashboard : AppScreen("admin", "Admin", Icons.Default.CheckCircle)
    object Profile : AppScreen("profile", "Profile", Icons.Default.Person)
}

@Composable
fun MainScreen(viewModel: ClubViewModel) {
    val navController = rememberNavController()
    val currentUser by viewModel.currentUser.collectAsState()
    val userDarkMode by viewModel.isDarkMode.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    val navItems = remember(currentUser) {
        if (currentUser?.role == Role.ADMIN) {
            listOf(AppScreen.AdminDashboard, AppScreen.Leaderboard, AppScreen.Idea)
        } else {
            listOf(AppScreen.Dashboard, AppScreen.Events, AppScreen.Leaderboard, AppScreen.Idea)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(320.dp)) {
                currentUser?.let { user ->
                    Column(modifier = Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.padding(12.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(user.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(user.rollNo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("${user.branch} | ${user.year}", style = MaterialTheme.typography.labelLarge)
                        Text(user.email, style = MaterialTheme.typography.bodySmall)
                    }
                }
                
                HorizontalDivider()
                
                NavigationDrawerItem(
                    label = { Text("View Full Profile") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(AppScreen.Profile.route)
                    },
                    icon = { Icon(Icons.Default.AccountBox, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("LinkedIn") },
                    selected = false,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://www.linkedin.com".toUri())
                        context.startActivity(intent)
                    },
                    icon = { Icon(Icons.Default.Share, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                
                NavigationDrawerItem(
                    label = { Text("GitHub") },
                    selected = false,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://github.com".toUri())
                        context.startActivity(intent)
                    },
                    icon = { Icon(Icons.Default.Star, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                
                Spacer(Modifier.weight(1f))
                
                Text(
                    "Club Portal v1.0",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                SettingsTopBar(
                    viewModel = viewModel,
                    isDarkMode = userDarkMode ?: isSystemInDarkTheme(),
                    onMenuClick = {
                        scope.launch { drawerState.open() }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    navItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = null) },
                            label = { Text(screen.label, style = MaterialTheme.typography.labelSmall) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = navItems.first().route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(AppScreen.Dashboard.route) { DashboardScreen(viewModel, onExploreEvents = { navController.navigate(AppScreen.Events.route) }) }
                composable(AppScreen.Events.route) { EventsScreen(viewModel, userId = currentUser?.id ?: 0) }
                composable(AppScreen.Leaderboard.route) { LeaderboardScreen(viewModel) }
                composable(AppScreen.Idea.route) { IdeaScreen(viewModel) }
                composable(AppScreen.AdminDashboard.route) {
                    AdminFlow(viewModel)
                }
                composable(AppScreen.Profile.route) {
                    currentUser?.let { ProfileScreen(it, viewModel) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(
    viewModel: ClubViewModel,
    isDarkMode: Boolean,
    onMenuClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    CenterAlignedTopAppBar(
        title = {
            Text(
                "CLUB PORTAL",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, contentDescription = "Menu")
            }
        },
        actions = {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode") },
                    onClick = {
                        viewModel.toggleTheme(!isDarkMode)
                        showMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            if (isDarkMode) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                            contentDescription = null
                        )
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Logout", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        viewModel.logout()
                        showMenu = false
                    },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                )
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun AdminFlow(viewModel: ClubViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Approve", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("New Event", fontWeight = FontWeight.Bold) }
            )
        }
        if (selectedTab == 0) {
            AdminScreen(viewModel)
        } else {
            CreateEventScreen(viewModel)
        }
    }
}
