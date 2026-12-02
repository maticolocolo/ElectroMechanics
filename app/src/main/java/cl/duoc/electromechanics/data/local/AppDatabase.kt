package cl.duoc.electromechanics.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Base de datos local (SQLite) gestionada con Room. */
@Database(
    entities = [OrdenEntity::class, MarcacionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun ordenDao(): OrdenDao
    abstract fun marcacionDao(): MarcacionDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "electromechanics.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instancia = it }
            }
    }
}
