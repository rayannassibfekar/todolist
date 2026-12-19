
package com.example.todolist.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text("About ", fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text("←", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PurplePrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "To-Do List Mobile App",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Développement et Sécurité des Applications Mobiles",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Master 2 RSE / ISII • Université d'Alger 1\nSupervised by Dr. Aggoune Soumia",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // External Actions
            Text(
                text = "External Actions (Intents Demo)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = { openAndroidDocs(context) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) {
                Text("🌐 Open Android Developer Docs (ACTION_VIEW)")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { shareProjectDetails(context) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("📤 Share Project Summary (ACTION_SEND)")
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

private fun openAndroidDocs(context: Context) {
    val webpage = Uri.parse("https://developer.android.com/guide/navigation")
    val intent = Intent(Intent.ACTION_VIEW, webpage)
    context.startActivity(intent)
}

private fun shareProjectDetails(context: Context) {
    val info = """
        🚀 To-Do List Application - TP Android Project
        Module: Développement et Sécurité des Applications Mobiles
        University: Université d'Alger 1 (Master 2 RSE)
        Features:
        - Full Material Design 3 interface
        - Jetpack Navigation & Back Stack management
        - Dynamic category & priority filtering
        - Real-time progress analytics
        - Implicit Intent sharing
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "To-Do List TP Mobile App")
        putExtra(Intent.EXTRA_TEXT, info)
    }

    context.startActivity(Intent.createChooser(intent, "Share via"))
}
