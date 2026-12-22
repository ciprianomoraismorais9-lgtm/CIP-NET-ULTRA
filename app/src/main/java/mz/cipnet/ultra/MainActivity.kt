package mz.cipnet.ultra

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val red = Color.rgb(220, 0, 35)
    private val black = Color.rgb(15, 15, 15)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 25, 20, 30)
            setBackgroundColor(black)
        }

        scroll.addView(main)

        val title = TextView(this).apply {
            text = "CIP NET ULTRA 🇲🇿"
            textSize = 27f
            setTextColor(red)
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 8)
        }

        main.addView(title)

        val subtitle = TextView(this).apply {
            text = "SISTEMA DE GESTÃO DE MEGAS"
            textSize = 13f
            setTextColor(white)
            gravity = Gravity.CENTER
        }

        main.addView(subtitle)

        addSection(main, "PAINEL FINANCEIRO")

        addCard(main, "TOTAL VENDIDO HOJE", "0 MT")
        addCard(main, "TOTAL COMPRADO", "0 MT")
        addCard(main, "TOTAL DE MEGAS ENVIADOS", "0 MB")
        addCard(main, "LUCRO ESTIMADO", "0 MT")

        addSection(main, "GESTÃO DE OPERAÇÕES")

        addButton(main, "⚡ NOVA TRANSFERÊNCIA")
        addButton(main, "📋 FILA DE TRANSFERÊNCIAS")
        addButton(main, "📚 HISTÓRICO DE VENDAS")
        addButton(main, "💰 TABELA DE PREÇOS")
        addButton(main, "👥 GESTÃO DE CLIENTES")
        addButton(main, "📦 REGISTAR COMPRAS")

        addSection(main, "ADMINISTRAÇÃO")

        addButton(main, "📊 RELATÓRIOS")
        addButton(main, "👤 UTILIZADORES")
        addButton(main, "📱 DISPOSITIVOS")
        addButton(main, "⚙️ CONFIGURAÇÕES")

        setContentView(scroll)
    }

    private fun addSection(
        parent: LinearLayout,
        text: String
    ) {
        val section = TextView(this).apply {
            this.text = text
            textSize = 17f
            setTextColor(red)
            setPadding(0, 25, 0, 12)
        }

        parent.addView(section)
    }

    private fun addCard(
        parent: LinearLayout,
        label: String,
        value: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            setBackgroundColor(Color.rgb(35, 35, 35))
        }

        val title = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.LTGRAY)
        }

        val amount = TextView(this).apply {
            text = value
            textSize = 25f
            setTextColor(white)
            setPadding(0, 8, 0, 0)
        }

        card.addView(title)
        card.addView(amount)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 5, 0, 10)

        parent.addView(card, params)
    }

    private fun addButton(
        parent: LinearLayout,
        label: String
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(white)
            setBackgroundColor(red)

            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "$label - Módulo em desenvolvimento",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 5, 0, 8)

        parent.addView(button, params)
    }
}
