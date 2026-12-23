# Changelog

Todas as alterações relevantes ao projeto. Formato baseado em
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versões seguem
[SemVer](https://semver.org/lang/pt-BR/).

Duas versões, porque são dois artefactos: a do **pipeline** (`pipeline/
pyproject.toml`) titula as entradas; a da **app** (`android/app/build.gradle.kts`)
vai indicada quando muda. Correções e afinações sobem o PATCH; funcionalidade
nova sobe o MINOR.

Nota: no esquema do `dicionario.db`, uma subida de MINOR pode trazer
alterações incompatíveis enquanto o pipeline estiver antes da 1.0.0.

## [0.36.1] - 2026-12-22 · app v1.33.1 - por publicar (versionCode 43)

De uma revisão do código todo. Os dois dicionários foram reconstruídos: a app
instala-os outra vez ao atualizar.

### Fixed

- **Inglês: os exemplos aparecem no significado deles.** 120 596 dos 213 264
  estavam soltos no fim da página: as aceções inglesas numeravam-se de 0, e a
  escrita da base lia o 0 como "sem aceção". Numeram-se agora de 1, como as
  portuguesas, e o `validar` recusa uma base com números abaixo de 1. A app lê
  até 200 exemplos por palavra (eram 40, e 67 palavras inglesas têm mais).
- **Português: exemplos no significado errado**, cerca de 1560, do Wikcionário
  ("três civis foram baleados" em "Relativo às Ilhas Baleares"). Ao juntar as
  classes de uma palavra as aceções mudavam de número e os exemplos não.
- **Rodar o telemóvel durante a instalação do dicionário** podia começar uma
  segunda cópia por cima da primeira. A instalação passa a ser da app, e uma de
  cada vez.
- **Uma pesquisa lenta já não tapa o que se fez a seguir** (escrever, voltar,
  mudar de língua, abrir outra palavra), nem procura no dicionário errado.
- **As correções a uma definição seguem o texto dela**, e não o número, que
  muda com o dicionário. Também ao importar uma cópia.
- Criar um livro, ou mudar-lhe o título, já não fecha a página dele.
- Rodar o telemóvel a meio de editar uma palavra da Coleção, ou de corrigir ou
  acrescentar um significado, já não perde o que se escreveu.
- Acrescentar um significado a uma palavra já guardada com outra maiúscula não
  cria uma segunda.
- Duas mensagens de erro ficavam em português com a app em inglês.
- Pipeline: `validar` e `empacotar` leem a língua na própria base (a inglesa
  reprovava sempre em `--distribuicao`), e uma fonte que falhe a meio para a
  build, em vez de deixar uma base incompleta.

### Removed

- `Diagnostico.kt`, vazio, e duas funções sem uso em `merger.py`.

## [app v1.33.0] - 2026-12-22 (versionCode 42)

De um comentário na Play Store: abrir as palavras de uma definição, e voltar
à pesquisa sem a repetir.

### Added

- **As palavras de uma definição abrem-se com um toque.** Até aqui só os
  sinónimos e as remissões ("Ver ação") eram tocáveis. Não levam sublinhado;
  a palavra premida fica marcada. Só contam as de três letras ou mais, e em
  português o pronome agarrado ao verbo sai antes de procurar ("diz-se" abre
  "dizer"). A lógica está em `palavraTocada`, testada na JVM. Com o TalkBack,
  tocáveis continuam a ser só as remissões e os sinónimos.

### Fixed

- **Voltar atrás perdia a pesquisa.** O histórico guardava só as palavras
  abertas: tocar numa sugestão, ou num "Querias dizer", e voltar dava o
  início vazio; e da lista de opções, abrir uma palavra e depois um sinónimo
  dela perdia a lista. Guarda agora cada ecrã por inteiro
  (`HistoricoPesquisa`): o que se escreveu, as sugestões e as opções.
- Uma palavra aberta a partir de outra aparece no topo, e não a meio, na
  posição em que se estava na anterior.
- Da Coleção ou de um livro, voltar atrás já não passa por uma palavra que
  tivesse ficado aberta em Procurar.

## [app v1.32.1] - 2026-12 (versionCode 41)

### Fixed

- Em Definições, Língua, a primeira opção dizia só "Do": "Do telemóvel" não
  cabia no segmento e partia-se em duas linhas, das quais só se via a
  primeira. Passa a "Sistema" (em inglês, "System"), como no modo do Aspeto.

## [app v1.32.0] - 2026-12-05 (versionCode 40)

A app em inglês.

### Added

- **A app em inglês.** Todos os textos (ecrãs, mensagens, lembretes,
  tutorial, imagens de partilha, cartões do Anki) passaram para
  `res/values/strings.xml` (inglês, a língua para quem não tem o telemóvel
  em português) e `res/values-pt/strings.xml` (português). Por omissão segue
  a língua do telemóvel; em Definições, Língua, escolhe-se Do telemóvel,
  Português ou English. No Android 13+ é a "língua da app" do sistema
  (`LocaleManager`, `locales_config.xml`), que também aparece nas definições
  do Android; antes, guarda-se e aplica-se ao contexto (`LinguaDaApp`). O
  pacote da loja leva as duas línguas (`bundle.language.enableSplit = false`).
  No Android 13+ mudar de língua não recria a atividade
  (`configChanges="locale|layoutDirection"`): o ecrã já não fica preto por
  um instante, e o Compose redesenha os textos.
- As datas na língua da app ("3 de março de 2026", "March 3, 2026"), as
  classes gramaticais em inglês ("noun", "adjective") e os níveis em inglês
  ("Page-turner" a "Living dictionary"). O tutorial em inglês usa exemplos
  ingleses.
- `TextosTest`: as duas línguas têm os mesmos textos e os mesmos argumentos.
  As funções que montam frases recebem os textos (`Textos`), e os testes
  leem os `strings.xml` (`TextosDeTeste`), em português e em inglês.
- **Curadoria:** "abracadabrante" (adjetivo), vinda de uma submissão.

### Notas

- Os nomes dos dicionários não mudam: a língua da app e a do dicionário
  (PT/EN na pesquisa) são independentes.
- Os emails de sugestões ao dicionário continuam em português: vão para a
  curadoria, não para quem usa a app.

## [app v1.31.0] - 2026-11-25 (versionCode 39)

Das sugestões do Reddit: os leitores de e-books e o Anki.

### Added

- **A Palavra-me no "procurar no dicionário" dos leitores.** O ReadEra, o
  Moon+ Reader, o FBReader e outros chamam a app de dicionário pelos pedidos
  do ColorDict (`colordict.intent.action.SEARCH`) e do Aard 2
  (`aard2.lookup`), ou pela pesquisa do Android (`SEARCH`). A app passa a
  responder a eles (além do menu de seleção e do "Partilhar"), e aparece na
  lista de dicionários desses leitores. A leitura do pedido está em
  `PedidoDeTexto`, testada na JVM.
- **Exportar para Anki**, em Definições, As minhas palavras. Um pacote
  `.apkg` que o AnkiDroid abre com um toque (e o Anki em Ficheiro, Importar),
  no baralho "Palavra-me", com um tipo de nota próprio, "Palavra-me", com o
  aspeto da app. Dois cartões por palavra: **palavra → significado** (no verso
  a classe, o teu significado, até três significados, a frase e o livro) e
  **significado → palavra**, em que se escreve a palavra e o Anki mostra as
  diferenças, como a revisão a escrever da app; aí a palavra vem tapada nas
  definições. Etiquetas por livro (`livro::Os_Maias`) e `ingles`. O GUID de
  cada palavra e os ids do tipo de nota e do baralho são fixos, por isso
  exportar outra vez atualiza as notas sem as repetir nem perder o progresso
  do Anki. Ficam de fora as palavras sem significado nenhum. Sem rede, como a
  cópia de segurança. O conteúdo da coleção (esquema 11 do Anki) é montado em
  funções puras, testadas na JVM (`AnkiTest`).

## [app v1.30.0] - 2026-11-24 (versionCode 37)

A versão publicada a seguir à 1.21.1. Junta a 1.22 (os livros) e a 1.23 (o
inglês), que não saíram, com o que está abaixo. **`utilizador.db` v9.**

Em resumo, para quem vem da 1.21:

- **Livros:** um separador novo, com o que estás a ler e a página onde vais,
  os lidos por ano, as datas de cada leitura e uma imagem para partilhar.
- **Inglês:** um dicionário de inglês, com definições em inglês. PT ou EN na
  caixa de pesquisa; os livros e as palavras têm língua.
- **Corrigir ou acrescentar** um significado, por baixo das definições, e
  submetê-lo ao dicionário, logo ou mais tarde.
- **Revisão a escrever a palavra**, e a palavra escondida nos lembretes, se
  quiseres.
- **"Como funciona"**, um tutorial de cinco ecrãs na primeira abertura (e em
  Definições, Sobre).

### Added

- **Sugestões ao dicionário, num sítio só.** Por baixo das definições, um
  botão "Corrigir ou acrescentar" (antes um item escondido no menu ⋮). No
  diálogo escolhe-se a aceção errada ou "Falta um sentido", escreve-se, e
  **Guardar**: fica sempre para a pessoa **e** nas sugestões por enviar. A
  mensagem a seguir tem **Submeter ao dicionário**, para quem quer mandar
  logo.
  - Uma correção a uma aceção aparece por baixo dela ("A tua correção");
    tocar abre-a para mudar ou apagar.
  - Um sentido em falta é "O teu significado", por cima das definições.
    Numa palavra que não está na coleção, guardá-lo regista-a (com o livro
    que se está a ler).
  - Na "não encontrada", registar a palavra põe-na nas sugestões e oferece
    o "Submeter ao dicionário"; já registada sem significado, há o mesmo
  botão.
- **As palavras inglesas também se submetem** (na 1.23 ficavam de fora): uma
  palavra ou um sentido que falta ao dicionário de inglês entra na lista e
  no "Submeter ao dicionário", marcada `[EN]` no email. O CSV para o
  `seeds/curadoria.csv` continua a levar só as portuguesas.
- **Definições, Contribuir: "Submeter ao dicionário"** (era "Submeter por
  mail", só palavras). Lista as palavras em falta, os sentidos e as
  correções, com quantas há; envia as marcadas num só email (com o CSV da
  curadoria) e marca-as como enviadas, para não voltarem. Uma palavra cujo
  significado mude depois de enviada volta à lista.
- `utilizador.db` v9: tabela `correcoes` e `saved_words.enviado`. Migração só
  acrescenta. A cópia de segurança leva as correções e o que já se enviou.

### Changed

- O tutorial "Como funciona" passa a cinco ecrãs: o primeiro fala do PT/EN,
  e há um novo, "Falta um sentido?", sobre o "Corrigir ou acrescentar". A
  nota de novidades da 1.30 leva a ele.
- **Importar uma cópia junta os livros em vez de os saltar.** Um livro que
  já existia no telemóvel (por exemplo, criado ao registar uma palavra dele
  antes de importar) ganha da cópia o autor, as páginas, a nota e as
  leituras com as datas que lhe faltam, sem repetir as que já tem. O livro
  em curso da cópia passa a valer quando o telemóvel não tem nenhum.
- **O mínimo de 3 palavras para jogar conta-se por língua.** Antes contava
  as línguas juntas: com 3 portuguesas, a primeira palavra inglesa entrava
  logo no jogo, nos lembretes e no "Rever". Agora o inglês só começa à
  terceira palavra inglesa jogável. As opções continuam a ser sempre da
  mesma língua da palavra perguntada. O "Ainda não dá" diz "na mesma língua".
- **Dicionário e licenças:** as fontes aparecem por dicionário ("Fontes:
  português", "Fontes: inglês"), e o NOTICE passa a listar as do inglês
  (Wiktionary inglês e Leipzig inglês). "Instalar um ficheiro de
  dicionário" só aparece no Modo Desenvolvedor: os dois dicionários vêm
  dentro da app.
- **PT/EN dentro da caixa de pesquisa**, à direita: a língua é da pesquisa,
  não da app. O cabeçalho fica só com o logótipo e a sequência de dias.
- A folha de registo perde o campo opcional "O teu significado" (passou para
  o "Corrigir ou acrescentar"). Continua a pedir o significado às palavras
  sem definição, e os já escritos guardam-se ao editar.

## [0.36.0] - 2026-11-23 · app v1.23.0 (versionCode 36)

O dicionário de inglês (branch `Ingles`). **Construir e empacotar as duas
bases antes de publicar** (`palavrame f1` e `palavrame en`, depois
`empacotar` e `empacotar --lingua en`).

### Added

- **Build do dicionário de inglês** (`palavrame fetch --lingua en`,
  `palavrame en`): palavras inglesas com definições em inglês, do Wiktionary
  inglês (kaikki.org, CC BY-SA 4.0), com a frequência do Leipzig (corpus
  britânico). As flexões (`ran` -> `run`) viram formas do lema; as grafias
  alternativas (`colour` -> `color`) remetem para o destino; os exemplos feitos
  de propósito vêm antes das citações; ficam de fora os nomes próprios e os
  erros ortográficos. A base sai como `out/dicionario-en-N.db`, com
  `meta.lingua = en`.
- `empacotar --lingua en` escreve `dicionario-en.db.gz` ao lado do português.
- Lista de protótipo `seeds/lemas-en.txt` (155 palavras, todas encontradas).
- **App: o inglês.** Um dicionário por língua (`dicionario-en.db` ao lado do
  português). **Vai dentro do APK** (`dicionario-en.db.gz`, 94 MB; 729 mil
  palavras) e instala-se no primeiro arranque, a seguir ao português; também
  se pode escolher como ficheiro em Dicionário e licenças (a língua sai da
  `meta.lingua` da base). O `verificarDicionario` e o `verificarApk` passam a
  exigir os dois.
  - Os livros têm língua, escolhida ao acrescentá-los e na ficha; a pesquisa
    abre na língua do livro em curso.
  - PT/EN na pesquisa e no "não encontrada", que oferece "Ver no dicionário de
    inglês" quando a palavra lá está. Possessivos ingleses (`Darcy’s`)
    encontram a palavra.
  - As palavras guardam a língua: `real` pode estar na coleção nas duas. Na
    Coleção, as inglesas têm a etiqueta EN. A cópia de segurança leva a língua
    (as de antes são português).
  - O jogo usa o dicionário de cada palavra e só põe distrações da mesma
    língua. As notificações levam a língua com a palavra.
  - As palavras inglesas não entram em "Propor ao dicionário" (a curadoria é
    do português).

### Changed

- `utilizador.db` v8: coluna `lingua` em `saved_words` e `livros`; a palavra
  passa a ser única por `(lemma, lingua)`. Migração só acrescenta.

### Fixed

- **Apóstrofo tipográfico** (`’`) na normalização, no pipeline e na app: os
  ebooks escrevem `wouldn’t` e `d’água`, que antes não se encontravam.
  Reconstruir o dicionário português para o apanhar também nos dados.
- **A build parava horas** a contar as aceções sem exemplo: as contagens
  (`NOT EXISTS`) corriam antes de haver índices. Passam a correr depois deles.

## [app v1.21.1] - 2026-11-21 (versionCode 34)

Só app, com o dicionário da 1.21.0. Feita no GitHub (commits 2f0e187 e
0b4082e) e trazida também para a 1.22.0.

### Fixed

- **Jogo aberto pela notificação: "Feito" passa a ser o botão grande**, e
  "Rever mais" fica por baixo, discreto. Quem veio pelo lembrete veio por
  uma palavra. Em "Rever" fica como estava: "Palavra seguinte" em destaque.
- **A notificação sai da barra quando se responde à palavra que anunciava**,
  também em "Rever". Antes ficava lá, e tocar-lhe abria outra palavra ou
  "Nada a rever". A notificação de outra palavra não se toca.

## [0.35.0] - 2026-11-22 · app v1.22.0 (versionCode 35)

O livro que estou a ler (`notas/roadmap-2.md`, 1.22.0), e uma correção ao
dicionário. **Reconstruir e empacotar o dicionário antes de publicar.**

### Added

- **Os livros.** Separador novo, "Livros", ao estilo de um diário de
  leitura calmo (sem estrelas, metas nem desafios):
  - **A estante:** no topo, "A ler agora", um cartão por livro (lado a lado
    se houver vários) com a página, as palavras, o progresso e os botões
    "Rever" e "Acabei de ler". Por baixo, as capas três a três, em
    prateleiras: "Lidos em 2026" (por ano), "Em pausa" e "Outros livros" (com
    palavras, sem leitura marcada), com os filtros Todos, Lidos e Em pausa.
    O "+" ("Adicionar livro") cria um livro ainda sem palavras. Desenho no Claude Design
    ("Palavra-me: separador Livros").
  - **A página de cada livro:** capa tipográfica, título, autor e o estado
    ("Lido de março a maio de 2026"); os números (dias, palavras, já
    sabidas); a ação principal conforme o estado ("Rever as 11 palavras",
    e, a ler, "Pausar leitura" e "Acabei de ler" lado a lado; "Retomar"
    num livro em pausa); logo a seguir as palavras, com uma linha do
    significado e "ainda custa" nas que custam; e no fim "Sobre a leitura":
    as leituras com as datas, a nota e "Voltar a ler". Partilhar tem o mesmo
    ícone em toda a app (o do ecrã da palavra).
  - **Leituras:** "Estou a ler este livro", "Acabei este livro" (com o
    resumo), "Pausar leitura", "Retomar" e "Voltar a ler". Voltar a ler abre
    uma leitura nova e guarda as anteriores ("Lido 2 vezes"). As datas de
    cada leitura corrigem-se à mão, e pode acrescentar-se uma leitura antiga.
  - **Ficha:** título, autor, páginas e nota. Corrigir o título ou o autor
    muda-os também nas palavras do livro. "Juntar a outro livro" para quando
    o mesmo livro ficou com dois nomes ("Os maias" e "Os Maias"): as palavras
    e as leituras passam para um, e o outro desaparece.
  - **Progresso pelas palavras:** com o número de páginas, a página do livro
    mostra "p. 214 de 480", da página da última palavra guardada, sem
    atualizar nada à mão. E "Em que página vais?": tocar no progresso (ou
    "Página onde vais", na ficha, ou o lápis no cartão da estante) marca a
    página onde se pousou o livro, que pode ser depois da última palavra;
    vale a mais recente das duas. Ao voltar a ler, só contam as palavras da
    leitura nova.
  - **Livro em curso:** o livro que vem já escolhido ao registar (antes vinha
    o último usado). É o que se começou a ler por último; muda-se no menu da
    página do livro, ou no diálogo de registar ("Estou a ler este livro").
    O diálogo abre-se sempre, para a página, a frase e a nota.
  - **No ecrã inicial**, em vez da estante de 12 livros, só o livro que se
    está a ler (o cartão abre a página dele) e "Todos os livros", por cima
    das últimas palavras registadas.
  - Na Coleção, cada livro tem um botão para a sua página, e mostra o estado
    da leitura por baixo do autor.
  - **A imagem do livro lido:** ao acabar um livro ("Partilhar imagem", no
    resumo) ou depois, no menu da página do livro ("Partilhar o livro
    lido"). Leva as datas da leitura, o título com o marcador, o autor,
    "Guardei 32 palavras neste livro, em 47 dias de leitura." e as primeiras
    palavras guardadas (quatro no Stories, três na publicação), cada uma com
    uma linha do significado. Os mesmos formatos e cores da partilha de uma
    palavra (Stories ou publicação; cores da app ou cor do livro). Desenho
    no Claude Design ("Palavra-me: imagem do livro lido").
- **Escrever a palavra.** Uma variante da revisão: aparece a classe, a
  definição e uma pista ("Começa por "l", 8 letras"), e escreve-se a
  palavra, com o teclado sem correção automática. Conta certa sem acentos
  nem maiúsculas ("laconico"), e mostra-se a grafia certa. "Não sei" conta
  como errada. Só nas palavras já acertadas (caixa 2 ou mais) e sem
  espaços, em metade das perguntas: a escolha múltipla continua. Desligada
  por omissão; liga-se em Definições, Rever, "Escrever a palavra".
- **Rever um livro.** "Rever este livro", na página do livro: uma
  sessão só com as palavras desse livro, para retomar a leitura com elas
  frescas. Primeiro as que estão por rever; depois as outras, por ordem de
  revisão, sem repetir. Nestas o calendário não mexe (como no treino livre),
  mas todas contam para o limite do dia. No fim, "Livro revisto", e volta-se
  ao livro.
- **Corrigir uma definição.** No ecrã da palavra, no menu (três pontos ao
  lado de Partilhar): escolhe-se a aceção, escreve-se o que está mal (se se
  quiser) e abre-se o email, com a palavra, a aceção, a fonte e a versão do
  dicionário. Sem rede, como a submissão de palavras em falta. A última
  opção, "Falta um significado", serve para acrescentar um (aí é preciso
  escrevê-lo); por isso o menu aparece também em palavras sem aceções.
- **Como funciona.** Quatro ecrãs curtos (procurar, guardar, os livros,
  rever), com "Saltar" sempre à mão e ilustrações feitas com peças da própria
  app. Abre sozinho só na primeira abertura de uma instalação nova; quem
  atualiza chega-lhe pelo botão "Ver como funciona" das Novidades da 1.22.0,
  e qualquer pessoa em Definições, Sobre, "Como funciona". Não pede
  permissões. Desenho no Claude Design ("Palavra-me: tutorial").
- **A palavra escondida nos lembretes.** Nas Definições, em Rever: "Mostrar a
  palavra", ligado por omissão. Desligado, o lembrete diz só "Tens uma
  palavra para rever". No ecrã bloqueado a palavra fica sempre escondida
  (versão pública da notificação). Pedido de quem usa a app.

### Changed

- **`utilizador.db` v6:** tabelas `livros` (a ficha: título único, autor,
  páginas, nota, criado em, em curso) e `leituras` (início, fim, parada). O
  título continua a ser o elo com as palavras, e renomear ou juntar muda-o
  nelas na mesma transação. A migração só acrescenta: cada livro das
  palavras ganha ficha, com o autor delas, sem leitura marcada; os títulos
  perdem os espaços à volta. A v5 (tabela `livros` por título, só nas versões
  de teste) passa as datas a leituras. A cópia de segurança leva as fichas e
  as leituras; uma cópia anterior importa-se como antes.
- **`utilizador.db` v7:** as leituras ganham a página onde se vai e quando
  foi escrita (`pagina`, `pagina_em`). Só acrescenta colunas; vai na cópia.
- **Importar com outro progresso:** se a cópia e o telemóvel têm os dois
  progresso de revisões (pontos, sequência, respostas) e são diferentes, a
  app pergunta qual fica, com os dois resumidos ("2704 pontos · 266
  respostas · sequência de 34 dias, até 1 de novembro"). Antes ficava sempre
  o do telemóvel, e quem restaurava uma cópia perdia a sequência sem saber.
  As palavras continuam a juntar-se como antes.

### Fixed

- **Curadoria:** "cruciverbalista" (substantivo), vinda de uma submissão.
  O `seeds/curadoria.csv` tinha sido gravado pelo Excel, que o desfez (o
  Excel português separa por ponto e vírgula e grava noutra codificação);
  reposto em UTF-8, com as 791 linhas como estavam. Editar o ficheiro num
  editor de texto, não no Excel.
- **As notas de trabalho passam de `docs/` para `notas/`**, fora do
  repositório; no GitHub, `docs/` é o site. As referências no código mudam
  com elas.
- **Sem o acento grave da ortografia de 1911:** "crèdor" passa a "credor",
  "sòzinho" a "sozinho", "prègar" a "pregar", no Dicionário Aberto (lemas,
  aceções, exemplos e formas). O grave marcava vogais abertas átonas e foi
  abolido em 1945. "crèdor" era uma entrada à parte ao lado de "credor", e a
  pesquisa dava as duas; agora juntam-se (123 casos na base de 2026-11-04;
  541 lemas e cerca de 240 aceções corrigidos). Fica o grave das contrações: "à",
  "às", "àquele", "barco à vela".
- **Importar uma cópia antiga:** o título do livro de cada palavra entra sem
  espaços à volta. Uma cópia de antes da 1.17.1 podia tê-los, e com os livros
  ligados às palavras pelo título exato um livro renomeado partia-se em dois.
- **Revisão de um livro:** o "retroceder" do telemóvel volta ao livro, como o
  "×" (ia para Procurar), e "Palavra seguinte" só aparece se ainda houver uma
  pergunta (levava direto a "Livro revisto").
- Pormenores: a pista de "Escrever a palavra" diz "1 letra"; o email de
  "Corrigir uma definição" já não diz "(desconhecido)" como classe; um livro
  ainda sem ficha não deixa o "retroceder" preso no separador Livros.
- **Página do livro:** a barra com o "voltar" ficava debaixo da barra de
  estado, e não havia como regressar à lista dos livros sem o "retroceder"
  do telemóvel. Tocar outra vez no separador Livros também volta à lista.

## [0.34.0] - 2026-11 · app v1.21.0 (publicada)

O dicionário novo (`docs/roadmap.md`, 1.21.0). Faz-se por partes e
publica-se de uma vez, com uma só reconstrução do dicionário. **Não publicar
antes de reconstruir e empacotar o dicionário.**

### Added

- **Classe gramatical por aceção.** Cada aceção guarda a sua classe (coluna
  nova `senses.pos`), que o pipeline perdia ao juntar num só lema as entradas
  que o Wikcionário dá por classe. A classe do lema passa a ser a que tem
  mais aceções, e em empate a da primeira aceção: "computador" passa a
  substantivo (era adjetivo, por "que computa" vir à frente), "ser" a verbo.
  O relatório de conflitos regista cada mudança (`pos_principal`).
  - **Ecrã da palavra:** o cabeçalho mostra as classes por ordem
    ("substantivo · adjetivo") e, com mais do que uma, as aceções aparecem
    em grupos, cada um com o título da classe ("lacónico": o adjetivo e, à
    parte, o substantivo das termas romanas).
  - **Jogo:** a pergunta usa só as aceções da classe principal, e as
    distrações escolhem-se pela classe da aceção.
  - **Imagem de partilha:** as aceções são as da classe que mostra.
  - Com um dicionário anterior (sem a coluna), a app funciona como antes.
- **Índice em `lemmas(lemma)`**: as consultas pela grafia exata deixam de
  depender do truque da 1.19.1 (que continua certo).
- **Curadoria: 66 definições novas, em rascunho**, para as 65 palavras
  comuns cuja única definição era a glosa traduzida do wordnet ("tsunami: um
  cataclismo resultante de um mar destrutiva onda", "minhoquices", que
  falava de minhocas, "postulador" como adjetivo). Marcadas "rascunho —
  rever", para aprovar com `palavrame rever-curadoria`. A glosa do wordnet
  desaparece sozinha de cada uma (só preenche quando não há mais nada).
  "acrecentar", erro de grafia, fica como remissão para "acrescentar".
- **A curadoria guarda a classe de cada linha** na aceção ("alimentador":
  uma linha de adjetivo e outra de substantivo).
- **Remissões tocáveis.** "acção: Vide ação", "email: O mesmo que e-mail",
  "yoga: Ver ioga": o destino fica sublinhado e abre a palavra (com o
  histórico para voltar, como os sinónimos), e a definição dele aparece por
  baixo, para a resposta estar à vista sem tocar. O pipeline resolve o
  destino e guarda-o numa coluna nova (`senses.remete_para`), só quando ele
  existe e tem definição: cerca de 20 700 aceções na base de 2026-11-04
  (19 000 "O mesmo que", 650 "Vide", 550 "Ver", 470 "V."). Com texto a mais
  ("O mesmo que avonde: «...»") usa-se a primeira parte, exceto no "Ver",
  que também é o verbo. "V. t." do Dicionário Aberto é a marca "verbo
  transitivo", não uma remissão: destinos com menos de 3 letras recusam-se.
  Na imagem de partilha, uma remissão pura dá lugar à definição do destino.
  Decidiu-se resolver no pipeline e não na app: aí conhece-se o dicionário
  inteiro, e na app só se confirmava o destino com uma consulta por aceção.

### Changed

- **Sem lemas vazios que são só flexões de outra palavra.** "túneis",
  "abandonada", "pudera", "amenorréia" entravam como palavras próprias, sem
  definição, e a pesquisa oferecia-as ao lado da certa. Saem (338 na base de
  2026-11-04); as formas e os exemplos passam para a palavra com definição, e
  a pesquisa continua a chegar lá. Regra revista à mão: ficam as que têm
  sinónimos (204), as derivadas que o Hunspell gera como se fossem formas
  ("oscilador" não é "oscilar"; 200), os nomes e siglas ("SOS" não pode ir
  dar a "só"; 62) e as que não têm para onde ir (50). O relatório lista cada
  uma (`flexao_absorvida`).
- **Sem glosas do wordnet em nomes próprios e siglas:** acabam "SNS:
  carcinoma do fígado" e "Intel: uma capa de chuva impermeável" (6 casos).
  Ficam sem definição, que é melhor do que um disparate.
- **O Aspeto, nas Definições, vem fechado:** uma linha com o que está
  escolhido ("Sistema · Papel · Literata") e uma seta. Toca-se para abrir o
  modo, as cores e a letra. Aberto ocupava o ecrã inteiro antes do resto.
  A nota de novidades "Ver o Aspeto" abre-o já aberto.
- **Todas as remissões dizem "Ver X".** "Vide ação" (Dicionário Aberto, 1913)
  e "Ver ioga" (Wikcionário) querem dizer o mesmo; misturavam-se conforme a
  fonte. "Vide" passa sempre a "Ver"; "V." só quando o destino existe, porque
  "V. t. (e der.)" é a marca "verbo transitivo" e fica como está. Quando a
  mesma palavra ficava com "Vide ioga" e "Ver ioga", fica uma só. Na app, as
  remissões resolvidas ("Ver pão de ló", com mais de uma palavra) também
  ficam fora do jogo, das distrações e da imagem de partilha.
- **Dicionário mais pequeno no telemóvel:** de 146 MB para 100 MB instalado,
  e de 53 MB para 36 MB dentro do APK (medido na base de 2026-11-04). A
  tabela das formas, que é a maior parte, guarda-se como a app a consulta:
  sem rowid nem índice à parte, uma linha por forma e palavra, e a forma
  escrita só quando difere da versão sem acentos. A pesquisa faz o mesmo
  caminho (pela chave) e dá os mesmos resultados. A base completa em `out/`
  não muda.

### Fixed

- **O pipeline tira também as remissões "Vide X" e "V. X" para o próprio
  lema** ("lacónico: Vide lacónico"); só conhecia "Ver X", "O mesmo que X"
  e "Idem". A app já as escondia desde a 1.20.1.

## [app v1.20.1] - 2026-11-15

Só a app. A instalação do dicionário deixa de poder bloquear a app ou
acabar sem base (`docs/roadmap.md`, ponto 4 do brief). Fica antes do
dicionário novo de propósito: é ele que vai pôr isto à prova.

### Fixed

- **Uma atualização do dicionário que falhe já não deixa a pessoa sem
  app.** Quando o APK trazia um dicionário novo e a cópia falhava (quase
  sempre por falta de espaço), a app ficava no ecrã de instalação, com o
  erro e o botão "Escolher o ficheiro", sem forma de continuar, embora a
  base antiga estivesse no disco e a funcionar. Agora a app abre com a base
  antiga, diz que a atualização falhou e porquê, e volta a tentar no
  arranque seguinte.
- **A troca de ficheiros é atómica.** Apagava-se a base antiga antes de pôr
  a nova no lugar; se o segundo passo falhasse, ficava sem base nenhuma.
  Passa a ser um só `rename` por cima (`Files.move` com `ATOMIC_MOVE`):
  fica sempre uma das duas.
- **Espaço verificado antes de copiar.** O tamanho do dicionário
  descomprimido lê-se do próprio APK (os últimos 4 bytes do gzip), e se não
  houver espaço livre para ele a mensagem diz quanto falta ("são precisos
  cerca de 167 MB livres e há 90 MB"). Um disco cheio a meio da cópia dá a
  mesma mensagem, em vez do erro técnico.
- **Cópias interrompidas já não deixam lixo.** Um ficheiro temporário de
  uma instalação a que mataram a app ficava no telemóvel para sempre; é
  apagado no arranque seguinte.
- **O ecrã de instalação diz o tamanho real** ("São 147 MB"), em vez dos
  200 MB escritos à mão.
- **As remissões para a própria palavra deixam de aparecer.** "lacónico:
  Vide lacónico", "Abril: Vide abril", "alcalóide: Vide alcaloide": 284 na
  base, quase todas variantes de grafia que, sem acentos nem maiúsculas, são
  a mesma palavra, e que não levavam a lado nenhum. Saem da entrada (as
  aceções renumeram-se) e, com isso, também da imagem de partilha. As que
  apontam para outra palavra ("acção: Vide ação") ficam, porque são a única
  pista; passam a ser tocáveis com o dicionário novo (1.21.0).
- **A nota de novidades não se perde quando se salta uma versão.** As notas
  passam a indexar-se pelo `versionCode`, e mostram-se as mais recentes que a
  pessoa ainda não viu: quem atualiza da 1.19 diretamente para a 1.20.1 vê
  as da 1.20.0 ("Rever agora"), que antes ficavam por mostrar.

## [app v1.20.0] - 2026-11-15

Só a app. A revisão que acompanha quem lê (`docs/roadmap.md`, pontos 1, 3 e
6 do brief). Muda uma decisão de produto: até aqui, uma sessão era uma
pergunta, só pelo lembrete. `docs/jogo.md` foi atualizado.

### Added

- **Rever à mão, para toda a gente.** "N palavras por rever" no ecrã inicial
  (até aqui era do Modo Desenvolvedor), também antes da primeira resposta
  (só a faixa, sem o cartão de zeros). A sessão encadeia perguntas
  ("Palavra seguinte" e "Feito") até acabarem as vencidas ou o limite do
  dia, com uma linha discreta a dizer quantas ainda dá.
- **Limite de 10 revisões à mão por dia** (`LIMITE_MANUAL_POR_DIA`), além
  dos lembretes, para a app continuar calma: 2 a 3 minutos. As respostas aos
  lembretes não contam, e o contador volta a zero à meia-noite. Atingido o
  limite: "Já reviste 10 hoje. Amanhã há mais." O Modo Desenvolvedor não tem
  limite.
- **"Rever mais" depois de um lembrete**, se houver mais vencidas e o limite
  o permitir.
- **Autorização das notificações:** se for recusada, as Definições dizem
  porquê e dão o atalho para as definições de notificações da app; se for
  retirada depois no sistema, avisam ao voltar ao ecrã (antes, o interruptor
  ficava ligado e os lembretes simplesmente não chegavam).
- **Nota de novidades** desta versão.

### Changed

- **A fila de revisão é justa:** ordena-se pela data em que cada palavra
  ficou vencida, e uma palavra nunca jogada conta desde que foi registada.
  Antes, as nunca jogadas passavam todas à frente e as antigas nunca
  chegavam a ser revistas.
- **Uma palavra fica vencida à meia-noite do dia devido**, e não à mesma
  hora: quem responde às 21h05 já a tem no lembrete da manhã seguinte (antes,
  o intervalo de 1 dia passava a 2 na prática). Conta em dias de calendário,
  por isso aguenta a mudança da hora.
- **Coleção:** partilhar, editar e esquecer passam para um menu de três
  pontos (toque de 48 dp), em vez de três ícones de 40 dp lado a lado onde
  era fácil apagar por engano.

### Fixed

- **Os lembretes já não mudam de hora.** O trabalho periódico contava as
  24 h a partir da última execução: um lembrete das 9h que o sistema
  atrasasse para as 11h ficava às 11h para sempre, e a mudança da hora
  deslocava tudo. Cada lembrete, ao acabar, marca a execução seguinte para a
  próxima ocorrência da sua hora (`setNextScheduleTimeOverride`; o cálculo
  em `proximaOcorrencia`, com testes). Quem atualiza tem os lembretes
  reagendados uma vez, para levarem a hora nos dados.

## [app v1.19.1] - 2026-11-13

Só a app. Primeira parte do roteiro (`docs/roadmap.md`), a partir da
revisão em `palavra-me-brief-opus.md`.

### Fixed

- **O jogo e os lembretes ficam muito mais rápidos com coleções grandes.**
  As consultas por lema (`entradaPorLema`, `candidataDeJogo`, `sinonimosDe`)
  percorriam as 181 mil linhas do dicionário, porque `lemma` não tem índice:
  23 ms cada num computador, várias vezes mais num telemóvel, e uma por cada
  palavra da coleção a cada abertura do jogo e a cada lembrete. Passam a
  filtrar também por `normalized`, que tem índice: menos de 1 ms (o plano
  deixou de ter `SCAN lemmas`). Só é correto porque a normalização da app e
  a do pipeline dão o mesmo: conferido nas 181 407 palavras, sem diferenças.
  O índice próprio em `lemmas(lemma)` vem com o próximo dicionário.
- **O jogo nunca usa uma remissão como definição.** "Vide ação", "V.
  rhizophoráceas." e "Ver bulevar" (1 937 aceções na base) saltam-se ao
  montar a definição da pergunta, e deixam de servir de distração. Para
  "acção" dava a opção "Vide ação; modo de actuar", que entregava a resposta.
  "Ver" seguido de mais de uma palavra não conta, porque há definições a
  sério que começam assim ("Ver com atenção").
- **A pesquisa já não tem a correção automática do teclado**, que numa app
  de palavras raras corrigia o que se queria procurar.
- **"Era a outra." passa a "Era outra."** (há três opções).
- **Importar uma cópia é tudo ou nada**: numa transação, sem importações
  parciais se falhar a meio. O domínio de cada palavra fica limitado de 0 a
  5. A exportação passa a truncar o ficheiro (modo `"wt"`): escrever por
  cima de uma cópia mais comprida deixava lixo no fim e um JSON inválido.

### Changed

- **Integração contínua:** o workflow `testes` corre também os testes de
  JVM da app (`testDebugUnitTest`). Por confirmar no primeiro push.
- **README:** a instalação aponta para a Google Play, em vez das Releases.

## [app v1.19.0] - 2026-11-11

Só a app.

### Added

- **Aspeto: cores e letra à escolha.** Em Definições, a secção "Tema" passa
  a "Aspeto", com três escolhas que se combinam livremente e se aplicam na
  hora, sem reiniciar:
  - o **modo**: Sistema, Claro ou Escuro (como antes);
  - as **cores**: cinco paletas, cada uma em claro e escuro. Papel (a
    original, quente, com o marcador amarelo), Branco (neutra), Caderno
    (azul), Sálvia (verde) e Lacre (carmim);
  - a **letra**: Literata (serifa, a original), Figtree (sem serifa),
    Atkinson Hyperlegible (feita para máxima legibilidade) e "Do telemóvel"
    (a letra do sistema).

  Responde a duas queixas de quem usa a app: o tom amarelado e a serifa.
  Por omissão fica tudo como estava (Papel e Literata). O logótipo e as
  cores das capas dos livros não mudam. A imagem "Partilhar palavra" segue
  também as cores e a letra escolhidas. As letras vão dentro da app, sem
  rede (a Atkinson na versão Next, de 2025, que tem os pesos intermédios que
  a app usa); juntas ocupam cerca de 0,6 MB. Desenho em
  `design_handoff_temas_letras/`.
- **Nota de novidades.** Ao abrir a app pela primeira vez depois de uma
  atualização, uma nota curta com o que mudou e, quando há sítio para isso,
  um botão que leva lá ("Ver o Aspeto"). Uma vez por versão, só nas versões
  com notas escritas (em `ui/Novidades.kt`), nunca numa instalação nova, e
  nunca a interromper quem abriu a app pelo lembrete ou com uma palavra do
  leitor de e-books (aí fica para a abertura seguinte).

## [app v1.18.1] - 2026-11-06

Só a app.

### Added

- **Partilhar palavra como imagem.** O botão de partilhar da palavra (e um
  novo em cada linha da Coleção) abre uma pré-visualização com a palavra (com
  o marcador), a classe, até duas aceções (ou o significado do próprio, com o
  rótulo "O meu significado"), a frase do livro com a capa, e a assinatura
  "Palavra-me · Um dicionário para quem lê". Dois formatos, Stories
  (1080 × 1920) e Publicação (1080 × 1350), nas cores da app ou na cor do
  livro. A palavra ajusta-se à largura e, se for muito comprida, parte em duas
  linhas numa fronteira de sílaba. A imagem é desenhada no telemóvel, sem
  rede, e entregue à partilha do Android por um FileProvider (só a pasta
  `partilha/` da cache). A partilha só com texto continua disponível.
  Desenho em `design_handoff_partilhar_palavra/`.
- **Pedido de avaliação** à 5.ª, 10.ª, 20.ª, 50.ª e 100.ª palavra guardada:
  "Já guardaste 5 palavras", com três saídas. "Avaliar" abre a página da app
  na Play Store (ou no browser, sem a loja) e não volta a perguntar; "Agora
  não" pergunta no marco seguinte; "Não voltar a perguntar" acaba com os
  pedidos. Sem a biblioteca de avaliação da Google: a app continua sem código
  fechado nem dependências, e sem permissão de internet. A contagem fica só no
  telemóvel. Quem importa uma cópia com muitas palavras é perguntado uma vez,
  pelo marco mais alto.
- **"Avaliar na Play Store" nas Definições**, em Sobre. Quem avalia por aí
  deixa de receber o pedido dos marcos.

### Fixed

- **Retroceder de uma palavra aberta na Coleção volta à Coleção**, e não ao
  ecrã inicial (pela seta ou pelo gesto do sistema). Se pelo meio se abriram
  sinónimos, primeiro volta-se a esses, como dantes. A Coleção reaparece como
  ficou: na mesma posição da lista, com o mesmo filtro e os mesmos livros
  recolhidos.
- **A Coleção e o ecrã inicial já não piscam vazios** ao voltar a eles. A
  coleção fica carregada no ViewModel (que sobrevive à mudança de ecrã) em
  vez de se pedir à base a cada visita, com uma lista vazia no primeiro
  instante.
- **Abrir uma palavra na Coleção já não mostra o ecrã inicial** por um
  instante: a app só muda de separador quando a palavra está pronta.

## [0.33.0] - 2026-11-03 · app v1.18.0

Junta a 1.17.1, que não chegou a ser publicada.

### Added

- **O teu significado, em qualquer palavra.** Ao registar ou editar uma
  palavra que o dicionário já define, há agora "+ Encontraste-a noutro
  sentido? Escreve o teu significado". O que se escreve aparece por cima das
  definições do dicionário. Nasceu de uma leitora: "rebarbativo" só tinha o
  sentido de 1913 (de quem parece ter duas barbas por gordura), e ela tinha-a
  lido no de antipático, sem forma de o guardar. Antes, o campo só existia
  para palavras sem definição.
- **"Submeter por mail" leva também os sentidos em falta:** palavras com
  definição a que se juntou um significado próprio. Na lista aparecem como
  "falta este sentido", e no CSV com a nota "acrescenta: sentido em falta",
  pronta a colar na curadoria. Deixam de se propor quando a curadoria já
  acrescentou um sentido à palavra.
- **Pipeline: a curadoria pode acrescentar sentidos.** Uma linha do
  `seeds/curadoria.csv` cuja nota começa por "acrescenta" junta uma aceção a
  uma palavra que já tem definição, e o `validar` deixa de a dar como
  redundante (passa a contá-la à parte, como acrescento). A primeira é
  `rebarbativo`, com o sentido corrente.

### Changed

- **Um livro da estante abre a coleção nesse livro.** Tocar numa capa em "Na
  tua estante" leva à Coleção já com as palavras desse livro no topo; os
  outros livros ficam recolhidos.
- **Os livros da coleção recolhem-se.** Tocar no cabeçalho de um livro oculta
  ou mostra as suas palavras (a seta à direita diz em que estado está). A
  filtrar, mostra-se sempre tudo o que corresponde.
- **"Onde a encontraste", no Rever, mostra a capa do livro** com o título e o
  autor, como na estante, em vez de um retângulo só com a cor.
- **Ícone da app com as cores do redesign:** fundo na tinta do tema
  (`#1E1A15`), páginas no papel (`#F4EEE3`) e a fita em terracota clara
  (`#E58A5C`). A forma não muda. Traz agora também a camada monocromática,
  para os ícones temáticos do Android 13 e seguintes.
- **Definições, "As minhas palavras":** texto mais simples ("Faz uma cópia de
  segurança das tuas palavras, para não as perderes se mudares de
  telemóvel.") e os botões "Exportar cópia" e "Importar cópia" um por linha,
  porque lado a lado o texto ficava cortado.
- **"Registadas há pouco" passa a "Últimas registadas"** no ecrã inicial.

### Removed

- A frase "Uma palavra, e acabou. A próxima chega com o lembrete." por baixo
  das opções do Rever.

## [app v1.17.0] - 2026-10-31

Só a app.

### Changed

- **Redesign visual.** Nova identidade, em claro e escuro: papel creme,
  destaque terracota e um marcador amarelo por trás das palavras, como num
  livro sublinhado. O conteúdo vai em Literata (serifa) e os controlos em
  Instrument Sans. As duas fontes vão dentro da app, sem rede.
- **Navegação em baixo.** Procurar, Coleção e Definições passam para uma barra
  inferior. O Rever é um ecrã inteiro, com "×" para fechar.
- **Procurar.** "O que encontraste hoje?", com o campo grande. Enquanto se
  escreve, um cartão com até cinco sugestões (cada uma com a classe) ou o
  "Querias dizer", e no fim a linha "Procurar". Sem texto: o cartão de
  progresso (nível, barra até ao seguinte, palavras, que já sabes, dias
  seguidos; só depois da primeira resposta), "Na tua estante" com uma capa por
  livro, e as oito palavras registadas há pouco. O chip da sequência aparece
  em cima quando ela está ativa. O atalho para rever continua a ser só do Modo
  desenvolvedor.
- **Palavra.** O lema grande com o marcador, a pílula "Na tua coleção" com o
  livro e a página, aceções com números em itálico, exemplos em caixa com uma
  barra de destaque (os gerados continuam marcados) e as palavras relacionadas
  em pílulas, mais apagadas quando não têm definição. Em baixo, "Registar" ou,
  já registada, "Registada" e "Editar".
- **Registar** passa a uma folha que sobe de baixo: os livros recentes em
  chips com a cor de cada um, "Sem livro" e "+ Outro" para um livro novo. O
  autor continua agarrado ao livro. Ao guardar, aparece "\"x\" está na tua
  coleção.".
- **Não encontrada.** O termo com um sublinhado ondulado, os "Querias dizer"
  em cartões com a primeira definição de cada um, e "Registar mesmo assim".
  Voltar daqui deixa o termo no campo, para o corrigir.
- **Coleção.** Filtro, "Por livro" ou "Todas", "Recentes" ou "A-Z", grupos com
  a lombada do livro e a contagem. Tocar numa palavra abre-a em Procurar.
- **Rever.** Opções com A, B e C, certa a verde e errada a vermelho, a palavra
  de cada opção revelada, e "Onde a encontraste" com a lombada, o autor e a
  página.
- **Definições** em grupos; o tema com ícones. Em "Dicionário e licenças",
  uma secção Tipografia com as duas fontes (SIL OFL 1.1).

## [app v1.16.0] - 2026-10-09

Só a app.

### Added

- **Níveis.** "Nível 3 · Leitor atento": sete níveis com nomes ligados à
  leitura (Folheador, Leitor, Leitor atento, Bibliófilo, Letrado, Erudito,
  Dicionário vivo), contados pelos acertos totais (0, 10, 25, 50, 100, 200,
  400). Medem o que se aprendeu e não o quanto se joga, e nunca descem: errar
  faz parte da repetição espaçada. No ecrã inicial, a linha de estatísticas
  passa a mostrar o nível, as palavras que já sabes (acertadas pelo menos três
  vezes seguidas), os dias seguidos, os pontos e quanto falta para o nível
  seguinte. No jogo, o topo mostra o nível em vez dos pontos, e uma resposta
  que faz subir diz-o numa linha ("Subiste ao nível 4: Bibliófilo.").

## [app v1.15.3] - 2026-10-06

Só a app.

### Changed

- **"Querias dizer…?" enquanto se escreve.** Antes só aparecia depois de
  carregar em procurar. Agora, quando nada começa pelo que está escrito, as
  palavras parecidas aparecem logo por baixo da caixa, ao fim de um instante
  sem escrever. Não aparecem se o que está escrito existir (uma flexão certa,
  como "couberam", não recebe sugestões).
- **"Querias dizer…?" apanha mais erros.** Antes só olhava para palavras com as
  mesmas duas primeiras letras. Agora, se aí não encontrar nada, tenta só com a
  primeira letra, depois com um erro na primeira letra ("xxultar" sugere
  "exultar") e com as duas primeiras trocadas.
- **Escrever uma palavra nova fecha a que estava aberta.** A palavra aberta de
  uma pesquisa anterior ficava à frente e tapava as sugestões enquanto se
  escrevia (a lista de começos e o "Querias dizer"). Passa para o histórico: o
  "retroceder" volta a ela, e a meio de uma pesquisa sem palavra anterior limpa
  a caixa. A app só fecha a partir do ecrã inicial vazio.

### Fixed

- **O "Querias dizer…?" nunca encontrava nada, e as distrações do dicionário
  nunca chegavam ao jogo.** As duas consultas comparavam o comprimento do texto
  com parâmetros que o Android passa como texto, e no SQLite um número
  comparado com texto é sempre menor: a condição era falsa para tudo. Passa a
  converter-se o parâmetro para número (`CAST`). Com as distrações do
  dicionário a funcionar, coleções pequenas deixam de repetir sempre as mesmas
  opções erradas, e o filtro de gentílicos foi alargado para não as deixar
  entrar ("Natural das Bermudas…", "Pertencente às Bermudas…").
- **A notificação anunciava uma palavra e o jogo perguntava outra**
  ("periclitante" no aviso, "iconoclasta" no jogo). O lembrete achava a
  palavra jogável; o jogo, ao tirar da definição o pedaço que a nomeava, ficava
  com uma definição curta de mais e passava em silêncio à seguinte. Duas
  correções: o pedaço que nomeia a palavra sai de cada aceção antes de as
  juntar, e junta-se a seguinte que sirva ("Que está em perigo; que decai de
  maneira perigosa."); e o lembrete passa a usar as mesmas funções do jogo,
  só anunciando uma palavra depois de gerar mesmo a pergunta para ela. Também
  deixa de avisar quando a coleção ainda não chega para jogar.
- **O autor não seguia o livro.** Ao trocar de livro no registo, o autor
  antigo ficava. Passa a ir agarrado ao livro: escolher um livro da lista põe
  sempre o autor desse livro (ou nenhum), e escrever o título à mão também o
  atualiza, a não ser que o autor tenha sido escrito à mão.

### Removed

- **Livro atual.** O ícone para marcar um livro como "a ler" na coleção, e a
  linha "A ler: …" no ecrã inicial. Fazia quase o mesmo que o pré-preenchimento
  com o último livro usado, que continua.

## [0.32.0] - 2026-10-02 · app v1.15.2

Pipeline e app. Tudo o que entrou depois da 1.15.1 publicada: as correções e
melhorias da revisão de código completa, a pesquisa de locuções, o "Querias
dizer…?", o livro atual, a receção pelo "Partilhar" e uma base mais leve.

### Added

- **"Querias dizer…?"** Quando uma pesquisa não encontra nada, a app sugere
  palavras a uma ou duas letras de distância, antes de oferecer registar uma
  palavra nova. Compara também com as flexões ("coubreram" sugere "caber") e
  conta a troca de duas letras vizinhas como um só erro ("exlutar" sugere
  "exultar"). Tudo no dispositivo.
- **Pesquisa de locuções.** Uma pesquisa com espaços procura primeiro a
  expressão inteira ("de facto", "a fim de"). A base tem cerca de dez mil
  locuções que até aqui não se conseguiam abrir: a pesquisa cortava no primeiro
  espaço. Uma seleção curta vinda do leitor de e-books também é tentada como
  locução antes de se ir à palavra principal.
- **Receber palavras pelo "Partilhar".** A Palavra-me passa a aparecer na lista
  do Partilhar de outras apps, e não só no menu de seleção de texto (serve os
  leitores sem esse menu, como o Kindle). O link e as aspas que alguns leitores
  juntam ao texto são tirados antes de procurar, e a palavra principal de uma
  passagem ignora links e números.
- **Livro atual.** Na coleção, um ícone no cabeçalho de cada livro marca-o como
  o livro que se está a ler: passa a vir pré-preenchido em cada registo e
  aparece no ecrã inicial ("A ler: …"), com um X para desmarcar.
- **Coluna de leitura em ecrãs largos.** Em tablets e com o telemóvel deitado,
  o conteúdo fica numa coluna de no máximo 720 dp.
- **Flexões escritas à mão na curadoria (pipeline).** O `curadoria.csv` ganha
  uma coluna opcional `formas`, com flexões separadas por `;`, para a pesquisa
  chegar ao lema a partir delas ("adelgaçantes" leva a "adelgaçante"). Não se
  adivinha nada: escreve-se só o que interessa. Os adjetivos regulares em `-o`
  continuam a receber feminino e plurais automaticamente. Linhas sem a coluna
  continuam válidas.

### Fixed

- **Toque duplo no jogo contava a resposta duas vezes** (pontos e caixa de
  Leitner a dobrar). A resposta passa a ficar marcada logo no toque.
- **Lembretes presos ao horário antigo.** Quem ligou os lembretes com a
  predefinição antiga (1 por dia, às 21h) ficava só com esse, enquanto as
  Definições mostravam o horário novo. A app confere o agendamento ao arrancar
  e reagenda quando não corresponde, sem cancelar o lembrete que esteja a
  correr.
- **Instalar o dicionário em "Dicionário e licenças" podia fazer a app
  rebentar** na pesquisa seguinte: os ecrãs guardavam a base antiga, que tinha
  sido fechada. Passam a pedi-la à app em cada uso.
- **Palavras fora do dicionário eram registadas tal como escritas** (maiúscula
  de início de frase, pontuação), o que criava duplicados e sujava a
  submissão. Passam a guardar-se limpas ("Ensonados," fica "ensonados"), e uma
  palavra registada no plural deixa de contar como em falta quando o dicionário
  passa a ter o singular.
- **O autor pré-preenchido no registo era o mais antigo** escrito para aquele
  livro, e não o mais recente.
- **Rodar o ecrã depois de vir do leitor de e-books repetia a pesquisa** e
  perdia a palavra que entretanto se tinha aberto.
- **Cópia de segurança completa.** A coleção deixa de usar o modo WAL, em que
  os registos mais recentes podiam ficar num ficheiro à parte que a cópia de
  segurança do Android não incluía.
- **Classe gramatical com acentos** em todo o lado onde aparece: "nome
  próprio", "advérbio", "preposição", "conjunção", "interjeição", "locução".

### Changed

- **Jogo sem reticências.** Em vez de esconder o nome da palavra com "…" (que
  aparecia quase sempre na opção certa e a denunciava), tira-se da definição o
  pedaço que a nomeia: "Que defere; gentil, cortês." passa a "Gentil, cortês.".
  Se não sobrar definição que chegue, a opção certa passa a ser os sinónimos;
  se nem isso houver, a palavra não é perguntada.
- **Base mais leve dentro do APK (pipeline).** O `empacotar` gera uma cópia sem
  o que a app nunca lê (`forms.tag`, o índice de lema para formas e o FTS):
  203,5 MB passam a 146,2 MB instalados, e o ficheiro no APK de 64 para cerca de
  53 MB. A base completa em `out/` não muda e continua a ser a que se valida e
  publica. `--completa` empacota a base inteira, como antes.
- **Distrações do jogo mais rápidas.** Deixam de usar `ORDER BY RANDOM()`, que
  lia e ordenava todas as aceções da classe a cada pergunta, e passam a várias
  leituras curtas a partir de pontos ao acaso.
- **Emails.** O de contacto leva a versão da app e a data do dicionário, como o
  da submissão. Nos dois, o assunto e o corpo vão também no próprio endereço
  `mailto:`, para as apps de email que ignoravam os extras e abriam a mensagem
  vazia. No CSV da submissão, um significado escrito em várias linhas passa a
  uma só.
- **Paleta completa.** O botão "Registar", os botões dos temas, os diálogos e os
  contornos dos cartões deixam de aparecer no lilás de origem do Material, no
  tema claro e no escuro. E sem clarão branco ao abrir em modo escuro.
- Texto do canal de notificação atualizado (deixa de dizer "uma vez por dia").
  Ao partilhar uma definição, a própria app já não aparece como destino.
- Política de privacidade (`site/privacidade.html`): nova secção sobre submeter
  palavras e contactar por email, e o texto "selecionado ou partilhado".
- Definição do "Palavra-me" na curadoria sem travessão.

- **R8 ligado na versão de lançamento** (otimização, encolhimento e
  ofuscação do código, como a Play Console recomenda). A app fica mais leve e o
  Compose mais rápido. Regras próprias em `proguard-rules.pro`: o worker do
  lembrete e os nomes do tema (guardados nas preferências) ficam protegidos.

### Removed

- `Diagnostico.kt` (vazio) e os textos sem uso do `strings.xml`. O plano passa
  a indicar o pacote definitivo, `pt.jorges15.palavrame`.

### Tests

- O CSV da submissão (escape de vírgulas e aspas, uma linha por palavra, quatro
  campos) passa a ter testes, num ficheiro próprio (`Submissao.kt`) sem
  Android. Também a coluna `formas` da curadoria, o `empacotar`, a limpeza do
  texto partilhado e o jogo sem reticências.
- **Teste das migrações da coleção** (`MigracoesTest`, corre num telemóvel ou
  emulador com `.\gradlew connectedDebugAndroidTest`). Cria à mão uma
  `utilizador.db` das versões 1 e 3, com palavras, e abre-a com a app atual: o
  Room corre as migrações e valida o esquema, e o teste confirma que nada se
  perdeu. A app e o teste usam a mesma lista de migrações (`MIGRACOES`). O
  esquema passa a ser exportado para `app/schemas/` a cada compilação.

## [0.31.0] - 2026-10-02 · app v1.15.1

A v1.15.0 chegou a ser criada na faixa de teste mas ficou sem pacote associado
(lançamento vazio); esta é a mesma app com o `versionName` acertado.


Pipeline e app. Palavras que faltavam, um duplicado que afinal era da pesquisa,
e o caminho para uma palavra fora do dicionário não ser um beco sem saída.

### Added

- **A curadoria pode criar lemas novos (pipeline).** Até aqui a curadoria só
  preenchia lemas que já existiam; uma palavra ausente de todas as fontes
  abertas — como `adelgaçante` — não tinha por onde entrar. Passa a abrir lema
  novo quando (e só quando) nenhuma outra fonte reclamou aquela grafia, que é a
  regra 2 que a fonte já documentava. Acrescentados `adelgaçante`, `sesgado` e a
  entrada ovo-de-páscoa `Palavra-me`.

- **Registar uma palavra fora do dicionário, com o teu significado.** Quando a
  pesquisa não encontra nada, deixa de ser um beco: podes registá-la na mesma e
  escrever o que ela quer dizer. O significado fica guardado na coleção (nova
  coluna `significado`, migração v3→v4 que não toca em nada do que já lá está) e
  volta a aparecer quando reabres a palavra. Distingue-se "não está no
  dicionário" de "está, mas sem significado atribuído".

- **Submeter palavras em falta (Definições → Contribuir).** O botão "Submeter"
  abre um ecrã de seleção com as palavras da coleção que faltam ao dicionário —
  ou que lá estão sem significado — (todas marcadas por omissão, desmarcam-se as
  que não se quer) e envia-as **por email**. O assunto leva a contagem
  ("Palavra-me: 3 palavras em falta"); o corpo leva a versão da app e a data do
  dicionário, a lista legível das palavras, e no fim a string **CSV** sem
  cabeçalho, pronta a colar por baixo das linhas do `seeds/curadoria.csv`.
  **Sem rede:** a app continua sem permissão de Internet; é o email que envia.

- **O teu significado fica sempre visível.** O significado que escreveste para
  uma palavra aparece na entrada tenha ela definição ou não, inclusive depois
  de a palavra passar a estar no dicionário numa versão seguinte. A coleção
  nunca é tocada, portanto o contributo não se perde.

- **Aviso ao registar uma palavra em falta.** Ao registar uma palavra que não
  está no dicionário (ou sem significado), aparece um lembrete de que a podes
  propor ao dicionário oficial em Definições, Contribuir.

### Changed

- **Lembretes: predefinição de 4 por dia, das 9h às 21h** (antes 1/dia às 21h).
  Espalha as palavras pelo dia de quem lê sem apanhar a madrugada nem a hora de
  dormir. Continua tudo configurável; quem já tinha escolhido mantém a escolha.

- **Temas em botões segmentados.** A escolha do tema (secção agora "Temas", antes
  "Aspeto") passa de uma lista de rádios empilhados para três botões numa linha
  só — ocupa menos espaço.

- **Relações com acentos.** Os cabeçalhos das palavras relacionadas mostram
  "Sinónimos", "Antónimos", "Hiperónimos", "Hipónimos", acentuados, como devem
  estar numa app de português (a base guarda-os por slug sem acento; o acento
  entra na apresentação).

- **Contacto nas Definições.** Uma secção "Contacto" com um botão que abre o
  email para sugestões, problemas ou ajuda. Sem rede, como o resto.

- **Texto afinado para a versão pública.** Aspas retas em todo o lado (em vez de
  «» e ""), e sem travessões nas frases visíveis.

### Fixed

- **A "palavra a dobrar" na pesquisa.** Um lema atingido por duas formas de
  superfície que normalizam para a mesma chave aparecia duas vezes na lista de
  resultados. A pesquisa passa a agrupar por lema — uma palavra, uma linha.

- **Símbolos de 1913 já não viram lemas (pipeline).** O Dicionário Aberto
  lematiza símbolos astronómicos e de pontuação (`☿`, `(...)`, `&`, `…`); sem
  uma única letra, normalizavam para vazio e ficavam na base como lemas
  fantasma. Deixam de abrir lema.

- **Build do dicionário imune à sincronização de nuvem (pipeline).** A F1
  escreve agora o SQLite num ficheiro temporário local e só move o ficheiro
  final, já fechado, para `out/`. Em pastas sincronizadas (ownCloud, OneDrive,
  Dropbox) o cliente de sincronização mexia no `.db` a meio da escrita e
  corrompia-o — o `database disk image is malformed` que rebentava a meio da
  build.

## [app v1.14.0] - 2026-08-31

Só a app. Ponto 3.4 da revisão: tornar o Leitner visível (no Modo Desenvolvedor).

### Added

- **Nível de domínio em pontinhos (Modo Desenvolvedor).** Cada palavra da
  coleção mostra a sua caixa de repetição espaçada (0 a 5) em cinco pontinhos —
  vazios numa palavra acabada de registar, a encherem à medida que a acertas. O
  sistema que decidia em silêncio quando cada palavra voltava passa a ver-se.
  Fica atrás do Modo Desenvolvedor, para não pôr números à frente de quem só
  quer ler.

- **"N por rever" no ecrã inicial (Modo Desenvolvedor).** Uma linha discreta com
  o número de palavras vencidas, que abre o jogo ao toque. Fica atrás do Modo
  Desenvolvedor, como o botão de rever: para quem lê, o jogo vem só pelo
  lembrete.

## [app v1.13.0] - 2026-08-31

Só a app. Dois pontos da revisão de código: 1.7 e 2.1.

### Fixed

- **Sinónimos como distrações uns dos outros (1.7).** As opções erradas do jogo
  deixam de poder ser sinónimos da palavra-alvo — que, com uma definição
  redigida de outra forma, escapavam ao filtro de semelhança e davam uma
  pergunta com duas respostas certas. Só se excluem sinónimos; antónimos e
  hiperónimos continuam a servir de distração.

### Changed

- **O jogo faz muito menos consultas (2.1).** A montagem do jogo pedia, para
  cada palavra da coleção, a entrada inteira do dicionário (aceções + até 40
  exemplos + até 40 relacionadas) e deitava fora quase tudo — só usa a classe e
  as definições. Passa a haver uma consulta leve dedicada, usada também pelo
  `jogavel()` do lembrete. Numa coleção grande, corta o trabalho a uma fração.

## [app v1.12.0] - 2026-08-31

Só a app. Dois pontos da revisão de código: 3.1 e 1.3.

### Added

- **Capturar a frase da seleção (3.1).** Quando a seleção enviada do leitor de
  e-books traz mais do que uma palavra, procura-se a palavra principal (a mais
  comprida — "o rosto ensonado" abre `ensonado`, não `o`) e a frase inteira
  fica guardada como contexto, a pré-preencher o campo "A frase onde a
  encontraste" no registo. Era o campo que a app existe para valorizar e que
  na prática ficava quase sempre vazio. A frase sobrevive a corrigires o termo
  de pesquisa à mão; esquece-se ao registar, cancelar ou limpar.

### Fixed

- **O estado deixa de se perder na rotação (1.3).** O ecrã atual e o diálogo de
  registo (com o livro, a frase e a nota já escritos) passam a usar
  `rememberSaveable`. Rodar o telemóvel a meio de um registo já não apaga o que
  tinhas escrito.

## [app v1.11.2] - 2026-08-31

Só a app.

### Fixed

- **A cópia de segurança perdia o progresso de revisão.** A exportação não
  escrevia a `proxima_revisao` de cada palavra nem a tabela de progresso
  (pontos, sequência, acertos, erros). Ao importar noutro telemóvel, a coleção
  inteira voltava à fila no primeiro dia e a sequência de dias perdia-se — o
  contrário do que o comentário no código prometia. Agora ambas vão na cópia.
  O progresso do jogo só é adotado da cópia se o local ainda estiver vazio:
  restaura numa mudança de telemóvel, mas nunca esmaga um progresso em uso.
  Cópias antigas continuam a importar (os campos em falta assumem os valores
  de origem). A serialização foi separada do IO e ganhou um teste de
  round-trip (`BackupTest`), que teria apanhado o bug.

## [app v1.11.1] - 2026-08-31

Só a app. Afinações às alterações de 1.11.0.

### Fixed

- **Teclado por cima da definição.** Ao abrir uma palavra (por pesquisa,
  sugestão, candidato ou sinónimo), o teclado fecha-se. Além de deixar a
  definição à vista, resolve o retroceder: com o teclado aberto, o primeiro
  "retroceder" fechava só o teclado em vez de voltar à palavra anterior — por
  isso parecia que as palavras não empilhavam.

- **Retroceder num subecrã fechava a app.** Faltava o tratamento do botão de
  retroceder ao nível dos ecrãs: agora, da coleção, das definições ou do jogo,
  retroceder volta à pesquisa; das licenças volta às definições; e só na
  pesquisa (o ecrã inicial) é que o retroceder fecha a app.

## [app v1.11.0] - 2026-08-31

Só a app. Melhorias a partir de uso do Jorge.

### Added

- **Pesquisa na coleção.** Uma barra para filtrar as palavras registadas —
  por lema, livro, autor ou frase, sem acentos —, para se poder puxar "tudo do
  livro X", não só por palavra.
- **Retroceder entre palavras.** Cada palavra aberta empilha-se; o botão de
  retroceder recua palavra a palavra, como um navegador, até à primeira.
- **Empurrão à bateria nas Definições.** Explicação e botão que abre as
  definições da app, para se pôr a bateria em "Sem restrições" — a causa nº 1
  de os lembretes não chegarem em telemóveis que matam o trabalho em segundo
  plano (Xiaomi, Samsung...). Não se pede a permissão de isenção (restrita na
  Play Store).

### Fixed

- **Teclado a tapar o botão de registar.** Ao procurar (Enter/lupa), o teclado
  fecha-se, deixando o botão de registar alcançável.
- **Lembrete mudo com o dicionário fechado.** Se o worker corria num processo
  onde o dicionário ainda não estava aberto, nenhuma palavra contava como
  jogável e não havia notificação mesmo com palavras vencidas. O worker abre
  agora o dicionário se for preciso.

## [0.30.0] - 2026-08-31

### Added

- **Comando `palavrame rever-curadoria`** — revisor interativo de terminal para
  as definições curadas. Mostra uma palavra de cada vez (só as marcadas
  `rascunho — rever`) e aceita-se com Enter, edita-se, corrige-se a classe,
  apaga-se ou salta-se. Grava a cada decisão, num ficheiro temporário que só
  depois substitui o original, para se poder parar a meio sem risco. Aceitar
  limita-se a tirar a marca de rascunho. Torna a revisão das ~715 definições
  cómoda, em vez de editar o CSV à mão.

## [0.29.6] - 2026-08-31

### Added

- **Curadoria, lote 6 (último): +226 palavras**, fechando as **897 lacunas com
  frequência conhecida**. No total, ~715 definições originais escritas à mão a
  partir do `palavrame lacunas`; as restantes ~180 das 897 foram saltadas de
  propósito (estrangeirismos, unidades, nomes próprios, grafias erradas e
  palavras de sentido incerto — não se inventa). Tudo com `rascunho — rever`,
  para revisão humana do Jorge. As lacunas sem frequência (1853) ficam para
  curadoria orgânica, à medida que aparecerem a ler.

## [0.29.5] - 2026-08-31

### Added

- **Curadoria, lote 5: +129 palavras** (`histerese`, `biótopo`, `celofane`,
  `radioastronomia`, `superfluido`, `covalente`…). ~490 no total, cobertas as
  ~620 mais frequentes das lacunas. Todas com `rascunho — rever`.

## [0.29.4] - 2026-08-31

### Added

- **Curadoria, lote 4: +134 palavras** (`troposfera`, `miscigenação`,
  `bioluminescência`, `sebastianismo`, `paraplégico`, `esquematizar`…). ~360
  definições originais no total, cobertas as ~470 mais frequentes das lacunas.
  Todas com `rascunho — rever`.

## [0.29.3] - 2026-08-31

### Added

- **Curadoria, lote 3: +122 palavras** (`holograma`, `fitoterapia`,
  `introspeção`, `hipotálamo`, `cromatografia`, `autogestão`…). Vamos em ~226
  definições originais, a cobrir o topo da lista de lacunas por frequência.
  Todas com `rascunho — rever`.

## [0.29.2] - 2026-08-31

### Added

- **Curadoria, lote 2: +68 palavras** das lacunas mais frequentes, com
  definições originais (`oceanário`, `glicémia`, `transfronteiriço`,
  `alavancagem`, `biodegradável`, `interoperabilidade`…). Todas com `rascunho —
  rever`. Trabalho a partir do `palavrame lacunas`, a decorrer por lotes; o
  Jorge revê no fim. ~104 palavras curadas até aqui.

## [0.29.1] - 2026-08-31

### Added

- **Curadoria: 36 palavras das lacunas mais frequentes**, com definições
  originais escritas à mão (`cerimoniar`, `sequenciar`, `rentabilizar`,
  `usabilidade`, `sinistralidade`, `interoperabilidade`…). Ficam marcadas com
  `rascunho — rever` na coluna de nota, para o Jorge as validar. Primeiro lote
  do trabalho a partir do `palavrame lacunas`.

## [0.29.0] - 2026-08-31

### Added

- **Femininos e plurais regulares dos adjetivos.** O Hunspell deixou muitos
  adjetivos sem marcas de flexão (`comezinho`, sem o `/fp` do `lânguido/fp`), e
  sem elas a app não ligava o feminino ao lema: quem procurava `comezinha` não
  chegava a `comezinho`, onde está a definição. Geram-se agora as flexões da
  classe `-o/-a/-os/-as`, com verificação de colisão — se a forma já é outra
  palavra (`meio` -> `meia`), não se inventa.

- **Curadoria: `sintónico` e `acutilância`.** Duas palavras ausentes de todas
  as fontes abertas, com definição **original** escrita à mão (não copiada de
  dicionário fechado — isso envenenaria a licença aberta da base). É para isto
  que existe o `seeds/curadoria.csv`.

- **Comando `palavrame lacunas`.** Lista os lemas sem definição de uma DB
  construída, para se saber o que curar. Ordena por frequência (os mais comuns
  primeiro) e escreve um ficheiro já no formato do `curadoria.csv`, pronto a
  preencher. Exclui o que não é candidato a definição: nomes próprios,
  numerais, o que nem é palavra (datas, restos de citação), e — importante — os
  lemas que afinal são flexão de outra palavra (`esteja` de *estar*), que sem
  autoridade de lemas entram como lemas falsos. Medido na base atual: 2 671
  lacunas reais (1,5%), 854 com frequência conhecida.

## [0.28.2] - 2026-08-31

### Fixed

- **Grafias com trema deixam de ser entradas à parte.** `lângüido` (grafia
  velha, com trema) unia mal: o Wikcionário traz `lânguido` com definições a
  sério e `lângüido` só com "Ver lânguido", e apareciam as duas. O trema
  (abolido no português, e que nunca distingue palavras) passa a ser removido
  na grafia à entrada do pipeline, como já se fazia no texto das definições —
  por isso `lângüido` funde-se em `lânguido`.

- **Remissões para o próprio lema caem.** Depois de unir o trema, `lânguido`
  ficava com uma aceção "Ver lânguido." a apontar para si mesma. Uma aceção
  "Ver X" ou "O mesmo que X" em que X é o próprio lema é deitada fora; para
  outra palavra, mantém-se.

## [app v1.10.1] - 2026-08-31

Só a app.

### Changed

- **O bónus de dias seguidos passa a parar em 5** (era 10). Continua a valer
  +2 por dia, mas o teto é metade.

### Fixed

- Acentos em falta no ecrã que aparece enquanto o dicionário é preparado:
  "São 200 MB… só acontece uma vez" e "dicionário".

## [app v1.10.0] - 2026-08-31

Só a app (o dicionário não muda).

### Added

- **O jogo revela as palavras das distrações.** Depois de responder, cada
  opção mostra, na cor de destaque, a palavra que define — não só a certa. As
  duas definições erradas deixam de ser texto solto e passam a ensinar a sua
  própria palavra: cada pergunta fica a valer três palavras em vez de uma. A
  `Pergunta` passa a levar o lema de cada opção até ao ecrã; sem alteração ao
  dicionário.

## [0.28.1] - 2026-08-31

### Fixed

- **Exemplos de homógrafos iam para o lema errado.** As frases sobre a *manga*
  (fruto) apareciam no verbo *mangar*, porque "manga" é ao mesmo tempo o nome e
  uma conjugação de mangar ("ele manga"), e a ligação de exemplos usa a tabela
  de flexões. Regra nova: se a forma é ela própria um lema, o exemplo fica nesse
  lema e não nas flexões de outro. As frases de formas não ambíguas ("estás a
  mangar") continuam a ligar-se ao verbo.

- **Wikitexto por limpar nas definições.** Ligações como `[[manguito:2]]` e
  `[[fruto|manga]]` chegavam cruas ao ecrã; passam a ficar só com o texto
  legível (`manguito`, `manga`). No `clean_definition`, portanto vale para
  todas as fontes.

## [0.28.0] - 2026-08-31

### Added

- **Curadoria de origem** (`seeds/origem.csv` + `palavrame.origem`). Um ficheiro
  escrito à mão que rotula a variante/registo de uma palavra — `time,Brasil`,
  `nené,Brasil` — para os casos que o Wikcionário não etiqueta e nenhuma
  heurística apanha com segurança. O rótulo entra em `domains` e aparece na app
  por cima da definição, como "Figurado" ou "Náutica"; aplica-se a todas as
  aceções do lema, no build (f0 e f1). É irmã da `curadoria`: a diferença é que
  aquela acrescenta definições e esta apenas as marca. Começa semeado com
  `time`, `nené` e `neném` como Brasil — cresce à medida que se encontram mais.

## [0.27.2] - 2026-08-31

### Added

- **Rótulo de variante/registo nas aceções do Wikcionário.** Em vez de deitar
  fora o vocabulário brasileiro e os estrangeirismos, marcam-se: uma aceção
  com etiqueta `Brazil`/`Brazilian` ganha o rótulo **Brasil**, e uma com
  `raw_tag` "estrangeirismo" ganha **Estrangeirismo**. O rótulo entra no campo
  `domains`, que a app já mostra em itálico por cima da definição — portanto a
  app não muda, basta reconstruir a base. Medido no dump real: 5 667 aceções
  rotuladas (4 453 Brasil, 1 219 Estrangeirismo); `timer`/`software` levam
  Estrangeirismo, `ônibus`/`chope` levam Brasil, e as palavras portuguesas
  ficam intactas.

  Limitação medida e assumida: no Wikcionário o brasileiro é o padrão **não
  marcado**, por isso `time` e `nené` ficam sem rótulo — a fonte não os
  etiquetou e não temos como saber. Marcá-los exigiria uma autoridade de lemas
  portuguesa (VOP do VOC, ou Hunspell + Dicionário Aberto), que fica para
  decisão futura por o VOC não ter dump acessível.

## [0.27.1] - 2026-08-31

Dois bugs destapados pela unificação de grafia da 0.27.0, encontrados pelo
Jorge a testar a base reconstruída.

### Fixed

- **Entradas duplicadas (`bebé`, `nené` a dobrar).** O acento pode vir num só
  código (`é`, NFC) ou em dois (`e` + `´`, NFD); no ecrã é igual, mas como
  cadeia é diferente, e a fusão — que agrupa por grafia exata — criava duas
  entradas. A grafia aguda que a portugalização produz é NFC, o que expôs a
  mistura vinda das fontes. Agora canonicaliza-se tudo para NFC à entrada do
  pipeline (lemas, formas, definições, exemplos).

- **Nomes próprios nos exemplos.** O exemplo de `nené` era *"...que Nené se
  afirmou no Benfica"* — o jogador, não o nome comum. Um exemplo em que a
  palavra-alvo só aparece capitalizada a meio da frase deixa de se ligar ao
  substantivo comum. O Leipzig, por ser jornal, estava cheio destes.

## [0.27.0] - 2026-08-31 — app v1.9.1

Três problemas encontrados a usar a app, a partir de duas fotos do Jorge: a
app é de português europeu, mas aparecia conteúdo brasileiro; um exemplo do
verbo *beber* aparecia na entrada do nome *bebé*; e o jogo mostrava a própria
palavra na definição certa.

### Added

- **Unir na grafia PT (decisão do Jorge).** Grafias brasileiras com
  circunflexo — `bebê`, `gênero`, `fenômeno` — deixam de ser entradas à parte
  e unem-se na gémea portuguesa com agudo (`bebé`, `género`, `fenómeno`). A
  regra é segura por construção: só une quando a gémea aguda é palavra
  atestada pelo Hunspell pt-PT **e** a circunflexa não é. Assim `avó`/`avô` e
  `português` ficam intactos — nunca se inventa um circunflexo, só se
  desfaz. A grafia brasileira fica registada como forma pesquisável, e cada
  fusão vai para o relatório (`grafia_unida`) para inspeção. Novo módulo
  `palavrame.portugalizar`.

- **Adaptar a grafia no texto.** Nas definições e nos exemplos, palavra a
  palavra, `gênero` vira `género` e `nenê` vira `nené` — mas só quando a gémea
  aguda é portuguesa e a circunflexa não, pelo mesmo crivo. `português` e
  `três` não se tocam. Vocabulário que não é grafia (`shopping`) não muda.

### Changed

- **Preferir exemplos PT.** Num mesmo sentido, um exemplo marcado `pt-BR` só
  entra quando não há nenhuma alternativa portuguesa ou de variante
  desconhecida. Antes eram só despriorizados; agora saem quando há por quê.

### Fixed

- **O jogo entregava a resposta.** A definição certa nomeava muitas vezes a
  própria palavra (*"...da espécie Lasiommata megera"*), e bastava escolher a
  opção onde ela aparecia. O lema — e as flexões da mesma raiz — passam a ser
  mascarados com "…" em todas as opções. O lema já está no topo do ecrã.
  (app v1.9.1)

- **Exemplo do verbo na entrada do nome.** *"O menino bebe leite"* aparecia em
  `bebé` porque os exemplos se ligavam ao lema pela forma **sem acentos**, e
  `bebe` (de *beber*) e `bebé` normalizam para a mesma coisa. Passam a ligar-se
  pela forma **exata, com acentos**; a frequência do Leipzig continua a ligar
  pela normalizada, que é o correto para ela. Frases escritas à brasileira
  (`bebê`) ainda chegam à entrada portuguesa, pela forma registada na fusão.

## [0.26.1] - 2026-08-07 — app v1.9.0

Quatro melhorias à app, de uma análise pedida pelo Jorge.

### Added

- **Partilhar uma palavra.** Botão de partilha na entrada: manda o lema, a
  classe e as primeiras aceções como texto simples para qualquer app —
  mensagens, notas, email. Sem rede, sem servidor: é a peça que faltava para
  uma palavra bonita chegar a outra pessoa. É também a versão sem
  infraestrutura da ideia dos "amigos" que ficou parada.

- **Anular ao esquecer.** Apagar uma palavra da coleção deixa de pedir
  confirmação e passa a mostrar um Snackbar com **"Anular"** durante uns
  segundos. Esquecer apaga o livro e a frase anotados, que não se
  reconstroem; o padrão do Android para dados reversíveis é este, e evita
  perder tudo por um toque acidental. Um toque em vez de dois.

### Changed

- **O botão "Registar" fica sempre alcançável.** Numa entrada com muitas
  aceções, ele desaparecia ao rolar — mau, para o gesto central da app. Passa
  a uma barra fixa no fundo. O cabeçalho fica com o botão de partilha no lugar
  que era do de registar.

### Removed

- `ui/Diagnostico.kt` (já era um ficheiro vazio) e as pastas mortas
  `pt/stonehub237/`. *(A eliminação tem de ser feita à mão — o cliente de
  sincronização bloqueia apagar ficheiros pela linha de comandos.)*

## [0.26.0] - 2026-08-07 — app v1.8.5

Dois problemas apanhados pelo Jorge a usar a app, um em cada lado.

### Fixed — o dicionário

- **Exemplos do Wikcionário que não eram frases.** O `dardejar` mostrava, como
  primeiro exemplo, *"26 poetas hoje"* — um verso cortado a meio. O módulo do
  Wikcionário aceitava como exemplo tudo o que um editor lá tivesse posto:
  fragmentos de verso, fórmulas de derivação (*"reciclar + -abilidade = ..."*),
  listas de números, títulos de livros, palavras soltas.

  Novo filtro partilhado `text.frase_utilizavel`, aplicado ao Wikcionário:
  exige comprimento de leitura, pelo menos quatro palavras, texto e não
  símbolos, e recusa fórmulas e cabeçalhos em maiúsculas. **É tolerante com a
  pontuação** de propósito — muitas frases boas do Wikcionário não acabam em
  ponto, e exigi-lo deitava fora exemplos úteis. Dos 22 926 exemplos do
  Wikcionário, ~74% passam; os 26% rejeitados são o lixo acima.

  O Tatoeba e o Leipzig já filtravam por comprimento e não mudam.

### Fixed — a app

- **As aspas da notificação liam-se como `<<palavra>>`.** *"Ainda te lembras
  de «lugubremente»?"* usava as aspas angulares portuguesas, corretas em texto
  corrido mas ambíguas numa notificação curta e a negrito. Passam a aspas
  curvas — *"Ainda te lembras de “lugubremente”?"* — inequívocas em
  qualquer tipo de letra.

### Verificação

196 testes, com sete novos para o filtro de exemplos. Os dois exigem
reconstruir a base para o exemplo mau desaparecer (`palavrame f1`).

## [0.25.5] - 2026-08-07 — app v1.8.4

### Changed

- **O jogo mostra de onde vêm os pontos.** Uma resposta certa ao quarto dia
  seguido dava "+18" sem explicação, e parecia que acertar valia 18 — quando
  são 10 do acerto mais 8 do bónus de sequência (2 por dia). Agora o número
  grande é só a base (+10 ou −5) e o bónus tem uma linha própria: *"4 dias
  seguidos · +8"*. Fica claro de onde vem cada ponto, e o bónus ganha o
  destaque que merece — é ele que puxa a pessoa a voltar amanhã.

  Por dentro: o `Avanco` passa a expor o bónus, e o cálculo da sequência e do
  seu bónus vive num sítio só (`sequenciaEm`), usado pela pontuação e pelo
  ecrã — sem duas cópias a poder divergir. Dois testes novos.

## [0.25.4] - 2026-08-07 — app v1.8.3

### Added

- **O autor preenche-se sozinho.** Ao registar uma palavra de um livro que já
  está na coleção, o campo do autor vem preenchido com o que ficou associado a
  esse livro. Quem regista dez palavras de *Os Maias* a ler já não escreve
  "Eça de Queirós" dez vezes.

  Só preenche quando o campo está vazio — se corrigires o autor à mão, escolher
  o título não te apaga a correção. E usa o autor **mais recente** de cada
  livro, portanto uma correção propaga-se para os registos seguintes.

### Decidido não fazer

- **Campo de ISBN.** Numa app sem rede, um ISBN não pode buscar capa nem
  metadados — seria um número de treze dígitos escrito à mão para não servir
  de nada, contra o princípio de captura rápida que rege o diálogo de registo.

## [0.25.3] - 2026-08-07

### Changed

- **Licença do código: MIT → Apache 2.0.** Permissiva na mesma, mas com
  concessão explícita de patentes e obrigação de assinalar ficheiros
  alterados. A escolha assenta numa observação: o que este projeto tem de
  valioso é o pipeline, e mesmo com o código permissivo quem construísse um
  produto fechado continuaria obrigado a publicar a base, porque o copyleft do
  CC BY-SA viaja com ela. Ficar permissivo maximiza a hipótese de outro
  projeto português reaproveitar o pipeline — e recursos abertos para
  português são escassos.
- **`NOTICE` novo**, como a Apache 2.0 prevê. Diz o que a `LICENSE` não pode
  dizer: **o código é Apache 2.0, os dados não são**. Lista as oito fontes com
  as respetivas licenças, incluindo a exigência de atribuição por frase do
  Tatoeba.

### Preparação do repositório público

- `CONTRIBUTING.md`, com a curadoria de definições em primeiro lugar — é a
  contribuição mais valiosa e a única que não exige saber programar.
- `.github/FUNDING.yml`. **Confirmar o nome de utilizador antes do push.**
- `docs/` e `plano-palavra-me.md` ficam fora do repositório, por decisão do
  Jorge. O `docs/emails.md` é correspondência privada e continha o registo de
  quem confirmou a licença do PAPEL. A tabela de atribuições passou para o
  README e para o `NOTICE`, que era o que o `docs/fontes.md` dava ao público.

## [0.25.2] - 2026-08-06 — app v1.8.2

### Fixed

**A palavra da notificação não era a palavra do jogo.** Encontrado pelo Jorge,
e são três causas a somar — a app parecia avariada logo no primeiro gesto que
lhe pedimos.

1. **O lembrete não verificava se a palavra era jogável.** Pegava na mais
   atrasada e anunciava-a. O jogo descarta as que não têm definição com corpo
   suficiente — e há palavras registadas nessas condições: o `lugubremente`
   não chega aos 25 caracteres em aceção nenhuma. Esta era a causa
   sistemática. O `LembreteWorker` passa a abrir o dicionário e a escolher
   como o jogo escolhe.
2. **O jogo salta palavras sem distrações à altura.** O lembrete não sabia
   disso.
3. **A app reescolhia ao abrir.** Bastava registar uma palavra nova entre o
   aviso e o toque para o jogo perguntar outra coisa — as acabadas de
   registar têm `proxima_revisao` a nulo e são as primeiras da fila.

A escolha passa a viver num sítio só (`jogo/Escolha.kt`) e **a palavra viaja
no *intent***, para não ser reescolhida quando a app abre. Se entretanto
deixar de estar vencida, segue-se a ordem normal em vez de insistir.

Fica um resto conhecido: se a geração da pergunta falhar precisamente para a
palavra anunciada, o jogo passa à seguinte e volta a haver discrepância. É
raro — a escolha das distrações é determinística — e a alternativa seria o
lembrete correr a geração inteira só para decidir o que escrever.

## [0.25.1] - 2026-08-06 — app v1.8.1

### Fixed

- **"Fonte não declarada" aparecia no ecrã "Fontes e licenças".** O builder
  cria essa linha como rede de segurança, para servir de destino a conteúdo
  que chegue sem fonte registada — é o que evita uma violação de chave
  estrangeira a meio de uma build de horas. Mas era criada
  **incondicionalmente**, e ficava na tabela mesmo sem nada apontar para ela.
  O leitor via uma fonte com licença "DESCONHECIDA" que não contribuiu com
  uma única palavra.

  Passa a ser apagada no fim da escrita quando não foi usada. Se **for** usada
  fica, e o validador continua a reprovar a base — que é o comportamento
  certo, porque nesse caso há mesmo conteúdo sem proveniência.

  A app também a esconde, para as bases já construídas não obrigarem a
  reconstruir só por isto. Filtra pela licença e não por "não tem aceções": o
  Hunspell e o PAPEL também não têm nenhuma — dão formas e relações — e as
  suas licenças exigem atribuição.

## [0.25.0] - 2026-08-06 — app v1.8.0

Duas fontes novas, e uma mudança de ângulo: deixámos de procurar só definições.

### Cada fonte no que é boa

Medido contra a base de 181 751 lemas, e depois inspecionado à mão:

| | PAPEL (avaliado à mão, 99-100%) | Onto.PT (synsets automáticos) |
|---|---|---|
| `urso-formigueiro` | formigueiro, **papa-formigas** ✅ | comichão, dormência ❌ |
| `ensonado` | ensonolento, **sonolento** ✅ | dorminhoco, **imóvel** ❌ |
| `esfuziante` | **deslumbrante** ✅ | flamífero, **inefável** ❌ |

O Onto.PT fundiu o `urso-formigueiro` com o *formigueiro* de "sentir
formigueiro nas pernas". Cobre quase o dobro dos lemas e erra à vista.

Daí a divisão: **Onto.PT dá as definições** (125 507 aceções; o PAPEL não tem
nenhuma) e **o PAPEL dá as relações** (266 692, com avaliação manual
publicada). As relações do Onto.PT ficam atrás de uma constante,
`RELACOES_DO_ONTOPT`, reversível numa linha.

Perde-se sinónimo em cerca de 43 mil lemas. Mais vale isso do que dizer a
alguém que `urso-formigueiro` quer dizer *comichão*.

### Added

- **PAPEL** (Porto Editora / Linguateca) — 83 mil relações de sinonímia e 49
  mil de hiperonímia, extraídas **das definições do Dicionário da Língua
  Portuguesa da Porto Editora**. Avaliação manual publicada: 99-100% de
  precisão nas duas relações que a app mostra.
- **Onto.PT** (Universidade de Coimbra) — **CC BY 3.0**, a licença mais
  permissiva de toda a base. 156 mil formas em 117 mil synsets, 173 mil
  relações, e definições atribuídas a synsets. Construído a partir do PAPEL,
  do Dicionário Aberto, do Wikcionário, do TeP, do OpenWordNet-PT e do
  OpenThesaurus.PT.

  Ambas as fontes foram confirmadas pelo Jorge a 2026-08-06 como utilizáveis.

- **A entrada sem definição passa a mostrar sinónimos.** Era esta a mudança de
  ângulo: andávamos à procura de definições porque é isso que falta, mas para
  quem encontra `ensonado` a meio de um romance, *"o mesmo que sonolento"*
  resolve o problema igualmente bem — e é frequentemente tudo o que as fontes
  abertas têm sobre a palavra. Em vez de *"Sem definição em nenhuma fonte"*,
  aparecem os sinónimos, tocáveis como os outros.

### Notas

- As duas entram em `NON_LEMMA_SOURCES`: o seu vocabulário inclui expressões
  compostas e itens lematizados por máquina (`abrir_o_apetite`,
  `reino_monera`), e deixá-las abrir lemas encheria a base de entradas que
  nenhum dicionário português reconhece.
- O Onto.PT é fonte de preenchimento, à frente do wordnet: as suas glosas vêm
  de dicionários portugueses e não de tradução automática do inglês.
- **O primeiro leitor de N3 do Onto.PT estava errado de ponta a ponta.**
  Escrevi-o a partir da documentação, que anuncia o esquema WordNet RDF/OWL —
  e o ficheiro é Turtle, sem nível `wordsense`, com o synset a ter as formas
  diretamente. Reescrito com o ficheiro aberto ao lado. É a terceira vez que
  isto acontece (o `INSERT  IGNORE INTO` do Dicionário Aberto, o `.dic` do
  Natura que não é uma lista de lemas) e a lição é sempre a mesma.
- **Relações que eram flexões da própria palavra.** O Onto.PT dava
  `pistola-metralhadora` como sinónimo de `pistolas-metralhadoras`. Novo
  `_trim_relations` no fim da fusão — corre no fim, e não quando a relação
  entra, porque as flexões chegam do Hunspell, que é aplicado depois.
- **Grafia brasileira nas formas**, não só nas glosas: `abdômen`,
  `acadêmico`, `abstêmio`. São 895, e apareceriam como sinónimos numa app
  portuguesa. O filtro que já existia passou a correr também sobre as
  palavras.
- **Produto cartesiano nas relações entre synsets.** A primeira versão
  produzia 700 mil hiperonímias a partir de 173 mil reais, ligando todos os
  membros de um synset a todos os do outro. Passa a ligar só à forma
  representativa do destino.
- O pacote do PAPEL traz `relacoes_final.txt` **e** um ficheiro por grupo;
  ler ambos duplicava cada triplo.
- Licença do PAPEL confirmada por email (Jorge, 2026-08-06). É a **única
  fonte da base sem licença escrita** — o email é o que sustenta a decisão e
  fica registado em `docs/fontes.md`.

## [0.24.3] - 2026-08-06 — app v1.7.1

### Fixed

Duas coisas, e ambas a mesma leitura errada minha: separei "botão de rever" de
"treino livre" quando para o Jorge são a mesma coisa.

- **O botão "Rever" aparecia sem o Modo Desenvolvedor.** Passa a ser exclusivo
  dele. Para quem lê, o jogo vem pelo lembrete: chega, responde-se, acabou.
  Perder um lembrete não perde nada — a palavra continua vencida e volta no
  seguinte.
- **Com o Modo Desenvolvedor não havia "Palavra seguinte".** O encadeamento
  estava preso ao *treino livre* — que só se ativa quando não há nada vencido —
  em vez de ao Modo Desenvolvedor. Quem tinha palavras vencidas, que é o caso
  normal, respondia a uma e ficava sem saída. Verificar perguntas uma a uma,
  fechando e reabrindo a app entre cada, é trabalho a mais para quem está a
  caçar defeitos.
- **Ligar o Modo Desenvolvedor não fazia efeito no jogo até fechar a app.** O
  `ViewModel` era reaproveitado pela chave; a chave passa a levar o modo
  dentro.

## [0.24.2] - 2026-08-06 — app v1.7.0

Primeira ronda de correções do Jorge depois de usar a app a sério num
Galaxy S22 Ultra e de jogar o jogo.

### Fixed

- **A barra de navegação ficava clara com a app em escuro.** Só se via no
  telemóvel, nunca no emulador — que costuma ter o sistema e a app no mesmo
  tema. Quando divergem, é a app que tem de dizer ao sistema como desenhar
  as barras. Acrescentado também `enableEdgeToEdge()`, que a partir do
  Android 15 é o que faz os `Scaffold` receberem os *insets* certos.
- **O contador de palavras cortava contra a margem** do ecrã. Removido: o
  número já aparece na linha de estatísticas e no topo da coleção.

### Changed

- **Uma pergunta por sessão.** Era assim que o jogo tinha sido pensado e não
  foi assim que ficou construído. O "Palavra seguinte" transformava um gesto
  de dez segundos numa sessão de estudo, e a app deixava de caber no
  intervalo em que se pousa o livro. Quem quiser mais responde ao lembrete
  seguinte.
- **Vários lembretes por dia, numa janela de horas.** Até seis, distribuídos
  uniformemente com os extremos incluídos: três entre as 8h e as 22h dão 8h,
  15h e 22h. As horas calculadas aparecem escritas nas Definições, para a
  regra ser visível em vez de mágica. Um trabalho periódico por hora, em vez
  de um que se reagenda a si próprio — se o sistema matar um, os outros
  continuam.
- **A proveniência das definições sai do ecrã.** Saber que uma aceção veio do
  Dicionário Aberto é ferramenta de quem constrói a base, não informação de
  quem lê um livro.

  **A fonte das frases fica.** O Tatoeba distribui em CC BY com atribuição
  *por frase* (ver `docs/fontes.md`) — é obrigação, não estilo. O que sai é a
  referência interna, do género `por-pt_web_2015_1M:282349`.

- **Estatísticas no ecrã inicial**: palavras, pontos, certas, erradas e
  sequência de dias, numa linha em letra miúda por cima das palavras
  recentes. Só aparece depois de haver jogo — antes disso seriam quatro zeros
  a insinuar que se está atrasado em alguma coisa.

### Added

- **Modo desenvolvedor**, no fim das Definições. Mostra a proveniência de
  cada aceção e as referências das frases, e desbloqueia o **treino livre** —
  jogar palavras que ainda não estão vencidas, para experimentar perguntas
  sem esperar dias. Sem ele, "não há nada a rever" é uma resposta legítima e
  o jogo diz isso.

### Verificação

Sete testes novos para a distribuição das horas, incluindo os casos que
partem: mais lembretes do que horas na janela, janela invertida, e janela de
uma hora só.

## [0.24.1] - 2026-08-06 — app v1.6.0

O modo jogo, completo. Passos 3 e 4 do `docs/jogo.md`; o desenho estava
aprovado desde 5 de agosto e não mudou ao ser construído — o que é bom sinal
para o desenho e para o hábito de o escrever antes.

### Added

- **Ecrã do jogo.** Uma palavra, três definições, e depois de responder a
  entrada inteira mais **o livro e a frase onde a encontraste**. Não se lembra
  a definição; lembra-se o momento.

  Botão no ecrã principal, que **só aparece quando há com que jogar** — um
  botão que leva sempre a um ecrã de desculpas é pior do que não existir.

- **Repetição espaçada e pontos** (`jogo/Sessao.kt`, sem Android nenhum, como
  o gerador de perguntas). Caixas de Leitner 0–5 com intervalos a duplicar de
  1 até 32 dias; +10 por acerto, −5 por erro com piso em zero, e +2 por dia
  consecutivo até +10. O bónus é atribuído **uma vez por dia**, na primeira
  resposta: o que se quer premiar é voltar amanhã, não jogar mais hoje.

- **Treino livre.** Quando não há nada vencido e se quer jogar à mesma, os
  pontos contam mas o calendário não mexe. Sem isto, bastava jogar muito num
  dia para nunca mais rever nada — o contrário do que a repetição espaçada faz.

- **Lembrete diário**, desligado por omissão e com a hora escolhida nas
  Definições (21:00 por omissão). `WorkManager` periódico, não alarme exato:
  a hora não precisa de ser ao segundo e um alarme exato exigiria uma
  permissão especial que esta app não tem como justificar.

  A permissão de notificações é pedida **no momento em que se liga o modo**, e
  não ao arrancar. Quem nunca ligar o jogo nunca vê o pedido. Se a recusar, o
  interruptor volta atrás — um interruptor ligado que não notifica seria uma
  mentira na interface.

  **Não se notifica se não houver nada vencido.** Uma app que avisa todos os
  dias mesmo sem ter nada a dizer ensina a ignorar o aviso.

- `Dicionario.entradaPorLema` — o jogo parte da coleção, onde o lema está
  guardado como texto, e precisa da palavra exata que foi registada, não dos
  candidatos que o `procurar` devolveria.

### Notas

- Dependência nova: `androidx.work:work-runtime:2.11.2`. É o artefacto
  principal e não o `-ktx`: este último está vazio desde que o
  `CoroutineWorker` e o resto das APIs de corrotinas passaram para o
  principal, e declará-lo só acrescentaria um POM sem código.
- Continua a **não haver permissão de rede**. O lembrete decide-se todo dentro
  do telemóvel, a partir da `utilizador.db`.
- Nenhuma migração da base do utilizador: a v3 já previa `mastery`,
  `proxima_revisao` e a tabela `progresso`.
- Sem sons nem animações, de propósito. O valor desta app é a calma.

## [0.24.0] - 2026-08-05 — app v1.5.1

Tudo o que está aqui foi encontrado da mesma maneira: **a jogar**. O Jorge
registou 24 palavras a ler *Em Parte Incerta*, gerámos as perguntas com o
dicionário real, e jogámos antes de existir ecrã nenhum. Uma pergunta de
escolha múltipla põe três definições lado a lado, e o que numa entrada
isolada passa despercebido salta à vista quando está ao lado de outras duas.

### Fixed — o jogo

- **O jogo perguntava o sentido errado.** `definicaoParaJogo` escolhia a
  primeira aceção com 25 caracteres ou mais, e isso escolhia mal sempre que
  os sentidos correntes eram curtos. Para `deferente` — aceções *"que
  defere"*, *"gentil, cortês"*, *"Que condescende."* — saltava para a quarta,
  *"Diz-se de cada um dos vasos excretores dos testículos"*, e perguntava
  anatomia a quem tinha encontrado a palavra num romance a significar
  cortesia.

  Passa a **juntar sempre a partir da primeira**: as primeiras aceções são as
  principais. E junta com ponto e vírgula, não com espaço — *"que preme ou
  comprime urgente"* e *"mancha desdoiro infâmia labéu"* liam-se como
  disparate.

### Fixed — o dicionário

- **Parênteses partidos ao meio: 5 105 aceções → 53.** As etimologias e
  remissões de 1913 vêm entre parênteses e atravessam linhas; o parser
  cortava-as ao meio e a cauda virava aceção. O `bruxulear` tinha como
  segundo significado `cast. grujulear)`, com o parêntese órfão à vista. Só
  se corta onde os parênteses estão fechados.
- **Remissões e abonos: 8 821 aceções → 200.** *"Irritação, agastamento. Cf.
  Filinto, XIII, 86."* — a referência à obra fazia parte do texto da
  definição. Tira-se `Cf.`, `Cp.` e `(Colhido em X)`. Uma aceção que era
  apenas uma citação desaparece.
- **Trema: 54 → 0.** `reünir`, `Freqüente`, `Retribuïção`. Abolido em
  Portugal em 1945.
- **Maiúscula inicial em todas as definições.** O Wikcionário escreve em
  minúscula e o Dicionário Aberto em maiúscula; 158 mil aceções começavam em
  minúscula e a mistura, sobretudo nas três opções do jogo, parecia descuido.

### Conhecido e não corrigido

- Cerca de **vinte** aceções em 209 mil ficam com um resto de anotação
  (`Ind`, `Lat`), quando a anotação inteira é um parêntese numa linha só.
  Corrigi-lo exigiria decidir que uma aceção completa é anotação, o que dá
  mais falsos positivos do que os vinte que resolve. Registado em teste.
- **Ortografia pré-AO90 do Dicionário Aberto** (`colecção`, `acto`) mantém-se.
  Converter em condições exige verificar cada palavra contra um léxico AO90 —
  em PT-PT há consoantes que se mantêm (`facto`, `pacto`) — e é trabalho para
  sua própria versão.

### Verificação

185 testes. Reparse completo do Dicionário Aberto: 128 517 entradas,
209 588 aceções, com as contagens acima medidas sobre os dados reais.

## [0.23.0] - 2026-08-05

O PULO trazia definições e nós estávamos a deitá-las fora.

### Added

- **Glosas do wordnet como aceções.** O dump do PULO tem uma tabela
  `wei_por-30_synset` com 117 717 glosas em português; o módulo só lia
  sinónimos e relações. Passa a ler as glosas: **13 125 palavras** ganham
  definição.

  A qualidade obriga a cuidados, e é por isso que isto não é uma linha de
  código. As glosas são tradução automática das glosas inglesas da WordNet de
  Princeton. Umas são boas — *"uma sala onde um prisioneiro é mantido"*.
  Outras são literais ao ponto de estarem erradas: para `espoliar` a glosa diz
  *"tosquiar a lã de"*, que é o inglês *fleece* vertido à letra e não o que a
  palavra significa em português. Daí duas travas:

  - **Filtro de ortografia brasileira.** 4,1% das glosas escrevem *oxigênio*,
    *sinônimos*, *idéias*, *você*. Uma app de leitura de literatura
    portuguesa não pode dizer isso. `text.parece_do_brasil` deteta ô/ê antes
    de nasal seguida de vogal, o `-éia` pré-reforma e o `você`; rejeita 2,6%
    das glosas que teriam entrado.
  - **Fonte de preenchimento** (`FILL_ONLY_SOURCES`). Uma glosa só entra se a
    palavra não tiver definição nenhuma. Encostada a uma entrada do Dicionário
    Aberto, estragava uma entrada boa; sozinha numa entrada vazia, é melhor do
    que *"sem definição em nenhuma fonte"*.

  As glosas passam por `limpar_glosa`, que tira os exemplos entre aspas do
  formato de Princeton e as põe com maiúscula inicial e ponto final, para não
  se distinguirem das outras aceções pela pontuação.

- Verificação nova: **quantas palavras dependem só de uma glosa traduzida**.
  É a fila de espera natural da curadoria manual.

### Fixed

- **A curadoria manual aparecia depois da tradução automática.** Uma definição
  escrita à mão surgia por baixo de uma glosa do wordnet. Invertido: a
  curadoria vem antes, e como o wordnet é fonte de preenchimento, escrever a
  definição no `curadoria.csv` faz a glosa **desaparecer** da entrada.
- **O `f1` dividia as fases pelo critério errado.** Separava por
  `NON_LEMMA_SOURCES`, o que atirava o wordnet para a terceira volta, depois
  da curadoria, invertendo a prioridade que o `config` declara. Passa a
  separar por fontes de exemplos — que são as que precisam do índice de formas
  cheio — ficando igual ao que o `merge_entries` já fazia na F0.
- `fechar_lemas` respeita `NON_LEMMA_SOURCES` mesmo para fontes que estão em
  `SENSE_SOURCE_PRIORITY`. Sem isto, o wordnet passaria a criar lemas e a base
  encher-se-ia de palavras alinhadas com a WordNet inglesa que nenhum
  dicionário português reconhece.

### Verificação

172 testes. F0 sobre o cache real continua aprovada, 4/4 sondas.

## [0.22.1] - 2026-08-05

### Changed

- A biblioteca de curadoria passa a apresentar-se como **"Palavra-me"** e não
  "Curadoria Palavra-me" — decisão do Jorge. É uma biblioteca do projeto, a
  par do Dicionário Aberto e do Wikcionário, e o ecrã fica mais limpo. A
  proveniência não se perde: o texto de atribuição continua a dizer que são
  definições escritas à mão onde nenhuma fonte aberta define a palavra.

  Cosmético — não obriga a reconstruir a base só por isto; entra na próxima.

## [0.22.0] - 2026-08-05

Começou por uma pergunta do Jorge — *porque é que o `ensonado` não tem
definição?* — e acabou no defeito mais caro que o pipeline teve.

A resposta à pergunta é honesta e curta: nenhuma fonte aberta define
`ensonado`. Não está no Dicionário Aberto (é de 1913, a palavra é posterior)
nem nas 624 mil entradas do Wikcionário. Só o vocabulário do Natura o conhece.

A resposta interessante apareceu ao verificar isso.

### Fixed

- **O `.dic` do Natura não é uma lista de lemas — é uma lista de formas.** O
  campo morfológico de cada linha diz o que a forma é, e nós líamo-lo e
  deitávamo-lo fora:

  ```
  ensonado    [CAT=adj,N=s,G=m]                      -> lema, adjetivo
  tinham      [$ter$CAT=v,T=inf,TR=_$P=3,N=p,T=pi]   -> flexão de "ter"
  ```

  Consequência, medida na base de 186 mil lemas: **4 448 lemas fantasma** —
  `tinham`, `ativeras`, `púnheis`, `corróis`, `pusesse`, `couberam` — cada um
  com entrada própria ao lado do verbo a que pertence, todos sem definição
  nenhuma, todos devolvidos pela pesquisa como candidatos. Passam a ser o que
  sempre foram: formas do lema verdadeiro. Os 324 casos em que a palavra
  também é lema por direito próprio (tem definição de outra fonte) ficam
  intactos.

- **A classe gramatical estava na mesma etiqueta.** `CAT=` resolve **5 109
  lemas** que diziam "desconhecido" — o `ensonado` entre eles, que agora diz
  adjetivo. Acrescentada a classe `nome proprio` para os 2 946 casos que o
  Natura marca `CAT=np` (Serralves, Aachen, HTTP): ficam na base, por decisão
  do Jorge, mas deixam de se fazer passar por palavras de dicionário.

### Added

- **Fonte de curadoria manual** (`pipeline/seeds/curadoria.csv`). As
  definições que nenhuma fonte aberta tem, escritas à mão — o ponto 3 da
  secção 4.4 do plano. Regras, postas pelo Jorge ao aprová-la:
  - **última na prioridade das aceções**: só preenche lacunas, nunca passa à
    frente de uma fonte publicada;
  - **não inventa palavras**: como o Hunspell, só abre lema se mais ninguém
    reclamou aquela grafia;
  - **fica marcada** na base e no ecrã como "Curadoria Palavra-me", com
    licença CC BY-SA 4.0 e atribuição próprias;
  - **não é conteúdo de LLM** — se um dia se gerarem definições, isso é outra
    fonte, com a marca `generated`.

  O validador avisa quando uma palavra curada ganhou entretanto definição
  aberta, para que a linha possa sair do ficheiro. Aviso, nunca erro.

  Começa com cinco entradas: `ensonado`, `esfuziante`, `jusnaturalismo`,
  `contraplacado`, `obsessionante`.

### Changed

- **O relatório de conflitos guarda uma amostra e conta o resto.** Guardava
  tudo, e o `relatorio-1.json` da F1 chegava a 3 MB só de discordâncias de
  classe gramatical — ilegível, e a crescer agora que o Hunspell também traz
  classes. Teto de 500 por família; as contagens continuam exatas.
- Fixture do Hunspell atualizada para o formato verdadeiro do Natura, com
  etiquetas morfológicas. Sem elas, os testes não exercitavam o caminho que
  mais lemas produz.

### Verificação

161 testes. F0 sobre o cache real: 120 lemas, **zero sem aceção** (antes 9 817
em 186 190 na F1), zero lemas fantasma, 4/4 sondas de pesquisa por flexão,
`ensonado` = adjetivo com definição curada e `frequency_rank` preenchido.

Exige reconstruir a base (`palavrame f1`) — como as correções da 0.21.0, que
ainda não foram aplicadas.

## [0.21.0] - 2026-08-05 — app v1.5.0

Da coleção real do Jorge — quatro palavras que destaparam dois defeitos que
não têm nada a ver com o jogo.

### Fixed

- **As frequências do Leipzig nunca chegavam à base.** Os 186 mil lemas
  tinham `frequency_rank` a NULL, o que torna inútil a ordenação dos
  candidatos por frequência que o plano pede (secção 9) — procurar
  *"cantada"* mostrava os candidatos por ordem alfabética, não pela mais
  provável. Regressão minha, introduzida na fusão em streaming (0.5.0): as
  fontes de exemplos passaram a ter um caminho próprio, e esse caminho só
  aplicava exemplos. Corrigido com teste de regressão.
- **A marcação de itálico de 1913 chegava ao ecrã.** O Dicionário Aberto
  escreve `De _autor_.` e os sublinhados apareciam tal e qual em **48 mil
  aceções — 13% do total**. A limpeza passa a tirá-los.

Ambos exigem reconstruir a base (`palavrame f1`) para se verem na app.

### Changed

- **Distrações completadas com o dicionário quando a coleção é pequena.**
  Com quatro palavras registadas o gerador funcionava, mas as três
  definições eram sempre as mesmas: ao terceiro dia acertava-se por
  eliminação, e o jogo mediria memória de posição em vez de vocabulário.
  Abaixo de 15 palavras mistura-se — uma da coleção, uma do dicionário —
  e a mistura desaparece sozinha à medida que a coleção cresce.

  As definições de reserva excluem gentílicos (*"relativo ou pertencente a
  Melo"*), que são milhares e todos iguais entre si.

### Verificado

Gerador corrido sobre a coleção real (4 palavras): **4/4 utilizáveis, 0
perguntas impossíveis**, e três dias seguidos da mesma palavra dão
distrações diferentes de cada vez.

## [0.20.0] - 2026-08-05 — app v1.4.0

Modo jogo: as duas peças de baixo. Sem interface ainda, de propósito.

### Added

- **`jogo/Perguntas.kt` — o gerador**, escrito sem uma linha de Android para
  poder ser verificado sem instalar nada. É aqui que estava o risco todo.
  Junta as aceções curtas de 1913 numa definição com corpo (*"Magro. Pálido.
  Amortecido."*), rejeita distrações demasiado compridas, demasiado curtas
  ou que digam o mesmo que a resposta certa, e prefere a mesma classe
  gramatical. Se não houver duas distrações à altura, **não faz a pergunta**.
- `PerguntasTest.kt` — dez testes sobre definições reais da base.
- Migração **v2 → v3**: `proxima_revisao` em cada palavra e a tabela
  `progresso`. Nada é apagado; as palavras já registadas ficam com
  `proxima_revisao` a nulo, que o jogo lê como "vencida desde sempre" — ou
  seja, entram desde o primeiro dia.

### Verificado

Perguntas geradas com o dicionário real, sobre uma coleção de 18 palavras
literárias: **18/18 utilizáveis, 0 perguntas impossíveis, e em nenhuma o
comprimento entrega a resposta**. Exemplo:

```
macilento · adjetivo
  -> Magro. Pálido. Amortecido.
     Indivíduo pouco atilado; ingénuo; pacóvio.
     diz-se do indivíduo que se veste com demasiada correção
```

### Changed

- Pontuação: **−5 por erro**, com piso em zero (decisão do Jorge). O
  raciocínio dos dois lados está em `docs/jogo.md`.

## [0.19.0] - 2026-08-05 — app v1.3.0

### Changed

- **Definições mais limpas.** O estado do dicionário e a lista de fontes
  saíram da página principal para um ecrã próprio, "Dicionário e licenças",
  acessível a partir de Sobre. São informação de consulta — ninguém vai lá
  todos os dias — e a ocupar espaço faziam as Definições parecerem uma
  ficha técnica. As escolhas que se fazem (tema, cópias) ficam à vista.

### Added

- `docs/jogo.md` — o desenho do modo jogo, escrito antes de programar.
  Decidido: pergunta **palavra → 3 definições**, distrações tiradas de
  **outras palavras da própria coleção**, **repetição espaçada por caixas**
  mais pontos, e notificação que **abre a app** em vez de responder na
  própria notificação. Desligado por omissão.

  O documento identifica o risco principal, que não é técnico: as
  definições de 1913 são muitas vezes uma palavra só e as do Wikcionário
  são frases longas — num teste de três opções, **o comprimento entregaria
  a resposta sem se ler nada**. As mitigações estão escritas, e a geração
  da pergunta vai ser construída e verificada antes de haver interface.

## [0.18.1] - 2026-08-05

Preparação para o GitHub.

### Added

- `.github/workflows/testes.yml` — corre os testes do pipeline a cada
  alteração, em Python 3.9 e 3.12. Só o pipeline: a app precisaria do
  dicionário de 200 MB, que não é versionado. Os testes do pipeline correm
  sobre fixtures sintéticas e são inteiramente offline, o que os torna
  perfeitos para integração contínua.
- `scripts/publicar.py` — publica uma versão no GitHub com um comando:
  etiqueta, notas tiradas da secção certa do CHANGELOG, e o APK anexado.
  Antes disso confirma o que se esquece quando é manual — que há notas para
  esta versão, que o APK existe e **traz mesmo o dicionário lá dentro**, que
  não há alterações por commitar, e que a etiqueta ainda não existe. Tem
  ensaio por omissão; só publica com `--a-serio`.

  Corre localmente e não no GitHub Actions de propósito: compilar exige o
  dicionário de 60 MB (não versionado) e a chave de assinatura (que nunca
  deve estar num repositório). Automatiza-se o que se pode automatizar sem
  guardar segredos onde não devem estar.
- `.github/workflows/release.yml` — ao empurrar uma etiqueta `vX.Y.Z`, cria
  a release com as notas do CHANGELOG. Não anexa o APK, e não pode: um
  workflow corre nos servidores do GitHub e não vê o computador de quem
  compila. Fica como alternativa a quem prefira arrastar o ficheiro no
  browser em vez de usar o `publicar.py`.
- `docs/publicar.md` — o passo a passo de uma publicação, incluindo o aviso
  sobre o `versionCode` (que tem de subir sempre, mesmo num patch, ou o
  Android recusa instalar por cima).

### Fixed

- O `dicionario.versao` nos assets passou a ser ignorado pelo git. Sozinho,
  faria uma cópia recém-clonada julgar que traz um dicionário que não está
  lá — auditoria feita antes do primeiro commit, que é quando ainda é
  barato corrigir.

## [0.16.1] - 2026-08-05 — app v1.2.1

### Fixed

- Tirado o "(opcional)" dos campos Livro e Autor no diálogo de registo. No
  formulário **tudo é opcional menos a palavra**, e dizê-lo só em dois
  campos insinuava que os outros três eram obrigatórios — o contrário do
  que se pretende, que é registar uma palavra sem atrito nenhum.

## [0.16.0] - 2026-08-05 — app v1.2.0

### Added

- **Exportar e importar a coleção**, em Definições → As minhas palavras. O
  ficheiro é JSON legível de propósito: se um dia a app desaparecer, o
  trabalho de anos de quem a usou deve continuar a poder abrir-se num
  editor de texto. Leva tudo — livro, autor, página, frase, nota, data de
  registo e progresso de revisão.

  **Importar junta, nunca substitui.** As palavras já na coleção ficam como
  estão e só entram as que faltam; o resultado diz quantas de cada. Uma
  importação que apagasse o que estava seria a única forma de perder dados
  nesta app, e por isso não existe.

  A cópia automática do Android já protegia o `utilizador.db`, mas depende
  de a pessoa a ter ativa e de a conta ser a mesma. Um ficheiro que se
  guarda onde se quiser não depende de nada.

## [0.15.0] - 2026-08-05 — app v1.1.1

Assinatura para instalação no telemóvel, e a limpeza que ela obrigou.

### Added

- **Configuração de assinatura de lançamento.** A chave e as palavras-passe
  vivem em `keystore.properties`, que não é versionado; sem ele a build cai
  para a chave de depuração e avisa, para que quem clone o projeto o consiga
  compilar. A chave decide se uma instalação pode ser **atualizada** —
  trocar de chave obriga a desinstalar, e desinstalar leva a coleção de
  palavras. Por isso existe desde já.

### Fixed

- **As regras de cópia de segurança eram inválidas** e faziam o lint falhar
  a build de lançamento: quando se usa `<include>`, tudo o resto já fica de
  fora, e excluir explicitamente o dicionário era contraditório. As linhas
  a mais saíram. (A sugestão do lint — criar um *baseline* — seria esconder
  o erro; a regra estava mesmo errada.)
- `java.util.Properties` não resolvia no `build.gradle.kts`: no Kotlin DSL o
  nome `java` é a extensão do plugin Java e esconde o pacote. Mesmo erro que
  já tinha acontecido com o `ZipFile` — ambos agora importados no topo.
- `kotlinOptions { jvmTarget }`, depreciado desde o Kotlin 2.0, passou para
  `kotlin { compilerOptions }`, que é tipado em vez de string. Fecha os três
  avisos de deprecação que se acumulavam.

## [0.14.0] - 2026-08-04

### Fixed

- **"Instalar do APK" continuava disponível depois de instalar.** A opção
  aparecia sempre que houvesse um dicionário empacotado, em vez de só
  quando havia um **por instalar**. Agora recalcula-se depois de instalar e
  desaparece — não faz sentido convidar a repetir um trabalho de 200 MB.

### Added

- **Ecrã de Definições**, com três secções: aspeto, dicionário e fontes. O
  rodapé do ecrã principal ficou só com a versão da app; a data da base, as
  contagens e a lista de fontes com as licenças passaram para aqui, que é
  onde se consultam uma vez em vez de ocuparem espaço permanente.
- **Tema forçável.** Segue o telemóvel por omissão, mas quem lê à noite
  pode querer o escuro sempre. Guardado nas preferências.
- **Editar uma palavra registada** — livro, autor, página, frase e nota.
  A edição usa `copy` sobre o registo existente, preservando o id, a data
  de registo e o progresso de revisão: corrigir uma nota não é registar a
  palavra de novo.

## [0.13.0] - 2026-08-04

**O dicionário chega à app.** E as correções de 1913 confirmam-se no ecrã:
*macilento* aparece como adjetivo, com as três aceções.

### Fixed

- **O APK trazia o dicionário; a app é que o procurava pelo nome errado.**
  O AGP trata os assets terminados em `.gz` de forma especial: guarda-os
  descomprimidos e **tira-lhes a extensão**, pelo que o `dicionario.db.gz`
  ficava no APK como `dicionario.db`. A app pedia o nome original, recebia
  um "ficheiro não encontrado", e concluía que não havia dicionário nenhum.
  Passa a aceitar os dois nomes e a detetar o formato pelos bytes mágicos —
  a única coisa que não depende de convenções de terceiros.

  Pelo caminho excluíram-se, um a um: o ownCloud, a marca de versão, a
  compilação incremental e as versões das ferramentas. O que resolveu foi o
  diálogo de diagnóstico listar os assets reais: `dicionario.db,
  dicionario.versao, geoid_map, images, webkit`. O nome estava à vista.

- `assets.list()` deixou de ser usado para decidir se há dicionário; abre-se
  o ficheiro e vê-se. A listagem servia para diagnóstico e foi promovida a
  isso.
- A verificação do APK no Gradle aceita os dois nomes e, quando falha, diz
  que assets encontrou.

## [0.12.0] - 2026-08-04

Ferramentas de compilação atualizadas, e a razão pela qual não estavam.

### Changed

- **AGP 8.5.2 → 9.2.0, Kotlin 2.0.20 → 2.2.21, compileSdk/targetSdk 35 → 36,
  Compose BOM 2024.09 → 2026.06, Room 2.6.1 → 2.8.2.** As versões iniciais
  eram de meados de 2024 e o Android Studio instala o Gradle 9.3 — uma
  combinação que nunca foi testada, e candidata a explicar o asset do
  dicionário não entrar no APK. O `compileSdk 35` exige AGP 8.6+; estávamos
  abaixo disso.
- **Removido o `android.suppressUnsupportedCompileSdk`** que eu tinha
  acrescentado na versão anterior. Era um penso rápido sobre um aviso que
  estava a dizer a verdade — a crítica do Jorge foi acertada e a correção é
  atualizar, não calar.

### Added

- Tarefa de Gradle que **recusa compilar sem o dicionário nos assets**, com
  a instrução de como o gerar. Uma compilação que falha com uma mensagem
  clara vale mais do que uma app que instala silenciosamente a base antiga.
- Diálogo de diagnóstico (tocar no rodapé): diz se há dicionário dentro do
  APK, qual está instalado e quantos lemas tem, e permite forçar a
  instalação. Foi o que identificou o problema em dois toques.
- O rodapé passa a mostrar a **data de construção e o número de lemas** em
  vez do `db_version` — que é sempre "1" e não distinguia nada.

## [0.11.0] - 2026-08-04

Interface, terceira ronda. E a razão de o dicionário novo não chegar à app.

### Fixed

- **Um dicionário reconstruído nunca substituía o instalado.** A app só
  instalava a base do APK quando não havia nenhuma — quem já a tinha a
  funcionar ficava preso à antiga para sempre. O `empacotar` passa a
  escrever uma marca de versão (`dicionario.versao`, com o db_version e o
  sha256) ao lado do ficheiro comprimido; a app compara-a com a que
  instalou e atualiza quando diferem, dizendo "A atualizar o dicionário".

### Added

- **Tipografia com serifa** para a palavra e as definições; os controlos
  ficam na tipografia do sistema. Um dicionário lê-se com serifas, e usa-se
  a do próprio Android — não acrescenta um byte ao APK. Entrelinha mais
  larga no corpo, que são textos densos e muitas vezes de 1913. As cores
  dinâmicas do sistema saíram: o papel e a tinta são a identidade da app.
- **Ecrã inicial com propósito** — em vez de vazio, mostra as últimas
  palavras registadas, tocáveis. Transforma "app que consulto" em "app que
  abro". Sem coleção ainda, explica o gesto do leitor de e-books.
- **Sinónimos e antónimos tocáveis.** Eram texto morto; um sinónimo é uma
  palavra que também se pode não conhecer.
- **Rodapé com as versões** da app e do dicionário. Parece detalhe, mas
  resolve uma dúvida real: depois de reconstruir a base, saber se a que
  está no telemóvel é a nova.
- Coleção: **contagem de palavras por livro** e alternar entre ordem
  cronológica (rever o recente) e alfabética (procurar).

## [0.10.0] - 2026-08-04

Interface, da segunda ronda de uso pelo Jorge.

### Fixed

- **Dava para registar a mesma palavra duas vezes** ('sumptuoso' apareceu
  duplicado na coleção). O lema passa a ser único: a coleção é o registo do
  que já se aprendeu, não um diário de encontros. Migração v1→v2 escrita à
  mão, que **guarda o registo mais antigo** — o que traz o livro e a frase
  da primeira vez — em vez de apagar e recomeçar. O `@Insert` usa IGNORE e
  não REPLACE pela mesma razão.
- A classe gramatical 'desconhecido' já não aparece por baixo da palavra;
  não dizer nada é melhor do que dizer que não se sabe.

### Added

- Título centrado e com peso de cabeçalho, com um contador das palavras
  registadas ao lado do marcador.
- Botão que mostra **«Registada»** quando a palavra já está na coleção, em
  vez de convidar a duplicá-la.
- Botão de limpar na caixa de pesquisa.
- Esquecer uma palavra a partir da coleção, com confirmação que explica que
  o dicionário não muda — só a coleção.

## [0.9.0] - 2026-08-04

Da primeira utilização da app a sério pelo Jorge.

### Fixed

- **Três defeitos que deixavam o dicionário de 1913 mutilado.** Vieram todos
  ao de cima por *macilento* não ter definição na app:

  1. **A deteção de domínios comia as definições.** A entrada de 1913 é
     `Magro. Pálido. Amortecido.`, e a heurística aceitava qualquer palavra
     capitalizada terminada em ponto como marca de domínio — engolia as três
     e deixava a definição vazia. Agora só reconhece marcas entre
     parênteses ou da lista de abreviaturas conhecidas, e nunca consome o
     texto todo. **+60 mil aceções** (152 336 → 212 534).
  2. **As aceções vinham coladas.** O dicionário escreve-as em linhas
     seguidas dentro do mesmo `<def>`; eram tratadas como um bloco só.
     Passam a ser aceções separadas, como num dicionário a sério.
  3. **A classe gramatical perdia-se toda.** Procurava-se `<pos>` quando o
     ficheiro usa `<gramGrp>`; e, corrigido isso, um `Element` sem filhos é
     falso em ElementTree, pelo que o `or` o descartava na mesma. Por fim,
     1913 etiqueta os substantivos só pelo género (`m.`, `f.` — 150 mil
     entradas), que não estava mapeado. De **0% para 100%** dos lemas do
     Dicionário Aberto com classe gramatical.

### Added

- **`palavrame empacotar`** — comprime a DB para `android/app/src/main/assets`.
  Decisão do Jorge: os 200 MB vão dentro do APK (~60 MB comprimidos) e a app
  descomprime-os no primeiro arranque. Deixa de ser preciso instalar a base
  à mão; o seletor de ficheiros fica como caminho para a trocar depois.
- **Caixa de seleção do livro** no diálogo de registo, com o último livro já
  preenchido. Quem lê um livro regista dele muitas palavras seguidas, e
  reescrever o título de cada vez era a fricção mais fácil de eliminar.

## [0.8.0] - 2026-08-04

### Changed

- **Pacote da app: `pt.jorges15.palavrame`** (era `pt.stonehub237.palavrame`,
  o do plano). Escolha do Jorge; o plano fica desatualizado nesse ponto.

### Added

- **Instalação do dicionário pelo seletor de ficheiros do Android**, em vez
  de `adb push`. Copia-se o `.db` para o telemóvel por onde for mais
  cómodo — cabo, Drive, ownCloud — e escolhe-se na app. Dispensa o `adb`,
  e é também o caminho para trocar o dicionário por uma versão nova, coisa
  que o plano quer que seja trivial.
  A cópia escreve para um ficheiro temporário e só substitui no fim: se
  falhar a meio (bateria, espaço, cabo), a base que lá estava continua boa.
  Antes de substituir, confirma que o ficheiro escolhido é mesmo um
  dicionário do Palavra-me, lendo-lhe a versão.

## [0.7.0] - 2026-08-04

**A app existe.** F1 aceite pelo Jorge; começa a F2.

### Added

- `android/` — app Kotlin + Compose, `pt.stonehub237.palavrame`, minSdk 26.
  Pesquisa com resolução de flexões, ecrã de entrada (aceções por fonte,
  exemplos, sinónimos), botão registar com livro/página/frase, coleção
  agrupada por livro. **Sem permissão de rede**, como o plano manda para a
  F2: assim é impossível haver uma dependência escondida de um servidor.
- **`PROCESS_TEXT` já na F2** (o plano punha-o na F4 e sugeria antecipar):
  selecionar uma palavra no leitor de e-books e enviá-la direto para a app.
- `Dicionario.kt` abre a base com `OPEN_READONLY` e não usa Room — Room
  quer gerir migrações, e migrar esta base seria um erro conceptual: o que
  se faz é trocar o ficheiro. O Room fica só para `utilizador.db`, onde
  `lemma` é guardado como TEXTO, não como chave estrangeira.
- `TextoTest.kt` trava a costura mais frágil do projeto: a normalização em
  Kotlin tem de dar exatamente o mesmo que `palavrame.text.normalize`. Os
  valores esperados saíram de correr a versão Python; numa amostra de 400
  formas acentuadas da base real, zero divergências.
- Regras de cópia de segurança que incluem `utilizador.db` e excluem o
  dicionário (200 MB, público e reconstruível).

### Fixed

- **`couberam` e `pusesse` apareciam como palavras** a par de `caber` e
  `pôr`. As páginas de flexão do Wikcionário que trazem tabela de
  conjugação escapavam ao filtro da 0.4.0, porque tinham `forms` mesmo sem
  aceções. Uma página que só remete para outra palavra não é um lema.
  Descoberto ao validar as consultas da app contra a base real.

### Verificado

Consultas da app contra `dicionario-1.db` (186 831 lemas): `couberam` →
caber, `pusesse` → pôr, `ensonados` → ensonado, todas abaixo de 10 ms.

## [0.6.0] - 2026-08-01

O PULO passa a dar sinónimos, antónimos e hierarquia — a tabela `synonyms`
deixa de estar vazia.

### Added

- **Parser do dump SQL do PULO.** Esquema confirmado no ficheiro real:
  `wei_por-30_variant` (palavra → synset), `wei_por-30_relation`
  (synset → synset) e `wei_por-30_synset` (glosas). Os códigos de relação
  são numéricos e o dump não traz tabela de nomes; identificaram-se por
  dupla via — pares legíveis ('capaz' → 'incapaz') e contagens que batem
  com as estatísticas publicadas do OpenWordNet-PT (similarTo 21386,
  memberHolonym 12293, partHolonym 9097). Mapeiam-se só os códigos de que
  há certeza: 12 (hierarquia), 33 (antónimo), 34 (similar). O resto
  ignora-se, que é melhor do que inventar. As relações hierárquicas são
  geradas nos dois sentidos.
- `palavrame/mysqldump.py` — leitura de mysqldump partilhada. Existe porque
  duas fontes precisam dela e o contrato do projeto proíbe uma fonte
  importar de outra (o teste `test_sources_nao_importam_umas_das_outras`
  apanhou a violação).

### Changed

- **Sinónimos só de synsets pequenos** (`MAX_SINONIMOS_POR_SYNSET = 5`). O
  PULO alinha português com a WordNet de Princeton, e o synset inglês
  'hole' recolhe *janela, buraco, covil, défice, dívida* — traduções do
  mesmo conceito inglês que em português não são sinónimas. Mostrar isso a
  quem lê seria pior do que não mostrar nada. Preserva 96% dos synsets;
  'cão' continua a dar 'cachorro', 'janela' deixa de dar 'deficit'.

### Notas

- As glosas do PULO estão **em português** e cobrem ~18 mil synsets. São
  tradução automática do inglês e a qualidade varia. Não entram como
  aceções — é uma decisão de conteúdo, e essas são do Jorge.

## [0.5.0] - 2026-08-01

### Fixed

- **A F1 esgotava a memória** e parecia bloquear na fusão (no Windows entra
  em swap; num ambiente com 3 GB é morta pelo sistema). A causa: o pipeline
  segurava as entradas de todas as fontes ao mesmo tempo que construía o
  resultado — só o Wikcionário são 615 MB de objetos Python, e o dump do
  Dicionário Aberto, que passou a ser lido na 0.4.1, foi a gota.

  A fusão passou a ser incremental (`merge.merger.Merger`): três rondas —
  atestação (cada fonte reduzida a strings), aplicação (as mesmas fontes
  relidas, conteúdo aplicado), exemplos. As fontes são consumidas por
  iterador e libertadas; `_stream_source` no CLI garante que nunca se faz
  `list()` de uma fonte inteira. Medido: a fase que rebentava passou de
  615 MB para 111 MB. O preço é reler as fontes de lemas uma segunda vez —
  troca barata numa build que corre raramente.

  `merge_entries()` mantém-se como conveniência para a F0 e para os testes,
  agora a delegar no `Merger`.

### Changed

- **PULO entra.** Alberto Simões (U. Minho) respondeu ao email: *"Pode usar
  os dados do PULO, com a mesma licença do dicionário aberto"* — CC BY-SA
  2.5 PT, o mesmo copyleft que a DB já herda. A fonte `wordnet_pt` passa a
  apontar primeiro ao SQL do PULO (URL estável) e só depois ao
  OpenWordNet-PT, cujo dump no GitHub deu 404.

## [0.4.1] - 2026-08-01

### Fixed

- **O dump do Dicionário Aberto era descarregado mas nunca lido**: a F1 dava
  92 entradas (só o que a API trouxera na F0) em vez das 128 520 do dump. O
  ficheiro real escreve `INSERT  IGNORE INTO` — com `IGNORE` e dois espaços —
  e o parser só reconhecia `INSERT INTO`. Passa por uma expressão regular
  que aceita as duas formas; verificado contra o dump real: 128 520 entradas,
  152 336 aceções, ~40 s de leitura. A fixture de teste passou a usar a
  variante com `IGNORE`, para que a regressão não volte.

## [0.4.0] - 2026-07-31

Da primeira F1 real (396 948 lemas, 255 MB — números que revelaram o
problema).

### Changed

- **As páginas de flexão do Wikcionário deixaram de ser lemas.** 54% das
  entradas portuguesas do wiktextract são remissões ('cantada — feminino do
  particípio de cantar'), marcadas com `form_of`; entravam como lemas
  próprios e incharam a F1. Agora convertem-se em linhas da tabela `forms`
  penduradas no lema verdadeiro — pesquisar "cantada" chega a "cantar"
  mesmo onde o Hunspell não conhece a forma, e o universo de lemas encolhe
  para perto do léxico real. Reconstruir com `python -m palavrame.cli f1`.
- A mensagem final do `f1` sugere o comando completo
  (`python -m palavrame.cli validar …`) — o atalho `palavrame` só existe
  se o pacote for instalado no venv.

## [0.3.0] - 2026-07-31

A F0 fechou com decisão de continuar; isto é a infraestrutura da F1.

### Added

- **`palavrame f1`** — a build do dicionário inteiro, sem lista de seeds.
  Duas rondas: as fontes que criam lemas correm primeiro e definem o
  universo; as fontes de exemplos/relações indexam sobre ele. Termina com
  fusão, DB, relatórios e validação, como a F0.
- **`fetch --completo`** — o Dicionário Aberto passa a poder trazer o
  dicionário todo: o único dump publicado é o mysqldump de 2015-12-13 no
  repositório oficial (SQL/data-20151213.sql.xz), e o parser novo lê-o em
  duas passagens (a tabela `word` diz a revisão em vigor; a `revision` traz
  o TEI), com um tokenizador próprio para os escapes do mysqldump. A API
  por palavra continua a prevalecer sobre o dump quando ambos estão no
  cache, por ser mais recente.
- OpenWordNet-PT com caminhos candidatos (dump/own-pt.nt.gz no GitHub),
  leitura de .nt.gz por bytes mágicos, e `fetch --url` como recurso.
- Leipzig com corpora candidatos e instrução manual. Descoberta do
  caminho: o padrão real de nomes usa hífen na variante (`por-pt_*`),
  não underscore como o plano supunha.

### Changed

- Decisão do Jorge (2026-07-31): a wordnet da F1 é **só o OpenWordNet-PT**
  (CC BY 4.0, verificada); o PULO fica fora até resposta ao email pedido de
  termos. O VOC fica fora da F1 (modo permissivo), com email ao IILP em
  paralelo. Emails redigidos: Priberam, PULO/ambs, IILP.
- `cmd_f0` refatorado: o troço fontes→fusão→DB→validação passou a ser
  partilhado com o `f1` (`_parse_source`, `_collect_amalia`,
  `_finish_build`).

## [0.2.3] - 2026-07-30

Da primeira leitura da folha de revisão pelo Jorge.

### Fixed

- **'agua' aparecia como entrada vazia ao lado de 'água'.** Entradas sem
  definições (o Hunspell inteiro; entradas do Wikcionário como "grafia
  obsoleta de água" ou nomes próprios sem glosa) só abrem lema novo quando
  mais ninguém reclamou a palavra — caso contrário remetem para a grafia
  definida do grupo. Pesquisar "agua" leva agora a "água"; 'Mao' deixou de
  ser entrada fantasma ao lado de 'mão'. O grupo vazio continua a abrir
  entrada ('ensonado' só existe no Hunspell, e a entrada sem definição é o
  retrato honesto dessa lacuna). A atestação primária passou a duas voltas
  (primeiro quem tem aceções), para que a ordem no dump não decida.

### Known issues (registados, não corrigidos)

- Exemplos apanhados por forma podem calhar no homógrafo errado: as frases
  com "cantada" (particípio de cantar) aparecem na entrada 'cantada'
  (substantivo). Em parte é artefacto da amostra F0 — 'cantar' não está nos
  100 seeds, na F1 a flexão levará também ao verbo — mas a atribuição por
  forma não distingue homógrafos. Mitigação prevista para a F3: verificação
  de classe gramatical (lematizador) e exemplos por aceção via AMALIA.

## [0.2.2] - 2026-07-30

A primeira F0 sobre dados reais encravou e depois mentiu. Três bugs, todos da
mesma família: tratar a forma normalizada como se fosse a identidade do lema.

### Fixed

- **A fusão "congelava"** (na verdade demorava horas): a deduplicação de
  exemplos renormalizava a lista inteira a cada inserção — O(n²) sobre os
  ~30 000 exemplos que uma palavra comum apanha no Tatoeba real. Passou a
  conjunto de chaves anexado à entrada: a fusão completa caiu para ~2 s.
- **`por` e `pôr` colapsavam numa entrada só** e a sonda `pusesse -> pôr`
  falhava: a fusão era indexada pela forma normalizada. A chave passou a ser
  a grafia exata; grafias que nenhuma fonte de lemas atesta (acentuação de
  1913) são remapeadas para a grafia atestada do grupo, e fontes secundárias
  (Hunspell, que traz nomes próprios) não abrem lema novo por mera diferença
  de capitalização.
- **O writer do SQLite tinha o mesmo bug**: `lemma_ids` indexado pelo
  normalizado fazia `Internet`/`internet` partilharem id — as aceções de
  ambos caíam num só lema e o outro ficava vazio na DB. Indexado pela grafia
  exata; o normalizado fica só como recurso para alvos de relações.
- **O Dicionário Aberto capitaliza todos os verbetes** ('Casa', 'Caber') — é
  tipografia de 1913, não grafia, e criava um duplicado vazio ao lado de cada
  entrada do Wikcionário. O parser rebaixa o padrão de verbete; siglas ficam.

Resultado na F0 real: de 191 lemas (48% vazios) para 118 lemas com 3 vazios
legítimos ('Mao', 'agua' grafia obsoleta, 'ensonado' ausente das fontes —
a lacuna de cobertura moderna que o plano previa), 4/4 sondas de flexão, DB
APROVADA pela validação.

### Added

- O Hunspell do Natura ficou **verificado**: o Jorge confirmou no cabeçalho
  do `pt_PT.aff` do pacote 20251001 a tri-licença "GPL/LGPL/MPL licenses, by
  this order". Ao abrigo da MPL, a tabela `forms` derivada é redistribuível.
  Fica só o VOC e o PULO por decidir — nenhum bloqueia a F0.

## [0.2.1] - 2026-07-30

### Fixed

- `test_ficheiros_com_terminadores_windows` usava `write_text(newline="")`,
  que também só existe desde o 3.10. Passou a `write_bytes`, que preserva o
  CRLF de forma ainda mais literal.
- O pipeline não arrancava no Python 3.9 (o de sistema na máquina onde a F0
  vai correr): `PosChecker = Callable[..., bool | None]` é um alias avaliado
  em runtime, e a sintaxe `|` só existe desde o 3.10 — o `from __future__
  import annotations` não cobre aliases. Trocado por `Optional[bool]`, com o
  porquê em comentário. Era a única união em runtime no código todo
  (confirmado por varrimento da AST); o resto são anotações diferidas, que o
  3.9 aceita.

## [0.2.0] - 2026-07-30

A verificação de licenças da F0, feita por leitura dos termos de cada fonte.
`docs/fontes.md` deixou de ser um registo por preencher: cinco fontes ficaram
conclusivas, três registadas com argumentos e decisão em aberto (do Jorge).

### Changed

- **O Dicionário Aberto não é domínio público.** O site declara a edição
  digital como CC BY-SA 2.5 PT; a obra de 1913 é que está em domínio público.
  Corrigido no código e na documentação. Consequência prática: nenhuma — a DB
  derivada já ia ser CC BY-SA por causa do Wikcionário.
- Leipzig confirmado **CC BY nos downloads** (o CC BY-NC é só no portal web):
  frases e frequências entram ambas, ao contrário do que o plano temia.
- Tatoeba confirmado CC BY 2.0 FR com atribuição **por frase** (ToU §6.5) —
  o `source_ref` por exemplo já cumpria.
- Wikcionário confirmado CC BY-SA 4.0 (ToU Wikimedia; a página local de
  direitos de autor está desatualizada). O primeiro candidato do kaikki.org
  passou a ser o extrato da edição portuguesa (`pt-extract.jsonl.gz`,
  confirmado na página de raw data), com os antigos como recurso.
- O `fetch` do Hunspell passou a dar precedência a ficheiros postos à mão e,
  na falta deles, a descarregar o pacote do Natura (endpoint fixado no último
  publicado, 20251001) e a extrair os `.aff`/`.dic` do tarball.
- Os dois testes que codificavam «nenhuma fonte verificada» passaram a testar
  a nova realidade: a DB de fixtures passa o modo distribuição, e a recusa
  continua a ser testada com uma licença artificialmente regredida.

### Added

- O parser do Wikcionário aceita o dump comprimido (.gz) tal como vem do
  kaikki, por deteção dos bytes mágicos — sem passo manual de descompressão.
- `_extract_tarballs` no Hunspell: tira os `.aff`/`.dic` de qualquer tarball
  no cache da fonte, com extração plana e sem confiar em caminhos internos.
- Notas de decisão nas três fontes em aberto (PULO sem licença publicada, VOC
  sem termos nem dump, tri-licença do Natura por confirmar no pacote), com os
  argumentos de cada lado e os contactos para desbloquear por email.

### Fixed

- `sources/tatoeba.py` tinha ficado truncado numa gravação anterior (faltavam
  o fim de `_open_text` e a função `_guess_variant` inteira). Reconstruído; a
  heurística de variante volta a devolver pt-PT/pt-BR/unknown e o teste
  `test_tatoeba_deteta_variante_pt_pt` volta a passar.

## [0.1.3] - 2026-07-30

Primeira execução real do pipeline, em Windows. O que se aprendeu.

### Added

- `fetch --url` e `fetch --ficheiro` — alimentam uma fonte a partir de um URL
  ou de um ficheiro descarregado à mão, sem editar código. Os URLs das fontes
  mudam, e obrigar a mexer no código de cada vez seria uma forma tola de
  bloquear quem está a correr o pipeline. O ficheiro entra no cache e no
  lockfile como qualquer outro, portanto a build continua verificável.
- `SourceInfo.primary` — nome canónico do ficheiro principal de cada fonte, o
  que permite ao `--url` saber onde guardar o que descarrega.

### Changed

- O Wikcionário tenta três caminhos conhecidos do kaikki.org antes de desistir,
  e quando desiste explica como obter o URL certo. O caminho que estava fixado
  no código dava 404 — o kaikki reorganiza os dumps, e assumir um caminho
  estável era erro meu.

## [0.1.2] - 2026-07-30

Portabilidade para Windows, que é onde o projeto é desenvolvido.

### Fixed

- **A base de dados não abria em Windows.** O URI de só-leitura era construído
  por interpolação do caminho (`file:{path}?mode=ro`), e o SQLite trata a barra
  invertida como parte do nome do ficheiro, não como separador — portanto
  `file:C:\Users\...\dicionario.db` nunca abria. Passa por `Path.as_uri()`,
  que também trata dos espaços num caminho como `C:\Users\Jorge Silva`.
- Saída da consola forçada a UTF-8. Em Windows, `stdout` redirecionado usa a
  página de código do sistema (cp1252), e um símbolo fora dela — o `∅` que
  aparece quando uma sonda de pesquisa falha — rebentava com
  `UnicodeEncodeError` e levava o relatório inteiro com ele.

### Added

- `tests/test_portabilidade.py` — caminhos com espaços e acentos, ficheiros com
  terminadores CRLF, símbolos fora do cp1252, e uma verificação que percorre o
  código a garantir que nenhuma leitura de ficheiro fica sem `encoding`
  explícito (em Windows, o padrão seria cp1252 e estragaria todos os acentos).
- `.gitattributes` — impede a conversão para CRLF ao clonar em Windows, que
  alteraria os hashes do lockfile e quebraria a reprodutibilidade entre
  máquinas.
- Guia reescrito para PowerShell, com ambiente virtual, e uma secção de
  diagnóstico específica do Windows.

## [0.1.1] - 2026-07-30

### Added

- `docs/como-comecar.md` — guia passo a passo para completar a F0: obter cada
  fonte, verificar as licenças, correr o protótipo e conduzir a revisão final.

### Fixed

- `fetch --source hunspell_natura` deixa de falhar quando os ficheiros
  `.aff`/`.dic` foram colocados à mão. Passa a registá-los no lockfile, como o
  VOC já fazia — um `fetch` não deve reclamar do que já está em cache.

## [0.1.0] - 2026-07-30

Primeira versão do pipeline de construção do dicionário (plano, fase F0).
Sem código de Android, por decisão do plano: nada de app antes de haver 100
entradas revistas à mão.

### Added

- **Pipeline** (`pipeline/`), em Python 3.11 e **sem dependências externas**,
  para que uma build se reproduza sem resolver dependências.
- **Cache endereçado por conteúdo** com lockfile `sources.lock.json`
  (url → sha256), downloads com repetição e recuo exponencial, e modo
  `--offline`.
- **Sete módulos de fonte**, isolados uns dos outros, cada um com a sua
  licença declarada e o estado de verificação: Dicionário Aberto (API por
  palavra e dump TEI), Wikcionário (JSONL do wiktextract), VOC da CPLP,
  wordnet PT (N-Triples e TSV), Hunspell do Natura, Tatoeba, Leipzig.
- **Expansão de afixos Hunspell** (`affix.py`): SFX, PFX, produto cruzado,
  bandeiras de continuação, condições com classes de caracteres, e strip do
  lema inteiro para formas supletivas. É o que produz a tabela `forms`, e é o
  que faz `couberam` chegar a `caber`.
- **Fusão** com as regras da secção 5.2 do plano: o VOC decide a lista de
  lemas, a grafia e a classe gramatical; aceções de fontes diferentes nunca se
  fundem; conflitos ficam num relatório em vez de se resolverem em silêncio.
- **Escrita do `dicionario.db`** com o esquema da secção 6.1, índices, FTS5
  com `content=lemmas`, tabela `meta` com versão e data, e checksum sha256 ao
  lado do ficheiro.
- **Validação** em duas famílias: integridade (chaves, proveniência
