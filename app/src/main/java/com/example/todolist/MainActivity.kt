package com.example.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.todolist.data.AppDatabase
import com.example.todolist.data.PasswordUtils
import com.example.todolist.data.SessionManager
import com.example.todolist.model.Task
import com.example.todolist.model.User
import com.example.todolist.ui.navigation.Screen
import com.example.todolist.ui.screens.*
import com.example.todolist.ui.theme.TodolistTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TodolistTheme {
                TodoAppNavigation()
            }
        }
    }
}

@Composable
fun TodoAppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val taskDao = remember { db.taskDao() }
    val userDao = remember { db.userDao() }
    val coroutineScope = rememberCoroutineScope()

    var currentUserId by remember { mutableStateOf<Int?>(null) }
    var isSessionChecked by remember { mutableStateOf(false) }

    // Verify stored session against SQLite on launch
    LaunchedEffect(Unit) {
        val savedId = SessionManager.getLoggedInUserId(context)
        if (savedId != null && userDao.getUserById(savedId) != null) {
            currentUserId = savedId
        } else {
            SessionManager.clearSession(context)
            currentUserId = null
        }
        isSessionChecked = true
    }

    if (!isSessionChecked) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    val currentUser by remember(currentUserId) {
        val uid = currentUserId
        if (uid != null) userDao.observeUserById(uid) else flowOf(null)
    }.collectAsState(initial = null)

    val tasks by remember(currentUserId) {
        val uid = currentUserId
        if (uid != null) taskDao.getTasksForUser(uid) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val startDestination = remember {
        if (currentUserId != null) Screen.Home.route else Screen.Auth.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Destination 0: Login & Sign Up
        composable(Screen.Auth.route) {
            AuthScreen(
                onLogin = { username, password ->
                    val user = userDao.getUserByUsername(username)
                    if (user == null) {
                        Result.failure(Exception("No account found with username '$username'."))
                    } else if (user.passwordHash != PasswordUtils.hashPassword(password)) {
                        Result.failure(Exception("Incorrect password. Please try again."))
                    } else {
                        Result.success(user.id)
                    }
                },
                onSignUp = { username, password ->
                    val existing = userDao.getUserByUsername(username)
                    if (existing != null) {
                        Result.failure(Exception("Username '$username' is already taken."))
                    } else {
                        val newUserId = userDao.insertUser(
                            User(
                                username = username,
                                passwordHash = PasswordUtils.hashPassword(password)
                            )
                        ).toInt()
                        taskDao.insertAll(Task.getStarterTasksForUser(newUserId))
                        Result.success(newUserId)
                    }
                },
                onAuthSuccess = { userId ->
                    SessionManager.saveLoggedInUserId(context, userId)
                    currentUserId = userId
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }

        // Destination 1: Home / User's Task List
        composable(Screen.Home.route) {
            HomeScreen(
                username = currentUser?.username ?: "there",
                tasks = tasks,
                onToggleComplete = { id, completed ->
                    coroutineScope.launch {
                        taskDao.updateTaskCompletion(id, completed)
                    }
                },
                onDeleteTask = { id ->
                    coroutineScope.launch {
                        taskDao.deleteTaskById(id)
                    }
                },
                onNavigateToDetail = { id ->
                    navController.navigate(Screen.TaskDetail.createRoute(id))
                },
                onNavigateToAddEdit = { id ->
                    navController.navigate(Screen.AddEditTask.createRoute(id))
                },
                onNavigateToStats = {
                    navController.navigate(Screen.Stats.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToAbout = {
                    navController.navigate(Screen.About.route)
                }
            )
        }

        // Destination 2: Task Details (Passing taskId argument)
        composable(
            route = Screen.TaskDetail.route,
            arguments = listOf(
                navArgument("taskId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getInt("taskId") ?: -1
            TaskDetailScreen(
                taskId = taskId,
                tasks = tasks,
                onToggleComplete = { id, completed ->
                    coroutineScope.launch {
                        taskDao.updateTaskCompletion(id, completed)
                    }
                },
                onDeleteTask = { id ->
                    coroutineScope.launch {
                        taskDao.deleteTaskById(id)
                    }
                },
                onNavigateToEdit = { id ->
                    navController.navigate(Screen.AddEditTask.createRoute(id))
                },
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // Destination 3: Create / Edit Task Form (Optional taskId argument)
        composable(
            route = Screen.AddEditTask.route,
            arguments = listOf(
                navArgument("taskId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val taskIdArg = backStackEntry.arguments?.getInt("taskId") ?: -1
            val taskId = if (taskIdArg != -1) taskIdArg else null

            AddEditTaskScreen(
                taskId = taskId,
                tasks = tasks,
                onSaveTask = { title, description, category, priority ->
                    val uid = currentUserId ?: return@AddEditTaskScreen
                    coroutineScope.launch {
                        if (taskId == null) {
                            taskDao.insertTask(
                                Task(
                                    userId = uid,
                                    title = title,
                                    description = description,
                                    category = category,
                                    priority = priority,
                                    completed = false
                                )
                            )
                        } else {
                            val existing = tasks.find { it.id == taskId }
                            if (existing != null) {
                                taskDao.updateTask(
                                    existing.copy(
                                        title = title,
                                        description = description,
                                        category = category,
                                        priority = priority
                                    )
                                )
                            }
                        }
                    }
                },
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // Destination 4: Progress & Analytics
        composable(Screen.Stats.route) {
            StatsScreen(
                tasks = tasks,
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // Destination 5: User Profile (View/Edit Username, Reset Password, Logout)
        composable(Screen.Profile.route) {
            ProfileScreen(
                user = currentUser,
                tasks = tasks,
                onUpdateUsername = { newUsername ->
                    val uid = currentUserId ?: return@ProfileScreen Result.failure(Exception("Not logged in."))
                    val existing = userDao.getUserByUsername(newUsername)
                    if (existing != null && existing.id != uid) {
                        Result.failure(Exception("Username '$newUsername' is already taken."))
                    } else {
                        userDao.updateUsername(uid, newUsername)
                        Result.success(Unit)
                    }
                },
                onResetPassword = { currentPassword, newPassword ->
                    val uid = currentUserId ?: return@ProfileScreen Result.failure(Exception("Not logged in."))
                    val user = userDao.getUserById(uid)
                        ?: return@ProfileScreen Result.failure(Exception("User not found."))
                    if (user.passwordHash != PasswordUtils.hashPassword(currentPassword)) {
                        Result.failure(Exception("Current password is incorrect."))
                    } else {
                        userDao.updatePassword(uid, PasswordUtils.hashPassword(newPassword))
                        Result.success(Unit)
                    }
                },
                onLogout = {
                    SessionManager.clearSession(context)
                    currentUserId = null
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }

        // Destination 6: About & TP Reference
        composable(Screen.About.route) {
            AboutScreen(
                onNavigateBack = {
                    navController.navigateUp()
                }
            )
        }
    }
}
