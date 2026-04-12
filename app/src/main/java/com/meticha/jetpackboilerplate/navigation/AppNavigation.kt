package com.meticha.jetpackboilerplate.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.meticha.jetpackboilerplate.feature.agents.AgentsScreen
import com.meticha.jetpackboilerplate.feature.agents.CreateAgentScreen
import com.meticha.jetpackboilerplate.feature.chat.ChatScreen
import com.meticha.jetpackboilerplate.feature.history.HistoryScreen
import kotlinx.serialization.Serializable

@Serializable
data object AgentsRoute : NavKey

@Serializable
data object HistoryRoute : NavKey

@Serializable
data class ChatRoute(
    val conversationId: Long? = null,
    val agentId: Long? = null
) : NavKey

@Serializable
data object CreateAgentRoute : NavKey

@Serializable
data class EditAgentRoute(val agentId: Long) : NavKey

private data class BottomNavItem(val label: String, val icon: ImageVector, val index: Int)

private val bottomNavItems = listOf(
    BottomNavItem("Gia sư", Icons.Default.School, 0),
    BottomNavItem("Trò chuyện", Icons.Default.Chat, 1),
    BottomNavItem("Lịch sử", Icons.Default.History, 2)
)

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(AgentsRoute)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.index,
                        onClick = {
                            selectedTab = item.index
                            while (backStack.size > 1) { backStack.removeLastOrNull() }
                            val route: NavKey = when (item.index) {
                                0 -> AgentsRoute
                                1 -> ChatRoute()
                                2 -> HistoryRoute
                                else -> AgentsRoute
                            }
                            if (backStack.lastOrNull() != route) {
                                backStack.removeLastOrNull()
                                backStack.add(route)
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavDisplay(
            modifier = Modifier.padding(padding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<AgentsRoute> {
                    AgentsScreen(
                        onNavigateToChat = { agentId ->
                            backStack.add(ChatRoute(agentId = agentId))
                            selectedTab = 1
                        },
                        onNavigateToCreateAgent = {
                            backStack.add(CreateAgentRoute)
                        },
                        onNavigateToEditAgent = { agentId ->
                            backStack.add(EditAgentRoute(agentId = agentId))
                        }
                    )
                }
                entry<ChatRoute> { key ->
                    ChatScreen(
                        conversationId = key.conversationId,
                        agentId = key.agentId
                    )
                }
                entry<HistoryRoute> {
                    HistoryScreen(
                        onNavigateToChat = { conversationId ->
                            backStack.add(ChatRoute(conversationId = conversationId))
                            selectedTab = 1
                        },
                        onNewChat = { backStack.add(ChatRoute()); selectedTab = 1 }
                    )
                }
                entry<CreateAgentRoute> {
                    CreateAgentScreen(
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onAgentCreated = { agentId ->
                            backStack.removeLastOrNull() // pop CreateAgentRoute
                            backStack.add(ChatRoute(agentId = agentId))
                            selectedTab = 1
                        }
                    )
                }
                entry<EditAgentRoute> { key ->
                    CreateAgentScreen(
                        agentId = key.agentId,
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onAgentCreated = {
                            backStack.removeLastOrNull() // pop EditAgentRoute
                        }
                    )
                }
            }
        )
    }
}
