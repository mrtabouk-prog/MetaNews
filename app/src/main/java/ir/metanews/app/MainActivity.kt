package ir.metanews.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory

data class News(val title: String, val summary: String, val link: String, val source: String)

private val feeds = listOf(
    "ایرنا" to "https://www.irna.ir/rss",
    "مهر" to "https://www.mehrnews.com/rss",
    "ایسنا" to "https://www.isna.ir/rss",
    "زومیت" to "https://www.zoomit.ir/feed/"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MetaNewsScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetaNewsScreen() {
    val context = LocalContext.current
    val accent = Color(0xFF3D75F0)
    val navy = Color(0xFF101B35)
    var selected by remember { mutableStateOf("همه") }
    var news by remember { mutableStateOf<List<News>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf<News?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = false
        val result = withContext(Dispatchers.IO) {
            feeds.flatMap { (name, url) ->
                runCatching {
                    val connection = URL(url).openConnection()
                    connection.connectTimeout = 9000
                    connection.readTimeout = 9000
                    connection.setRequestProperty("User-Agent", "MetaNews/1.0 Android")
                    connection.getInputStream().use { input ->
                        val factory = DocumentBuilderFactory.newInstance()
                        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                        val doc = factory.newDocumentBuilder().parse(input)
                        val nodes = doc.getElementsByTagName("item")
                        (0 until minOf(nodes.length, 30)).mapNotNull { i ->
                            val item = nodes.item(i)
                            fun value(tag: String): String {
                                val children = item.childNodes
                                return (0 until children.length).firstNotNullOfOrNull { j ->
                                    children.item(j).takeIf { it.nodeName.equals(tag, true) }?.textContent
                                }.orEmpty().trim()
                            }
                            val title = value("title")
                            if (title.isBlank()) null else News(title, value("description").replace(Regex("<[^>]*>"), "").take(220), value("link"), name)
                        }
                    }
                }.getOrDefault(emptyList())
            }.distinctBy { it.title.lowercase() }
        }
        news = result
        error = result.isEmpty()
        loading = false
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = accent, background = Color(0xFFF4F6FA), surface = Color.White)) {
        if (opened != null) {
            Scaffold(topBar = { TopAppBar(title = { Text("متانیوز") }, navigationIcon = { IconButton(onClick = { opened = null }) { Icon(Icons.Default.ArrowBack, null) } }) }) { p ->
                Column(Modifier.padding(p).padding(22.dp)) {
                    Text(opened!!.source, color = accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Text(opened!!.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Right)
                    Spacer(Modifier.height(16.dp))
                    Text(opened!!.summary, fontSize = 16.sp, lineHeight = 27.sp, textAlign = TextAlign.Right)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(opened!!.link))) } }) { Text("مطالعه خبر در منبع") }
                }
            }
        } else {
            Scaffold(containerColor = Color(0xFFF4F6FA), topBar = {
                Column(Modifier.fillMaxWidth().background(navy).padding(horizontal = 18.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Newspaper, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("MetaNews", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { reload++ }) { Icon(Icons.Default.Refresh, null, tint = Color.White) }
                    }
                    Text("آخرین خبرها از منابع معتبر فارسی", color = Color(0xFFB9C7E4), fontSize = 13.sp)
                }
            }) { padding ->
                Column(Modifier.padding(padding)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("همه", "ایرنا", "مهر", "ایسنا", "زومیت").forEach { cat ->
                            FilterChip(selected = selected == cat, onClick = { selected = cat }, label = { Text(cat) })
                        }
                    }
                    val shown = if (selected == "همه") news else news.filter { it.source == selected }
                    when {
                        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("دریافت خبرها ممکن نشد", fontWeight = FontWeight.Bold)
                                Text("اتصال اینترنت یا دسترسی منابع خبری را بررسی کنید.", color = Color.Gray)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { reload++ }) { Text("تلاش دوباره") }
                            }
                        }
                        else -> LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item { Text("${shown.size} خبر", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp), textAlign = TextAlign.End) }
                            items(shown) { item ->
                                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { opened = item }, elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(item.source, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(7.dp))
                                        Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, textAlign = TextAlign.Right)
                                        if (item.summary.isNotBlank()) {
                                            Spacer(Modifier.height(7.dp))
                                            Text(item.summary, color = Color(0xFF667085), fontSize = 13.sp, maxLines = 3, lineHeight = 21.sp, textAlign = TextAlign.Right)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
