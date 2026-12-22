package mz.cipnet.ultra

import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val black = Color.rgb(15, 15, 15)
    private val red = Color.rgb(220, 20, 40)
    private val white = Color.WHITE
    private val gray = Color.rgb(35, 35, 35)

    private lateinit var main: LinearLayout

    private val prices = linkedMapOf(
        "10 MT" to "450 MB",
        "13 MT" to "500 MB",
        "15 MT" to "620 MB",
        "20 MT" to "900 MB",
        "24 MT" to "1024 MB",
        "30 MT" to "1240 MB",
        "35 MT" to "1450 MB",
        "40 MT" to "1800 MB",
        "60 MT" to "2700 MB"
    )

    private val queue = mutableListOf<String>()
    private val history = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun setup(title: String) {
        main = LinearLayout(this)
        main.orientation = LinearLayout.VERTICAL
        main.setBackgroundColor(black)

        val header = TextView(this)
        header.text = "CIP NET SERVICES 🇲🇿\n$title"
        header.textSize = 21f
        header.setTextColor(white)
        header.gravity = Gravity.CENTER
        header.setPadding(12, 22, 12, 22)
        header.setBackgroundColor(red)

        main.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(16, 15, 16, 15)

        scroll.addView(content)
        main.addView(
            scroll,
            LinearLayout.LayoutParams(
                -1, 0, 1f
            )
        )

        setContentView(main)

        currentContent = content
    }

    private lateinit var currentContent: LinearLayout

    private fun text(value: String, size: Float = 16f) {
        val t = TextView(this)
        t.text = value
        t.textSize = size
        t.setTextColor(white)
        t.setPadding(8, 12, 8, 12)
        currentContent.addView(t)
    }

    private fun button(
        name: String,
        action: () -> Unit
    ) {
        val b = Button(this)
        b.text = name
        b.textSize = 15f
        b.setTextColor(white)
        b.setBackgroundColor(red)

        val params = LinearLayout.LayoutParams(
            -1, -2
        )
        params.setMargins(0, 6, 0, 6)

        currentContent.addView(b, params)
        b.setOnClickListener { action() }
    }

    private fun field(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setHintTextColor(Color.LTGRAY)
        e.setTextColor(white)
        e.setSingleLine(true)
        e.setPadding(12, 12, 12, 12)
        e.setBackgroundColor(gray)

        val params = LinearLayout.LayoutParams(
            -1, -2
        )
        params.setMargins(0, 6, 0, 6)

        currentContent.addView(e, params)
        return e
    }

    private fun showHome() {
        setup("ULTRA • PAINEL PRINCIPAL")

        text("🔥 BEM-VINDO AO CIP NET ULTRA", 20f)

        text("PAINEL DE CONTROLO", 17f)

        text("💰 Vendas hoje: ${history.size} operações")

        text("📦 Transferências na fila: ${queue.size}")

        text("🌐 Pacotes disponíveis: ${prices.size}")

        text("━━━━━━━━━━━━━━━━━━━━")

        button("📲 TRANSFERIR MEGABYTES") {
            showTransfer()
        }

        button("📋 FILA DE TRANSFERÊNCIAS") {
            showQueue()
        }

        button("💰 VENDAS E FINANÇAS") {
            showSales()
        }

        button("📦 TABELA DE PREÇOS") {
            showPrices()
        }

        button("👥 CLIENTES") {
            showClients()
        }

        button("📜 HISTÓRICO") {
            showHistory()
        }

        button("📊 RELATÓRIOS") {
            showReports()
        }

        button("⚙️ DEFINIÇÕES") {
            showSettings()
        }

        text("CIP NET ULTRA 🇲🇿")
        text("Sistema de gestão de megabytes")
    }

    private fun showTransfer() {
        setup("TRANSFERÊNCIA DE MEGABYTES")

        text("📲 NOVA TRANSFERÊNCIA", 20f)

        val number = field("Número do cliente")

        val amount = field("Valor em MT")

        val megas = field("Quantidade de MB")

        button("ADICIONAR À FILA") {

            val n = number.text.toString()
            val a = amount.text.toString()
            val m = megas.text.toString()

            if (n.isEmpty() || a.isEmpty() || m.isEmpty()) {
                Toast.makeText(
                    this,
                    "Preencha todos os campos",
                    Toast.LENGTH_SHORT
                ).show()
            } else {

                queue.add("$n | $a MT | $m MB")

                Toast.makeText(
                    this,
                    "Adicionado à fila!",
                    Toast.LENGTH_SHORT
                ).show()

                showQueue()
            }
        }

        button("VOLTAR AO INÍCIO") {
            showHome()
        }
    }

    private fun showQueue() {
        setup("FILA DE TRANSFERÊNCIAS")

        text("📋 OPERAÇÕES PENDENTES", 20f)

        if (queue.isEmpty()) {
            text("Não existem transferências na fila.")
        }

        queue.forEachIndexed { index, item ->

            text("${index + 1}. $item")

            button("REGISTAR COMO CONCLUÍDA") {

                history.add(item)
                queue.removeAt(index)
                showQueue()
            }
        }

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showPrices() {
        setup("TABELA DE PREÇOS")

        text("📦 PREÇOS DOS MEGABYTES", 20f)

        prices.forEach { (price, data) ->
            text("💰 $price  =  $data")
        }

        button("➕ ADICIONAR PACOTE") {

            val price = EditText(this)
            price.hint = "Preço em MT"

            val mb = EditText(this)
            mb.hint = "Quantidade de MB"

            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.addView(price)
            box.addView(mb)

            android.app.AlertDialog.Builder(this)
                .setTitle("Novo pacote")
                .setView(box)
                .setPositiveButton("GUARDAR") { _, _ ->

                    if (price.text.isNotEmpty() &&
                        mb.text.isNotEmpty()
                    ) {
                        prices["${price.text} MT"] =
                            "${mb.text} MB"

                        showPrices()
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showClients() {
        setup("GESTÃO DE CLIENTES")

        text("👥 ÁREA DE CLIENTES", 20f)

        text("Os clientes poderão ser geridos nesta área.")

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showHistory() {
        setup("HISTÓRICO DE VENDAS")

        text("📜 OPERAÇÕES REGISTADAS", 20f)

        if (history.isEmpty()) {
            text("Ainda não existem vendas registadas.")
        }

        history.forEach {
            text("✅ $it")
        }

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showSales() {
        setup("VENDAS E FINANÇAS")

        text("💰 CONTROLO FINANCEIRO", 20f)

        text("Total de operações: ${history.size}")

        text("Transferências pendentes: ${queue.size}")

        text("Pacotes disponíveis: ${prices.size}")

        text("Os valores financeiros serão calculados a partir das vendas registadas.")

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showReports() {
        setup("RELATÓRIOS")

        text("📊 RELATÓRIOS DE ACTIVIDADE", 20f)

        text("Operações concluídas: ${history.size}")

        text("Operações pendentes: ${queue.size}")

        text("Pacotes cadastrados: ${prices.size}")

        button("VOLTAR") {
            showHome()
        }
    }

    private fun showSettings() {
        setup("DEFINIÇÕES")

        text("⚙️ CONFIGURAÇÕES DO SISTEMA", 20f)

        button("👤 PERFIL DO ADMINISTRADOR") {
            settingDialog("Nome do administrador")
        }

        button("💰 CONFIGURAÇÃO DE VENDAS") {
            settingDialog("Margem de lucro")
        }

        button("📲 CONFIGURAÇÃO DE TRANSFERÊNCIAS") {
            settingDialog("Parâmetros de transferência")
        }

        button("🔔 NOTIFICAÇÕES") {
            settingDialog("Notificações")
        }

        button("🔐 SEGURANÇA") {
            settingDialog("Palavra-passe")
        }

        button("💾 CÓPIA DE SEGURANÇA") {
            Toast.makeText(
                this,
                "Configuração de backup por implementar",
                Toast.LENGTH_SHORT
            ).show()
        }

        button("ℹ️ SOBRE O APLICATIVO") {
            android.app.AlertDialog.Builder(this)
                .setTitle("CIP NET ULTRA")
                .setMessage(
                    "CIP NET SERVICES 🇲🇿\nVersão 1.0\nSistema de gestão de megabytes."
                )
                .setPositiveButton("OK", null)
                .show()
        }

        button("VOLTAR AO INÍCIO") {
            showHome()
        }
    }

    private fun settingDialog(title: String) {
        val input = EditText(this)
        input.hint = "Introduza o valor"

        android.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("GUARDAR") { _, _ ->

                Toast.makeText(
                    this,
                    "Configuração recebida",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
