package com.ainalluna.michimusica.lyrics

/**
 * Decide si la pantalla debe permanecer encendida mientras se lee la letra.
 * Solo mientras la pantalla Letra está abierta y la canción suena: en pausa o al
 * cerrar Letra vuelve el apagado normal del sistema para no gastar batería.
 */
fun keepScreenOnForLyrics(lyricsOpen: Boolean, playing: Boolean): Boolean = lyricsOpen && playing
