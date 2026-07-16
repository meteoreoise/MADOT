package com.example.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Transaction
import com.example.data.TransactionRepository
import com.example.data.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

class TransactionViewModel(private val repository: TransactionRepository) : ViewModel() {

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val balance: StateFlow<Double> = transactions.map { list ->
        list.fold(0.0) { acc, transaction ->
            when (transaction.type) {
                TransactionType.INCOME -> acc + transaction.amount
                TransactionType.LENT -> {
                    if (transaction.isSettled) acc + transaction.amount else acc - transaction.amount
                }
                TransactionType.BORROWED -> {
                    if (transaction.isSettled) acc - transaction.amount else acc + transaction.amount
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
    )

    val stats: StateFlow<Map<TransactionType, Double>> = transactions.map { list ->
        list.groupBy { it.type }.mapValues { entry ->
            entry.value.sumOf { it.amount }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val activeLents: StateFlow<List<Transaction>> = transactions.map { list ->
        list.filter { it.type == TransactionType.LENT && !it.isSettled }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeBorrowed: StateFlow<List<Transaction>> = transactions.map { list ->
        list.filter { it.type == TransactionType.BORROWED && !it.isSettled }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addTransaction(type: TransactionType, amount: Double, name: String? = null) {
        viewModelScope.launch {
            repository.insert(Transaction(type = type, amount = amount, name = name))
        }
    }

    fun settleTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.update(transaction.copy(isSettled = true))
        }
    }

    fun deleteTransaction(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }

    fun exportToCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            val list = transactions.value
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        OutputStreamWriter(outputStream, StandardCharsets.UTF_16).use { writer ->
                            writer.write("التاريخ,النوع,الاسم,المبلغ,الحالة\n")
                            list.forEach { t ->
                                val type = when(t.type) {
                                    TransactionType.INCOME -> "دخل"
                                    TransactionType.LENT -> "سلفت"
                                    TransactionType.BORROWED -> "سلفوني"
                                }
                                val status = if (t.isSettled) "تم التسوية" else "نشط"
                                writer.write("${t.date},${type},${t.name},${t.amount},${status}\n")
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "تم تصدير الملف بنجاح", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "خطأ في التصدير: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun backupData(context: Context, uri: Uri) {
        viewModelScope.launch {
            val list = transactions.value
            val jsonArray = JSONArray()
            list.forEach { t ->
                val obj = JSONObject().apply {
                    put("type", t.type.name)
                    put("name", t.name)
                    put("amount", t.amount)
                    put("date", t.date)
                    put("isSettled", t.isSettled)
                }
                jsonArray.put(obj)
            }
            
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(jsonArray.toString().toByteArray())
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "تم إنشاء النسخة الاحتياطية", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "فشل النسخ الاحتياطي", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun restoreData(context: Context, uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    val jsonArray = JSONArray(jsonString)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val transaction = Transaction(
                            type = TransactionType.valueOf(obj.getString("type")),
                            name = obj.optString("name"),
                            amount = obj.getDouble("amount"),
                            date = obj.getLong("date"),
                            isSettled = obj.getBoolean("isSettled")
                        )
                        repository.insert(transaction)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "تمت استعادة البيانات بنجاح", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "فشل استعادة البيانات", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
