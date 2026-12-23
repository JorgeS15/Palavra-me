package pt.jorges15.palavrame.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exportar a coleção para o Anki (1.31).
 *
 * Quem já usa o Anki (ou o AnkiDroid, com o FSRS) pediu para lá levar as
 * palavras, em vez de um plugin. Sai um pacote `.apkg`, que o Anki e o
 * AnkiDroid abrem sozinhos, no baralho "Palavra-me". Sem rede e sem
 * permissões: o ficheiro vai para onde a pessoa escolher, como a cópia de
 * segurança.
 *
 * O pacote traz um tipo de nota próprio, "Palavra-me", com o aspeto da app
 * (o ficheiro de texto não podia trazer estilo nem cartões novos), e dois
 * cartões por palavra:
 * - **Palavra → significado:** a palavra; no verso a classe, o teu
 *   significado, até três significados do dicionário, a frase onde a
 *   encontraste e o livro.
 * - **Significado → palavra:** os significados, com a palavra tapada, e uma
 *   caixa para a escrever, como a revisão a escrever da app. O Anki mostra as
 *   diferenças letra a letra.
 *
 * - **Etiquetas:** `palavra-me`, o livro (`livro::Os_Maias`) e `ingles` para
 *   as palavras inglesas.
 * - **GUID** fixo por palavra (`palavra-me:` + a chave), e ids fixos do tipo
 *   de nota e do baralho: exportar e importar outra vez atualiza as notas que
 *   já lá estão, em vez de as duplicar, e o progresso do Anki nelas mantém-se.
 *
 * O `.apkg` é um zip com a coleção (SQLite, o esquema 11 do Anki, que todas
 * as versões importam) e a lista de media, vazia. O conteúdo das tabelas é
 * montado em funções puras, testadas na JVM (`AnkiTest`); aqui no Android só
 * se escreve o SQLite e o zip.
 */
object Anki {

    /** O que se exporta de uma palavra: a guardada e o que o dicionário diz dela. */
    data class Nota(
        val palavra: PalavraGuardada,
        val classe: String?,
        /** As definições do dicionário, pela ordem dele. */
        val definicoes: List<String>,
    )

    /** As linhas das tabelas `col`, `notes` e `cards` da coleção, pela ordem das colunas. */
    internal data class Pacote(
        val col: List<Any>,
        val notas: List<List<Any>>,
        val cartoes: List<List<Any>>,
    )

    private const val MAX_DEFINICOES = 3

    // Fixos: são eles que fazem o Anki reconhecer o tipo de nota e o baralho
    // de uma exportação para a outra. Não mudar.
    internal const val ID_MODELO = 1764000000101L
    internal const val ID_BARALHO = 1764000000102L
    private const val BARALHO = "Palavra-me"

    /** Os campos do tipo de nota, pela ordem de `notes.flds`. */
    internal val CAMPOS = listOf(
        "Palavra", "Classe", "O teu significado", "Definições", "Frase", "Livro", "Pista",
    )
    private const val CAMPO_PISTA = 6

    /** Nome sugerido no seletor: `palavra-me-2026-11-28.apkg`. */
    fun nomeSugerido(): String {
        val hoje = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
            .format(java.util.Date())
        return "palavra-me-$hoje.apkg"
    }

    // --- O conteúdo (puro) ---

    /**
     * Os campos de uma nota, ou null se não há nada para o verso (nem
     * definição, nem o teu significado): um cartão sem resposta não serve.
     */
    /**
     * Os textos dos cartões, na língua da app (1.32). Os nomes dos campos não
     * mudam: são o esquema do tipo de nota, e mudá-los partia a atualização.
     */
    internal class Rotulos(val meuSignificado: String, val pergunta: String, val cartao1: String, val cartao2: String)

    internal val PT = Rotulos("O teu significado:", "Que palavra é?", "Palavra → significado", "Significado → palavra")
    internal val EN = Rotulos("Your meaning:", "Which word is it?", "Word → meaning", "Meaning → word")

    internal fun campos(n: Nota, r: Rotulos = PT): List<String>? {
        val p = n.palavra
        val significado = p.significado?.trim()?.takeIf { it.isNotEmpty() }
        val definicoes = n.definicoes.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_DEFINICOES)
        if (significado == null && definicoes.isEmpty()) return null

        val pista = buildString {
            significado?.let { append("<div class=meu><b>${r.meuSignificado}</b> ${html(tapar(it, p.lemma))}</div>") }
            append(listaDe(definicoes.map { tapar(it, p.lemma) }))
        }
        return listOf(
            html(p.lemma),
            n.classe?.trim().orEmpty().let(::html),
            significado?.let(::html).orEmpty(),
            listaDe(definicoes),
            p.frase?.trim().orEmpty().let(::html),
            origem(p)?.let(::html).orEmpty(),
            pista,
        )
    }

    /** Uma definição sozinha vai como texto; várias, numa lista numerada. */
    private fun listaDe(definicoes: List<String>): String = when (definicoes.size) {
        0 -> ""
        1 -> "<div class=def>${html(definicoes.single())}</div>"
        else -> definicoes.joinToString("", "<ol>", "</ol>") { "<li>${html(it)}</li>" }
    }

    /**
     * A palavra tapada na pista ("Diz-se de esgar…" → "Diz-se de …"), para o
     * cartão de a escrever não dar a resposta. Só a forma exata, sem contar
     * maiúsculas: as flexões ficam, mas são raras numa definição.
     */
    internal fun tapar(texto: String, lemma: String): String {
        if (lemma.isBlank()) return texto
        val r = Regex("(?<![\\p{L}\\p{M}])" + Regex.escape(lemma) + "(?![\\p{L}\\p{M}])", RegexOption.IGNORE_CASE)
        return r.replace(texto, "…")
    }

    internal fun etiquetas(p: PalavraGuardada): List<String> = buildList {
        add("palavra-me")
        p.livro?.trim()?.takeIf { it.isNotEmpty() }?.let { add("livro::" + etiqueta(it)) }
        if (p.lingua == Lingua.EN) add("ingles")
    }

    internal fun guid(p: PalavraGuardada): String =
        "palavra-me:" + if (p.lingua == Lingua.PT) p.lemma else "${p.lingua}:${p.lemma}"

    /**
     * As linhas da coleção. `agoraMs` dá os ids (as notas e os cartões só
     * precisam de ids únicos no pacote: o Anki reconhece as notas pelo GUID).
     */
    internal fun pacote(notas: List<Nota>, agoraMs: Long, r: Rotulos = PT): Pacote {
        val agora = agoraMs / 1000
        val linhas = notas.mapNotNull { n -> campos(n, r)?.let { n.palavra to it } }
        val notes = linhas.mapIndexed { i, (p, c) ->
            listOf<Any>(
                agoraMs + i,                                    // id
                guid(p),                                        // guid
                ID_MODELO,                                      // mid
                agora,                                          // mod
                -1,                                             // usn
                " " + etiquetas(p).joinToString(" ") + " ",     // tags
                c.joinToString("\u001f"),                       // flds
                p.lemma,                                        // sfld
                somaDeControlo(p.lemma),                        // csum
                0,                                              // flags
                "",                                             // data
            )
        }
        val cards = linhas.flatMapIndexed { i, (_, c) ->
            val ords = if (c[CAMPO_PISTA].isNotEmpty()) listOf(0, 1) else listOf(0)
            ords.map { ord ->
                listOf<Any>(
                    agoraMs + 2L * i + ord,   // id
                    agoraMs + i,              // nid
                    ID_BARALHO,               // did
                    ord,                      // ord
                    agora,                    // mod
                    -1,                       // usn
                    0, 0,                     // type, queue: novo
                    i + 1,                    // due: a posição entre os novos
                    0, 0, 0, 0, 0, 0, 0, 0,   // ivl, factor, reps, lapses, left, odue, odid, flags
                    "",                       // data
                )
            }
        }
        val col = listOf<Any>(
            1,                                    // id
            agora - agora % 86400,                // crt
            agoraMs,                              // mod
            agoraMs,                              // scm
            11,                                   // ver
            0, 0, 0,                              // dty, usn, ls
            configuracao().toString(),            // conf
            JSONObject().put(ID_MODELO.toString(), modelo(agora, r)).toString(),
            baralhos(agora).toString(),           // decks
            JSONObject().put("1", opcoesBaralho()).toString(),
            "{}",                                 // tags
        )
        return Pacote(col, notes, cards)
    }

    /** Os 8 primeiros dígitos hexadecimais do SHA-1 do campo de ordenação, como o Anki faz. */
    internal fun somaDeControlo(texto: String): Long {
        val sha = MessageDigest.getInstance("SHA-1").digest(texto.toByteArray(Charsets.UTF_8))
        return sha.take(4).fold(0L) { acc, b -> (acc shl 8) or (b.toLong() and 0xff) }
    }

    // --- O tipo de nota ---

    private val CSS = """
        .card { font-family: system-ui, sans-serif; font-size: 19px; line-height: 1.45; text-align: left; }
        .conteudo { max-width: 32em; margin: 0 auto; }
        .palavra { font-size: 1.9em; font-weight: 600; text-align: center; margin: 0.3em 0; }
        .pergunta { text-align: center; font-size: 0.85em; opacity: 0.6; margin-bottom: 0.8em; }
        .classe { font-style: italic; opacity: 0.6; }
        .meu, .def { margin-top: 0.5em; }
        ol { margin: 0.5em 0 0 0; padding-left: 1.4em; }
        li { margin-bottom: 0.2em; }
        .frase { margin-top: 1em; padding-left: 0.8em; border-left: 3px solid rgba(128,128,128,0.5); font-style: italic; }
        .livro { margin-top: 0.4em; font-size: 0.85em; opacity: 0.6; }
        hr#answer { margin: 0.8em 0; opacity: 0.4; }
        input#typeans { width: 100%; box-sizing: border-box; font-size: 1.1em; margin-top: 1em; }
        code#typeans { display: block; text-align: center; font-family: inherit; font-size: 1.4em; margin: 0.4em 0; }
    """.trimIndent()

    private const val CLASSE = "{{#Classe}}<div class=classe>{{Classe}}</div>{{/Classe}}"
    private const val ORIGEM = "{{#Frase}}<div class=frase>“{{Frase}}”</div>{{/Frase}}\n" +
        "{{#Livro}}<div class=livro>— {{Livro}}</div>{{/Livro}}"

    private const val FRENTE_1 = "<div class=conteudo><div class=palavra>{{Palavra}}</div></div>"
    private fun verso1(r: Rotulos) = "<div class=conteudo>\n<div class=palavra>{{Palavra}}</div>\n<hr id=answer>\n" +
        "$CLASSE\n" +
        "{{#O teu significado}}<div class=meu><b>${r.meuSignificado}</b> {{O teu significado}}</div>{{/O teu significado}}\n" +
        "{{Definições}}\n$ORIGEM\n</div>"

    private fun pergunta2(r: Rotulos) = "<div class=pergunta>${r.pergunta}</div>\n$CLASSE\n{{Pista}}"
    private fun frente2(r: Rotulos) = "{{#Pista}}<div class=conteudo>\n${pergunta2(r)}\n{{type:Palavra}}\n</div>{{/Pista}}"
    private fun verso2(r: Rotulos) = "<div class=conteudo>\n${pergunta2(r)}\n<hr id=answer>\n{{type:Palavra}}\n$ORIGEM\n</div>"

    internal fun modelo(agora: Long, r: Rotulos = PT): JSONObject = JSONObject()
        .put("id", ID_MODELO)
        .put("name", "Palavra-me")
        .put("type", 0)
        .put("mod", agora)
        .put("usn", -1)
        .put("sortf", 0)
        .put("did", ID_BARALHO)
        .put("tags", JSONArray())
        .put("vers", JSONArray())
        .put("css", CSS)
        .put("latexPre", "\\documentclass[12pt]{article}\n\\special{papersize=3in,5in}\n" +
            "\\usepackage[utf8]{inputenc}\n\\usepackage{amssymb,amsmath}\n\\pagestyle{empty}\n" +
            "\\setlength{\\parindent}{0in}\n\\begin{document}\n")
        .put("latexPost", "\\end{document}")
        .put("flds", JSONArray(CAMPOS.mapIndexed { i, nome ->
            JSONObject().put("name", nome).put("ord", i).put("sticky", false).put("rtl", false)
                .put("font", "Arial").put("size", 20).put("media", JSONArray())
        }))
        .put("tmpls", JSONArray(listOf(
            modeloCartao(0, r.cartao1, FRENTE_1, verso1(r)),
            modeloCartao(1, r.cartao2, frente2(r), verso2(r)),
        )))
        // Que campos cada cartão precisa para existir: o 1.º a palavra, o 2.º a pista.
        .put("req", JSONArray(listOf(
            JSONArray(listOf(0, "any", JSONArray(listOf(0)))),
            JSONArray(listOf(1, "any", JSONArray(listOf(CAMPO_PISTA)))),
        )))

    private fun modeloCartao(ord: Int, nome: String, frente: String, verso: String) = JSONObject()
        .put("name", nome).put("ord", ord).put("qfmt", frente).put("afmt", verso)
        .put("bqfmt", "").put("bafmt", "").put("did", JSONObject.NULL)

    private fun baralho(id: Long, nome: String, agora: Long) = JSONObject()
        .put("id", id).put("name", nome).put("mod", agora).put("usn", -1)
        .put("desc", "").put("dyn", 0).put("conf", 1).put("collapsed", false).put("browserCollapsed", false)
        .put("extendNew", 0).put("extendRev", 0)
        .put("newToday", JSONArray(listOf(0, 0))).put("revToday", JSONArray(listOf(0, 0)))
        .put("lrnToday", JSONArray(listOf(0, 0))).put("timeToday", JSONArray(listOf(0, 0)))

    private fun baralhos(agora: Long) = JSONObject()
        .put("1", baralho(1, "Default", agora))
        .put(ID_BARALHO.toString(), baralho(ID_BARALHO, BARALHO, agora))

    private fun configuracao() = JSONObject()
        .put("activeDecks", JSONArray(listOf(1))).put("curDeck", 1).put("newSpread", 0)
        .put("collapseTime", 1200).put("timeLim", 0).put("estTimes", true).put("dueCounts", true)
        .put("curModel", ID_MODELO.toString()).put("nextPos", 1).put("sortType", "noteFld")
        .put("sortBackwards", false).put("addToCur", true)

    private fun opcoesBaralho() = JSONObject()
        .put("id", 1).put("name", "Default").put("mod", 0).put("usn", 0)
        .put("maxTaken", 60).put("autoplay", true).put("timer", 0).put("replayq", true).put("dyn", false)
        .put("new", JSONObject().put("delays", JSONArray(listOf(1, 10))).put("ints", JSONArray(listOf(1, 4, 7)))
            .put("initialFactor", 2500).put("order", 1).put("perDay", 20).put("bury", false))
        .put("rev", JSONObject().put("perDay", 200).put("ease4", 1.3).put("ivlFct", 1).put("maxIvl", 36500)
            .put("bury", false).put("hardFactor", 1.2))
        .put("lapse", JSONObject().put("delays", JSONArray(listOf(10))).put("mult", 0).put("minInt", 1)
            .put("leechFails", 8).put("leechAction", 1))

    internal val ESQUEMA = listOf(
        "CREATE TABLE col (id integer primary key, crt integer not null, mod integer not null, " +
            "scm integer not null, ver integer not null, dty integer not null, usn integer not null, " +
            "ls integer not null, conf text not null, models text not null, decks text not null, " +
            "dconf text not null, tags text not null)",
        "CREATE TABLE notes (id integer primary key, guid text not null, mid integer not null, " +
            "mod integer not null, usn integer not null, tags text not null, flds text not null, " +
            "sfld integer not null, csum integer not null, flags integer not null, data text not null)",
        "CREATE TABLE cards (id integer primary key, nid integer not null, did integer not null, " +
            "ord integer not null, mod integer not null, usn integer not null, type integer not null, " +
            "queue integer not null, due integer not null, ivl integer not null, factor integer not null, " +
            "reps integer not null, lapses integer not null, left integer not null, odue integer not null, " +
            "odid integer not null, flags integer not null, data text not null)",
        "CREATE TABLE revlog (id integer primary key, cid integer not null, usn integer not null, " +
            "ease integer not null, ivl integer not null, lastIvl integer not null, factor integer not null, " +
            "time integer not null, type integer not null)",
        "CREATE TABLE graves (usn integer not null, oid integer not null, type integer not null)",
        "CREATE INDEX ix_notes_usn on notes (usn)",
        "CREATE INDEX ix_cards_usn on cards (usn)",
        "CREATE INDEX ix_revlog_usn on revlog (usn)",
        "CREATE INDEX ix_cards_nid on cards (nid)",
        "CREATE INDEX ix_cards_sched on cards (did, queue, due)",
        "CREATE INDEX ix_revlog_cid on revlog (cid)",
        "CREATE INDEX ix_notes_csum on notes (csum)",
    )

    // --- Texto ---

    /** "Os Maias, Eça de Queirós, p. 214", com o que houver. */
    private fun origem(p: PalavraGuardada): String? {
        val partes = listOfNotNull(
            p.livro?.trim()?.takeIf { it.isNotEmpty() },
            p.autor?.trim()?.takeIf { it.isNotEmpty() },
            p.page?.let { "p. $it" },
        )
        return partes.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    /** Uma etiqueta do Anki não tem espaços: "Os Maias" → "Os_Maias". */
    internal fun etiqueta(texto: String): String =
        texto.trim().replace(Regex("\\s+"), "_").replace("\"", "")

    /** O texto para HTML: escapa o que o Anki leria como marcação; quebras viram `<br>`. */
    internal fun html(texto: String): String = texto
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace(Regex("\\r?\\n"), "<br>")

    // --- Escrever (Android) ---

    /** Monta as notas da coleção com o dicionário de cada língua, e escreve o pacote. */
    suspend fun exportar(
        context: Context,
        destino: Uri,
        palavras: List<PalavraGuardada>,
        dicionarioDe: (String) -> Dicionario?,
    ): Backup.Resultado = withContext(Dispatchers.IO) {
        val colecao = File(context.cacheDir, "anki-collection.anki2")
        // A língua da app escolhe os textos dos cartões e das classes.
        val linguaApp = pt.jorges15.palavrame.LinguaDaApp.emUso(context)
        try {
            val notas = palavras.map { p ->
                val d = dicionarioDe(p.lingua)
                val e = d?.let { it.entradaPorLema(p.lemma) ?: it.procurar(p.lemma).firstOrNull()?.let { c -> it.entrada(c.lemmaId) } }
                Nota(
                    palavra = p,
                    classe = e?.pos?.takeIf { it.isNotBlank() && it != "desconhecido" }?.let { rotuloPos(it, linguaApp) },
                    definicoes = e?.acecoes?.map { it.definicao }.orEmpty(),
                )
            }
            val pacote = pacote(notas, System.currentTimeMillis(), if (linguaApp == Lingua.EN) EN else PT)
            escreverColecao(colecao, pacote)
            context.contentResolver.openOutputStream(destino, "wt")?.use { saida ->
                ZipOutputStream(saida).use { zip ->
                    zip.putNextEntry(ZipEntry("collection.anki2"))
                    colecao.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry("media"))
                    zip.write("{}".toByteArray())
                    zip.closeEntry()
                }
            } ?: return@withContext Backup.Resultado.Erro(context.getString(pt.jorges15.palavrame.R.string.bk_nao_escrevi))
            Backup.Resultado.Feito(pacote.notas.size, palavras.size - pacote.notas.size)
        } catch (e: Exception) {
            Backup.Resultado.Erro(e.message ?: context.getString(pt.jorges15.palavrame.R.string.bk_falhou_export))
        } finally {
            apagarColecao(colecao)
        }
    }

    private fun apagarColecao(f: File) {
        listOf("", "-journal", "-wal", "-shm").forEach { File(f.path + it).delete() }
    }

    private fun escreverColecao(f: File, p: Pacote) {
        apagarColecao(f)
        // Sem a tabela android_metadata, e sem WAL: o ficheiro tem de sair inteiro.
        val db = SQLiteDatabase.openDatabase(
            f.path, null,
            SQLiteDatabase.CREATE_IF_NECESSARY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
        )
        try {
            db.disableWriteAheadLogging()
            db.beginTransaction()
            try {
                ESQUEMA.forEach(db::execSQL)
                db.execSQL("INSERT INTO col VALUES (${marcas(p.col.size)})", p.col.toTypedArray())
                p.notas.forEach { db.execSQL("INSERT INTO notes VALUES (${marcas(it.size)})", it.toTypedArray()) }
                p.cartoes.forEach { db.execSQL("INSERT INTO cards VALUES (${marcas(it.size)})", it.toTypedArray()) }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.close()
        }
    }

    private fun marcas(n: Int) = List(n) { "?" }.joinToString(",")
}
