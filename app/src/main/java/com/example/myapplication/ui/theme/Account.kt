package com.example.myapplication

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AccountInfo(
    val plan: String = "free",
    val planExpiresMs: Long? = null,
    val balance: Int = 0,
    val basicPrice: Int = 100,
    val fullPrice: Int = 300
)

/** Plan + wallet. The server is the only source of truth; this just shows it and starts payments. */
class AccountVm : ViewModel() {
    var info by mutableStateOf(AccountInfo())
        private set
    var busy by mutableStateOf(false)
        private set
    var msg by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private fun parse(t: String): AccountInfo {
        val o = JSONObject(t)
        return AccountInfo(
            o.getString("plan"),
            if (o.isNull("plan_expires_ms")) null else o.getLong("plan_expires_ms"),
            o.getInt("balance"), o.getInt("basic_price"), o.getInt("full_price")
        )
    }

    private suspend fun load() {
        info = parse(withContext(Dispatchers.IO) { Backend.rpc("my_account") })
    }

    private suspend fun buyNow(plan: String) {
        info = parse(withContext(Dispatchers.IO) { Backend.rpc("buy_plan", JSONObject().put("p_plan", plan)) })
        msg = "You're now on the ${plan.replaceFirstChar { it.uppercase() }} plan."
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                load()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // offline: keep what we have
            }
        }
    }

    fun buyPlan(plan: String) {
        if (busy) return
        busy = true; error = null; msg = null
        viewModelScope.launch {
            try {
                buyNow(plan)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't buy the plan"
            } finally {
                busy = false
            }
        }
    }

    /** M-Pesa prompt on the phone. If thenBuy is set, the plan is bought automatically once paid. */
    fun topUp(amount: Int, phone: String, thenBuy: String?) {
        if (busy) return
        if (phone.count { it.isDigit() } < 9) { error = "Enter your M-Pesa number first"; return }
        busy = true; error = null
        msg = "Check your phone and enter your M-Pesa PIN..."
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.IO) {
                    JSONObject(
                        Backend.post("/functions/v1/pay", JSONObject().put("amount", amount).put("phone", phone))
                    ).getLong("id")
                }
                var status = "pending"
                var tries = 0
                while (status == "pending" && tries < 30) {          // about 90 seconds
                    delay(3000)
                    tries++
                    if (tries % 4 == 0) {                              // ask Safaricom in case a callback was lost
                        withContext(Dispatchers.IO) {
                            runCatching {
                                Backend.post("/functions/v1/pay", JSONObject().put("action", "check").put("id", id))
                            }
                        }
                    }
                    status = withContext(Dispatchers.IO) {
                        Backend.rpc("payment_status", JSONObject().put("p_id", id)).trim().trim('"')
                    }
                }
                when (status) {
                    "paid" -> {
                        load()
                        msg = "Payment received."
                        if (thenBuy != null) buyNow(thenBuy)
                    }
                    "failed" -> { msg = null; error = "The payment was cancelled or failed." }
                    else -> msg = "Still waiting. If you already paid, reopen this screen in a minute."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                msg = null
                error = e.message ?: "Payment failed"
            } finally {
                busy = false
            }
        }
    }

    fun reset() {
        info = AccountInfo(); busy = false; msg = null; error = null
    }
}
