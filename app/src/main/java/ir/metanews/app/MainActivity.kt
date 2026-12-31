package ir.metanews.app
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Xml
import androidx.activity.ComponentActivity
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
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

private data class NewsItem(val title:String,val summary:String,val link:String,val source:String,val category:String,val image:String?=null,val time:Long=0)
private data class Feed(val name:String,val url:String,val category:String="همه")
private val cats=listOf("همه","سیاست","اقتصاد","ورزش","فناوری","جامعه","جهان","فرهنگ و هنر")
private val feeds=listOf(
 Feed("گوگل نیوز","https://news.google.com/rss?hl=fa&gl=IR&ceid=IR:fa"),
 Feed("ایرنا","https://www.irna.ir/rss"), Feed("ایسنا","https://www.isna.ir/rss"),
 Feed("مهر","https://www.mehrnews.com/rss"), Feed("تسنیم","https://www.tasnimnews.com/fa/rss/feed/0/8/0/مهمترین-اخبار-تسنیم"),
 Feed("زومیت","https://www.zoomit.ir/feed/","فناوری"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=سیاست+ایران&hl=fa&gl=IR&ceid=IR:fa","سیاست"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=اقتصاد+بازار+ایران&hl=fa&gl=IR&ceid=IR:fa","اقتصاد"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=ورزش+فوتبال+ایران&hl=fa&gl=IR&ceid=IR:fa","ورزش"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=فناوری+علم+ایران&hl=fa&gl=IR&ceid=IR:fa","فناوری"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=جامعه+حوادث+ایران&hl=fa&gl=IR&ceid=IR:fa","جامعه"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=اخبار+جهان+بین‌الملل&hl=fa&gl=IR&ceid=IR:fa","جهان"),
 Feed("گوگل نیوز","https://news.google.com/rss/search?q=فرهنگ+هنر+سینما&hl=fa&gl=IR&ceid=IR:fa","فرهنگ و هنر")
)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MetaNewsApp()}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MetaNewsApp(){
 val context= LocalContext.current
 val ink=Color(0xFF14233B); val accent=Color(0xFF176B67); val bg=Color(0xFFF4F7F8)
 var category by remember{mutableStateOf("همه")}; var news by remember{mutableStateOf<List<NewsItem>>(emptyList())}
 var loading by remember{mutableStateOf(true)}; var error by remember{mutableStateOf<String?>(null)}
 var opened by remember{mutableStateOf<NewsItem?>(null)}; var search by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}; var savedOnly by remember{mutableStateOf(false)}
 val saved= remember{mutableStateListOf<String>()}; var reload by remember{mutableIntStateOf(0)}
 LaunchedEffect(reload){
  loading=true;error=null
  val got=withContext(Dispatchers.IO){feeds.map{f->async{runCatching{fetchFeed(f)}.getOrDefault(emptyList())}}.awaitAll().flatten()}
  news=got.distinctBy{norm(it.link).ifBlank{norm(it.title)}}.sortedByDescending{it.time}.take(500)
  if(news.isEmpty())error="از منابع خبری پاسخی دریافت نشد. اینترنت را بررسی و دوباره تلاش کنید."
  else if(news.size<5)error="تعداد کمی خبر دریافت شد؛ بعضی منابع ممکن است موقتاً در دسترس نباشند."
  loading=false
 }
 val shown=news.filter{(category=="همه"||it.category==category)&&(!savedOnly||it.link in saved)&&(query.isBlank()||norm(it.title+" "+it.summary).contains(norm(query)))}
 MaterialTheme(colorScheme=lightColorScheme(primary=accent,onPrimary=Color.White,secondary=Color(0xFFE8A93A),background=bg,surface=Color.White,onSurface=ink,surfaceVariant=Color(0xFFE9F0F1),onSurfaceVariant=Color(0xFF64747B))){
  if(opened!=null){val n=opened!!
   Scaffold(containerColor=bg,topBar={TopAppBar(title={Text("جزئیات خبر",fontWeight=FontWeight.Bold)},navigationIcon={IconButton(onClick={opened=null}){Icon(Icons.AutoMirrored.Filled.ArrowBack,"بازگشت")}},actions={IconButton(onClick={if(n.link in saved)saved.remove(n.link)else saved.add(n.link)}){Icon(if(n.link in saved)Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,"ذخیره")}})}){p->
    Column(Modifier.fillMaxSize().padding(p).padding(18.dp)){
     if(n.image!=null)AsyncImage(n.image,null,Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(22.dp)),contentScale=ContentScale.Crop)
     Spacer(Modifier.height(16.dp));Text(n.category,color=accent,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp))
     Text(n.title,fontSize=23.sp,lineHeight=36.sp,fontWeight=FontWeight.ExtraBold);Spacer(Modifier.height(12.dp))
     Text(n.source+" • "+dateText(n.time),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)
     Spacer(Modifier.height(18.dp));Text(n.summary.ifBlank{"برای مشاهده متن کامل خبر به وب‌سایت منبع مراجعه کنید."},fontSize=16.sp,lineHeight=29.sp)
     Spacer(Modifier.weight(1f));Button(onClick={runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(n.link)))}},Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(17.dp)){Text("مطالعه متن کامل در منبع خبر",fontWeight=FontWeight.Bold)}
    }
   }
  }else{
   Scaffold(containerColor=bg,topBar={
    Column(Modifier.fillMaxWidth().background(ink).statusBarsPadding()){
     Row(Modifier.fillMaxWidth().padding(start=18.dp,end=8.dp,top=14.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha=.13f)),contentAlignment=Alignment.Center){Icon(Icons.Filled.Newspaper,null,tint=Color.White,modifier=Modifier.size(25.dp))}
      Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text("MetaNews",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Black);Text("خبرها را یک‌جا دنبال کن",color=Color(0xFFB8C7D5),fontSize=11.sp)}
      IconButton(onClick={search=!search;if(!search)query=""}){Icon(if(search)Icons.Filled.Close else Icons.Filled.Search,"جستجو",tint=Color.White)}
      IconButton(onClick={savedOnly=!savedOnly}){Icon(Icons.Filled.Bookmark,"ذخیره‌شده‌ها",tint=if(savedOnly)Color(0xFFFFC857)else Color.White)}
      IconButton(onClick={reload++},enabled=!loading){Icon(Icons.Filled.Refresh,"تازه‌سازی",tint=Color.White)}
     }
     if(search)OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),placeholder={Text("جستجو در خبرها")},singleLine=true,shape=RoundedCornerShape(15.dp))
     Text(if(savedOnly)"خبرهای ذخیره‌شده" else "آخرین خبرها از منابع فارسی",color=Color(0xFFD0DCE7),fontSize=12.sp,modifier=Modifier.padding(start=20.dp,bottom=12.dp))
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
      shown.isEmpty()->Box(Modifier.fillMaxSize().padding(28.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Filled.Newspaper,null,tint=Color(0xFF9BAEB1),modifier=Modifier.size(48.dp));Spacer(Modifier.height(12.dp));Text(if(savedOnly)"هنوز خبری ذخیره نکرده‌اید" else "خبری در این دسته پیدا نشد",fontWeight=FontWeight.Bold);Text("دسته دیگری را انتخاب کنید یا خبرها را تازه‌سازی کنید.",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp);Spacer(Modifier.height(14.dp));OutlinedButton(onClick={reload++}){Text("تلاش دوباره")}}}
      else->LazyColumn(contentPadding=PaddingValues(start=14.dp,end=14.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
       item{Row(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=2.dp),verticalAlignment=Alignment.CenterVertically){Text(if(category=="همه")"منتخب خبرها"else category,fontSize=17.sp,fontWeight=FontWeight.ExtraBold);Spacer(Modifier.weight(1f));Text(shown.size.toString()+" خبر",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)}}
       items(shown,key={it.link}){n->
        Card(Modifier.fillMaxWidth().clickable{opened=n},shape=RoundedCornerShape(19.dp),colors=CardDefaults.cardColors(containerColor=Color.White),elevation=CardDefaults.cardElevation(1.dp)){
         Column(Modifier.padding(14.dp)){
          Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(7.dp).clip(CircleShape).background(accent));Spacer(Modifier.width(7.dp));Text(n.source,color=accent,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.width(8.dp));Text("• "+n.category,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp);Spacer(Modifier.weight(1f));IconButton(onClick={if(n.link in saved)saved.remove(n.link)else saved.add(n.link)},modifier=Modifier.size(28.dp)){Icon(if(n.link in saved)Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,"ذخیره",tint=if(n.link in saved)accent else Color.Gray,modifier=Modifier.size(19.dp))}}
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

private fun fetchFeed(feed:Feed):List<NewsItem>{
 val c=URL(feed.url).openConnection() as HttpURLConnection
 c.connectTimeout=12000;c.readTimeout=18000;c.instanceFollowRedirects=true
 c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36 MetaNews/1.1")
 c.setRequestProperty("Accept","application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
 return try{
  if(c.responseCode !in 200..299)return emptyList()
  c.inputStream.use{input->
   val x=Xml.newPullParser();x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,false);x.setInput(input,null)
   val out=mutableListOf<NewsItem>();var inside=false;var tag="";var title="";var desc="";var link="";var image:String?=null;var date="";var feedCat=""
   fun finish(){val t=clean(title);val url=resolve(feed.url,link);if(t.isNotBlank()&&url!=null)out.add(NewsItem(t,clean(desc).take(420),url,feed.name,feed.category.takeIf{it!="همه"}?:classify(feedCat+" "+t+" "+desc),resolve(feed.url,image?:""),parseDate(date)));title="";desc="";link="";image=null;date="";feedCat=""}
   var e=x.eventType
   while(e!=XmlPullParser.END_DOCUMENT&&out.size<80){
    when(e){
     XmlPullParser.START_TAG->{val name=x.name.lowercase(Locale.ROOT);if(name=="item"||name=="entry")inside=true else if(inside){tag=name;if(name=="link"){val href=x.getAttributeValue(null,"href");if(!href.isNullOrBlank())link=href};if(name=="enclosure"||name.endsWith("thumbnail")||name.endsWith("content")){val u=x.getAttributeValue(null,"url")?:x.getAttributeValue(null,"href");if(!u.isNullOrBlank()&&image==null)image=u}}}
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
 val t=norm(v);val rules=listOf(
 "ورزش" to listOf("فوتبال","ورزش","پرسپولیس","استقلال","والیبال","کشتی","لیگ برتر","تیم ملی","مربی"),
 "اقتصاد" to listOf("اقتصاد","دلار","ارز","بورس","تورم","قیمت","بازار","بانک","مسکن","خودرو","طلا"),
 "فناوری" to listOf("فناوری","هوش مصنوعی","اینترنت","موبایل","گوشی","اپل","اندروید","مایکروسافت","علم","دانش"),
 "سیاست" to listOf("سیاست","مجلس","دولت","وزیر","رئیس جمهور","انتخابات","دیپلماسی","تحریم"),
 "جهان" to listOf("جهان","بین الملل","آمریکا","روسیه","چین","اروپا","اسرائیل","غزه","سازمان ملل"),
 "فرهنگ و هنر" to listOf("فرهنگ","هنر","سینما","فیلم","کتاب","موسیقی","تئاتر","بازیگر"),
 "جامعه" to listOf("جامعه","حوادث","پلیس","مدرسه","دانشگاه","سلامت","آموزش","هواشناسی"))
 return rules.maxByOrNull{it.second.count{key->norm(key) in t}}?.takeIf{it.second.any{key->norm(key) in t}}?.first?:"جامعه"
}
private fun parseDate(v:String):Long{if(v.isBlank())return 0;val ps=listOf("EEE, dd MMM yyyy HH:mm:ss Z","dd MMM yyyy HH:mm:ss Z","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mm:ss'Z'");return ps.firstNotNullOfOrNull{p->runCatching{SimpleDateFormat(p,Locale.US).parse(v.trim())?.time}.getOrNull()}?:0}
private fun dateText(t:Long)=if(t<=0)"زمان انتشار نامشخص"else SimpleDateFormat("yyyy/MM/dd  HH:mm",Locale("fa","IR")).format(t)
