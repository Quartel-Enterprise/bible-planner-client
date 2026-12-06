package com.quare.bibleplanner.feature.read.presentation.listening.model

/*
 * Why: the mini player's controls, which the reader and the root's mini player over every other screen both send; a
 * reader event too, so the reader's ViewModel keeps handling them as before.
 */
sealed interface ListeningMiniPlayerUiEvent : ReadListeningUiEvent
