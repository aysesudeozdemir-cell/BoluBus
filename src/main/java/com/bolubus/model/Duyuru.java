package com.bolubus.model;

/** kategori: hava, sefer, belediye, yol | onem: acil, hava, sefer, belediye */
public record Duyuru(
        String baslik,
        String metin,
        String kategori,
        String onem,
        String tarih,
        String kaynak,
        String link) {
}