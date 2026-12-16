package io.github.benjaminbiber.quitt.ui.navigation

import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.model.PersonId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PickedPersonsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navController: NavHostController
    private var caller: QuittNavigator? = null
    private var picker: QuittNavigator? = null

    private fun start() {
        compose.setContent {
            navController = rememberNavController()
            NavHost(navController, startDestination = Route.EntryEditor()) {
                composable<Route.EntryEditor> {
                    caller = remember(it) { NavControllerNavigator(navController, it, it.lifecycleScope) }
                }
                composable<Route.PersonPicker> {
                    picker = remember(it) { NavControllerNavigator(navController, it, it.lifecycleScope) }
                }
            }
        }
    }

    @Test
    fun `Auswahl kommt beim Aufrufer genau einmal an`() {
        start()
        compose.runOnIdle {
            assertThat(caller!!.pickedPersons.value).isNull()
            caller!!.open(Route.PersonPicker())
        }
        compose.runOnIdle { picker!!.finishPicking(listOf(PersonId(4), PersonId(9))) }

        compose.runOnIdle {
            assertThat(navController.currentDestination?.route).contains("EntryEditor")
            assertThat(caller!!.pickedPersons.value).containsExactly(PersonId(4), PersonId(9)).inOrder()
            caller!!.consumePickedPersons()
        }
        compose.runOnIdle {
            assertThat(caller!!.pickedPersons.value).isNull()
        }
    }

    @Test
    fun `Auswahl liegt im gespeicherten Zustand des Aufrufers`() {
        start()
        compose.runOnIdle { caller!!.open(Route.PersonPicker()) }
        compose.runOnIdle { picker!!.finishPicking(listOf(PersonId(2))) }

        compose.runOnIdle {
            // SavedStateHandle wird beim Prozesstod gesichert, also auch diese Auswahl.
            val saved = navController.currentBackStackEntry!!.savedStateHandle.get<LongArray>("quitt.pickedPersons")
            assertThat(saved!!.toList()).containsExactly(2L)
        }
    }
}
