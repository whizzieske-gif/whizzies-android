package com.example.myapplication

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Flashcards from the notes' key terms. "Again" sends a card to the back of the deck. */
@Composable
fun FlashcardsScreen(vm: QuizVm) {
    BackHandler { vm.closeNotes() }
    val terms = vm.notes?.keyTerms.orEmpty()
    var deck by remember(terms) { mutableStateOf(terms) }
    var flipped by remember(terms) { mutableStateOf(false) }
    var known by remember(terms) { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onClick = { vm.closeNotes() }) { Text("← Back") }
            Text("Flashcards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${deck.size} left", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(12.dp))

        when {
            terms.isEmpty() -> Text("No key terms found in these notes.")
            deck.isEmpty() -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎉", fontSize = 56.sp)
                Text("All done!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("You marked $known of ${terms.size} cards as known.")
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.closeNotes() }) { Text("Back to Home") }
            }
            else -> {
                val card = deck.first()
                WzCard(
                    Modifier.fillMaxWidth().weight(1f), onClick = { flipped = !flipped },
                    container = if (flipped) WzWhite else listOf(Color(0xFFE3ECF8), Color(0xFFE2F1E8), Color(0xFFFBF0D6))[deck.size % 3]
                ) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (flipped) "Meaning" else "Term",
                            style = MaterialTheme.typography.labelMedium, color = WzPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (flipped) card.meaning else card.term,
                            style = if (flipped) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                        )
                        if (flipped) {
                            Spacer(Modifier.height(14.dp))
                            TermPicture(card.term, vm.notes?.title.orEmpty())
                        }
                        if (!flipped) {
                            Spacer(Modifier.height(16.dp))
                            Text("Tap the card to flip", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (flipped) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { deck = deck.drop(1) + card; flipped = false },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text("Again") }
                        Button(
                            onClick = { known++; deck = deck.drop(1); flipped = false },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text("Got it") }
                    }
                } else {
                    Spacer(Modifier.height(50.dp))
                }
            }
        }
    }
}
