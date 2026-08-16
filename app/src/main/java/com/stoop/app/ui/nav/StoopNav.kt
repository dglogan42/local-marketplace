package com.stoop.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stoop.app.ui.auth.AuthScreen
import com.stoop.app.ui.browse.BrowseScreen
import com.stoop.app.ui.inbox.InboxScreen
import com.stoop.app.ui.inbox.ThreadScreen
import com.stoop.app.ui.listing.CreateListingScreen
import com.stoop.app.ui.listing.ListingDetailScreen
import com.stoop.app.ui.listing.SavedScreen
import com.stoop.app.ui.listing.SellerScreen
import com.stoop.app.ui.profile.EditProfileScreen
import com.stoop.app.ui.profile.OnboardingScreen
import com.stoop.app.ui.profile.ProfileScreen
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Ink
import com.stoop.app.ui.theme.Muted
import com.stoop.app.ui.theme.Paper
import com.stoop.app.ui.welcome.WelcomeScreen

object Routes {
    const val Welcome = "welcome"
    const val SignIn = "signin"
    const val SignUp = "signup"
    const val Onboarding = "onboarding"
    const val Browse = "browse"
    const val Saved = "saved"
    const val Inbox = "inbox"
    const val You = "you"
    const val Listing = "listing/{listingId}"
    const val Create = "create"
    const val Seller = "seller/{sellerId}"
    const val Thread = "thread/{conversationId}"
    const val EditProfile = "editProfile"

    fun listing(id: String) = "listing/$id"
    fun seller(id: String) = "seller/$id"
    fun thread(id: String) = "thread/$id"
}

@Composable
fun StoopRoot(viewModel: SessionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when {
        state.loading -> StoopSplash()
        state.userId == null -> GuestNav()
        !state.onboarded -> OnboardingScreen()
        else -> MemberNav(userId = state.userId!!)
    }
}

@Composable
private fun StoopSplash() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Stoop", style = MaterialTheme.typography.displaySmall, color = Ink)
    }
}

@Composable
private fun GuestNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.Welcome) {
        composable(Routes.Welcome) {
            WelcomeScreen(
                onSignIn = { nav.navigate(Routes.SignIn) },
                onCreate = { nav.navigate(Routes.SignUp) },
            )
        }
        composable(Routes.SignIn) {
            AuthScreen(signUp = false, onBack = { nav.popBackStack() })
        }
        composable(Routes.SignUp) {
            AuthScreen(signUp = true, onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun MemberNav(userId: String) {
    val nav = rememberNavController()
    val tabs = listOf(
        Triple(Routes.Browse, "Browse", Icons.Outlined.Storefront),
        Triple(Routes.Saved, "Saved", Icons.Outlined.BookmarkBorder),
        Triple(Routes.Inbox, "Inbox", Icons.Outlined.ChatBubbleOutline),
        Triple(Routes.You, "You", Icons.Outlined.PersonOutline),
    )
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route in tabs.map { it.first }

    Scaffold(
        containerColor = Paper,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = Paper) {
                    tabs.forEach { (dest, label, icon) ->
                        NavigationBarItem(
                            selected = route == dest,
                            onClick = {
                                nav.navigate(dest) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Clay,
                                selectedTextColor = Clay,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                                indicatorColor = Clay.copy(alpha = 0.12f),
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.Browse,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.Browse) {
                BrowseScreen(
                    userId = userId,
                    onListing = { nav.navigate(Routes.listing(it)) },
                    onCreate = { nav.navigate(Routes.Create) },
                )
            }
            composable(Routes.Saved) {
                SavedScreen(
                    userId = userId,
                    onListing = { nav.navigate(Routes.listing(it)) },
                )
            }
            composable(Routes.Inbox) {
                InboxScreen(
                    userId = userId,
                    onThread = { nav.navigate(Routes.thread(it)) },
                )
            }
            composable(Routes.You) {
                ProfileScreen(
                    onEdit = { nav.navigate(Routes.EditProfile) },
                    onListing = { nav.navigate(Routes.listing(it)) },
                )
            }
            composable(
                Routes.Listing,
                arguments = listOf(navArgument("listingId") { type = NavType.StringType }),
            ) {
                ListingDetailScreen(
                    userId = userId,
                    onBack = { nav.popBackStack() },
                    onSeller = { nav.navigate(Routes.seller(it)) },
                    onThread = { nav.navigate(Routes.thread(it)) },
                )
            }
            composable(Routes.Create) {
                CreateListingScreen(
                    sellerId = userId,
                    onDone = { nav.popBackStack() },
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                Routes.Seller,
                arguments = listOf(navArgument("sellerId") { type = NavType.StringType }),
            ) {
                SellerScreen(
                    onBack = { nav.popBackStack() },
                    onListing = { nav.navigate(Routes.listing(it)) },
                )
            }
            composable(
                Routes.Thread,
                arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
            ) {
                ThreadScreen(
                    selfId = userId,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.EditProfile) {
                EditProfileScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}
