package pt.jorges15.palavrame

import java.io.File

/**
 * Os `strings.xml` lidos na JVM, para testar as funções que montam frases sem
 * Android. `pt` é values-pt/, `en` é values/. Os formatos do Android
 * (`%1$s`, `%2$d`) são os do `String.format` do Java, por isso formatam igual.
 */
object TextosDeTeste {

    val pt: Textos by lazy { de("values-pt") }
    val en: Textos by lazy { de("values") }

    private val nomes: Map<Int, String> by lazy {
        R.string::class.java.fields.associate { it.getInt(null) to it.name }
    }

    private fun de(pasta: String): Textos {
        val textos = ler(File("src/main/res/$pasta/strings.xml"))
        return Textos { id, args ->
            val nome = nomes[id] ?: error("id sem nome: $id")
            val t = textos[nome] ?: error("falta \"$nome\" em $pasta")
            if (args.isEmpty()) t else String.format(java.util.Locale.ROOT, t, *args)
        }
    }

    /** Os textos de um strings.xml, já sem os escapes do Android. */
    fun ler(f: File): Map<String, String> =
        Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(f.readText())
            .associate { it.groupValues[1] to desescapar(it.groupValues[2]) }

    private fun desescapar(t: String): String {
        val s = StringBuilder()
        var i = 0
        while (i < t.length) {
            val c = t[i]
            if (c == '\\' && i + 1 < t.length) {
                s.append(if (t[i + 1] == 'n') '\n' else t[i + 1]); i += 2
            } else {
                s.append(c); i++
            }
        }
        return s.toString().replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
    }
}
