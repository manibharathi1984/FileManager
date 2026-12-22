package com.mj.app
import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.os.Environment
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import java.text.DateFormat
import java.util.Date
private data class Entry(val name:String,val uri:Uri,val mime:String?,val size:Long,val modified:Long)
private enum class Page(val label:String){HOME("Home"),ALL("All files"),IMAGE("Images"),VIDEO("Videos"),AUDIO("Audio"),DOCS("Documents"),FOLDER("Folder")}
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF1677F2))){FileManager()}}}}
@Composable private fun FileManager(){
 val c=androidx.compose.ui.platform.LocalContext.current
 var page by remember{mutableStateOf(Page.HOME)}
 var entries by remember{mutableStateOf(emptyList<Entry>())}
 var allowed by remember{mutableStateOf(false)}
 var searchOpen by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}
 var sortMode by remember{mutableStateOf("Recent")}
 var folderUri by remember{mutableStateOf<Uri?>(null)}
 val stack=remember{mutableStateListOf<DocumentFile>()}
 var alert by remember{mutableStateOf<String?>(null)}
 var renameTarget by remember{mutableStateOf<Entry?>(null)}
 var renameValue by remember{mutableStateOf("")}
 var transferEntry by remember{mutableStateOf<Entry?>(null)}
 var transferMode by remember{mutableStateOf("Copy")}
 fun refresh(){
  allowed=if(Build.VERSION.SDK_INT>=33)c.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)==0||c.checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO)==0||c.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO)==0||(Build.VERSION.SDK_INT>=34&&c.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)==0) else c.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)==0
  if(!allowed){entries=emptyList();return}
  val base=MediaStore.Files.getContentUri("external")
  val cols=arrayOf(MediaStore.Files.FileColumns._ID,MediaStore.Files.FileColumns.DISPLAY_NAME,MediaStore.Files.FileColumns.MIME_TYPE,MediaStore.Files.FileColumns.SIZE,MediaStore.Files.FileColumns.DATE_MODIFIED)
  entries=runCatching{c.contentResolver.query(base,cols,null,null,"date_modified DESC")?.use{cur->buildList{while(cur.moveToNext()){val n=cur.getString(1)?:continue;add(Entry(n,ContentUris.withAppendedId(base,cur.getLong(0)),cur.getString(2),cur.getLong(3),cur.getLong(4)))}}}?:emptyList()}.getOrDefault(emptyList())
 }
 val access=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){refresh()}
 val deleteRequest=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()){refresh()}
 val transferPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()){u->
  val source=transferEntry
  if(u!=null&&source!=null){
   runCatching{
    c.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    val root=DocumentFile.fromTreeUri(c,u)
    val target=root?.createFile(source.mime?:"application/octet-stream",source.name)?:error("Cannot create destination file")
    c.contentResolver.openInputStream(source.uri)?.use{input->c.contentResolver.openOutputStream(target.uri)?.use{output->input.copyTo(output)}?:error("Cannot write destination")}
    if(transferMode=="Move"){if(Build.VERSION.SDK_INT>=30){val req=MediaStore.createDeleteRequest(c.contentResolver,listOf(source.uri));deleteRequest.launch(IntentSenderRequest.Builder(req.intentSender).build())}else{c.contentResolver.delete(source.uri,null,null);refresh()}}
    alert=transferMode+" completed."
   }.onFailure{alert="Could not "+transferMode.lowercase()+" this file: "+(it.message?:"unknown error")}
  }
  transferEntry=null
 }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()){u->if(u!=null){runCatching{c.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)};folderUri=u;stack.clear();DocumentFile.fromTreeUri(c,u)?.let{stack.add(it)};page=Page.FOLDER}}
 fun request(){val p=when{Build.VERSION.SDK_INT>=34->arrayOf(Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO,Manifest.permission.READ_MEDIA_AUDIO,Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);Build.VERSION.SDK_INT>=33->arrayOf(Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO,Manifest.permission.READ_MEDIA_AUDIO);else->arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)};access.launch(p)}
 fun open(u:Uri,m:String?){runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(u,m?:"*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Open with"))}.onFailure{alert="No compatible app found to open this file."}}
 fun share(e:Entry){runCatching{val i=Intent(Intent.ACTION_SEND).setType(e.mime?:"*/*").putExtra(Intent.EXTRA_STREAM,e.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);c.startActivity(Intent.createChooser(i,"Share file"))}.onFailure{alert="Unable to share this file."}}
 fun remove(e:Entry){runCatching{if(Build.VERSION.SDK_INT>=30){val req=MediaStore.createDeleteRequest(c.contentResolver,listOf(e.uri));deleteRequest.launch(IntentSenderRequest.Builder(req.intentSender).build())}else{c.contentResolver.delete(e.uri,null,null);refresh()}}.onFailure{alert="Android did not allow deletion. Try from the original folder."}}
 fun rename(e:Entry,name:String){runCatching{val values=ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME,name)};c.contentResolver.update(e.uri,values,null,null);refresh()}.onFailure{alert="Android did not allow renaming this item."}}
 LaunchedEffect(Unit){refresh()}
 val shown=entries.filter{e->val m=e.mime.orEmpty();(when(page){Page.IMAGE->m.startsWith("image/");Page.VIDEO->m.startsWith("video/");Page.AUDIO->m.startsWith("audio/");Page.DOCS->m.startsWith("application/")||m.startsWith("text/");else->true})&&e.name.contains(query,true)}.let{list->when(sortMode){"Name"->list.sortedBy{it.name.lowercase()};"Largest"->list.sortedByDescending{it.size};else->list.sortedByDescending{it.modified}}}
 val folderItems=stack.lastOrNull()?.listFiles()?.sortedWith(compareByDescending<DocumentFile>{it.isDirectory}.thenBy{it.name?.lowercase()})?.filter{it.name.orEmpty().contains(query,true)}.orEmpty()
 Scaffold(containerColor=Color(0xFFE6EEF8),topBar={
  Column(Modifier.fillMaxWidth().background(Color(0xFFE6EEF8)).statusBarsPadding()){
   Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){
    if(page!=Page.HOME)IconButton(onClick={if(page==Page.FOLDER&&stack.size>1)stack.removeAt(stack.lastIndex)else page=Page.HOME}){Icon(Icons.Default.ArrowBack,"Back",tint=Color(0xFF101828))} else Icon(Icons.Default.FolderSpecial,null,tint=Color(0xFF1677F2),modifier=Modifier.size(30.dp))
    Column(Modifier.weight(1f).padding(start=8.dp)){Text("MJ Files",color=Color(0xFF101828),fontSize=21.sp,fontWeight=FontWeight.Bold);Text(page.label,color=Color(0xFF52647A),fontSize=12.sp)}
    IconButton(onClick={searchOpen=!searchOpen;query=""}){Icon(Icons.Default.Search,"Search",tint=Color(0xFF101828))}
    IconButton(onClick={sortMode=when(sortMode){"Recent"->"Name";"Name"->"Largest";else->"Recent"}}){Icon(Icons.Default.SortByAlpha,"Sort: $sortMode",tint=Color(0xFF101828))}
    IconButton(onClick={refresh()}){Icon(Icons.Default.Refresh,"Refresh",tint=Color(0xFF101828))}
    IconButton(onClick={picker.launch(folderUri)}){Icon(Icons.Default.FolderOpen,"Choose folder",tint=Color(0xFF101828))}
   }
   if(searchOpen)OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=5.dp),placeholder={Text("Search files")},singleLine=true)
  }
 },bottomBar={NavigationBar(containerColor=Color(0xCCFFFFFF)){listOf(Page.HOME,Page.ALL,Page.IMAGE,Page.VIDEO,Page.AUDIO).forEach{p->NavigationBarItem(selected=page==p,onClick={page=p;query=""},icon={Icon(when(p){Page.HOME->Icons.Default.Home;Page.ALL->Icons.Default.Folder;Page.IMAGE->Icons.Default.Image;Page.VIDEO->Icons.Default.VideoLibrary;else->Icons.Default.MusicNote},p.label)},label={Text(p.label,maxLines=1)})}}},floatingActionButton={FloatingActionButton(onClick={picker.launch(folderUri)},containerColor=Color(0xFF1677F2)){Icon(Icons.Default.CreateNewFolder,"Choose folder",tint=Color(0xFF101828))}}){pad->
  Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=16.dp)){
   when(page){
    Page.HOME->{
     Spacer(Modifier.height(8.dp))
     Box(Modifier.fillMaxWidth().height(108.dp)){
      Image(painterResource(R.drawable.flower),null,Modifier.align(Alignment.CenterEnd).size(108.dp,108.dp).alpha(.55f),contentScale=ContentScale.Crop)
      Row(Modifier.align(Alignment.CenterStart),verticalAlignment=Alignment.CenterVertically){
       Icon(Icons.Default.Folder,null,tint=Color(0xFF0A62F0),modifier=Modifier.size(48.dp))
       Spacer(Modifier.width(12.dp))
       Column{Text("MJ Files",color=Color(0xFF101828),fontSize=22.sp,fontWeight=FontWeight.Bold);Text("Manage your files easily",color=Color(0xFF52647A),fontSize=13.sp)}
      }
     }
     Spacer(Modifier.height(12.dp))
     if(!allowed)Surface(color=Color(0xCCFFFFFF),shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp)){Icon(Icons.Default.FolderOpen,null,tint=Color(0xFF72B3FF),modifier=Modifier.size(42.dp));Spacer(Modifier.height(10.dp));Text("Allow media access",color=Color(0xFF101828),fontWeight=FontWeight.Bold,fontSize=18.sp);Text("Grant access to list device images, videos and audio. Choose a folder to browse other files.",color=Color(0xFF52647A));Spacer(Modifier.height(12.dp));Button(onClick={request()}){Text("Grant access")}}}
     else{
      val fs=remember{StatFs(Environment.getExternalStorageDirectory().path)}
      val total=fs.totalBytes
      val used=total-fs.availableBytes
      val percent=if(total>0)(used*100/total).toInt()else 0
      Surface(onClick={page=Page.ALL},color=Color.White.copy(.58f),shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth().height(112.dp)){
       Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(78.dp),Alignment.Center){
         Canvas(Modifier.fillMaxSize().padding(5.dp)){drawCircle(Color(0xFF1677F2).copy(.18f),style=Stroke(8.dp.toPx()));drawArc(Color(0xFF1677F2),-90f,percent*3.6f,false,style=Stroke(8.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round))}
         Text(percent.toString()+"%",color=Color(0xFF101828),fontSize=19.sp,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)){Text("Internal Storage",color=Color(0xFF101828),fontSize=17.sp,fontWeight=FontWeight.Bold);Text((used/1_000_000_000).toString()+" GB / "+(total/1_000_000_000).toString()+" GB",color=Color(0xFF52647A),fontSize=14.sp)}
        Icon(Icons.Default.ChevronRight,null,tint=Color(0xFF52647A))
       }
      }
      Spacer(Modifier.height(16.dp))
      Text("Categories",color=Color(0xFF101828),fontSize=18.sp,fontWeight=FontWeight.Bold)
      Spacer(Modifier.height(10.dp))
      listOf(Page.ALL,Page.IMAGE,Page.VIDEO,Page.AUDIO,Page.DOCS).chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){row.forEach{p->val n=when(p){Page.IMAGE->entries.count{it.mime.orEmpty().startsWith("image/")};Page.VIDEO->entries.count{it.mime.orEmpty().startsWith("video/")};Page.AUDIO->entries.count{it.mime.orEmpty().startsWith("audio/")};Page.DOCS->entries.count{it.mime.orEmpty().let{m->m.startsWith("application/")||m.startsWith("text/")}};else->entries.size};Surface(onClick={page=p},color=Color(0xCCFFFFFF),shape=RoundedCornerShape(18.dp),modifier=Modifier.weight(1f).height(112.dp)){Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.Center){Icon(when(p){Page.ALL->Icons.Default.Folder;Page.IMAGE->Icons.Default.Image;Page.VIDEO->Icons.Default.VideoLibrary;Page.AUDIO->Icons.Default.MusicNote;else->Icons.Default.Description},null,tint=Color(0xFF1677F2),modifier=Modifier.size(28.dp));Spacer(Modifier.height(6.dp));Text(p.label,color=Color(0xFF101828),fontWeight=FontWeight.SemiBold);Text("$n items",color=Color(0xFF52647A),fontSize=12.sp)}}};if(row.size==1)Spacer(Modifier.weight(1f))};Spacer(Modifier.height(12.dp))}}
     Surface(onClick={picker.launch(folderUri)},color=Color(0xCCFFFFFF),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.FolderOpen,null,tint=Color(0xFF1677F2));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(if(folderUri==null)"Browse a folder" else "Open selected folder",color=Color(0xFF101828),fontWeight=FontWeight.SemiBold);Text("Choose a folder to browse and open other files",color=Color(0xFF52647A),fontSize=12.sp)};Icon(Icons.Default.ChevronRight,null,tint=Color(0xFF101828))}}
    }
    Page.FOLDER->{Text(stack.lastOrNull()?.name?:"Folder",color=Color(0xFF101828),fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp));if(folderItems.isEmpty())Empty("This folder is empty","Choose another folder or add files.")else LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=10.dp)){items(folderItems,key={it.uri.toString()}){f->FileRow(f.name?:"Unnamed",f.isDirectory,f.length(),f.lastModified(),onClick={if(f.isDirectory)stack.add(f)else open(f.uri,f.type)})}}}
    else->{Row(Modifier.padding(top=14.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){Text(page.label,color=Color(0xFF101828),fontSize=19.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Text("${shown.size} items · $sortMode",color=Color(0xFF52647A),fontSize=12.sp)}
     if(!allowed)Empty("Permission needed","Grant media access from the Home screen.")else if(shown.isEmpty())Empty("No files found","There are no matching items in this category.")else LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=8.dp)){items(shown,key={it.uri.toString()}){f->FileRow(f.name,false,f.size,f.modified*1000L,onClick={open(f.uri,f.mime)},onShare={share(f)},onDelete={remove(f)},onRename={renameTarget=f;renameValue=f.name},onCopy={transferEntry=f;transferMode="Copy";transferPicker.launch(null)},onMove={transferEntry=f;transferMode="Move";transferPicker.launch(null)})}}
    }
   }
  }
 }
 renameTarget?.let{target->AlertDialog(onDismissRequest={renameTarget=null},title={Text("Rename file")},text={OutlinedTextField(renameValue,{renameValue=it},singleLine=true,label={Text("File name")})},confirmButton={TextButton(onClick={rename(target,renameValue);renameTarget=null}){Text("Rename")}},dismissButton={TextButton(onClick={renameTarget=null}){Text("Cancel")}})}
 alert?.let{msg->AlertDialog(onDismissRequest={alert=null},confirmButton={TextButton(onClick={alert=null}){Text("OK")}},title={Text("MJ Files")},text={Text(msg)})}
}
@Composable private fun FileRow(name:String,folder:Boolean,size:Long,date:Long,onClick:()->Unit,onShare:(()->Unit)?=null,onDelete:(()->Unit)?=null,onRename:(()->Unit)?=null,onCopy:(()->Unit)?=null,onMove:(()->Unit)?=null){
 var menu by remember{mutableStateOf(false)}
 Surface(onClick=onClick,color=Color(0xCCFFFFFF),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()){
  Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
   Icon(if(folder)Icons.Default.Folder else Icons.Default.InsertDriveFile,null,tint=if(folder)Color(0xFFFFC45C)else Color(0xFF1677F2),modifier=Modifier.size(28.dp))
   Spacer(Modifier.width(12.dp))
   Column(Modifier.weight(1f)){
    Text(name,color=Color(0xFF101828),fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
    val detail=if(folder)"Folder" else size.div(1024).toString()+" KB"
    Text(detail,color=Color(0xFF52647A),fontSize=11.sp)
   }
   if(onShare!=null||onDelete!=null||onRename!=null||onCopy!=null||onMove!=null){
    Box{
     IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,"File actions",tint=Color(0xFF52647A))}
     DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
      if(onShare!=null)DropdownMenuItem(text={Text("Share")},onClick={menu=false;onShare()})
      if(onRename!=null)DropdownMenuItem(text={Text("Rename")},onClick={menu=false;onRename()})
      if(onCopy!=null)DropdownMenuItem(text={Text("Copy to…")},onClick={menu=false;onCopy()})
      if(onMove!=null)DropdownMenuItem(text={Text("Move to…")},onClick={menu=false;onMove()})
      if(onDelete!=null)DropdownMenuItem(text={Text("Delete")},onClick={menu=false;onDelete()})
     }
    }
   }else Icon(Icons.Default.ChevronRight,null,tint=Color(0xFF52647A))
  }
 }
}
@Composable private fun Empty(title:String,sub:String){Column(Modifier.fillMaxWidth().padding(top=54.dp),horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.FolderOff,null,tint=Color(0xFF7890A8),modifier=Modifier.size(48.dp));Spacer(Modifier.height(12.dp));Text(title,color=Color(0xFF101828),fontWeight=FontWeight.SemiBold,fontSize=17.sp);Text(sub,color=Color(0xFF52647A),fontSize=13.sp)}}
