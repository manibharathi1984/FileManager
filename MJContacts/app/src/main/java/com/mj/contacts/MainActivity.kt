package com.mj.contacts

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalView
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MJTheme { AppScreen() } }
    }
}

@Composable
private fun MJTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}

@Composable
private fun AppScreen() {
    val context = LocalContext.current
    var contacts by remember { mutableStateOf(listOf<String>()) }
    var status by remember { mutableStateOf("Contacts access is optional.") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val list = mutableListOf<String>()
            context.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts.DISPLAY_NAME), null, null, ContactsContract.Contacts.DISPLAY_NAME + " ASC")?.use { cursor ->
                val index = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                while (cursor.moveToNext()) if (index >= 0) cursor.getString(index)?.let(list::add)
            }
            contacts = list
            status = "${list.size} contacts"
        } else status = "Permission not granted"
    }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("MJ Contacts", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Your people, beautifully organised", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        Button(onClick = { context.startActivity(Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).setType(ContactsContract.Contacts.CONTENT_TYPE)) }, modifier = Modifier.fillMaxWidth()) { Text("Add contact") }
        OutlinedButton(onClick = { permission.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) { Text("Load contacts") }
        Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn {
            items(contacts) { name ->
                ListItem(headlineContent = { Text(name) }, leadingContent = { Icon(Icons.Outlined.Person, contentDescription = null) })
                HorizontalDivider()
            }
        }
    }
}
