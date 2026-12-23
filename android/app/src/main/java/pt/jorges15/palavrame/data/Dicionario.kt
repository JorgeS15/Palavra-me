package pt.jorges15.palavrame.data

import pt.jorges15.palavrame.jogo.Perguntas
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import java.io.File
import kotlin.random.Random

/**
 * Acesso ao `dicionario.db` — **só leitura, sempre**.
 *
 * Regra inviolável do projeto: esta base é substituída inteira a cada
 * atualização do dicionário e nunca contém dados do utilizador. Por isso
 * abre-se com `OPEN_READONLY` e não há aqui uma única instrução de escrita.
 * Não usa Room de propósito: Room quer gerir migrações, e uma migração
 * sobre esta base seria um erro conceptual — o que se faz é trocar o
 * ficheiro.
 */
class Dicionario private constructor(private val db: SQLiteDatabase) {

    companion object {
        /** Condição de "este lema, pela grafia exata", pelo índice (ver `argsPorLema`). */
        private const val POR_LEMA = "normalized = ? AND lemma = ?"

        const val NOME_FICHEIRO = "dicionario.db"

        /** O ficheiro de cada língua: o português com o nome de sempre. */
        fun nomeDoFicheiro(lingua: String): String =
            if (lingua == Lingua.PT) NOME_FICHEIRO else "dicionario-$lingua.db"

        fun abrir(ficheiro: File): Dicionario? = try {
            if (!ficheiro.exists()) null
            else Dicionario(
                SQLiteDatabase.openDatabase(
                    ficheiro.path, null, SQLiteDatabase.OPEN_READONLY
                )
            )
        } catch (e: SQLiteException) {
            null
        }
    }

    fun fechar() = db.close()

    private fun meta(chave: String): String? =
        db.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(chave))
            .use { if (it.moveToFirst()) it.getString(0) else null }

    val versao: String? get() = meta("db_version")

    /**
     * A língua deste dicionário (`Lingua`), da `meta.lingua` que o pipeline
     * escreve. As bases de antes do inglês não a têm: são portuguesas.
     */
    val lingua: String by lazy { Lingua.deCodigo(meta("lingua")) }

    /**
     * Quando a base foi construída, em ISO-8601.
     *
     * É isto que o rodapé mostra, e não o `db_version`: duas builds
     * seguidas do pipeline têm ambas versão "1", e olhar para o ecrã não
     * dizia qual delas estava instalada — foi exatamente a dúvida que
     * custou uma tarde.
     */
    val construidoEm: String? get() = meta("built_at")

    val totalLemas: Int? get() = meta("count_lemmas")?.toIntOrNull()
    val totalAcecoes: Int? get() = meta("count_senses")?.toIntOrNull()
    val totalFormas: Int? get() = meta("count_forms")?.toIntOrNull()
    val totalExemplos: Int? get() = meta("count_examples")?.toIntOrNull()

    /**
     * O coração da app: o que está escrito no livro -> lemas candidatos.
     *
     * Procura na tabela `forms`, que o pipeline construiu com as flexões
     * todas. Sem isto, "couberam" não chegaria a "caber" e a app falhava na
     * primeira utilização a sério. Um lema pode ter vários candidatos
     * ("cantada" é substantivo e particípio) — devolvem-se todos, ordenados
     * pela frequência, como o plano manda (secção 9).
     */
    fun procurar(escrito: String, limite: Int = 25): List<Candidato> {
        // Com espaços, tenta-se primeiro a expressão inteira ("de facto", "a
        // fim de"): a base tem dez mil locuções, e antes a pesquisa cortava no
        // primeiro espaço e procurava "de". Se a expressão não existir, segue
        // como dantes, pela primeira palavra.
        if (escrito.trim().any { it.isWhitespace() }) {
            val expressao = procurarExpressao(escrito, limite)
            if (expressao.isNotEmpty()) return expressao
        }
        val chave = Texto.normalizar(Texto.limparSelecao(escrito))
        if (chave.isEmpty()) return emptyList()
        val achados = procurarPorChave(chave, limite)
        if (achados.isNotEmpty() || lingua != Lingua.EN) return achados
        // O possessivo inglês não está nas formas: "Darcy's", "the dogs'".
        // Sem resultado, tenta-se a palavra sem ele.
        val semPossessivo = Texto.semPossessivo(chave)
        return if (semPossessivo != chave) procurarPorChave(semPossessivo, limite) else achados
    }

    private fun procurarPorChave(chave: String, limite: Int): List<Candidato> {

        // `GROUP BY l.id`, e não `DISTINCT`: um lema atingido por duas formas
        // de superfície que normalizam para a mesma chave (p. ex. o infinitivo
        // e uma grafia com maiúscula) dava duas linhas iguais no ecrã — a
        // "palavra a dobrar" que se via nalgumas entradas. Agrupar por lema
        // devolve-o uma só vez; o `MIN` fica com uma forma representativa
        // para o "· via ...". Desde a 1.21 a cópia da base que vai na app só
        // escreve `form` quando difere de `normalized` (poupa espaço); daí o
        // COALESCE, que numa base antiga não muda nada.
        val sql = """
            SELECT l.id, l.lemma, l.pos, l.frequency_rank, MIN(COALESCE(f.form, f.normalized)) AS form
            FROM forms f
            JOIN lemmas l ON l.id = f.lemma_id
            WHERE f.normalized = ?
            GROUP BY l.id
            ORDER BY (l.frequency_rank IS NULL), l.frequency_rank, l.lemma
            LIMIT ?
        """
        return db.rawQuery(sql, arrayOf(chave, limite.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val lemma = c.getString(1)
                    val forma = c.getString(4)
                    add(
                        Candidato(
                            lemmaId = c.getLong(0),
                            lemma = lemma,
                            pos = c.getString(2) ?: "",
                            frequencyRank = if (c.isNull(3)) null else c.getInt(3),
                            viaForma = forma.takeIf {
                                it != null && Texto.normalizar(it) != Texto.normalizar(lemma)
                            },
                        )
                    )
                }
            }
        }
    }

    /**
     * Uma expressão de várias palavras, tal e qual: a locução como lema, ou
     * como forma de um lema. Vazio se não existir (ou se não tiver espaços).
     */
    fun procurarExpressao(escrito: String, limite: Int = 25): List<Candidato> {
        val chave = Texto.normalizar(escrito)
        if (!chave.contains(' ')) return emptyList()
        val sql = """
            SELECT l.id, l.lemma, l.pos, l.frequency_rank
            FROM lemmas l
            WHERE l.normalized = ?
               OR l.id IN (SELECT f.lemma_id FROM forms f WHERE f.normalized = ?)
            ORDER BY (l.frequency_rank IS NULL), l.frequency_rank, l.lemma
            LIMIT ?
        """
        return db.rawQuery(sql, arrayOf(chave, chave, limite.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Candidato(
                            lemmaId = c.getLong(0),
                            lemma = c.getString(1),
                            pos = c.getString(2) ?: "",
                            frequencyRank = if (c.isNull(3)) null else c.getInt(3),
                            viaForma = null,
                        )
                    )
                }
            }
        }
    }

    /**
     * "Querias dizer…?": palavras do dicionário a uma ou duas letras de
     * distância do que foi escrito, para quando a pesquisa não encontra nada.
     *
     * Compara com as formas (não só os lemas), para apanhar também flexões mal
     * escritas: "coubreram" sugere "caber". Conta a troca de duas letras
     * vizinhas como um só erro ("exlutar" -> "exultar"). Devolve lemas, os
     * mais próximos e frequentes primeiro.
     *
     * Para não percorrer milhão e meio de formas, procura por camadas e pára
     * na primeira que der resultado: primeiro as formas que começam pelas
     * mesmas duas letras (o caso comum, um erro a meio ou no fim); depois só
     * pela primeira letra (erro na segunda); depois por qualquer primeira
     * letra seguida da segunda escrita (erro na primeira: "xxultar"); e por fim
     * as duas primeiras trocadas ("xeultar").
     */
    fun parecidas(escrito: String, limite: Int = 6): List<String> {
        val chave = Texto.normalizar(Texto.limparSelecao(escrito))
            .filter { it != '[' && it != '*' && it != '?' }
        if (chave.length < 3) return emptyList()
        val maximo = if (chave.length <= 5) 1 else 2
        val camadas = listOf(
            chave.take(2) + "*",
            chave.take(1) + "*",
            "?" + chave[1] + "*",
            "" + chave[1] + chave[0] + "*",
        ).distinct()
        for (padrao in camadas) {
            val achadas = parecidasPor(padrao, chave, maximo, limite)
            if (achadas.isNotEmpty()) return achadas
        }
        return emptyList()
    }

    private fun parecidasPor(padrao: String, chave: String, maximo: Int, limite: Int): List<String> {
        val sql = """
            SELECT f.normalized, l.lemma, l.frequency_rank
            FROM forms f JOIN lemmas l ON l.id = f.lemma_id
            WHERE f.normalized GLOB ?
              AND LENGTH(f.normalized) BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)
        """
        // O CAST não é enfeite. O `rawQuery` passa os parâmetros como TEXTO, e
        // no SQLite um número comparado com um texto é sempre menor: sem o
        // CAST, `LENGTH(...) BETWEEN '10' AND '14'` é falso para tudo e o
        // "Querias dizer" nunca encontrava nada.
        // lema -> (distância, frequência) — fica a melhor de cada lema.
        val melhores = HashMap<String, Pair<Int, Int>>()
        db.rawQuery(
            sql,
            arrayOf(
                padrao,
                (chave.length - maximo).toString(),
                (chave.length + maximo).toString(),
            ),
        ).use { c ->
            while (c.moveToNext()) {
                val d = distancia(chave, c.getString(0), maximo)
                if (d == 0 || d > maximo) continue
                val lema = c.getString(1)
                val rank = if (c.isNull(2)) Int.MAX_VALUE else c.getInt(2)
                val atual = melhores[lema]
                if (atual == null || d < atual.first || (d == atual.first && rank < atual.second)) {
                    melhores[lema] = d to rank
                }
            }
        }
        return melhores.entries
            .sortedWith(compareBy({ it.value.first }, { it.value.second }, { it.key }))
            .take(limite)
            .map { it.key }
    }

    /**
     * Distância de edição com troca de vizinhas (Damerau restrita), com
     * paragem cedo: devolve `maximo + 1` assim que já não pode ficar abaixo.
     */
    private fun distancia(a: String, b: String, maximo: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > maximo) return maximo + 1
        val n = a.length
        val m = b.length
        var anterior2 = IntArray(m + 1)
        var anterior = IntArray(m + 1) { it }
        var atual = IntArray(m + 1)
        for (i in 1..n) {
            atual[0] = i
            var menor = atual[0]
            for (j in 1..m) {
                val custo = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(anterior[j] + 1, atual[j - 1] + 1, anterior[j - 1] + custo)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = minOf(v, anterior2[j - 2] + 1)
                }
                atual[j] = v
                if (v < menor) menor = v
            }
            if (menor > maximo) return maximo + 1
            val livre = anterior2
            anterior2 = anterior
            anterior = atual
            atual = livre
        }
        return anterior[m]
    }

    /** Sugestões enquanto se escreve. Prefixo sobre a forma normalizada. */
    fun sugerir(prefixo: String, limite: Int = 12): List<Sugestao> {
        val chave = Texto.normalizar(prefixo)
        if (chave.length < 2) return emptyList()
        val sql = """
            SELECT l.lemma, l.pos
            FROM lemmas l
            WHERE l.normalized GLOB ?
            ORDER BY (l.frequency_rank IS NULL), l.frequency_rank, l.lemma
            LIMIT ?
        """
        return db.rawQuery(sql, arrayOf("$chave*", limite.toString())).use { c ->
            buildList { while (c.moveToNext()) add(Sugestao(c.getString(0), c.getString(1) ?: "")) }
        }
    }

    /**
     * Os "Querias dizer", cada um com a primeira definição: no ecrã de palavra
     * não encontrada, ver o significado ajuda a escolher a certa.
     */
    fun parecidasComDefinicao(escrito: String, limite: Int = 6): List<Parecida> =
        parecidas(escrito, limite).map { l ->
            Parecida(l, candidataDeJogo(l)?.second?.firstOrNull())
        }

    /**
     * A entrada de um lema pela grafia exata.
     *
     * O jogo parte da coleção, onde o lema está guardado como texto, e não
     * pode passar pelo `procurar`: esse resolve flexões e devolveria vários
     * candidatos. Aqui quer-se a palavra que foi registada, aquela e mais
     * nenhuma. Devolve nulo se o dicionário foi substituído por um que já
     * não a tem — caso em que a palavra fica de fora do jogo, em silêncio.
     */
    fun entradaPorLema(lemma: String): Entrada? {
        val id = db.rawQuery(
            "SELECT id FROM lemmas WHERE $POR_LEMA LIMIT 1", argsPorLema(lemma)
        ).use { if (it.moveToFirst()) it.getLong(0) else null } ?: return null
        return entrada(id)
    }

    /*
     * Procurar um lema pela grafia exata.
     *
     * `lemma` não tem índice no dicionário (só `normalized` tem), e um
     * `WHERE lemma = ?` sozinho percorria as 181 mil linhas: 12 a 23 ms por
     * consulta num computador, várias vezes mais num telemóvel. O jogo e o
     * lembrete fazem uma destas por cada palavra da coleção, o que dava
     * segundos de espera. Filtrar também por `normalized` usa o índice e
     * deixa a grafia exata decidir entre os poucos que sobram.
     *
     * Só é correto porque `Texto.normalizar` dá o mesmo que o `normalize` do
     * pipeline: conferido nas 181 407 palavras da base de 2026-11-04, sem
     * nenhuma diferença. Mexer num obriga a mexer no outro.
     */
    private fun argsPorLema(lemma: String) = arrayOf(Texto.normalizar(lemma), lemma)

    /**
     * O dicionário traz a classe de cada aceção (`senses.pos`, desde a 1.21)?
     *
     * Um dicionário mais antigo não a tem, e a app tem de continuar a
     * funcionar com ele (por exemplo, depois de uma atualização falhada que
     * deixou ficar a base anterior). Sem a coluna, tudo se comporta como
     * antes: uma classe por palavra.
     */
    private val colunasDasAcecoes: Set<String> by lazy {
        db.rawQuery("PRAGMA table_info(senses)", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(1)) }
        }
    }

    private val temClassePorAcecao: Boolean get() = "pos" in colunasDasAcecoes

    /** As remissões já resolvidas pelo pipeline (`senses.remete_para`, 1.21). */
    private val temRemissoes: Boolean get() = "remete_para" in colunasDasAcecoes

    /**
     * Condição SQL que tira as remissões resolvidas. Desde a 1.21 o pipeline
     * escreve-as todas como "Ver X" (antes "Vide X" ou "V. X"), e o
     * `Perguntas.eRemissao` só reconhece "Ver" seguido de uma palavra, por
     * causa de definições a sério como "Ver com atenção". "Ver pão de ló"
     * escapava. Com a coluna `remete_para` preenchida não há dúvida.
     */
    private val semRemissao: String
        get() = if (temRemissoes) "AND NOT (s.remete_para IS NOT NULL AND s.definition LIKE 'Ver %')" else ""

    /** A classe de uma aceção em SQL: a dela, ou a do lema sem a coluna. */
    private val classeDaAcecao: String
        get() = if (temClassePorAcecao) "COALESCE(s.pos, l.pos)" else "l.pos"

    fun entrada(lemmaId: Long): Entrada? {
        val cabecalho = db.rawQuery(
            "SELECT lemma, pos, syllables FROM lemmas WHERE id = ?",
            arrayOf(lemmaId.toString())
        ).use { if (it.moveToFirst()) Triple(it.getString(0), it.getString(1), it.getString(2)) else null }
            ?: return null

        return Entrada(
            lemmaId = lemmaId,
            lemma = cabecalho.first,
            pos = cabecalho.second ?: "",
            silabas = cabecalho.third,
            // Sem as remissões para a própria palavra ("lacónico: Vide
            // lacónico"), e renumeradas para não ficar um buraco na lista.
            acecoes = acecoes(lemmaId)
                .filterNot { Perguntas.eAutoRemissao(it.definicao, cabecalho.first) }
                .mapIndexed { i, a ->
                    // Uma remissão traz já a definição do destino, para a
                    // resposta estar à vista sem tocar.
                    a.copy(
                        ord = i + 1,
                        definicaoDoDestino = a.remetePara?.let { primeiraDefinicao(it) },
                    )
                },
            exemplos = exemplos(lemmaId),
            relacionadas = relacionadas(lemmaId),
            lingua = lingua,
        )
    }

    /**
     * A primeira definição de um lema que não seja ela própria uma remissão
     * (não vale mostrar "Vide X" como resposta de "Vide Y").
     */
    private fun primeiraDefinicao(lemma: String): String? {
        val sql = """
            SELECT s.definition FROM senses s
            WHERE s.lemma_id = (SELECT id FROM lemmas WHERE $POR_LEMA LIMIT 1)
              $semRemissao
            ORDER BY s.ord LIMIT 6
        """
        return db.rawQuery(sql, argsPorLema(lemma)).use { c ->
            var achada: String? = null
            while (achada == null && c.moveToNext()) {
                val d = c.getString(0)
                if (!Perguntas.eRemissao(d)) achada = d
            }
            achada
        }
    }

    /**
     * Só o que o jogo precisa de uma candidata: a classe e as definições.
     *
     * O `entradaPorLema` carrega também até 40 exemplos e até 40 relacionadas,
     * que a `Candidata` deita fora — e o jogo chama isto para TODAS as palavras
     * guardadas. Uma consulta só, sem esse peso (ver ponto 2.1 da revisão).
     * Devolve nulo se a palavra não existe ou não tem definição.
     */
    fun candidataDeJogo(lemma: String): Pair<String, List<String>>? {
        val sql = """
            SELECT l.pos, s.definition, $classeDaAcecao
            FROM senses s JOIN lemmas l ON l.id = s.lemma_id
            WHERE l.id = (SELECT id FROM lemmas WHERE $POR_LEMA LIMIT 1)
              $semRemissao
            ORDER BY s.ord
        """
        var pos = ""
        val todas = db.rawQuery(sql, argsPorLema(lemma)).use { c ->
            buildList {
                while (c.moveToNext()) {
                    pos = c.getString(0) ?: ""
                    add(c.getString(1) to (c.getString(2) ?: pos))
                }
            }
        }
        if (todas.isEmpty()) return null
        // Só as aceções da classe principal: a pergunta mostra essa classe
        // ("substantivo") e as distrações escolhem-se por ela, por isso a
        // definição tem de ser dessa classe ("computador" já não se pergunta
        // como "que computa"). Se nenhuma for (dados estranhos), usam-se todas.
        val daPrincipal = todas.filter { it.second == pos }.map { it.first }
        return pos to daPrincipal.ifEmpty { todas.map { it.first } }
    }

    /**
     * Os sinónimos de um lema, para os excluir das distrações do jogo.
     *
     * Duas palavras sinónimas têm muitas vezes definições redigidas de forma
     * diferente (fontes diferentes) e escapam ao filtro de semelhança — daria
     * uma pergunta com duas opções certas (ponto 1.7 da revisão). Só sinónimos:
     * antónimos e hiperónimos são distrações legítimas.
     */
    fun sinonimosDe(lemma: String): Set<String> {
        val sql = """
            SELECT l2.lemma FROM synonyms y
            JOIN lemmas l2 ON l2.id = y.synonym_id
            WHERE y.lemma_id = (SELECT id FROM lemmas WHERE $POR_LEMA LIMIT 1)
              AND y.relation = 'sinonimo'
        """
        return db.rawQuery(sql, argsPorLema(lemma)).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }
    }

    private fun acecoes(lemmaId: Long): List<Acecao> {
        val sql = """
            SELECT s.id, s.ord, s.definition, s.domains, src.name, s.modernized,
                   ${if (temClassePorAcecao) "s.pos" else "NULL"},
                   ${if (temRemissoes) "s.remete_para" else "NULL"}
            FROM senses s JOIN sources src ON src.id = s.source_id
            WHERE s.lemma_id = ? ORDER BY s.ord
        """
        return db.rawQuery(sql, arrayOf(lemmaId.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Acecao(
                            id = c.getLong(0),
                            ord = c.getInt(1),
                            definicao = c.getString(2),
                            dominios = dominiosDeJson(c.getString(3)),
                            fonte = c.getString(4),
                            modernizada = c.getInt(5) == 1,
                            pos = if (c.isNull(6)) null else c.getString(6),
                            remetePara = if (c.isNull(7)) null else c.getString(7),
                        )
                    )
                }
            }
        }
    }

    private fun exemplos(lemmaId: Long): List<Exemplo> {
        // pt-PT primeiro, real antes de gerado: é a cascata que o plano
        // define (4.3), aplicada também na apresentação.
        val sql = """
            SELECT e.sentence, src.name, e.source_ref, e.variant, e.generated, e.sense_id
            FROM examples e JOIN sources src ON src.id = e.source_id
            WHERE e.lemma_id = ?
            ORDER BY e.generated, (e.variant <> 'pt-PT'), LENGTH(e.sentence)
            LIMIT 200
        """
        return db.rawQuery(sql, arrayOf(lemmaId.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Exemplo(
                            frase = c.getString(0),
                            fonte = c.getString(1),
                            referencia = c.getString(2),
                            variante = c.getString(3),
                            gerado = c.getInt(4) == 1,
                            acecaoId = if (c.isNull(5)) null else c.getLong(5),
                        )
                    )
                }
            }
        }
    }

    private fun relacionadas(lemmaId: Long): List<Relacionada> {
        val sql = """
            SELECT l.lemma, y.relation,
                   EXISTS (SELECT 1 FROM senses s WHERE s.lemma_id = l.id)
            FROM synonyms y JOIN lemmas l ON l.id = y.synonym_id
            WHERE y.lemma_id = ?
            ORDER BY y.relation, l.lemma LIMIT 40
        """
        return db.rawQuery(sql, arrayOf(lemmaId.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Relacionada(c.getString(0), c.getString(1), c.getInt(2) == 1))
                }
            }
        }
    }

    /**
     * Definições do dicionário para servirem de distração no jogo.
     *
     * Só o texto interessa — a palavra a que pertencem nunca aparece no
     * ecrã. Filtra-se pela classe gramatical e pelo comprimento, para as
     * opções serem comparáveis, e excluem-se os gentílicos, que são
     * milhares e não servem de distração a nada.
     */
    fun definicoesParaDistracao(
        pos: String,
        minimo: Int,
        maximo: Int,
        limite: Int = 30,
    ): List<Triple<String, String, String>> {
        // Várias sondas curtas a partir de pontos ao acaso, em vez de
        // `ORDER BY RANDOM()`. Esse lia e ordenava TODAS as aceções da classe
        // (centenas de milhares) a cada pergunta, e era justamente com
        // coleções pequenas, num telemóvel fraco, que isto corria. Cada sonda
        // é uma leitura pela chave primária que pára às primeiras que servem.
        val teto = maiorAcecao
        if (teto <= 0L) return emptyList()
        val sql = """
            SELECT l.lemma, l.pos, s.definition
            FROM senses s JOIN lemmas l ON l.id = s.lemma_id
            WHERE s.id >= CAST(? AS INTEGER) AND $classeDaAcecao = ?
              -- CAST: o rawQuery passa os parâmetros como texto, e um número
              -- comparado com texto é sempre menor no SQLite. Sem isto, esta
              -- condição era falsa para tudo e as distrações do dicionário
              -- nunca chegavam ao jogo.
              AND LENGTH(s.definition) BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)
              -- Milhares de adjetivos do Wikcionário são gentílicos
              -- ("relativo ou pertencente a Melo"). Como distração são
              -- todos iguais entre si e nenhum ensina nada.
              AND s.definition NOT LIKE 'relativo ou pertencente%'
              AND s.definition NOT LIKE 'natural ou habitante%'
              -- Os mesmos gentílicos noutras redações: "Pertencente às
              -- Bermudas ou relativo a elas", "Natural das Bermudas ou seu
              -- habitante".
              AND s.definition NOT LIKE 'pertencente %'
              AND s.definition NOT LIKE 'natural d%'
              AND s.definition NOT LIKE '%habitante%'
              -- As remissões ("Vide ação", "V. t. (e der.)") não são
              -- definições: como distração eram uma opção que se via logo
              -- que não podia ser. Ver `Perguntas.eRemissao`.
              AND s.definition NOT LIKE 'Vide %'
              AND s.definition NOT LIKE 'V. %'
              $semRemissao
            ORDER BY s.id LIMIT ?
        """
        val porSonda = 5
        val achadas = LinkedHashMap<String, Triple<String, String, String>>()
        repeat((limite / porSonda) * 2) {
            if (achadas.size >= limite) return@repeat
            val inicio = Random.nextLong(1, teto + 1)
            db.rawQuery(
                sql,
                arrayOf(
                    inicio.toString(), pos, minimo.toString(), maximo.toString(),
                    porSonda.toString(),
                ),
            ).use { c ->
                while (c.moveToNext()) {
                    val definicao = c.getString(2)
                    // O SQL já tira "Vide" e "V."; o "Ver bulevar" precisa da
                    // regra inteira, que não cabe num LIKE.
                    if (Perguntas.eRemissao(definicao)) continue
                    achadas.putIfAbsent(definicao, Triple(c.getString(0), c.getString(1), definicao))
                }
            }
        }
        return achadas.values.take(limite)
    }

    /** O maior id de aceção, para as sondas ao acaso. Não muda numa base aberta. */
    private val maiorAcecao: Long by lazy {
        db.rawQuery("SELECT MAX(id) FROM senses", null)
            .use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }

    /**
     * Alimenta o ecrã "Fontes e licenças" (plano F5).
     *
     * Exclui a linha "Fonte não declarada", que o pipeline cria como rede de
     * segurança para conteúdo sem fonte registada. Quando não é precisa — o
     * caso normal — o pipeline apaga-a, mas as bases construídas antes disso
     * ainda a trazem, e não faz sentido mostrar ao leitor uma fonte com
     * licença "DESCONHECIDA" que não contribuiu com nada.
     *
     * Filtra-se pela licença e não por "não tem aceções": o Hunspell e o
     * PAPEL também não têm — dão formas e relações — e as suas licenças
     * exigem atribuição.
     */
    fun fontes(): List<Fonte> =
        db.rawQuery(
            "SELECT name, url, license, license_url, attribution FROM sources"
                + " WHERE license <> 'DESCONHECIDA' ORDER BY name",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Fonte(c.getString(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getString(4)))
                }
            }
        }

    private fun dominiosDeJson(bruto: String?): List<String> {
        if (bruto.isNullOrBlank()) return emptyList()
        // O pipeline escreve JSON simples: ["Fig."] ou ["Náut.","Bot."].
        return bruto.trim().removeSurrounding("[", "]")
            .split(',')
            .map { it.trim().removeSurrounding("\"") }
            .filter { it.isNotEmpty() }
    }
}
