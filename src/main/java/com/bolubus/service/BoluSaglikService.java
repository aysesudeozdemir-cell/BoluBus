package com.bolubus.service;

import com.bolubus.model.SaglikKurumu;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BoluSaglikService {

    private static final Logger log = LoggerFactory.getLogger(BoluSaglikService.class);

    private static final String ECZANE_URL = "https://seobit.org.tr/nobetci-eczaneler";
    private static final ZoneId TR = ZoneId.of("Europe/Istanbul");
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter SAAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final Duration CANLI_OMUR = Duration.ofHours(3);
    private static final Duration DENEME_ARALIGI = Duration.ofMinutes(10);

    // Yedek verinin geçerli olduğu gün (seobit.org.tr'den alınan son kayıt)
    private static final LocalDate YEDEK_GUNU = LocalDate.of(2026, 12, 13);

    private static final double BOLU_ENLEM = 40.7360;
    private static final double BOLU_BOYLAM = 31.6061;

    private static final Pattern BASLIK = Pattern.compile("<h[2-6][^>]*>(.*?)</h[2-6]>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern ANCHOR = Pattern.compile("<a\\b[^>]*>.*?</a>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern TEL = Pattern.compile("tel:\\s*([0-9+ ]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern HARITA = Pattern.compile("q=(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern NOBET = Pattern.compile(
            "(\\d{2}\\.\\d{2}\\.\\d{4})\\s+(\\d{1,2}:\\d{2})\\s*/\\s*(\\d{2}\\.\\d{2}\\.\\d{4})\\s+(\\d{1,2}:\\d{2})");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final List<SaglikKurumu> hastaneler = hazirlaHastaneler();
    private final List<SaglikKurumu> aileSagligi = hazirlaAileSagligi();

    private List<SaglikKurumu> eczaneOnbellek = new ArrayList<>();
    private LocalDate onbellekGunu;
    private Instant sonBasari;
    private Instant sonDeneme;
    private boolean canli = false;
    private String durumMetni = "Nöbetçi eczane verisi henüz yüklenmedi.";

    @PostConstruct
    void isit() {
        Thread t = new Thread(() -> {
            try {
                getNobetciEczaneler();
            } catch (Exception e) {
                log.warn("Nöbetçi eczane ön yüklemesi başarısız: {}", e.toString());
            }
        }, "saglik-isinma");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------ genel API

    public List<SaglikKurumu> getTumKurumlar() {
        List<SaglikKurumu> hepsi = new ArrayList<>(hastaneler);
        hepsi.addAll(getNobetciEczaneler());
        hepsi.addAll(aileSagligi);
        return hepsi;
    }

    public synchronized List<SaglikKurumu> getNobetciEczaneler() {
        LocalDate bugun = LocalDate.now(TR);
        Instant simdi = Instant.now();

        boolean ilkYukleme = eczaneOnbellek.isEmpty();
        boolean gunDegisti = !bugun.equals(onbellekGunu);
        boolean canliEskidi = canli && sonBasari != null
                && Duration.between(sonBasari, simdi).compareTo(CANLI_OMUR) > 0;
        boolean denemeUygun = sonDeneme == null
                || Duration.between(sonDeneme, simdi).compareTo(DENEME_ARALIGI) > 0;

        if (ilkYukleme || ((gunDegisti || canliEskidi || !canli) && denemeUygun)) {
            yenile(bugun);
        }
        return List.copyOf(eczaneOnbellek);
    }

    public synchronized String getEczaneDurumMetni() {
        return durumMetni;
    }

    public synchronized boolean isEczaneCanli() {
        return canli;
    }

    // ------------------------------------------------------------------ canlı veri

    private void yenile(LocalDate bugun) {
        sonDeneme = Instant.now();
        try {
            List<SaglikKurumu> liste = canliCek();
            if (liste.isEmpty()) {
                throw new IllegalStateException(
                        "Merkez için nöbetçi eczane bulunamadı (sayfa yapısı değişmiş olabilir).");
            }
            eczaneOnbellek = new ArrayList<>(liste);
            onbellekGunu = bugun;
            sonBasari = sonDeneme;
            canli = true;
            durumMetni = "Canlı veri · seobit.org.tr · " + bugun.format(TARIH)
                    + " · güncelleme " + LocalTime.now(TR).format(SAAT);
            log.info("Nöbetçi eczaneler canlı çekildi: {} kayıt", liste.size());
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("Nöbetçi eczane verisi çekilemedi: {}", e.toString());
            if (canli && bugun.equals(onbellekGunu) && !eczaneOnbellek.isEmpty()) {
                // Bugün zaten canlı veri alınmıştı, onu korumaya devam et.
                return;
            }
            eczaneOnbellek = new ArrayList<>(yedekEczaneler(bugun));
            onbellekGunu = bugun;
            canli = false;
            durumMetni = "⚠ Canlı veriye ulaşılamadı, yedek veri gösteriliyor ("
                    + YEDEK_GUNU.format(TARIH) + " kaydı). Güncel liste: seobit.org.tr";
        }
    }

    private List<SaglikKurumu> canliCek() throws Exception {
        HttpRequest istek = HttpRequest.newBuilder(URI.create(ECZANE_URL))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0")
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "tr-TR,tr;q=0.9")
                .GET()
                .build();
        HttpResponse<String> cevap = http.send(istek, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (cevap.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + cevap.statusCode());
        }
        return ayristir(cevap.body());
    }

    private List<SaglikKurumu> ayristir(String html) {
        List<SaglikKurumu> sonuc = new ArrayList<>();
        List<int[]> konumlar = new ArrayList<>();
        List<String> basliklar = new ArrayList<>();

        Matcher h = BASLIK.matcher(html);
        while (h.find()) {
            konumlar.add(new int[] { h.start(), h.end() });
            basliklar.add(metneCevir(h.group(1)).replaceAll("\\s+", " ").trim());
        }

        for (int i = 0; i < konumlar.size(); i++) {
            int bas = konumlar.get(i)[1];
            int son = (i + 1 < konumlar.size()) ? konumlar.get(i + 1)[0] : html.length();
            String blok = html.substring(bas, son);
            String ad = basliklar.get(i);
            if (ad.isBlank()) {
                continue;
            }

            String metin = metneCevir(ANCHOR.matcher(blok).replaceAll(" "));
            Matcher nm = NOBET.matcher(metin);
            if (!nm.find()) {
                continue; // eczane bloğu değil (çerez, menü vb.)
            }

            List<String> satirlar = new ArrayList<>();
            for (String s : metin.substring(0, nm.start()).split("\n")) {
                String t = s.replaceAll("\\s+", " ").trim();
                if (!t.isEmpty()) {
                    satirlar.add(t);
                }
            }
            if (satirlar.isEmpty()) {
                continue;
            }

            String ilceSatiri = satirlar.get(0);
            if (!ilceSatiri.toUpperCase(TR_LOCALE).startsWith("MERKEZ")) {
                continue; // sadece Bolu Merkez
            }
            List<String> adresParcalari = new ArrayList<>();
            String kalan = ilceSatiri.substring(6).trim();
            if (!kalan.isEmpty()) {
                adresParcalari.add(kalan);
            }
            adresParcalari.addAll(satirlar.subList(1, satirlar.size()));
            String adres = basHarf(String.join(", ", adresParcalari));

            Matcher tm = TEL.matcher(blok);
            String tel = tm.find() ? telBicimle(tm.group(1)) : "";

            double enlem = BOLU_ENLEM;
            double boylam = BOLU_BOYLAM;
            boolean tamKonum = false;
            Matcher hm = HARITA.matcher(blok);
            if (hm.find()) {
                try {
                    enlem = Double.parseDouble(hm.group(1));
                    boylam = Double.parseDouble(hm.group(2));
                    tamKonum = true;
                } catch (NumberFormatException ignored) {
                    // varsayılan merkez koordinatı kullanılır
                }
            }

            String nobetSaati = nm.group(1) + " " + nm.group(2) + " – " + nm.group(3) + " " + nm.group(4);
            String aciklama = "Bugünün nöbetçi eczanesi. Kaynak: Sakarya Eczacı Odası Bolu İl Temsilciliği."
                    + (tamKonum ? "" : " (Harita konumu yaklaşıktır.)");

            SaglikKurumu k = SaglikKurumu.eczane("E-" + slug(ad), basHarf(ad), adres, tel,
                    enlem, boylam, nobetSaati, aciklama, true, false);
            k.withDetay("Merkez", "Bugün Nöbetçi", "", "", "", "Nöbetçi Eczane,Merkez");
            sonuc.add(k);
        }
        return sonuc;
    }

    // ------------------------------------------------------------------ yedek /
    // sabit veri

    private List<SaglikKurumu> yedekEczaneler(LocalDate bugun) {
        boolean gecerli = YEDEK_GUNU.equals(bugun);
        String saat = YEDEK_GUNU.format(TARIH) + " 08:30 – " + YEDEK_GUNU.plusDays(1).format(TARIH) + " 08:30";
        String not = "Yedek veri: canlı kaynağa ulaşılamadı. Güncel liste için seobit.org.tr/nobetci-eczaneler";
        String durum = gecerli ? "Bugün Nöbetçi (yedek veri)" : "Yedek veri, doğrulayın";
        List<SaglikKurumu> l = new ArrayList<>();
        l.add(SaglikKurumu.eczane("E-organik-eczanesi", "Organik Eczanesi",
                "Kılıçarslan Mah. Muhsinyazıcıoğlu Bulvarı No 7/A 13", "0374 202 10 02",
                40.738347, 31.567541, saat, not, gecerli, true)
                .withDetay("Merkez", durum, "", "", "", "Nöbetçi Eczane,Merkez"));
        l.add(SaglikKurumu.eczane("E-irem-eczanesi", "İrem Eczanesi",
                "Sağlık Mah. Dodurga Cad. Kutlu Apt. No:55/E, Özel Çağsu Hast. Karşısı", "0374 222 99 88",
                40.746773, 31.611571, saat, not, gecerli, true)
                .withDetay("Merkez", durum, "", "", "", "Nöbetçi Eczane,Merkez"));
        l.add(SaglikKurumu.eczane("E-stad-eczanesi", "Stad Eczanesi",
                "Karamanlı Mah. Stadyum Cad. 39/A, Stadyum Protokol Girişi Karşısı, Hal Taksi Yanı", "0374 217 05 75",
                40.735322, 31.605778, saat, not, gecerli, true)
                .withDetay("Merkez", durum, "", "", "", "Nöbetçi Eczane,Merkez"));
        return l;
    }

    // NOT: Hastane ve ASM kayıtlarındaki koordinatlar yaklaşıktır; çalışma saatleri
    // ve
    // otobüs hatları tasarım görselindeki örnek değerlerdir. Gerçek verinizle
    // değiştirin.
    private static List<SaglikKurumu> hazirlaHastaneler() {
        List<SaglikKurumu> l = new ArrayList<>();
        l.add(SaglikKurumu.hastane("H-devlet", "Bolu İzzet Baysal Devlet Hastanesi",
                "Sağlık Mah. Hastane Cad., Bolu", "112",
                40.7399, 31.6076,
                "7/24 acil servis. Acil durumlarda 112'yi arayın.")
                .withDetay("Devlet Hastanesi", "Acil 24 Saat Açık",
                        "Poliklinik 08:30 - 17:00 | Acil: 24 Saat Kesintisiz",
                        "Acil Servis & Tüm Birimler Aktif",
                        "Hat 14, Hat 22",
                        "Acil / Poliklinik,Devlet Hastanesi,Merkez"));
        l.add(SaglikKurumu.hastane("H-baibu", "Bolu Abant İzzet Baysal Üniversitesi Hastanesi",
                "Gölköy Kampüsü, Bolu", "112",
                40.7146, 31.5280,
                "7/24 acil servis. Acil durumlarda 112'yi arayın.")
                .withDetay("Üniversite Hastanesi", "Acil 24 Saat Açık",
                        "Poliklinik 08:30 - 17:00 | Acil: 24 Saat Kesintisiz",
                        "Acil Servis & Tüm Birimler Aktif",
                        "Hat 14, Hat 14B",
                        "Acil / Poliklinik,Üniversite Hastanesi,Gölköy"));
        l.add(SaglikKurumu.hastane("H-cagsu", "Özel Çağsu Hastanesi",
                "Sağlık Mah. Dodurga Cad., Bolu", "112",
                40.7470, 31.6120,
                "Özel hastane acil servisi. Acil durumlarda 112'yi arayın.")
                .withDetay("Özel Hastane", "Acil 24 Saat Açık",
                        "Acil: 24 Saat Kesintisiz",
                        "Acil Servis Aktif",
                        "",
                        "Acil / Poliklinik,Özel Hastane,Merkez"));
        return l;
    }

    private static List<SaglikKurumu> hazirlaAileSagligi() {
        List<SaglikKurumu> l = new ArrayList<>();

        l.add(SaglikKurumu.asm("A-karacayir", "Karaçayır Aile Sağlığı Merkezi",
                "Karaçayır, Bolu", "ALO 182",
                40.7305, 31.5895,
                "Randevu için MHRS / ALO 182.")
                .withDetay("Aile Sağlığı", "Açık (08:00 - 17:00)", "Hafta içi 08:00 - 17:00",
                        "", "", "Aile Sağlığı,Merkez"));

        return l;
    }

    // ------------------------------------------------------------------
    // yardımcılar

    private static String metneCevir(String html) {
        String s = html.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", " ");
        s = s.replaceAll("(?i)<br\\s*/?>|</(p|div|li|tr|h[1-6])\\s*>", "\n");
        s = s.replaceAll("(?s)<[^>]*>", " ");
        s = htmlCoz(s);
        return s.replace('\u00A0', ' ').replace("\r", "");
    }

    private static String htmlCoz(String s) {
        Matcher m = Pattern.compile("&#([xX]?[0-9a-fA-F]+);").matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String g = m.group(1);
            String yerine = "?";
            try {
                int cp = (g.startsWith("x") || g.startsWith("X"))
                        ? Integer.parseInt(g.substring(1), 16)
                        : Integer.parseInt(g);
                if (Character.isValidCodePoint(cp)) {
                    yerine = new String(Character.toChars(cp));
                }
            } catch (NumberFormatException ignored) {
                // '?' kalır
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(yerine));
        }
        m.appendTail(sb);
        return sb.toString()
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    private static String basHarf(String s) {
        if (s == null) {
            return "";
        }
        String k = s.toLowerCase(TR_LOCALE);
        StringBuilder sb = new StringBuilder(k.length());
        boolean basta = true;
        for (int i = 0; i < k.length(); i++) {
            char c = k.charAt(i);
            if (basta && Character.isLetter(c)) {
                sb.append(Character.toString(c).toUpperCase(TR_LOCALE));
            } else {
                sb.append(c);
            }
            basta = !Character.isLetterOrDigit(c);
        }
        return sb.toString();
    }

    private static String telBicimle(String ham) {
        String r = ham == null ? "" : ham.replaceAll("[^0-9]", "");
        if (r.length() == 10) {
            r = "0" + r;
        }
        if (r.length() == 11 && r.startsWith("0")) {
            return r.substring(0, 4) + " " + r.substring(4, 7) + " " + r.substring(7, 9) + " " + r.substring(9);
        }
        return r;
    }

    private static String slug(String s) {
        String k = s.toLowerCase(TR_LOCALE)
                .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
                .replace('ö', 'o').replace('ş', 's').replace('ü', 'u');
        k = k.replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return k.isEmpty() ? "eczane" : k;
    }
}