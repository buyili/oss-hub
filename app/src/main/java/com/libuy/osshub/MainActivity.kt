package com.libuy.osshub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.libuy.osshub.ui.AddScreen
import com.libuy.osshub.ui.DetailScreen
import com.libuy.osshub.ui.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                onOpen = { nav.navigate("detail/${it.id}") },
                                onAdd = { nav.navigate("add") }
                            )
                        }
                        composable("detail/{id}") { entry ->
                            DetailScreen(
                                id = entry.arguments?.getString("id").orEmpty(),
                                onBack = { nav.popBackStack() }
                            )
                        }
                        composable("add") {
                            AddScreen(onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
