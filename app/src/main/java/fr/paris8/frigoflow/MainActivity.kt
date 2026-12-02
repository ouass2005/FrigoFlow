package fr.paris8.frigoflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FrigoFlowTheme {
                val app = application as FrigoFlowApplication
                AppNavigation(
                    app.foodRepository,
                    app.productLookupRepository,
                    app.reminderController,
                    app.recipeRepository,
                    app.cookingRepository,
                )
            }
        }
    }
}
