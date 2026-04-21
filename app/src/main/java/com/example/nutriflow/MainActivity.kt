package com.example.nutriflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.nutriflow.navigation.BottomNavItem
import com.example.nutriflow.navigation.NutriFlowNavHost
import com.example.nutriflow.navigation.Screen
import com.example.nutriflow.ui.components.DraggableFab
import com.example.nutriflow.ui.components.NutriFlowBottomNavBar
import com.example.nutriflow.ui.screens.CozeChatDialog
import com.example.nutriflow.ui.theme.NutriFlowTheme
import com.example.nutriflow.ui.viewmodel.AuthState
import com.example.nutriflow.ui.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NutriFlowTheme {
                NutriFlowApp()
            }
        }
    }
}

@Composable
fun NutriFlowApp(authViewModel: AuthViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val authState by authViewModel.authState.collectAsState()

    var showChatDialog by remember { mutableStateOf(false) }

    // 监听认证状态，如果未登录则跳转到登录页
    LaunchedEffect(authState) {
        if (authState is AuthState.Unauthenticated) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    // Determine if we should show the bottom bar
    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Recipes.route,
        Screen.Scan.route,
        Screen.ShoppingList.route,
        Screen.Profile.route
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (showBottomBar) {
                    NutriFlowBottomNavBar(
                        currentRoute = currentRoute,
                        onItemClick = { route ->
                            navController.navigate(route) {
                                // Pop up to the start destination to avoid building up a large stack
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NutriFlowNavHost(
                navController = navController,
                authViewModel = authViewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }

        if (showBottomBar) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp, end = 16.dp), // Avoid covering bottom bar initially
                contentAlignment = Alignment.BottomEnd
            ) {
                DraggableFab(onClick = { showChatDialog = true })
            }
        }

        if (showChatDialog) {
            CozeChatDialog(
                onDismiss = { showChatDialog = false },
                navController = navController
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NutriFlowAppPreview() {
    NutriFlowTheme {
        NutriFlowApp()
    }
}
