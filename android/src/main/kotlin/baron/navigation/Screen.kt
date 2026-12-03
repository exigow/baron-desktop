package baron.navigation

sealed interface Screen {
    data class Invoice(val id: Long) : Screen
    data class Client(val id: Long) : Screen
    data class Product(val id: Long) : Screen
    data class Usages(val target: Any) : Screen
    data class Statistics(val target: Any) : Screen
    data object Settings : Screen
    data object ApiKey : Screen
    data object DefaultValues : Screen
    data object Warnings : Screen
}
