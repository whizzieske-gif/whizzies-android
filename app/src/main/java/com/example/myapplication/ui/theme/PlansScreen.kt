package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlansScreen(vm: AccountVm, onBack: () -> Unit) {
    BackHandler { onBack() }
    LaunchedEffect(Unit) { vm.refresh() }
    val i = vm.info
    var phone by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("100") }
    val expiry = i.planExpiresMs?.let { SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(it)) }

    fun choose(plan: String, price: Int) {
        if (i.balance >= price) vm.buyPlan(plan) else vm.topUp(price - i.balance, phone, plan)
    }
    fun buttonLabel(plan: String, price: Int): String {
        val verb = if (i.plan == plan) "Renew" else "Choose"
        return if (i.balance >= price) "$verb with wallet (KSh $price)"
        else "$verb: pay KSh ${price - i.balance} with M-Pesa"
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Plan & wallet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Your plan: ${i.plan.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
                if (expiry != null) Text("Active until $expiry", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Text("Wallet balance: KSh ${i.balance}")
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(13) },
            label = { Text("M-Pesa number (07XX XXX XXX)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        PlanCard(
            "Free", 0,
            listOf("5 AI quizzes a day", "Groups, chat and messages", "Join live matches", "Daily reminders"),
            current = i.plan == "free", buttonText = null, enabled = false, onClick = {}
        )
        PlanCard(
            "Basic", i.basicPrice,
            listOf("Everything in Free", "15 AI quizzes a day", "Host live matches (5 a day)"),
            current = i.plan == "basic",
            buttonText = if (i.plan == "full") null else buttonLabel("basic", i.basicPrice),
            enabled = !vm.busy, onClick = { choose("basic", i.basicPrice) }
        )
        PlanCard(
            "Full", i.fullPrice,
            listOf(
                "Everything in Basic", "30 AI quizzes a day, host 10 matches a day",
                "Browse the shared library and upload tutoring videos (coming soon)"
            ),
            current = i.plan == "full", buttonText = buttonLabel("full", i.fullPrice),
            enabled = !vm.busy, onClick = { choose("full", i.fullPrice) }
        )

        Spacer(Modifier.height(16.dp))
        Text("Top up wallet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Wallet money pays for plans and, soon, library items.", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Amount (KSh)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { vm.topUp(amount.toInt(), phone, null) },
                enabled = !vm.busy && (amount.toIntOrNull() ?: 0) >= 10
            ) { Text("Top up") }
        }

        if (vm.busy) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(vm.msg ?: "Please wait...")
            }
        } else {
            vm.msg?.let { Spacer(Modifier.height(12.dp)); Text(it, fontWeight = FontWeight.Bold) }
        }
        vm.error?.let { Spacer(Modifier.height(12.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PlanCard(
    title: String, price: Int, bullets: List<String>, current: Boolean,
    buttonText: String?, enabled: Boolean, onClick: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (current) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (price == 0) "Free" else "KSh $price / 30 days", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            bullets.forEach { Text("• $it") }
            if (current) {
                Spacer(Modifier.height(4.dp))
                Text("Your current plan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            if (buttonText != null) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = onClick, enabled = enabled) { Text(buttonText) }
            }
        }
    }
}
