package app.daylo.core.database.seed

/**
 * Puts rows the app needs into the database (for example the built-in expense categories).
 * Features add theirs with @ContributesIntoSet. They run when a feature first needs them
 * and again right after a backup is restored, inside the restore's transaction.
 * A seeder only adds what is missing; it never changes or removes rows.
 */
interface DatabaseSeeder {
    suspend fun seed()
}
