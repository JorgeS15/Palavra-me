package pt.jorges15.palavrame.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Uma correção a uma aceção do dicionário (1.30): "o significado 2 de
 * crèdor está antiquado; devia ser…".
 *
 * Até à 1.30 uma correção só existia no email do momento. Agora guarda-se:
 * a pessoa vê-a por baixo da aceção corrigida e pode enviá-la quando quiser,
 * com as outras sugestões, em Definições, Contribuir.
 *
 * Como as palavras, liga-se ao dicionário por TEXTO (o lema e a definição tal
 * como estava), nunca por id: uma atualização do dicionário reordena ids.
 * É `acecaoTexto` que diz de que aceção é (`emparelharCorrecoes`): o número,
 * `acecaoOrd`, muda quando uma atualização acrescenta ou reordena aceções. Se
 * a definição corrigida deixou de existir, a correção não se mostra na palavra,
 * mas continua guardada e nas sugestões por enviar.
 *
 * Não depende da coleção: corrige-se uma definição de uma palavra que não se
 * registou.
 */
@Entity(
    tableName = "correcoes",
    indices = [Index(value = ["lemma", "lingua", "acecao_ord"], unique = true)],
)
data class CorrecaoGuardada(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lemma: String,
    val lingua: String = Lingua.PT,
    @ColumnInfo(name = "acecao_ord") val acecaoOrd: Int,
    @ColumnInfo(name = "acecao_texto") val acecaoTexto: String,
    @ColumnInfo(name = "acecao_fonte") val acecaoFonte: String? = null,
    /** A classe da aceção, como se diz a uma pessoa ("substantivo"). */
    val classe: String? = null,
    /** O que a pessoa escreveu: o que está mal, ou como devia ser. */
    val texto: String,
    @ColumnInfo(name = "criada_em") val criadaEm: Long = System.currentTimeMillis(),
    /** Quando foi enviada por email. Nula = por enviar. */
    @ColumnInfo(name = "enviada_em") val enviadaEm: Long? = null,
)

/**
 * De que aceção de hoje é cada correção: número da aceção -> correção.
 *
 * Pelo texto da definição. O número só desempata duas aceções com o mesmo
 * texto, e serve sozinho quando o texto não ficou guardado.
 */
internal fun emparelharCorrecoes(
    correcoes: List<CorrecaoGuardada>,
    acecoes: List<Acecao>,
): Map<Int, CorrecaoGuardada> {
    if (correcoes.isEmpty()) return emptyMap()
    val textos = acecoes.associate { it.ord to Texto.normalizar(it.definicao) }
    val pares = LinkedHashMap<Int, CorrecaoGuardada>()
    val porColocar = correcoes.filterNot { c ->
        val texto = Texto.normalizar(c.acecaoTexto)
        val certa = c.acecaoOrd in textos && (texto.isEmpty() || textos[c.acecaoOrd] == texto)
        if (certa) pares[c.acecaoOrd] = c
        certa
    }
    for (c in porColocar) {
        val texto = Texto.normalizar(c.acecaoTexto)
        val ord = acecoes.firstOrNull { it.ord !in pares && textos[it.ord] == texto }?.ord ?: continue
        pares[ord] = c
    }
    return pares
}

/**
 * As correções de uma palavra com os números do dicionário de hoje, e com
 * `ordAGuardar` livre para a correção dessa aceção. As que já não têm aceção
 * guardam-se na mesma, num número que não estorve.
 */
internal fun realinharCorrecoes(
    correcoes: List<CorrecaoGuardada>,
    acecoes: List<Acecao>,
    ordAGuardar: Int,
): List<CorrecaoGuardada> {
    val ordDe = emparelharCorrecoes(correcoes, acecoes).entries.associate { (ord, c) -> c to ord }
    val usados = (ordDe.values + ordAGuardar).toMutableSet()
    var livre = (correcoes.map { it.acecaoOrd } + acecoes.map { it.ord } + ordAGuardar).max() + 1
    return correcoes.map { c ->
        when (val ord = ordDe[c]) {
            null -> if (usados.add(c.acecaoOrd)) c else c.copy(acecaoOrd = livre++)
            else -> c.copy(acecaoOrd = ord)
        }
    }
}

/**
 * Uma correção de uma cópia, pronta a juntar às daqui; nula se a mesma
 * definição já tem uma. O número pode já ser de outra aceção (cópia feita com
 * outro dicionário): aí leva um livre, em vez de se perder.
 */
internal fun correcaoAJuntar(daqui: List<CorrecaoGuardada>, daCopia: CorrecaoGuardada): CorrecaoGuardada? {
    val texto = Texto.normalizar(daCopia.acecaoTexto)
    val mesmoNumero = daqui.any { it.acecaoOrd == daCopia.acecaoOrd }
    return when {
        texto.isEmpty() -> daCopia.takeUnless { mesmoNumero }
        daqui.any { Texto.normalizar(it.acecaoTexto) == texto } -> null
        mesmoNumero -> daCopia.copy(acecaoOrd = daqui.maxOf { it.acecaoOrd } + 1)
        else -> daCopia
    }
}

@Dao
interface CorrecoesDao {
    @Query("SELECT * FROM correcoes WHERE lemma = :lemma AND lingua = :lingua ORDER BY acecao_ord")
    fun daPalavra(lemma: String, lingua: String): Flow<List<CorrecaoGuardada>>

    @Query("SELECT * FROM correcoes WHERE lemma = :lemma AND lingua = :lingua ORDER BY acecao_ord")
    suspend fun daPalavraAgora(lemma: String, lingua: String): List<CorrecaoGuardada>

    @Query("DELETE FROM correcoes WHERE lemma = :lemma AND lingua = :lingua")
    suspend fun apagarDaPalavra(lemma: String, lingua: String)

    @Query("SELECT * FROM correcoes WHERE enviada_em IS NULL ORDER BY criada_em")
    suspend fun porEnviar(): List<CorrecaoGuardada>

    @Query("SELECT COUNT(*) FROM correcoes WHERE enviada_em IS NULL")
    fun quantasPorEnviar(): Flow<Int>

    @Query("SELECT * FROM correcoes ORDER BY criada_em")
    suspend fun todas(): List<CorrecaoGuardada>

    @Query("SELECT * FROM correcoes WHERE lemma = :lemma AND lingua = :lingua AND acecao_ord = :ord LIMIT 1")
    suspend fun da(lemma: String, lingua: String, ord: Int): CorrecaoGuardada?

    /** REPLACE: escrever outra vez a correção da mesma aceção substitui-a. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(c: CorrecaoGuardada): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserirSeNova(c: CorrecaoGuardada): Long

    @Query("DELETE FROM correcoes WHERE lemma = :lemma AND lingua = :lingua AND acecao_ord = :ord")
    suspend fun apagar(lemma: String, lingua: String, ord: Int)

    @Query("UPDATE correcoes SET enviada_em = :quando WHERE id IN (:ids)")
    suspend fun marcarEnviadas(ids: List<Long>, quando: Long = System.currentTimeMillis())
}

/**
 * v8 -> v9 (1.30): as sugestões ao dicionário.
 *
 * - A tabela das correções (ver `CorrecaoGuardada`).
 * - `saved_words.enviado`: o significado tal como foi enviado à curadoria
 *   ("" para uma palavra enviada sem significado). Uma palavra em falta deixa
 *   de se propor depois de enviada; se o significado mudar, volta à lista.
 *
 * Só acrescenta; nada se apaga nem se reescreve. As palavras de antes ficam
 * todas por enviar, como estavam.
 */
val MIGRACAO_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE saved_words ADD COLUMN `enviado` TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `correcoes` ("
                + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `lemma` TEXT NOT NULL,"
                + " `lingua` TEXT NOT NULL, `acecao_ord` INTEGER NOT NULL,"
                + " `acecao_texto` TEXT NOT NULL, `acecao_fonte` TEXT, `classe` TEXT,"
                + " `texto` TEXT NOT NULL, `criada_em` INTEGER NOT NULL, `enviada_em` INTEGER)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_correcoes_lemma_lingua_acecao_ord`"
                + " ON `correcoes` (`lemma`, `lingua`, `acecao_ord`)"
        )
    }
}
