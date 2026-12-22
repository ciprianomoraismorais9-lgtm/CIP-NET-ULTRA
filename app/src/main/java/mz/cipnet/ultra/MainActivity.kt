package mz.cipnet.ultra

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val preto = Color.rgb(15, 15, 15)
    private val vermelho = Color.rgb(220, 20, 40)
    private val branco = Color.WHITE
    private val cinza = Color.rgb(38, 38, 38)

    private val prefs by lazy {
        getSharedPreferences("CIP_NET_DATA", MODE_PRIVATE)
    }

    private lateinit var content: LinearLayout

    private val fila = mutableListOf<JSONObject>()
    private val historico = mutableListOf<JSONObject>()
    private val clientes = mutableListOf<String>()
    private val precos = linkedMapOf<String, String>()

    private var administrador = "CIP NET"
    private var senha = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        carregarDados()
        inicio()
    }

    private fun carregarDados() {
        fun lerLista(chave: String): MutableList<JSONObject> {
            val lista = mutableListOf<JSONObject>()
            try {
                val array = JSONArray(prefs.getString(chave, "[]"))
                for (i in 0 until array.length()) {
                    lista.add(array.getJSONObject(i))
                }
            } catch (_: Exception) {}
            return lista
        }

        fila.addAll(lerLista("fila"))
        historico.addAll(lerLista("historico"))

        try {
            val array = JSONArray(prefs.getString("clientes", "[]"))
            for (i in 0 until array.length()) {
                clientes.add(array.getString(i))
            }
        } catch (_: Exception) {}

        try {
            val obj = JSONObject(prefs.getString("precos", "{}"))
            obj.keys().forEach {
                precos[it] = obj.getString(it)
            }
        } catch (_: Exception) {}

        if (precos.isEmpty()) {
            precos["10 MT"] = "450 MB"
            precos["13 MT"] = "500 MB"
            precos["15 MT"] = "620 MB"
            precos["20 MT"] = "900 MB"
            precos["24 MT"] = "1024 MB"
            precos["30 MT"] = "1240 MB"
            precos["35 MT"] = "1450 MB"
            precos["40 MT"] = "1800 MB"
            precos["60 MT"] = "2700 MB"
        }

        administrador = prefs.getString("admin", "CIP NET") ?: "CIP NET"
        senha = prefs.getString("senha", "") ?: ""
    }

    private fun guardarDados() {
        val f = JSONArray()
        fila.forEach { f.put(it) }

        val h = JSONArray()
        historico.forEach { h.put(it) }

        val c = JSONArray()
        clientes.forEach { c.put(it) }

        val p = JSONObject()
        precos.forEach { (k, v) -> p.put(k, v) }

        prefs.edit()
            .putString("fila", f.toString())
            .putString("historico", h.toString())
            .putString("clientes", c.toString())
            .putString("precos", p.toString())
            .putString("admin", administrador)
            .putString("senha", senha)
            .apply()
    }

    private fun criarTela(titulo: String) {
        val raiz = LinearLayout(this)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.setBackgroundColor(preto)

        val cabecalho = TextView(this)
        cabecalho.text = "CIP NET SERVICES 🇲🇿\n$titulo"
        cabecalho.textSize = 21f
        cabecalho.setTextColor(branco)
        cabecalho.gravity = Gravity.CENTER
        cabecalho.setPadding(12, 22, 12, 22)
        cabecalho.setBackgroundColor(vermelho)

        raiz.addView(cabecalho)

        val scroll = ScrollView(this)
        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(16, 16, 16, 25)

        scroll.addView(content)

        raiz.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(raiz)
    }

    private fun texto(valor: String, tamanho: Float = 16f) {
        val t = TextView(this)
        t.text = valor
        t.textSize = tamanho
        t.setTextColor(branco)
        t.setPadding(8, 12, 8, 12)
        content.addView(t)
    }

    private fun botao(nome: String, acao: () -> Unit) {
        val b = Button(this)
        b.text = nome
        b.textSize = 14f
        b.setTextColor(branco)
        b.setBackgroundColor(vermelho)

        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 5, 0, 5)

        content.addView(b, lp)
        b.setOnClickListener { acao() }
    }

    private fun campo(dica: String): EditText {
        val e = EditText(this)
        e.hint = dica
        e.setHintTextColor(Color.LTGRAY)
        e.setTextColor(branco)
        e.setSingleLine(true)
        e.setPadding(12, 10, 12, 10)
        e.setBackgroundColor(cinza)

        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 6, 0, 6)

        content.addView(e, lp)
        return e
    }

    private fun inicio() {
        criarTela("ULTRA • PAINEL PRINCIPAL")

        texto("🔥 BEM-VINDO, $administrador", 20f)

        val hoje = java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        val vendasHoje = historico
            .filter { it.optString("data") == hoje }
            .sumOf { it.optDouble("valor", 0.0) }

        val comprasHoje = prefs.getFloat("compras_$hoje", 0f)

        texto("━━━━━━━━━━━━━━━━━━━━")
        texto("💰 VENDAS DE HOJE: ${vendasHoje.toInt()} MT", 18f)
        texto("📥 COMPRAS DE HOJE: ${comprasHoje.toInt()} MT", 18f)
        texto("📦 TRANSFERÊNCIAS NA FILA: ${fila.size}", 18f)
        texto("👥 CLIENTES: ${clientes.size}", 18f)
        texto("📊 TOTAL DE OPERAÇÕES: ${historico.size}", 18f)
        texto("━━━━━━━━━━━━━━━━━━━━")

        botao("📲 TRANSFERIR MEGABYTES") { transferir() }
        botao("📋 FILA DE TRANSFERÊNCIAS") { mostrarFila() }
        botao("📦 TABELA DE PREÇOS") { mostrarPrecos() }
        botao("👥 GESTÃO DE CLIENTES") { mostrarClientes() }
        botao("📜 HISTÓRICO") { mostrarHistorico() }
        botao("💰 REGISTAR COMPRAS") { registarCompra() }
        botao("📊 RELATÓRIOS FINANCEIROS") { relatorios() }
        botao("⚙️ DEFINIÇÕES") { definicoes() }

        texto("CIP NET ULTRA 🇲🇿")
        texto("Sistema de gestão de megabytes")
    }

    private fun transferir() {
        criarTela("NOVA TRANSFERÊNCIA")

        texto("📲 DADOS DA VENDA", 20f)

        val numero = campo("Número do cliente")
        val valor = campo("Valor em MT")
        val mb = campo("Quantidade de MB")

        botao("ADICIONAR À FILA") {
            val n = numero.text.toString().trim()
            val v = valor.text.toString().toDoubleOrNull()
            val m = mb.text.toString().trim()

            if (n.isEmpty() || v == null || v <= 0 || m.isEmpty()) {
                aviso("Preencha corretamente todos os campos.")
                return@botao
            }

            val item = JSONObject()
            item.put("numero", n)
            item.put("valor", v)
            item.put("mb", m)
            item.put("data", dataAtual())

            fila.add(item)
            guardarDados()

            aviso("Venda adicionada à fila!")
            mostrarFila()
        }

        botao("VOLTAR") { inicio() }
    }

    private fun mostrarFila() {
        criarTela("FILA DE TRANSFERÊNCIAS")

        texto("📋 OPERAÇÕES PENDENTES", 20f)

        if (fila.isEmpty()) {
            texto("Não existem operações pendentes.")
        }

        fila.toList().forEachIndexed { index, item ->

            texto(
                "${index + 1}. ${item.optString("numero")}\n" +
                "${item.optString("valor")} MT • ${item.optString("mb")} MB"
            )

            botao("MARCAR COMO CONCLUÍDA") {
                val concluida = fila.removeAt(index)
                historico.add(concluida)
                guardarDados()
                mostrarFila()
            }

            botao("CANCELAR OPERAÇÃO") {
                fila.removeAt(index)
                guardarDados()
                mostrarFila()
            }
        }

        botao("VOLTAR") { inicio() }
    }

    private fun mostrarPrecos() {
        criarTela("TABELA DE PREÇOS")

        texto("📦 PACOTES DISPONÍVEIS", 20f)

        precos.forEach { (preco, mb) ->
            texto("💰 $preco = $mb")

            botao("EDITAR $preco") {
                editarPreco(preco, mb)
            }

            botao("ELIMINAR $preco") {
                precos.remove(preco)
                guardarDados()
                mostrarPrecos()
            }
        }

        botao("➕ ADICIONAR PACOTE") {
            editarPreco("", "")
        }

        botao("VOLTAR") { inicio() }
    }

    private fun editarPreco(chave: String, valor: String) {
        val caixa = LinearLayout(this)
        caixa.orientation = LinearLayout.VERTICAL
        caixa.setPadding(20, 10, 20, 10)

        val preco = EditText(this)
        preco.hint = "Preço em MT"
        preco.setText(chave.replace(" MT", ""))

        val mb = EditText(this)
        mb.hint = "Quantidade de MB"
        mb.setText(valor.replace(" MB", ""))

        caixa.addView(preco)
        caixa.addView(mb)

        AlertDialog.Builder(this)
            .setTitle("Configurar pacote")
            .setView(caixa)
            .setPositiveButton("GUARDAR") { _, _ ->

                val p = preco.text.toString().toDoubleOrNull()
                val m = mb.text.toString().trim()

                if (p != null && p > 0 && m.isNotEmpty()) {
                    if (chave.isNotEmpty()) precos.remove(chave)
                    precos["${p} MT"] = "$m MB"
                    guardarDados()
                    mostrarPrecos()
                } else {
                    aviso("Dados inválidos.")
                }
            }
            .setNegativeButton("CANCELAR", null)
            .show()
    }

    private fun mostrarClientes() {
        criarTela("GESTÃO DE CLIENTES")

        texto("👥 LISTA DE CLIENTES", 20f)

        clientes.forEach {
            texto("📱 $it")
        }

        botao("➕ ADICIONAR CLIENTE") {
            val input = EditText(this)
            input.hint = "Nome ou número do cliente"

            AlertDialog.Builder(this)
                .setTitle("Novo cliente")
                .setView(input)
                .setPositiveButton("GUARDAR") { _, _ ->
                    val nome = input.text.toString().trim()
                    if (nome.isNotEmpty()) {
                        clientes.add(nome)
                        guardarDados()
                        mostrarClientes()
                    }
                }
                .setNegativeButton("CANCELAR", null)
                .show()
        }

        botao("VOLTAR") { inicio() }
    }

    private fun mostrarHistorico() {
        criarTela("HISTÓRICO")

        texto("📜 VENDAS CONCLUÍDAS", 20f)

        if (historico.isEmpty()) {
            texto("Ainda não existem vendas.")
        }

        historico.asReversed().forEach {
            texto(
                "📱 ${it.optString("numero")}\n" +
                "💰 ${it.optString("valor")} MT\n" +
                "📦 ${it.optString("mb")} MB\n" +
                "📅 ${it.optString("data")}"
            )
        }

        botao("VOLTAR") { inicio() }
    }

    private fun registarCompra() {
        criarTela("REGISTAR COMPRAS")

        texto("📥 CONTROLO DE AQUISIÇÕES", 20f)

        val valor = campo("Valor total da compra em MT")

        botao("GUARDAR COMPRA") {
            val v = valor.text.toString().toFloatOrNull()

            if (v == null || v <= 0) {
                aviso("Introduza um valor válido.")
                return@botao
            }

            val hoje = dataAtual()
            val atual = prefs.getFloat("compras_$hoje", 0f)

            prefs.edit()
                .putFloat("compras_$hoje", atual + v)
                .apply()

            aviso("Compra registada!")
            inicio()
        }

        botao("VOLTAR") { inicio() }
    }

    private fun relatorios() {
        criarTela("RELATÓRIOS FINANCEIROS")

        val hoje = dataAtual()

        val vendas = historico
            .filter { it.optString("data") == hoje }
            .sumOf { it.optDouble("valor", 0.0) }

        val compras = prefs.getFloat("compras_$hoje", 0f).toDouble()

        texto("📊 RESUMO FINANCEIRO", 20f)
        texto("💰 VENDAS HOJE: $vendas MT")
        texto("📥 COMPRAS HOJE: $compras MT")
        texto("📈 DIFERENÇA: ${vendas - compras} MT")
        texto("📦 VENDAS CONCLUÍDAS: ${historico.size}")
        texto("⏳ PENDENTES: ${fila.size}")

        botao("VOLTAR") { inicio() }
    }

    private fun definicoes() {
        criarTela("DEFINIÇÕES")

        texto("⚙️ CONFIGURAÇÕES DO SISTEMA", 20f)

        botao("👤 PERFIL DO ADMINISTRADOR") {
            val input = EditText(this)
            input.setText(administrador)
            input.hint = "Nome do administrador"

            AlertDialog.Builder(this)
                .setTitle("Perfil")
                .setView(input)
                .setPositiveButton("GUARDAR") { _, _ ->
                    administrador = input.text.toString()
                    guardarDados()
                    definicoes()
                }
                .setNegativeButton("CANCELAR", null)
                .show()
        }

        botao("🔐 ALTERAR PALAVRA-PASSE") {
            val input = EditText(this)
            input.hint = "Nova palavra-passe"

            AlertDialog.Builder(this)
                .setTitle("Segurança")
                .setView(input)
                .setPositiveButton("GUARDAR") { _, _ ->
                    senha = input.text.toString()
                    guardarDados()
                    aviso("Palavra-passe guardada.")
                }
                .setNegativeButton("CANCELAR", null)
                .show()
        }

        botao("💾 CÓPIA DE SEGURANÇA") {
            val dados = JSONObject()
            dados.put("fila", JSONArray(fila))
            dados.put("historico", JSONArray(historico))
            dados.put("clientes", JSONArray(clientes))
            dados.put("precos", JSONObject(precos))

            AlertDialog.Builder(this)
                .setTitle("Dados de segurança")
                .setMessage(dados.toString(2))
                .setPositiveButton("FECHAR", null)
                .show()
        }

        botao("ℹ️ SOBRE O APLICATIVO") {
            aviso("CIP NET ULTRA 🇲🇿\nVersão 1.0\nCIP NET SERVICES")
        }

        botao("VOLTAR AO INÍCIO") { inicio() }
    }

    private fun dataAtual(): String {
        return java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.getDefault()
        ).format(java.util.Date())
    }

    private fun aviso(mensagem: String) {
        Toast.makeText(
            this,
            mensagem,
            Toast.LENGTH_LONG
        ).show()
    }
}
