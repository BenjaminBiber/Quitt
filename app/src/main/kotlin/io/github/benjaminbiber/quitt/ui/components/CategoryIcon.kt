package io.github.benjaminbiber.quitt.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.Category

/** Die einzige Stelle, an der Kategorien ein Icon bekommen. */
val Category.icon: ImageVector
    get() = when (this) {
        Category.FOOD -> Icons.Rounded.LocalPizza
        Category.GROCERIES -> Icons.Rounded.ShoppingCart
        Category.TRAVEL -> Icons.Rounded.DirectionsCar
        Category.HOME -> Icons.Rounded.Home
        Category.LEISURE -> Icons.Rounded.ConfirmationNumber
        Category.SUBSCRIPTION -> Icons.Rounded.Subscriptions
        Category.GIFT -> Icons.Rounded.CardGiftcard
        Category.OTHER -> Icons.Rounded.MoreHoriz
    }

/** Name der Kategorie, zugleich Titel einer Buchung ohne eigenen Titel (FR-10). */
@get:StringRes
val Category.label: Int
    get() = when (this) {
        Category.FOOD -> R.string.components_category_food
        Category.GROCERIES -> R.string.components_category_groceries
        Category.TRAVEL -> R.string.components_category_travel
        Category.HOME -> R.string.components_category_home
        Category.LEISURE -> R.string.components_category_leisure
        Category.SUBSCRIPTION -> R.string.components_category_subscription
        Category.GIFT -> R.string.components_category_gift
        Category.OTHER -> R.string.components_category_other
    }
