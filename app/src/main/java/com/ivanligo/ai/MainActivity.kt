package com.ivanligo.ai

import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanligo.ai.data.AiRepository
import com.ivanligo.ai.data.HistoryEntry
import com.ivanligo.ai.data.IvanligoDatabase
import com.ivanligo.ai.ui.AssistantState
import com.ivanligo.ai.ui.AssistantViewModel
import java.text.DateFormat
import java.util.Date

private val Ink = Color(0xFF09070D)
private val Panel = Color(0xFF15111C)
private val Muted = Color(0xFFAAA2B5)
private val Pink = Color(0xFFFF4FA3)
private val Violet = Color(0xFF9E64FF)

private data class AssistantMode(
    val id: String,
    val title: String,
    val emoji: String,
    val hint: String,
)

private val modes = listOf(
    AssistantMode("reply", "Responder", "✦", "Pega el mensaje que recibiste y te ayudamos a responder."),
    AssistantMode("conquest", "Romper el hielo", "✧", "Cuéntanos dónde se conocieron o qué tienen en común."),
    AssistantMode("corrector", "Corrector", "Aa", "Pega tu borrador y mejora la escritura sin perder tu estilo."),
    AssistantMode("analyzer", "Analizar chat", "⌕", "Comparte el contexto. El análisis no puede saber qué piensa otra persona."),
    AssistantMode("romantic", "Romántico", "♡", "Describe lo que quieres expresar y para quién es."),
    AssistantMode("flirty", "Coqueto", "☼", "Danos un poco de contexto para que suene natural y divertido."),
    AssistantMode("apology", "Disculpas", "↗", "Cuéntanos qué pasó y qué te gustaría reparar."),
    AssistantMode("serious", "Conversación seria", "◇", "Expresa qué sientes y qué te gustaría conversar."),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = IvanligoDatabase.get(applicationContext).historyDao()
        val contentResolver = applicationContext.contentResolver
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AssistantViewModel(AiRepository(dao, contentResolver)) as T
            }
        }
        setContent {
            MaterialTheme {
                val assistant: AssistantViewModel = viewModel(factory = factory)
                val state by assistant.state.collectAsStateWithLifecycle()
                IvanligoScreen(state, assistant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IvanligoScreen(state: AssistantState, assistant: AssistantViewModel) {
    val clipboard = LocalClipboardManager.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        assistant.selectImage(it)
    }
    val selectedMode = modes.firstOrNull { it.id == state.selectedMode } ?: modes.first()

    Scaffold(
        containerColor = Ink,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Ink, Color(0xFF150C1B), Ink, Color(0xFF100912)),
                    ),
                )
                .padding(padding)
                .imePadding(),
        ) {
            Header(onHistory = assistant::toggleHistory, historyOpen = state.showHistory)
            if (state.showHistory) {
                HistoryContent(state.history, assistant::restore)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Text(
                            "¿Qué te gustaría hacer?",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            modes.forEach { mode ->
                                FilterChip(
                                    selected = mode.id == state.selectedMode,
                                    onClick = { assistant.selectMode(mode.id) },
                                    enabled = !state.isLoading,
                                    label = { Text("${mode.emoji}  ${mode.title}") },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF45233D),
                                        selectedLabelColor = Color(0xFFFFB8D9),
                                        labelColor = Muted,
                                    ),
                                )
                            }
                        }
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().animateContentSize(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Panel),
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF362143)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(selectedMode.emoji, color = Color(0xFFFF85BC), fontSize = 20.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(selectedMode.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(selectedMode.hint, color = Muted, fontSize = 12.sp)
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                OutlinedTextField(
                                    value = state.message,
                                    onValueChange = assistant::updateMessage,
                                    enabled = !state.isLoading,
                                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                                    placeholder = { Text("Escribe o pega aquí…", color = Muted) },
                                    minLines = 4,
                                    maxLines = 8,
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        keyboardType = KeyboardType.Text,
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Violet,
                                        unfocusedBorderColor = Color(0xFF393142),
                                        cursorColor = Pink,
                                        focusedContainerColor = Color(0xFF100D15),
                                        unfocusedContainerColor = Color(0xFF100D15),
                                    ),
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { imagePicker.launch("image/*") },
                                    enabled = !state.isLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF282132),
                                        contentColor = Color(0xFFFFB8D9),
                                    ),
                                ) {
                                    Text(if (state.imageUri == null) "▧  Adjuntar imagen" else "▧  Cambiar imagen")
                                }
                                if (state.imageUri != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Imagen lista para analizar",
                                            color = Color(0xFFFFB8D9),
                                            modifier = Modifier.weight(1f),
                                            fontSize = 13.sp,
                                        )
                                        androidx.compose.material3.TextButton(
                                            onClick = { assistant.selectImage(null) },
                                            enabled = !state.isLoading,
                                        ) {
                                            Text("Quitar", color = Muted)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = assistant::generate,
                                    enabled = (state.message.isNotBlank() || state.imageUri != null) && !state.isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color(0xFF393142),
                                    ),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if ((state.message.isNotBlank() || state.imageUri != null) && !state.isLoading) {
                                                    Brush.horizontalGradient(listOf(Violet, Pink))
                                                } else {
                                                    Brush.horizontalGradient(listOf(Color(0xFF393142), Color(0xFF393142)))
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state.isLoading) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("✦", color = Color.White, fontSize = 20.sp)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Crear con IA", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    "El texto y la imagen se envían a Gemini; IVANLIGO no conserva la imagen.",
                                    color = Muted,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }
                    if (state.error != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF391D2A)),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(
                                    state.error,
                                    color = Color(0xFFFFB6C8),
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    if (state.alternatives.isNotEmpty()) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Tus opciones", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text("✦", color = Pink, fontSize = 19.sp)
                            }
                        }
                        itemsIndexed(state.alternatives) { index, text ->
                            ResponseCard(
                                index = index,
                                text = text,
                                mode = selectedMode.id,
                                onCopy = { clipboard.setText(AnnotatedString(text)) },
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Conexiones reales, ", color = Muted, fontSize = 12.sp)
                            Text("sin perder tu esencia.", color = Color(0xFFFF9BC9), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onHistory: () -> Unit, historyOpen: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 18.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ivanligo_logo),
            contentDescription = "Logotipo IVANLIGO AI",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(82.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("Tu asistente", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("CONVERSACIONES CON INTENCIÓN", color = Muted, fontSize = 9.sp, letterSpacing = 0.6.sp)
        }
        IconButton(
            onClick = onHistory,
            modifier = Modifier.semantics {
                contentDescription = if (historyOpen) "Cerrar historial" else "Ver historial"
            },
        ) {
            Text("◷", color = if (historyOpen) Pink else Muted, fontSize = 23.sp)
        }
    }
}

@Composable
private fun ResponseCard(index: Int, text: String, mode: String, onCopy: () -> Unit) {
    val labels = when (mode) {
        "reply" -> listOf("Natural", "Coqueta", "Romántica")
        "analyzer" -> listOf("Análisis")
        "corrector" -> listOf("Texto corregido")
        else -> listOf("Opción 1", "Opción 2", "Opción 3")
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (index == 1) Pink else Violet),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    labels.getOrElse(index) { "Opción ${index + 1}" },
                    color = Color(0xFFFFA9D0),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(34.dp).semantics { contentDescription = "Copiar respuesta" },
                ) {
                    Text("▢", color = Muted, fontSize = 19.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(text, color = Color(0xFFF4EFF8), fontSize = 15.sp, lineHeight = 23.sp)
        }
    }
}

@Composable
private fun HistoryContent(entries: List<HistoryEntry>, onSelect: (HistoryEntry) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Tu historial", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Guardado solo en este dispositivo", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))
        if (entries.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Text("Tus respuestas generadas aparecerán aquí.", color = Muted, modifier = Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(entries, key = { _, entry -> entry.id }) { _, entry ->
                    val modeName = modes.firstOrNull { it.id == entry.mode }?.title ?: "Conversación"
                    Card(
                        onClick = { onSelect(entry) },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(modeName, color = Color(0xFFFFA9D0), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.createdAt)),
                                    color = Muted,
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                entry.input,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
