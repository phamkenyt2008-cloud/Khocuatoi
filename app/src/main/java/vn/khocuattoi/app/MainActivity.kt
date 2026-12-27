package vn.khocuattoi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.*
import kotlinx.coroutines.launch

@Entity(tableName = "products", indices = [Index(value = ["code"], unique = true)])
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val category: String,
    val quantity: Int,
    val unit: String,
    val location: String,
    val note: String = ""
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE")
    suspend fun all(): List<Product>
    @Query("""SELECT * FROM products WHERE name LIKE '%' || :q || '%' OR code LIKE '%' || :q || '%' OR location LIKE '%' || :q || '%' ORDER BY name COLLATE NOCASE""")
    suspend fun search(q: String): List<Product>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(p: Product)
    @Update suspend fun update(p: Product)
    @Delete suspend fun delete(p: Product)
    @Query("SELECT COUNT(*) FROM products") suspend fun count(): Int
    @Query("SELECT COALESCE(SUM(quantity),0) FROM products") suspend fun totalQty(): Int
}
@Database(entities = [Product::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): ProductDao
    companion object {
        @Volatile private var INSTANCE: AppDb? = null
        fun get(ctx: android.content.Context): AppDb =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "kho-cua-toi.db").build().also { INSTANCE = it }
            }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDb.get(this).dao()
        setContent { KhoApp(dao) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhoApp(dao: ProductDao) {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var query by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun reload() { products = if (query.isBlank()) dao.all() else dao.search(query) }
    LaunchedEffect(query) { reload() }
    LaunchedEffect(Unit) { reload() }
    val count = products.size
    val total = products.sumOf { it.quantity }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF176B55),
        secondary = androidx.compose.ui.graphics.Color(0xFF477A9A),
        background = androidx.compose.ui.graphics.Color(0xFFF6F8F7)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(title = {
                    Column {
                        Text("KHO CỦA TÔI", fontWeight = FontWeight.Bold)
                        Text("Quản lý vị trí hàng hóa", style = MaterialTheme.typography.labelSmall)
                    }
                })
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { editing = null; showForm = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm hàng")
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Mã hàng", count.toString(), Modifier.weight(1f))
                    StatCard("Tổng số lượng", total.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Tìm tên, mã hàng hoặc vị trí...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Danh sách hàng hóa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${products.size} mặt hàng", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(6.dp))
                if (products.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Inventory2, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(if (query.isBlank()) "Chưa có hàng hóa" else "Không tìm thấy hàng hóa")
                            Text("Nhấn nút + để thêm sản phẩm", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(products, key = { it.id }) { p ->
                            ProductCard(p,
                                onEdit = { editing = p; showForm = true },
                                onDelete = {
                                    scope.launch { dao.delete(p); reload(); message = "Đã xóa ${p.name}" }
                                })
                        }
                    }
                }
            }
        }
        if (showForm) {
            ProductForm(
                initial = editing,
                onDismiss = { showForm = false },
                onSave = { p ->
                    scope.launch {
                        try {
                            if (editing == null) dao.insert(p) else dao.update(p.copy(id = editing!!.id))
                            showForm = false
                            reload()
                            message = "Đã lưu hàng hóa"
                        } catch (_: Exception) {
                            message = "Mã hàng đã tồn tại. Hãy dùng mã khác."
                        }
                    }
                }
            )
        }
        message?.let { msg ->
            LaunchedEffect(msg) { kotlinx.coroutines.delay(2600); message = null }
            SnackbarHost(hostState = remember { SnackbarHostState() }, modifier = Modifier.padding(16.dp)) {
                Snackbar { Text(msg) }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(15.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
fun ProductCard(p: Product, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Mã: ${p.code}${if (p.category.isNotBlank()) " • ${p.category}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${p.quantity} ${p.unit}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Vị trí: ${p.location}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Sửa") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Xóa", tint = MaterialTheme.colorScheme.error) }
            }
            if (p.note.isNotBlank()) Text("Ghi chú: ${p.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductForm(initial: Product?, onDismiss: () -> Unit, onSave: (Product) -> Unit) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var qty by remember { mutableStateOf(initial?.quantity?.toString() ?: "1") }
    var unit by remember { mutableStateOf(initial?.unit ?: "cái") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Thêm hàng hóa" else "Sửa hàng hóa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 520.dp)) {
                androidx.compose.foundation.rememberScrollState().let { scroll ->
                    Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(code, { code = it }, label = { Text("Mã hàng *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(name, { name = it }, label = { Text("Tên hàng *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(category, { category = it }, label = { Text("Nhóm hàng") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, label = { Text("Số lượng") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(unit, { unit = it }, label = { Text("Đơn vị (cái, hộp, kg...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(location, { location = it }, label = { Text("Vị trí lưu trữ *") }, placeholder = { Text("VD: Kho A / Kệ 2 / Ngăn 03") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(note, { note = it }, label = { Text("Ghi chú") }, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    code.isBlank() || name.isBlank() || location.isBlank() -> error = "Vui lòng nhập mã hàng, tên hàng và vị trí."
                    (qty.toIntOrNull() ?: -1) < 0 -> error = "Số lượng không hợp lệ."
                    else -> onSave(Product(code = code.trim(), name = name.trim(), category = category.trim(), quantity = qty.toIntOrNull() ?: 0, unit = unit.trim().ifBlank { "cái" }, location = location.trim(), note = note.trim()))
                }
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
