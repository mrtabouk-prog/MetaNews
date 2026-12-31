package ir.metanews.app
import android.content.Intent
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.os.Bundle
import android.util.Xml
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

private data class NewsItem(val title:String,val summary:String,val link:String,val source:String,val category:String,val image:String?=null,val time:Long=0)
private data class Feed(val name:String,val url:String,val category:String="همه")
private val cats=listOf("همه","سیاسی","بین‌الملل","ورزشی","اجتماعی","اقتصادی","فرهنگی هنری","علمی پزشکی","فناوری","فیلم و صوت","عکس","استان‌ها","شهروند خبرنگار","وب‌گردی","حوادث و انتظامی","بانک و بورس","سینما و تئاتر","آموزش و دانشگاه","پربیننده‌ترین","پربحث‌ترین","سایر")
private val feeds=listOf(
 Feed("YJC","https://www.yjc.ir/fa/rss/allnews"),
 Feed("YJC","https://www.yjc.ir/fa/rss/1"),
 Feed("YJC","https://www.yjc.ir/fa/rss/3","سیاسی"),
 Feed("YJC","https://www.yjc.ir/fa/rss/3/13","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/27","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/14","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/28","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/29","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/70","سیاسی"), Feed("YJC","https://www.yjc.ir/fa/rss/3/15","سیاسی"),
 Feed("YJC","https://www.yjc.ir/fa/rss/9","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/121","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/252","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/228","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/229","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/251","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/250","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/227","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/101","بین‌الملل"), Feed("YJC","https://www.yjc.ir/fa/rss/9/226","بین‌الملل"),
 Feed("YJC","https://www.yjc.ir/fa/rss/8","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/60","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/66","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/67","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/64","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/155","ورزشی"), Feed("YJC","https://www.yjc.ir/fa/rss/8/84","ورزشی"),
 Feed("YJC","https://www.yjc.ir/fa/rss/5","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/18","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/99","حوادث و انتظامی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/76","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/74","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/17","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/20","اجتماعی"), Feed("YJC","https://www.yjc.ir/fa/rss/5/159","اجتماعی"),
 Feed("YJC","https://www.yjc.ir/fa/rss/6","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/40","بانک و بورس"), Feed("YJC","https://www.yjc.ir/fa/rss/6/44","بانک و بورس"), Feed("YJC","https://www.yjc.ir/fa/rss/6/41","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/43","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/77","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/78","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/160","اقتصادی"), Feed("YJC","https://www.yjc.ir/fa/rss/6/152","اقتصادی"),
 Feed("YJC","https://www.yjc.ir/fa/rss/4","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/232","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/47","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/48","سینما و تئاتر"), Feed("YJC","https://www.yjc.ir/fa/rss/4/50","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/52","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/53","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/54","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/71","فرهنگی هنری"), Feed("YJC","https://www.yjc.ir/fa/rss/4/145","فرهنگی هنری"),
 Feed("YJC","https://www.yjc.ir/fa/rss/7","علمی پزشکی"), Feed("YJC","https://www.yjc.ir/fa/rss/7/168","آموزش و دانشگاه"), Feed("YJC","https://www.yjc.ir/fa/rss/7/158","آموزش و دانشگاه"), Feed("YJC","https://www.yjc.ir/fa/rss/7/57","علمی پزشکی"), Feed("YJC","https://www.yjc.ir/fa/rss/7/161","علمی پزشکی"), Feed("YJC","https://www.yjc.ir/fa/rss/7/83","فناوری"), Feed("YJC","https://www.yjc.ir/fa/rss/7/58","علمی پزشکی"), Feed("YJC","https://www.yjc.ir/fa/rss/7/156","فناوری"),
 Feed("YJC","https://www.yjc.ir/fa/rss/11","فیلم و صوت"), Feed("YJC","https://www.yjc.ir/fa/rss/11/144","فیلم و صوت"), Feed("YJC","https://www.yjc.ir/fa/rss/11/187","فیلم و صوت"), Feed("YJC","https://www.yjc.ir/fa/rss/11/100","فیلم و صوت"),
 Feed("YJC","https://www.yjc.ir/fa/rss/2","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/171","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/176","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/177","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/173","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/223","عکس"), Feed("YJC","https://www.yjc.ir/fa/rss/2/172","عکس"),
 Feed("YJC","https://www.yjc.ir/fa/rss/12","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/15","شهروند خبرنگار"), Feed("YJC","https://www.yjc.ir/fa/rss/15/182","شهروند خبرنگار"),
 Feed("YJC","https://www.yjc.ir/fa/rss/10","وب‌گردی"), Feed("YJC","https://www.yjc.ir/fa/rss/10/142","وب‌گردی"), Feed("YJC","https://www.yjc.ir/fa/rss/10/230","وب‌گردی"), Feed("YJC","https://www.yjc.ir/fa/rss/10/241","وب‌گردی"), Feed("YJC","https://www.yjc.ir/fa/rss/10/249","وب‌گردی"), Feed("YJC","https://www.yjc.ir/fa/rss/10/92","وب‌گردی"),
 Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=3","سیاسی"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=8","ورزشی"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=4","اقتصادی"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=5","حوادث و انتظامی"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=13","فرهنگی هنری"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=9","همه"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=2","بین‌الملل"), Feed("شهرخبر","https://www.shahrekhabar.com/rss.jsp?type=10","علمی پزشکی"),
 
 // RSSهای استانی و شهری مطابق فهرست رسمی YJC
  Feed("YJC","https://www.yjc.ir/fa/rss/17","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/17/188","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/18","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/18/190","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/19","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/19/191","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/20","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/20/189","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/21","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/21/192","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/22","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/22/193","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/23","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/23/194","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/25","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/25/196","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/26","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/26/197","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/27","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/27/198","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/28","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/28/199","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/29","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/29/200","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/30","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/30/201","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/31","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/31/202","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/32","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/32/203","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/33","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/33/204","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/34","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/34/205","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/35","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/35/206","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/36","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/36/207","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/37","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/37/208","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/38","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/38/209","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/39","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/39/210","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/40","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/40/211","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/41","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/41/212","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/42","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/42/213","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/43","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/43/214","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/44","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/44/215","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/45","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/45/216","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/46","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/46/217","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/47","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/47/218","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/49","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/49/220","استان‌ها"),
 Feed("YJC","https://www.yjc.ir/fa/rss/50","استان‌ها"), Feed("YJC","https://www.yjc.ir/fa/rss/50/221","استان‌ها"),
 // فیدهای پربیننده و پربحث
  Feed("YJC","https://www.yjc.ir/fa/rss/all/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/all/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/1/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/1/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/3/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/3/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/9/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/9/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/8/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/8/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/5/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/5/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/6/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/6/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/4/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/4/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/7/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/7/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/11/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/11/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/2/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/2/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/12/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/12/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/15/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/15/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/10/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/10/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/17/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/17/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/18/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/18/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/19/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/19/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/20/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/20/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/21/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/21/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/22/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/22/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/23/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/23/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/25/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/25/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/26/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/26/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/27/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/27/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/28/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/28/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/29/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/29/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/30/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/30/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/31/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/31/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/32/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/32/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/33/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/33/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/34/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/34/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/35/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/35/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/36/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/36/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/37/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/37/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/38/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/38/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/39/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/39/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/40/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/40/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/41/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/41/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/42/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/42/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/43/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/43/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/44/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/44/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/45/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/45/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/46/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/46/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/47/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/47/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/49/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/49/mostcommented","پربحث‌ترین"),
 Feed("YJC","https://www.yjc.ir/fa/rss/50/mostvisited","پربیننده‌ترین"), Feed("YJC","https://www.yjc.ir/fa/rss/50/mostcommented","پربحث‌ترین"),
 Feed("نورنیوز","https://nournews.ir/rss"), Feed("نورنیوز","https://nournews.ir/feed")
)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MetaNewsApp()}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MetaNewsApp(){
 val context= LocalContext.current
 var themeMode by remember { mutableStateOf(context.getSharedPreferences("settings",0).getString("theme","system") ?: "system") }
 val systemDark=androidx.compose.foundation.isSystemInDarkTheme()
 val darkTheme=when(themeMode){"dark"->true;"light"->false;else->systemDark}
 val ink=if(darkTheme) Color(0xFF101B2B) else Color(0xFF14233B)
 val accent=if(darkTheme) Color(0xFF67D4C2) else Color(0xFF176B67)
 val bg=if(darkTheme) Color(0xFF0B1220) else Color(0xFFF4F7F8)
 var themeMenu by remember { mutableStateOf(false) }
 val archiveDb=remember { NewsArchiveDb(context) }
 var category by remember{mutableStateOf("همه")}; var news by remember{mutableStateOf(archiveDb.getAll()) }
 var archiveOnly by remember{mutableStateOf(false)}; var exitDialog by remember{mutableStateOf(false)}
 var loading by remember{mutableStateOf(true)}; var error by remember{mutableStateOf<String?>(null)}
 var opened by remember{mutableStateOf<NewsItem?>(null)}; var search by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}; var savedOnly by remember{mutableStateOf(false)}
 val saved= remember{mutableStateListOf<String>().apply { addAll(context.getSharedPreferences("saved_news",0).getStringSet("links", emptySet()) ?: emptySet()) }}; var reload by remember{mutableIntStateOf(0)}
 fun toggleSaved(link:String){if(link in saved)saved.remove(link)else saved.add(link);context.getSharedPreferences("saved_news",0).edit().putStringSet("links",saved.toSet()).apply()}
 BackHandler(enabled=true){when{opened!=null->opened=null;search->{search=false;query=""};savedOnly->savedOnly=false;archiveOnly->archiveOnly=false;category!="همه"->category="همه";else->exitDialog=true}}
 if(exitDialog)AlertDialog(onDismissRequest={exitDialog=false},title={Text("خروج از متانیوز")},text={Text("آیا می‌خواهید از برنامه خارج شوید؟")},confirmButton={TextButton(onClick={exitDialog=false;(context as? ComponentActivity)?.finish()}){Text("خروج")}},dismissButton={TextButton(onClick={exitDialog=false}){Text("ادامه")}})
 LaunchedEffect(reload,category){
  loading=true;error=null
  val selectedFeeds=when(category){
   "همه"->feeds.filter{it.category=="همه"||!it.url.contains("/rss/")||it.url.substringAfter("/rss/").let{tail->!tail.contains("/")}}
   "پربیننده‌ترین"->feeds.filter{it.category==category&&it.url.substringAfter("/rss/").substringBefore("/").let{v->v=="all"||(v.toIntOrNull()?.let{it in setOf(1,2,3,4,5,6,7,8,9,10,11,12,15)}==true)}}
   "پربحث‌ترین"->feeds.filter{it.category==category&&it.url.substringAfter("/rss/").substringBefore("/").let{v->v=="all"||(v.toIntOrNull()?.let{it in setOf(1,2,3,4,5,6,7,8,9,10,11,12,15)}==true)}}
   else->feeds.filter{it.category==category}
  }
  val got=withContext(Dispatchers.IO){val gate=Semaphore(8);selectedFeeds.map{f->async{gate.withPermit{runCatching{fetchFeed(f)}.getOrDefault(emptyList())}}}.awaitAll().flatten()}
  val fresh=got.distinctBy{norm(it.link).ifBlank{norm(it.title)}}.sortedByDescending{it.time}.take(500)
  if(fresh.isNotEmpty()){archiveDb.upsertAll(fresh);news=archiveDb.getAll()}
  if(news.isEmpty())error="از منابع خبری پاسخی دریافت نشد. اینترنت را بررسی و دوباره تلاش کنید."
  else if(news.size<5)error="تعداد کمی خبر دریافت شد؛ بعضی منابع ممکن است موقتاً در دسترس نباشند."
  loading=false
 }
 val baseItems=if(archiveOnly)archiveDb.getAll() else news
 val shown=baseItems.filter{(category=="همه"||it.category==category)&&(!savedOnly||it.link in saved)&&(query.isBlank()||norm(it.title+" "+it.summary).contains(norm(query)))}
 MaterialTheme(colorScheme=if(darkTheme) darkColorScheme(primary=accent,onPrimary=Color(0xFF06221E),secondary=Color(0xFFFFC66D),background=bg,surface=Color(0xFF172337),onSurface=Color(0xFFE7EDF5),surfaceVariant=Color(0xFF223149),onSurfaceVariant=Color(0xFFAFBDCC)) else lightColorScheme(primary=accent,onPrimary=Color.White,secondary=Color(0xFFE8A93A),background=bg,surface=Color.White,onSurface=ink,surfaceVariant=Color(0xFFE9F0F1),onSurfaceVariant=Color(0xFF64747B))){
  if(opened!=null){val n=opened!!
   Scaffold(containerColor=bg,topBar={TopAppBar(title={Text("جزئیات خبر",fontWeight=FontWeight.Bold)},navigationIcon={IconButton(onClick={opened=null}){Icon(Icons.AutoMirrored.Filled.ArrowBack,"بازگشت")}},actions={IconButton(onClick={toggleSaved(n.link)}){Icon(if(n.link in saved)Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,"ذخیره")}})}){p->
    Column(Modifier.fillMaxSize().padding(p).padding(18.dp)){
     if(n.image!=null)AsyncImage(n.image,null,Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(22.dp)),contentScale=ContentScale.Crop)
     Spacer(Modifier.height(16.dp));Text(n.category,color=accent,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp))
     Text(n.title,fontSize=23.sp,lineHeight=36.sp,fontWeight=FontWeight.ExtraBold);Spacer(Modifier.height(12.dp))
     Text(n.source+" • "+dateText(n.time),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)
     Spacer(Modifier.height(14.dp))
     AndroidView(
      modifier=Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)),
      factory={ctx->WebView(ctx).apply{settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.loadsImagesAutomatically=true;settings.useWideViewPort=true;settings.loadWithOverviewMode=true;webViewClient=WebViewClient();loadUrl(n.link)}},
      update={view->if(view.url!=n.link)view.loadUrl(n.link)}
     )
    }
   }
  }else{
   Scaffold(containerColor=bg,topBar={
    Column(Modifier.fillMaxWidth().background(ink).statusBarsPadding()){
     Row(Modifier.fillMaxWidth().padding(start=18.dp,end=8.dp,top=14.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha=.13f)),contentAlignment=Alignment.Center){Icon(Icons.Filled.Newspaper,null,tint=Color.White,modifier=Modifier.size(25.dp))}
      Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text("MetaNews",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Black);Text("خبرها را یک‌جا دنبال کن",color=Color(0xFFB8C7D5),fontSize=11.sp)}
      IconButton(onClick={search=!search;if(!search)query=""}){Icon(if(search)Icons.Filled.Close else Icons.Filled.Search,"جستجو",tint=Color.White)}
      IconButton(onClick={savedOnly=!savedOnly;archiveOnly=false}){Icon(Icons.Filled.Bookmark,"نشان‌شده‌ها",tint=if(savedOnly)Color(0xFFFFC857)else Color.White)}
      IconButton(onClick={archiveOnly=!archiveOnly;savedOnly=false;category="همه"}){Icon(Icons.Filled.Inventory2,"آرشیو آفلاین",tint=if(archiveOnly)Color(0xFFFFC857)else Color.White)}
      IconButton(onClick={reload++},enabled=!loading){Icon(Icons.Filled.Refresh,"تازه‌سازی",tint=Color.White)}
      Box { IconButton(onClick={themeMenu=true}){Icon(Icons.Filled.Palette,"پوسته برنامه",tint=Color.White)}
       DropdownMenu(expanded=themeMenu,onDismissRequest={themeMenu=false}){
        DropdownMenuItem(text={Text("روشن")},leadingIcon={Icon(Icons.Filled.LightMode,null)},onClick={themeMode="light";context.getSharedPreferences("settings",0).edit().putString("theme","light").apply();themeMenu=false})
        DropdownMenuItem(text={Text("تاریک")},leadingIcon={Icon(Icons.Filled.DarkMode,null)},onClick={themeMode="dark";context.getSharedPreferences("settings",0).edit().putString("theme","dark").apply();themeMenu=false})
        DropdownMenuItem(text={Text("مطابق دستگاه")},leadingIcon={Icon(Icons.Filled.BrightnessAuto,null)},onClick={themeMode="system";context.getSharedPreferences("settings",0).edit().putString("theme","system").apply();themeMenu=false})
       }
      }
     }
     if(search)OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),placeholder={Text("جستجو در خبرها")},singleLine=true,shape=RoundedCornerShape(15.dp))
     Text(when{savedOnly->"خبرهای نشان‌شده";archiveOnly->"آرشیو آفلاین • ${news.size} خبر ذخیره‌شده";else->"آخرین خبرها از منابع فارسی"},color=Color(0xFFD0DCE7),fontSize=12.sp,modifier=Modifier.padding(start=20.dp,bottom=12.dp))
    }
   }){p->
    Column(Modifier.fillMaxSize().padding(p)){
     LazyRow(Modifier.fillMaxWidth(),contentPadding=PaddingValues(horizontal=14.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
      items(cats){c->FilterChip(selected=category==c,onClick={category=c},label={Text(c,fontWeight=if(category==c)FontWeight.Bold else FontWeight.Medium)},shape=CircleShape)}
     }
     if(loading)LinearProgressIndicator(Modifier.fillMaxWidth(),color=accent)
     if(error!=null&&!loading)Text(error!!,Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=6.dp),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)
     when{
      loading&&news.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){CircularProgressIndicator(color=accent);Spacer(Modifier.height(12.dp));Text("در حال دریافت تازه‌ترین خبرها…")}}
      shown.isEmpty()->Box(Modifier.fillMaxSize().padding(28.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Filled.Newspaper,null,tint=Color(0xFF9BAEB1),modifier=Modifier.size(48.dp));Spacer(Modifier.height(12.dp));Text(if(savedOnly)"هنوز خبری نشان‌دار نکرده‌اید" else if(archiveOnly)"آرشیو آفلاین خالی است؛ برای دریافت و ذخیره خبرها اینترنت را روشن کنید." else "خبری در این دسته پیدا نشد",fontWeight=FontWeight.Bold);Text("دسته دیگری را انتخاب کنید یا خبرها را تازه‌سازی کنید.",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp);Spacer(Modifier.height(14.dp));OutlinedButton(onClick={reload++}){Text("تلاش دوباره")}}}
      else->LazyColumn(contentPadding=PaddingValues(start=14.dp,end=14.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
       item{Row(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=2.dp),verticalAlignment=Alignment.CenterVertically){Text(if(category=="همه")"منتخب خبرها"else category,fontSize=17.sp,fontWeight=FontWeight.ExtraBold);Spacer(Modifier.weight(1f));Text(shown.size.toString()+" خبر",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)}}
       items(shown,key={it.link}){n->
        Card(Modifier.fillMaxWidth().clickable{opened=n},shape=RoundedCornerShape(19.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),elevation=CardDefaults.cardElevation(1.dp)){
         Column(Modifier.padding(14.dp)){
          Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(7.dp).clip(CircleShape).background(accent));Spacer(Modifier.width(7.dp));Text(n.source,color=accent,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.width(8.dp));Text("• "+n.category,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp);Spacer(Modifier.weight(1f));IconButton(onClick={toggleSaved(n.link)},modifier=Modifier.size(28.dp)){Icon(if(n.link in saved)Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,"ذخیره",tint=if(n.link in saved)accent else Color.Gray,modifier=Modifier.size(19.dp))}}
          Spacer(Modifier.height(8.dp));if(n.image!=null)AsyncImage(n.image,null,Modifier.fillMaxWidth().height(158.dp).clip(RoundedCornerShape(14.dp)),contentScale=ContentScale.Crop)
          if(n.image!=null)Spacer(Modifier.height(10.dp));Text(n.title,fontSize=15.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold,maxLines=3,overflow=TextOverflow.Ellipsis)
          if(n.summary.isNotBlank()){Spacer(Modifier.height(6.dp));Text(n.summary,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp,lineHeight=20.sp,maxLines=2,overflow=TextOverflow.Ellipsis)}
          Spacer(Modifier.height(8.dp));Text(dateText(n.time),color=Color(0xFF8A999E),fontSize=10.sp)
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

private class NewsArchiveDb(context:Context):SQLiteOpenHelper(context,"metanews_archive.db",null,1){
 override fun onCreate(db:SQLiteDatabase){db.execSQL("CREATE TABLE articles(link TEXT PRIMARY KEY,title TEXT NOT NULL,summary TEXT,source TEXT,category TEXT,image TEXT,time INTEGER)")}
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){}
 fun upsertAll(items:List<NewsItem>){writableDatabase.beginTransaction();try{items.forEach{n->val v=android.content.ContentValues().apply{put("link",n.link);put("title",n.title);put("summary",n.summary);put("source",n.source);put("category",n.category);put("image",n.image);put("time",n.time)};writableDatabase.insertWithOnConflict("articles",null,v,SQLiteDatabase.CONFLICT_REPLACE)};writableDatabase.execSQL("DELETE FROM articles WHERE link NOT IN (SELECT link FROM articles ORDER BY time DESC LIMIT 1500)");writableDatabase.setTransactionSuccessful()}finally{writableDatabase.endTransaction()}}
 fun getAll():List<NewsItem>{val out=mutableListOf<NewsItem>();readableDatabase.rawQuery("SELECT title,summary,link,source,category,image,time FROM articles ORDER BY time DESC",null).use{c->while(c.moveToNext())out.add(NewsItem(c.getString(0),c.getString(1)?: "",c.getString(2),c.getString(3)?: "خبر",c.getString(4)?: "سایر",c.getString(5),c.getLong(6)))};return out}
}

private fun fetchFeed(feed:Feed):List<NewsItem>{
 val c=URL(feed.url).openConnection() as HttpURLConnection
 c.connectTimeout=12000;c.readTimeout=18000;c.instanceFollowRedirects=true
 c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36 MetaNews/1.1")
 c.setRequestProperty("Accept","application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
 return try{
  if(c.responseCode !in 200..299)return emptyList()
  c.inputStream.use{input->
   val x=Xml.newPullParser();x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,false);x.setInput(input,null)
   val out=mutableListOf<NewsItem>();var inside=false;var tag="";var title="";var desc="";var link="";var image:String?=null;var imageScore=-1;var date="";var feedCat=""
   fun finish(){val t=clean(title);val url=resolve(feed.url,link);if(t.isNotBlank()&&url!=null)out.add(NewsItem(t,clean(desc).take(6000),url,feed.name,feed.category.takeIf{it!="همه"}?:classify(feedCat+" "+t+" "+desc),resolve(feed.url,image?:""),parseDate(date)));title="";desc="";link="";image=null;imageScore=-1;date="";feedCat=""}
   var e=x.eventType
   while(e!=XmlPullParser.END_DOCUMENT&&out.size<80){
    when(e){
     XmlPullParser.START_TAG->{val name=x.name.lowercase(Locale.ROOT);if(name=="item"||name=="entry")inside=true else if(inside){tag=name;if(name=="link"){val href=x.getAttributeValue(null,"href");if(!href.isNullOrBlank())link=href};if(name=="enclosure"||name.endsWith("thumbnail")||name.endsWith("content")){val u=x.getAttributeValue(null,"url")?:x.getAttributeValue(null,"href");val w=x.getAttributeValue(null,"width")?.toIntOrNull()?:0;val h=x.getAttributeValue(null,"height")?.toIntOrNull()?:0;val score=if(w>0&&h>0)w*h else if(name=="enclosure"||name.endsWith("content"))1 else 0;if(!u.isNullOrBlank()&&score>=imageScore){image=u;imageScore=score}}}}
     XmlPullParser.TEXT,XmlPullParser.CDSECT->if(inside){val v=x.text.orEmpty();when(tag){"title"->title+=v;"description","summary","content:encoded","content"->desc+=v;"link"->link+=v;"pubdate","published","updated","dc:date"->date+=v;"category"->feedCat+=" "+v}}
     XmlPullParser.END_TAG->if(x.name.equals("item",true)||x.name.equals("entry",true)){finish();inside=false;tag=""}
    };e=x.next()
   };out
  }
 }finally{c.disconnect()}
}
private fun resolve(base:String,value:String):String?=if(value.isBlank())null else runCatching{URL(URL(base),value.trim()).toString()}.getOrNull()?.takeIf{it.startsWith("http://")||it.startsWith("https://")}?.replaceFirst("http://","https://")
private fun clean(v:String)=android.text.Html.fromHtml(v,android.text.Html.FROM_HTML_MODE_LEGACY).toString().replace(Regex("\\s+")," ").trim()
private fun norm(v:String)=v.replace('ي','ی').replace('ك','ک').replace('\u200c',' ').lowercase(Locale.ROOT)
private fun classify(v:String):String{
 val t=norm(v)
 val rules=listOf(
 "ورزشی" to listOf("فوتبال","ورزش","پرسپولیس","استقلال","والیبال","کشتی","لیگ برتر","تیم ملی","مربی","بسکتبال"),
 "بانک و بورس" to listOf("بانک","بیمه","بورس","سهام","شاخص کل","فرابورس"),
 "اقتصادی" to listOf("اقتصاد","دلار","ارز","تورم","قیمت","بازار","مسکن","خودرو","طلا","نفت","انرژی","تجارت","کشاورزی","استخدام"),
 "فناوری" to listOf("فناوری","هوش مصنوعی","اینترنت","موبایل","گوشی","اپل","اندروید","مایکروسافت","نرم افزار","فضایی","نجوم"),
 "آموزش و دانشگاه" to listOf("دانشگاه","کنکور","مدرسه","آموزش و پرورش","دانشجو","آموزشی"),
 "سیاسی" to listOf("سیاست","مجلس","دولت","وزیر","رئیس جمهور","انتخابات","دیپلماسی","تحریم","دفاعی","امنیتی"),
 "بین‌الملل" to listOf("جهان","بین الملل","آمریکا","روسیه","چین","اروپا","اسرائیل","غزه","سازمان ملل","افغانستان","خاورمیانه"),
 "علمی پزشکی" to listOf("سلامت","پزشکی","درمان","بیمارستان","واکسن","بیماری","دارو","بهداشت","کلینیک"),
 "حوادث و انتظامی" to listOf("حوادث","تصادف","آتش سوزی","زلزله","پلیس","سرقت","انتظامی"),
 "سینما و تئاتر" to listOf("سینما","فیلم","تئاتر","بازیگر","کارگردان"),
 "فرهنگی هنری" to listOf("فرهنگ","هنر","کتاب","موسیقی","قرآن","میراث فرهنگی","گردشگری","ادبیات"),
 "اجتماعی" to listOf("جامعه","شهری","رفاه","خانواده","محیط زیست","نظام وظیفه","اجتماعی")
 )
 return rules.maxByOrNull{rule->rule.second.count{key->norm(key) in t}}?.takeIf{rule->rule.second.any{key->norm(key) in t}}?.first?:"سایر"
}
private fun parseDate(v:String):Long{if(v.isBlank())return 0;val ps=listOf("EEE, dd MMM yyyy HH:mm:ss Z","dd MMM yyyy HH:mm:ss Z","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mm:ss'Z'");return ps.firstNotNullOfOrNull{p->runCatching{SimpleDateFormat(p,Locale.US).parse(v.trim())?.time}.getOrNull()}?:0}
private fun dateText(t:Long)=if(t<=0)"زمان انتشار نامشخص"else SimpleDateFormat("yyyy/MM/dd  HH:mm",Locale("fa","IR")).format(t)
