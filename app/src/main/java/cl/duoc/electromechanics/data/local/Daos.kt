package cl.duoc.electromechanics.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class OrdenDao {

    /** Flow: la UI se actualiza sola cada vez que cambia la tabla. */
    @Query("SELECT * FROM ordenes WHERE tecnicoId = :tecnicoId ORDER BY fechaProgramada")
    abstract fun observarPorTecnico(tecnicoId: Long): Flow<List<OrdenEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertarTodas(ordenes: List<OrdenEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertar(orden: OrdenEntity)

    @Query("DELETE FROM ordenes WHERE tecnicoId = :tecnicoId")
    abstract suspend fun eliminarPorTecnico(tecnicoId: Long)

    /** Reemplaza el cache completo del tecnico en una sola transaccion. */
    @Transaction
    open suspend fun reemplazarCache(tecnicoId: Long, ordenes: List<OrdenEntity>) {
        eliminarPorTecnico(tecnicoId)
        insertarTodas(ordenes)
    }
}

@Dao
interface MarcacionDao {

    @Query("SELECT * FROM marcaciones WHERE tecnicoId = :tecnicoId ORDER BY idLocal DESC")
    fun observarPorTecnico(tecnicoId: Long): Flow<List<MarcacionEntity>>

    @Query("SELECT * FROM marcaciones WHERE tecnicoId = :tecnicoId AND sincronizada = 0 ORDER BY idLocal")
    suspend fun pendientes(tecnicoId: Long): List<MarcacionEntity>

    @Insert
    suspend fun insertar(marcacion: MarcacionEntity): Long

    @Update
    suspend fun actualizar(marcacion: MarcacionEntity)

    @Delete
    suspend fun eliminar(marcacion: MarcacionEntity)
}
