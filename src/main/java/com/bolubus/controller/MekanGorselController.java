package com.bolubus.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

@RestController
public class MekanGorselController {

    @GetMapping("/gorsel")
    public ResponseEntity<Resource> gorselGetir(@RequestParam("ad") String ad) {
        if (ad == null || ad.contains("..") || ad.contains("/") || ad.contains("\\")) {
            return ResponseEntity.badRequest().build();
        }

        // 1. Önce classpath (src/main/resources/static/images/mekanlar/) altında ara
        Resource kaynak = new ClassPathResource("static/images/mekanlar/" + ad);
        if (!kaynak.exists()) {
            // 2. Alternatif olarak static/images/saglik/ altında ara
            kaynak = new ClassPathResource("static/images/saglik/" + ad);
        }
        if (!kaynak.exists()) {
            // 3. Çalışma dizininden doğrudan dosya yoluna bak
            Path dosya = Paths.get("src/main/resources/static/images/mekanlar", ad);
            if (!Files.exists(dosya)) {
                dosya = Paths.get("src/main/resources/static/images/saglik", ad);
            }
            if (Files.exists(dosya)) {
                try {
                    kaynak = new UrlResource(dosya.toUri());
                } catch (Exception ignored) {
                }
            }
        }

        if (kaynak == null || !kaynak.exists()) {
            return ResponseEntity.notFound().build();
        }

        String kucuk = ad.toLowerCase(Locale.ROOT);
        MediaType tur = MediaType.IMAGE_JPEG;
        if (kucuk.endsWith(".png")) {
            tur = MediaType.IMAGE_PNG;
        } else if (kucuk.endsWith(".webp")) {
            tur = MediaType.parseMediaType("image/webp");
        } else if (kucuk.endsWith(".mp4")) {
            tur = MediaType.parseMediaType("video/mp4");
        }

        return ResponseEntity.ok()
                .contentType(tur)
                .body(kaynak);
    }
}