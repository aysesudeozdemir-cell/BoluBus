package com.bolubus.service;

import com.bolubus.model.Mekan;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BoluKesfetService {

    private static final Logger log = LoggerFactory.getLogger(BoluKesfetService.class);

    private static final ZoneId TR = ZoneId.of("Europe/Istanbul");
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter GUN_TARIH = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", TR_LOCALE);
    private static final DateTimeFormatter SAAT_BICIM = DateTimeFormatter.ofPattern("HH:mm");

    private static final String BILETIX_MEKAN_URL = "https://www.biletix.com/mekan/140V2/DIGER/tr";
    private static final String BILETIX_GRUP_URL = "https://www.biletix.com/etkinlik-grup/307421292/TURKIYE/tr/6-45-kk-bolu-etkinlikleri";
    private static final String ETKINLIK_IO_URL = "https://etkinlik.io/bolu";

    private static final String NFKM_AD = "Bolu Belediyesi Necip Fazıl Kültür Merkezi";
    private static final String KK_AD = "6:45 KK Bolu";

    private static final Duration ONBELLEK_OMRU = Duration.ofHours(1);
    private static final Duration DENEME_ARALIGI = Duration.ofMinutes(10);
    private static final int MAKS_ETKINLIK = 40;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Pattern ANCHOR = Pattern.compile("<a\\b([^>]*)>(.*?)</a>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern HREF = Pattern.compile("href\\s*=\\s*[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ETK_YOL = Pattern.compile(
            "/etkinlik/([A-Za-z0-9]+)/[A-Za-z]+/tr/([a-z0-9-]+?)-(\\d{2})-(\\d{2})-(\\d{4})(?:-[a-z0-9-]+)?(?:[?#].*)?$");
    private static final Pattern SAAT_RE = Pattern.compile("schedule\\s*(\\d{1,2}:\\d{2})");
    private static final Pattern FIYAT_RE = Pattern.compile("local_offer\\s*([0-9.,]+)\\s*₺");
    private static final Pattern GUN_AY_BASI = Pattern.compile(
            "^\\d{1,2}\\s*(Ocak|Şubat|Mart|Nisan|Mayıs|Haziran|Temmuz|Ağustos|Eylül|Ekim|Kasım|Aralık)\\s*",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern LD_JSON = Pattern.compile(
            "<script[^>]*application/ld\\+json[^>]*>(.*?)</script>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final List<Mekan> tarihiMekanlar = hazirlaTarihi();
    private final List<Mekan> yemeMekanlar = hazirlaYeme();
    private final List<Mekan> dogaMekanlar = hazirlaDoga();
    private final List<Mekan> yedekEtkinlikler = hazirlaYedekEtkinlikler();
    private final Map<String, Mekan> yedekIndeks = yedekIndeksiOlustur();

    private List<Mekan> etkinlikler = new ArrayList<>();
    private boolean yuklendi = false;
    private LocalDate onbellekGunu;
    private Instant sonBasari;
    private Instant sonDeneme;
    private boolean canli = false;
    private String durumMetni = "Etkinlik verisi henüz yüklenmedi.";

    @PostConstruct
    void isit() {
        Thread t = new Thread(() -> {
            try {
                getEtkinlikler();
            } catch (Exception e) {
                log.warn("Etkinlik ön yüklemesi başarısız: {}", e.toString());
            }
        }, "kesfet-isinma");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------ genel API

    public List<Mekan> getTumMekanlar() {
        List<Mekan> hepsi = new ArrayList<>(tarihiMekanlar);
        hepsi.addAll(yemeMekanlar);
        hepsi.addAll(getEtkinlikler());
        hepsi.addAll(dogaMekanlar);
        return hepsi;
    }

    public synchronized List<Mekan> getEtkinlikler() {
        LocalDate bugun = LocalDate.now(TR);
        Instant simdi = Instant.now();

        boolean gunDegisti = !bugun.equals(onbellekGunu);
        boolean eskidi = sonBasari != null && Duration.between(sonBasari, simdi).compareTo(ONBELLEK_OMRU) > 0;
        boolean denemeUygun = sonDeneme == null
                || Duration.between(sonDeneme, simdi).compareTo(DENEME_ARALIGI) > 0;

        if (!yuklendi || ((gunDegisti || eskidi || !canli) && denemeUygun)) {
            yenile(bugun);
        }
        return List.copyOf(etkinlikler);
    }

    public synchronized String getEtkinlikDurumMetni() {
        return durumMetni;
    }

    public synchronized boolean isEtkinlikCanli() {
        return canli;
    }

    // ------------------------------------------------------------------ canlı
    // etkinlik çekme

    private void yenile(LocalDate bugun) {
        sonDeneme = Instant.now();
        Map<String, Mekan> toplam = new LinkedHashMap<>();
        List<String> kaynaklar = new ArrayList<>();

        biletixDene(BILETIX_MEKAN_URL, NFKM_AD, "Biletix · Necip Fazıl KM", bugun, toplam, kaynaklar);
        biletixDene(BILETIX_GRUP_URL, null, "Biletix · 6:45 KK Bolu", bugun, toplam, kaynaklar);

        if (kaynaklar.isEmpty()) {
            etkinlikIoDene(bugun, toplam, kaynaklar);
        }

        if (!kaynaklar.isEmpty()) {
            List<Mekan> liste = new ArrayList<>(toplam.values());
            liste.sort(Comparator.comparing(Mekan::getSiralama));
            if (liste.size() > MAKS_ETKINLIK) {
                liste = new ArrayList<>(liste.subList(0, MAKS_ETKINLIK));
            }
            etkinlikler = liste;
            yuklendi = true;
            onbellekGunu = bugun;
            sonBasari = sonDeneme;
            canli = true;
            durumMetni = liste.isEmpty()
                    ? "Canlı veri · " + String.join(" + ", kaynaklar) + " · yaklaşan etkinlik bulunamadı"
                    : "Canlı veri · " + String.join(" + ", kaynaklar) + " · "
                            + LocalTime.now(TR).format(SAAT_BICIM) + " güncellemesi";
            log.info("Etkinlikler canlı çekildi: {} kayıt ({})", liste.size(), kaynaklar);
        } else {
            if (canli && bugun.equals(onbellekGunu)) {
                return; // bugün zaten canlı veri alınmıştı, onu koru
            }
            etkinlikler = new ArrayList<>(yedekEtkinlikler);
            yuklendi = true;
            onbellekGunu = bugun;
            canli = false;
            durumMetni = "⚠ Canlı etkinlik verisine ulaşılamadı, yedek liste gösteriliyor "
                    + "(14 Aralık haftası). Güncel liste: biletix.com";
            log.warn("Etkinlik kaynaklarına ulaşılamadı, yedek liste kullanılıyor.");
        }
    }

    private void biletixDene(String url, String sabitMekan, String etiket, LocalDate bugun,
            Map<String, Mekan> toplam, List<String> kaynaklar) {
        try {
            String html = getir(url);
            int[] bulunan = new int[1];
            List<Mekan> liste = biletixAyristir(html, sabitMekan, bugun, bulunan);
            if (bulunan[0] == 0) {
                log.warn(
                        "{} sayfasında etkinlik bağlantısı bulunamadı (sayfa yapısı değişmiş veya engellenmiş olabilir)",
                        url);
                return;
            }
            for (Mekan m : liste) {
                toplam.putIfAbsent(m.getId(), m);
            }
            kaynaklar.add(etiket);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("Biletix kaynağı alınamadı ({}): {}", url, e.toString());
        }
    }

    private void etkinlikIoDene(LocalDate bugun, Map<String, Mekan> toplam, List<String> kaynaklar) {
        try {
            String html = getir(ETKINLIK_IO_URL);
            List<Mekan> liste = etkinlikIoAyristir(html, bugun);
            if (liste.isEmpty()) {
                log.warn("etkinlik.io/bolu sayfasında etkinlik verisi bulunamadı");
                return;
            }
            for (Mekan m : liste) {
                toplam.putIfAbsent(m.getId(), m);
            }
            kaynaklar.add("etkinlik.io");
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("etkinlik.io alınamadı: {}", e.toString());
        }
    }

    private String getir(String url) throws Exception {
        HttpRequest istek = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(12))
                .header("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "tr-TR,tr;q=0.9,en;q=0.8")
                .GET()
                .build();
        HttpResponse<String> cevap = http.send(istek, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (cevap.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + cevap.statusCode() + " (" + url + ")");
        }
        return cevap.body();
    }

    // ------------------------------------------------------------------ Biletix
    // ayrıştırma

    private List<Mekan> biletixAyristir(String html, String sabitMekan, LocalDate bugun, int[] toplamBulunan) {
        Map<String, Mekan> sonuc = new LinkedHashMap<>();
        Matcher am = ANCHOR.matcher(html);
        while (am.find()) {
            Matcher hm = HREF.matcher(am.group(1));
            if (!hm.find()) {
                continue;
            }
            String href = htmlCoz(hm.group(1));
            Matcher ym = ETK_YOL.matcher(href);
            if (!ym.find()) {
                continue;
            }
            String kod = ym.group(1);
            String slugAd = ym.group(2);
            LocalDate tarih;
            try {
                tarih = LocalDate.of(Integer.parseInt(ym.group(5)),
                        Integer.parseInt(ym.group(4)), Integer.parseInt(ym.group(3)));
            } catch (DateTimeException | NumberFormatException e) {
                continue;
            }
            toplamBulunan[0]++;
            if (tarih.isBefore(bugun) || sonuc.containsKey("ET-" + kod)) {
                continue;
            }

            String link = href.startsWith("http") ? href
                    : "https://www.biletix.com" + (href.startsWith("/") ? "" : "/") + href;
            String duz = duzMetin(am.group(2));

            int kes = ilkIndeks(duz, "Satışta", "Tükendi", "Satış", "calendar_month", "local_offer",
                    "Satın Al", "Avantajlı");
            String onSoz = kes > 0 ? duz.substring(0, kes).trim() : (kes == 0 ? "" : duz);
            if (sabitMekan == null) {
                onSoz = GUN_AY_BASI.matcher(onSoz).replaceFirst("").trim();
            }
            String baslik = tekrariKaldir(onSoz);
            if (baslik.isBlank() || baslik.length() > 120) {
                baslik = basHarf(slugAd.replace('-', ' '));
            }

            String mekan = sabitMekan;
            if (mekan == null) {
                String m = kes >= 0 ? duz.substring(kes) : "";
                m = m.replaceFirst("^(Satışta|Tükendi|Satış)\\s*", "");
                int kes2 = ilkIndeks(m, "local_offer", "Satın Al", "₺", "Avantajlı", "chevron");
                if (kes2 >= 0) {
                    m = m.substring(0, kes2);
                }
                m = m.replace(", Bolu", "").trim();
                mekan = (m.isBlank() || m.length() > 80) ? KK_AD : m;
            }

            String saat = "";
            Matcher sm = SAAT_RE.matcher(duz);
            if (sm.find()) {
                saat = saatDuzelt(sm.group(1));
            }
            String fiyat = "";
            Matcher fm = FIYAT_RE.matcher(duz);
            if (fm.find()) {
                fiyat = fm.group(1) + " ₺'den itibaren";
            }
            String durum = duz.contains("Tükendi") ? "Biletler tükendi"
                    : (duz.contains("Satışta") ? "Biletix'te satışta" : "Biletix");

            Mekan e = etkinlikOlustur("ET-" + kod, baslik, tarih, saat, mekan, fiyat, durum, link, true);
            sonuc.put(e.getId(), e);
        }
        return new ArrayList<>(sonuc.values());
    }

    // ------------------------------------------------------------------
    // etkinlik.io (JSON-LD, en iyi çaba)

    private List<Mekan> etkinlikIoAyristir(String html, LocalDate bugun) {
        List<Mekan> sonuc = new ArrayList<>();
        Matcher lm = LD_JSON.matcher(html);
        while (lm.find()) {
            try {
                JsonNode kok = MAPPER.readTree(lm.group(1).trim());
                ldTopla(kok, sonuc, bugun, 0);
            } catch (Exception ignored) {
                // bozuk JSON-LD bloğu atlanır
            }
        }
        return sonuc;
    }

    private void ldTopla(JsonNode n, List<Mekan> out, LocalDate bugun, int derinlik) {
        if (n == null || derinlik > 6) {
            return;
        }
        if (n.isArray()) {
            for (JsonNode c : n) {
                ldTopla(c, out, bugun, derinlik + 1);
            }
            return;
        }
        if (!n.isObject()) {
            return;
        }
        if (n.path("@type").toString().contains("Event") && n.hasNonNull("name") && n.hasNonNull("startDate")) {
            Mekan m = ldEtkinlik(n, bugun);
            if (m != null) {
                out.add(m);
            }
        }
        String[] alanlar = { "@graph", "itemListElement", "item", "event", "events", "mainEntity" };
        for (String a : alanlar) {
            if (n.has(a)) {
                ldTopla(n.get(a), out, bugun, derinlik + 1);
            }
        }
    }

    private Mekan ldEtkinlik(JsonNode n, LocalDate bugun) {
        String bas = n.path("startDate").asText("");
        if (bas.length() < 10) {
            return null;
        }
        LocalDate tarih;
        try {
            tarih = LocalDate.parse(bas.substring(0, 10));
        } catch (Exception e) {
            return null;
        }
        if (tarih.isBefore(bugun)) {
            return null;
        }
        String saat = "";
        if (bas.length() >= 16 && bas.charAt(10) == 'T') {
            saat = bas.substring(11, 16);
            if ("00:00".equals(saat)) {
                saat = "";
            }
        }
        String ad = n.path("name").asText("").trim();
        if (ad.isEmpty()) {
            return null;
        }
        String mekan = n.path("location").path("name").asText("Bolu");
        String link = n.path("url").asText("");
        return etkinlikOlustur("EI-" + slug(ad) + "-" + tarih, ad, tarih, saat, mekan, "",
                "etkinlik.io", link, true);
    }

    // ------------------------------------------------------------------ etkinlik
    // nesnesi

    private Mekan etkinlikOlustur(String id, String baslik, LocalDate tarih, String saat, String mekan,
            String fiyat, String durum, String link, boolean canliVeri) {
        String sg = slug(baslik);
        Mekan yedek = yedekIndeks.get(sg);
        String aciklama = "";
        if (yedek != null && yedek.getSiralama().startsWith(tarih.toString())) {
            aciklama = yedek.getAciklama();
            if (saat.isEmpty() && yedek.getSiralama().length() >= 16) {
                saat = yedek.getSiralama().substring(11, 16);
            }
        }
        if (aciklama.isEmpty()) {
            aciklama = baslik + ", " + tarih.format(GUN_TARIH) + " tarihinde " + mekan
                    + " mekânında. Bilet ve güncel bilgi için etkinlik sayfasını ziyaret edin.";
        }
        String ozet = etkinlikOzeti(tarih, saat);
        double[] k = venueKonum(mekan);
        return new Mekan(id, Mekan.ETKINLIK, baslik)
                .bolge(mekan)
                .ozet(ozet)
                .aciklama(aciklama)
                .adres(venueAdres(mekan))
                .saat(ozet)
                .ucret(fiyat)
                .link(link)
                .durum(durum)
                .etiketler("Etkinlik," + mekan)
                .siralama(tarih + " " + (saat.isEmpty() ? "23:59" : saat))
                .canli(canliVeri)
                .konum(k[0], k[1], k[2] > 0);
    }

    private static String etkinlikOzeti(LocalDate tarih, String saat) {
        return tarih.format(GUN_TARIH) + (saat == null || saat.isEmpty() ? "" : " • " + saat);
    }

    private static double[] venueKonum(String mekan) {
        String m = mekan.toLowerCase(TR_LOCALE);
        if (m.contains("necip")) {
            return new double[] { 40.739655, 31.609013, 0 }; // Biletix mekan sayfasındaki koordinat
        }
        return new double[] { 40.7360, 31.6061, 1 }; // kesin koordinat bilinmiyor, şehir merkezi
    }

    private static String venueAdres(String mekan) {
        String m = mekan.toLowerCase(TR_LOCALE);
        if (m.contains("necip")) {
            return "Büyükcami, İzzet Baysal Cd., 14100 Merkez/Bolu";
        }
        if (m.contains("6:45")) {
            return "Paşaköy, 14100 Bolu Merkez/Bolu";
        }
        if (m.contains("koru")) {
            return "Koru Hotel Bolu Spa & Convention, Bolu";
        }
        return "Bolu";
    }

    // ------------------------------------------------------------------ yedek
    // etkinlikler (txt dosyasından)

    private List<Mekan> hazirlaYedekEtkinlikler() {
        List<Mekan> l = new ArrayList<>();
        String yedekDurum = "Yedek veri";

        l.add(yedekEtkinlik("ET-5BR10", "Aşk Listesi", LocalDate.of(2026, 12, 14), "20:00", NFKM_AD,
                "Kahkaha garantili komedi oyunu “Aşk Listesi”, Serkan Üstüner rejisiyle Sevinç Erbulak, "
                        + "Hakan Bilgin ve Yosi Mizrahi’yi aynı sahnede buluşturuyor. 25. Direklerarası "
                        + "Seyirci Ödülleri’nde Yılın Komedi Yapımı seçildi.",
                "https://www.biletix.com/etkinlik/5BR10/DIGER/tr/ask-listesi-14-12-2026-bolu", yedekDurum));
        l.add(yedekEtkinlik("ET-5RSB3", "7 Kocalı Hürmüz", LocalDate.of(2026, 12, 16), "19:30", NFKM_AD,
                "Türk komedya geleneğinin efsane hikâyesi “7 Kocalı Hürmüz” seyircisiyle buluşuyor.",
                "https://www.biletix.com/etkinlik/5RSB3/DIGER/tr/7-kocali-hurmuz-16-12-2026-bolu", yedekDurum));
        l.add(yedekEtkinlik("ET-5MS50", "Üstün Dökmen ile Küçük Şeyler", LocalDate.of(2026, 12, 17), "20:00", NFKM_AD,
                "Prof. Dr. Üstün Dökmen evde, iş yerinde ve sokakta küçük şeyleri anlatıyor: "
                        + "küçük şeyleri doğru yorumlayarak yaşam kalitemizi nasıl artırabiliriz?",
                "https://www.biletix.com/etkinlik/5MS50/DIGER/tr/ustun-dokmen-ile-kucuk-seyler-17-12-2026-bolu",
                yedekDurum));
        l.add(yedekEtkinlik("ET-5EN06", "Kobra Murat ile Roman Gecesi", LocalDate.of(2026, 12, 19), "21:00", KK_AD,
                "Kobra Murat ile Roman Gecesi sizlerle buluşuyor. Göbek atmaya hazır olun!",
                "https://www.biletix.com/etkinlik/5EN06/TURKIYE/tr/kobra-murat-ile-roman-gecesi-19-12-2026-bolu",
                yedekDurum));
        l.add(yedekEtkinlik("ET-yedek-motive", "Motive", LocalDate.of(2026, 12, 20), "20:30",
                "Koru Hotel Bolu Spa & Convention",
                "Motive, Koru Hotel Bolu Spa & Convention Sahnesi’nin enerjisi yüksek atmosferinde "
                        + "dinleyicileriyle buluşuyor.",
                "", yedekDurum));
        return l;
    }

    private Mekan yedekEtkinlik(String id, String ad, LocalDate tarih, String saat, String mekan,
            String aciklama, String link, String durum) {
        String ozet = etkinlikOzeti(tarih, saat);
        double[] k = venueKonum(mekan);
        return new Mekan(id, Mekan.ETKINLIK, ad)
                .bolge(mekan)
                .ozet(ozet)
                .aciklama(aciklama)
                .adres(venueAdres(mekan))
                .saat(ozet)
                .link(link)
                .durum(durum)
                .etiketler("Etkinlik," + mekan)
                .siralama(tarih + " " + saat)
                .konum(k[0], k[1], k[2] > 0);
    }

    private Map<String, Mekan> yedekIndeksiOlustur() {
        Map<String, Mekan> m = new HashMap<>();
        for (Mekan e : yedekEtkinlikler) {
            m.put(slug(e.getAd()), e);
        }
        return m;
    }

    // ------------------------------------------------------------------ sabit
    // veriler

    // NOT: Koordinatlar yaklaşıktır (yaklasik=true); sayfada "konum yaklaşıktır"
    // uyarısı çıkar ve
    // Google Haritalar bağlantısı mekân adıyla arama yapar. Kesin koordinatlarınız
    // varsa
    // konum(enlem, boylam, false) şeklinde güncelleyebilirsiniz.

    private static List<Mekan> hazirlaTarihi() {
        List<Mekan> l = new ArrayList<>();

        l.add(new Mekan("T-buyuk-cami", Mekan.TARIHI, "Büyük Cami (Yıldırım Bayezit Camii)")
                .bolge("Merkez")
                .ozet("Çifte minareli, tek kubbeli • 1382")
                .aciklama("Yıldırım Bayezit tarafından 1382 yılında yaptırılmış, 1899 yılında yanan caminin yerine "
                        + "şimdiki cami yapılmıştır. Çifte minareli, tek kubbeli olan caminin iç mekânında nakış işi "
                        + "iç süslemeleri ilgi çekicidir.")
                .adres("Büyükcami Mah., İzzet Baysal Cd., Merkez/Bolu")
                .etiketler("Cami,Osmanlı,Merkez")
                .konum(40.7393, 31.6086, true));

        l.add(new Mekan("T-kadi-cami", Mekan.TARIHI, "Kadı Camii")
                .bolge("Merkez")
                .ozet("Kündekâri kapısıyla ünlü • 1499")
                .aciklama("1499 yılında Demirtaş Paşa’nın oğlu Mehmet Bey tarafından yaptırılmıştır. Kesme taştan "
                        + "yapılan caminin ahşap dış kapısı, kündekâri işçiliğinin ince örneklerinden biridir.")
                .adres("Merkez, Bolu")
                .etiketler("Cami,Kündekâri,Merkez")
                .konum(40.7388, 31.6068, true));

        l.add(new Mekan("T-saraçhane-imaret", Mekan.TARIHI, "Saraçhane & İmaret Camileri")
                .bolge("Merkez")
                .ozet("Saraçhane (1750) ve İmaret (16. yy) camileri")
                .aciklama("Saraçhane Camisi, kitabesine göre 1750 yılında Silahtar Mustafa Ağa tarafından "
                        + "yaptırılmıştır. İmaret Camisi ise 16. yüzyılda Şemsi Ahmet Paşa tarafından yaptırılmıştır. "
                        + "İkisi de il merkezindedir.")
                .adres("Merkez, Bolu")
                .etiketler("Cami,Osmanlı,Merkez")
                .konum(40.7396, 31.6103, true));

        l.add(new Mekan("T-orta-hamam", Mekan.TARIHI, "Orta Hamam")
                .bolge("Merkez")
                .ozet("Çifte hamam • 1389")
                .aciklama("1389 yılında Yıldırım Bayezit tarafından yaptırılmıştır. Çifte hamam tarzındaki yapının "
                        + "iç mekânlarında zengin süslemeler vardır. 1993 yılında restore edilmiş, mimarı Ömer bin "
                        + "İbrahim’dir.")
                .adres("Merkez, Bolu")
                .etiketler("Hamam,Osmanlı,Merkez")
                .konum(40.7391, 31.6098, true));

        l.add(new Mekan("T-tashanlar", Mekan.TARIHI, "Yukarı & Aşağı Taşhan")
                .bolge("Merkez")
                .ozet("Yukarı Taşhan (1804) & Aşağı Taşhan (1750)")
                .aciklama("Büyükcami Mahallesi’ndeki Yukarı Taşhan 1804’te yapılmıştır; iki katlı, açık avlulu ve "
                        + "30 odalıdır, bugün iş merkezi olarak kullanılır. Güneyindeki Aşağı Taşhan ise 1750’de "
                        + "Emin Ağa tarafından kesme taştan yaptırılmıştır.")
                .adres("Büyükcami Mah., Merkez/Bolu")
                .etiketler("Han,Çarşı,Merkez")
                .konum(40.7389, 31.6078, true));

        l.add(new Mekan("T-ilica-cami", Mekan.TARIHI, "Ilıca Camisi")
                .bolge("Karacasu")
                .ozet("Karacasu'da 1510–1511 yapımı cami")
                .aciklama("Şehir merkezine 5 km mesafedeki Karacasu sınırları içindedir. Kitabesine göre cami, "
                        + "1510–1511 yıllarında İsfendiyaroğlu Musa Paşa tarafından yaptırılmıştır.")
                .adres("Karacasu, Merkez/Bolu")
                .etiketler("Cami,Osmanlı,Karacasu")
                .konum(40.7150, 31.5850, true));

        l.add(new Mekan("T-tokadi-hayreddin", Mekan.TARIHI, "Tokadi Hayreddin Türbesi")
                .bolge("Elmalık Köyü")
                .ozet("Asırlık ağaçlar arasında türbe • 1535")
                .aciklama("Tasavvuf kaynaklarının 1535 yılında vefat ettiğini kaydettiği Tokadi Hayreddin’in türbesi, "
                        + "il merkezinin 13 km batısında Elmalık köyündedir. Türbe, çeşitli türden asırlık ağaçların "
                        + "gölgeleriyle örtülü bir tepe üzerinde bulunur.")
                .adres("Elmalık Köyü, Merkez/Bolu")
                .etiketler("Türbe,Tasavvuf,Elmalık")
                .konum(40.7270, 31.4850, true));

        l.add(new Mekan("T-goynuk-cami-turbe", Mekan.TARIHI, "Gazi Süleyman Paşa Camisi & Akşemsettin Türbesi")
                .bolge("Göynük")
                .ozet("Göynük'te cami ve Fatih'in hocasının türbesi")
                .aciklama("Cami 1335’te Gazi Süleyman Paşa tarafından yaptırılmış, yıkılınca yerine II. Abdülhamit’in "
                        + "emriyle bugünkü cami yapılmıştır (tek kubbeli, tek minareli). Avlusundaki Akşemsettin "
                        + "Türbesi, Fatih Sultan Mehmet’in hocasının (ö. 1459) türbesidir; 1464’te yaptırılmış, altıgen "
                        + "planlı ve küfeki taşındandır, ceviz sandukası değerli bir ahşap işçiliğidir. Yakınında "
                        + "1335–1338 tarihli Süleyman Paşa Hamamı da bulunur.")
                .adres("Göynük, Bolu")
                .etiketler("Cami,Türbe,Göynük")
                .konum(40.3985, 30.7880, true));

        l.add(new Mekan("T-goynuk-evleri", Mekan.TARIHI, "Göynük Evleri")
                .bolge("Göynük")
                .ozet("Kentsel SİT alanı • eski Türk evleri")
                .aciklama("Kentsel SİT alanı ilan edilen Göynük, eski Türk evleri bakımından zengindir. Evler 20. "
                        + "yüzyıl başlarına aittir; bazı oturma odalarında motiflerle süslü tavanlar bulunur. Evlerin "
                        + "önünde “hayat” adı verilen avlular yer alır.")
                .adres("Göynük, Bolu")
                .etiketler("Sivil Mimari,SİT Alanı,Göynük")
                .konum(40.3978, 30.7886, true));

        l.add(new Mekan("T-mudurnu-evleri", Mekan.TARIHI, "Mudurnu Evleri")
                .bolge("Mudurnu")
                .ozet("Kentsel SİT alanı • Armutçular Konağı")
                .aciklama("Kentsel SİT alanı ilan edilen Mudurnu, eski Türk evleri bakımından önemli bir özelliğe "
                        + "sahiptir. Sivil mimari özellikleri Göynük evlerine benzer; bu yapılar içinde Armutçular "
                        + "Konağı öne çıkar.")
                .adres("Mudurnu, Bolu")
                .etiketler("Sivil Mimari,SİT Alanı,Mudurnu")
                .konum(40.4655, 31.1870, true));

        l.add(new Mekan("T-mudurnu-hamam", Mekan.TARIHI, "Mudurnu Yıldırım Bayezit Hamamı")
                .bolge("Mudurnu")
                .ozet("1382 • Ömer bin İbrahim yapımı")
                .aciklama("Aynı adla anılan caminin yanındadır; mimarı Ömer bin İbrahim’dir, 1382’de yaptırılmıştır. "
                        + "Taç kapısı ve kubbe geçişleriyle dikkat çeker. Yanındaki Yıldırım Bayezit Camisi de 1382’de "
                        + "yaptırılmış, Osmanlı mimarisinin ilk büyük kubbeli yapılarındandır.")
                .adres("Mudurnu, Bolu")
                .etiketler("Hamam,Cami,Mudurnu")
                .konum(40.4658, 31.1882, true));

        l.add(new Mekan("T-keci-kalesi", Mekan.TARIHI, "Gerede Keçi Kalesi")
                .bolge("Gerede")
                .ozet("Bithynia dönemi kale • Arkut Dağı")
                .aciklama("Gerede’nin 5 km kuzeyinde, Arkut Dağı’nda etrafına hâkim bir tepededir. Bithynialılar "
                        + "zamanından kalan kale 1993’te restore edilmiştir. Rivayete göre kuşatma sırasında halk "
                        + "keçilerin boynuzlarına mum bağlayıp kale dışına salmış, ordu geldi sanan düşman kaçmış; "
                        + "kalenin adı buradan gelir.")
                .adres("Arkut Dağı, Gerede/Bolu")
                .etiketler("Kale,Efsane,Gerede")
                .konum(40.8430, 32.2030, true));

        return l;
    }

    private static List<Mekan> hazirlaDoga() {
        List<Mekan> l = new ArrayList<>();

        l.add(new Mekan("D-yedigoller", Mekan.DOGA, "Yedigöller Milli Parkı")
                .bolge("Merkez")
                .ozet("Heyelanla oluşmuş yedi göl • sonbahar")
                .aciklama("Heyelan sonucu oluşmuş yedi gölü ve zengin karışık orman dokusuyla özellikle sonbahar "
                        + "aylarında yoğun ilgi gören en bilinen doğal alanlardan biridir. Göller arası yürüyüş "
                        + "patikaları, vadi manzarası seyir noktaları, kamp ve piknik alanları vardır. Kışın yol "
                        + "koşulları nedeniyle ulaşımda aksamalar olabilir; yola çıkmadan güzergâhı kontrol edin. "
                        + "Ülkemizin ilk alabalık üretme istasyonu 1969’da burada kurulmuştur.")
                .adres("Yedigöller Milli Parkı, Bolu")
                .etiketler("Milli Park,Göl,Yürüyüş")
                .konum(40.9467, 31.7350, true));

        l.add(new Mekan("D-abant", Mekan.DOGA, "Abant Gölü Milli Parkı")
                .bolge("Merkez")
                .ozet("Çam ve köknar ormanıyla çevrili göl")
                .aciklama("Çam ve köknar ağaçlarıyla çevrili gölü ve kolay ulaşımıyla dört mevsim ziyaretçi ağırlar. "
                        + "Girişte ücretsiz ziyaretçi tanıtım merkezi ve doğa müzesi bulunur; göl çevresinde piknik, "
                        + "kamp, sportif olta balıkçılığı, doğa yürüyüşü, bisiklet ve elektrikli araçla gezinti "
                        + "yapılabilir. Batıdaki Çepni Yaylası’nda atla ve faytonla gezinti ile yamaç paraşütü "
                        + "aktiviteleri vardır.")
                .adres("Abant Gölü Milli Parkı, Bolu")
                .saat("Dört mevsim ziyaret edilebilir")
                .etiketler("Milli Park,Göl,Dört Mevsim")
                .konum(40.6000, 31.2833, true));

        l.add(new Mekan("D-golcuk", Mekan.DOGA, "Gölcük Tabiat Parkı")
                .bolge("Merkez")
                .ozet("Yıl boyu harika doğa manzarası")
                .aciklama("Şehir merkezine yakınlığı ve göl kenarındaki ikonik evin suya yansıyan manzarasıyla en çok "
                        + "fotoğraf çekilen, suni olarak yapılmış bir set gölüdür. Göl çevresinde düz ve keyifli bir "
                        + "yürüyüş güzergâhı ile piknik alanları vardır; yıl boyunca gezmek, dinlenmek, bisiklet turu "
                        + "yapmak ve fotoğraf çekmek için yoğun ilgi görür.")
                .adres("Gölcük Tabiat Parkı, Bolu (şehir merkezine yaklaşık 13 km)")
                .saat("Yıl boyunca ziyaret edilebilir")
                .etiketler("Tabiat Parkı,Göl,Fotoğraf")
                .konum(40.6600, 31.6050, true));

        l.add(new Mekan("D-suluklu-gol", Mekan.DOGA, "Sülüklü Göl Tabiat Parkı")
                .bolge("Mudurnu")
                .ozet("Suyun içinden yükselen ağaç kütükleri")
                .aciklama("Mudurnu sınırları içindedir. Yaklaşık 300 yıl önce heyelanla oluşan göl koruma altındadır "
                        + "ve el değmemiş bir güzelliğe sahiptir. Suyun içinden yükselen ağaç kütükleri ve kalabalıktan "
                        + "uzak yapısıyla sessiz bir ortam arayanlara uygundur. Göle adını veren sülükler artık gölde "
                        + "bulunmamaktadır.")
                .adres("Sülüklü Göl Tabiat Parkı, Mudurnu/Bolu")
                .etiketler("Tabiat Parkı,Göl,Sessiz")
                .konum(40.4900, 31.1500, true));

        l.add(new Mekan("D-sunnet-golu", Mekan.DOGA, "Sünnet Gölü Tabiat Parkı")
                .bolge("Göynük")
                .ozet("Çam ormanları içinde heyelan gölü")
                .aciklama("Erenler ve Korudağ Tepeleri arasındaki derin vadinin heyelanla tıkanmasıyla oluşmuştur. "
                        + "Göynük çevresinde çam ormanlarıyla çevrilidir; orman içi patikalarda yürüyüş ve piknik "
                        + "yapılabilir. Yakın çevredeki tarihi kasaba dokusuyla birleştirilerek günübirlik rotalara "
                        + "eklenebilir.")
                .adres("Sünnet Gölü Tabiat Parkı, Göynük/Bolu")
                .etiketler("Tabiat Parkı,Göl,Yürüyüş")
                .konum(40.4190, 30.7600, true));

        l.add(new Mekan("D-akkaya-travertenleri", Mekan.DOGA, "Akkaya Travertenleri")
                .bolge("Mudurnu yolu")
                .ozet("“Bolu'nun Pamukkalesi”")
                .aciklama("Mudurnu yolu üzerindeki Akkaya Travertenleri “Bolu’nun Pamukkalesi” olarak bilinir. Bolu ve "
                        + "Batı Karadeniz’deki tek örnektir ve doğal yapısını koruyan nadir çevrelerden biridir. Kademeli "
                        + "görünümüyle fotoğraf durağıdır; yaz aylarında traverten havuzları serinlemek için ilgi görür. "
                        + "Akkaya Mevkii’nde özel sektörce işletilen günübirlik tesisler vardır.")
                .adres("Akkaya Mevkii, Mudurnu yolu, Bolu")
                .etiketler("Traverten,Fotoğraf,Piknik")
                .konum(40.6000, 31.3600, true));

        l.add(new Mekan("D-sarialan", Mekan.DOGA, "Sarıalan Yaylası")
                .bolge("Kartalkaya yolu")
                .ozet("Geniş açıklıklar • yayla havası")
                .aciklama("Kartalkaya güzergâhı üzerinde yer alan ve yayla turizmiyle öne çıkan geniş açıklıklara "
                        + "sahiptir. Yürüyüş, kamp ve temiz yayla havasında dinlenmek isteyenler için uygundur; bahar ve "
                        + "yaz aylarında serin havası ve çiçekli çayırlarıyla dikkat çeker.")
                .adres("Sarıalan Yaylası, Kartalkaya yolu, Bolu")
                .etiketler("Yayla,Kamp,Yürüyüş")
                .konum(40.6500, 31.3400, true));

        l.add(new Mekan("D-kartalkaya", Mekan.DOGA, "Kartalkaya Kayak Merkezi")
                .bolge("Köroğlu Dağı")
                .ozet("Kış sporları ve karlı orman manzarası")
                .aciklama("“Bolu - Köroğlu Dağı Kültür ve Turizm Koruma ve Gelişim Bölgesi” içinde yer alır. Kışın kar "
                        + "manzaralarıyla öne çıkan önemli bir dağ ve kış turizmi merkezidir; kış sporları ve karlı orman "
                        + "manzaraları arayanların başlıca duraklarındandır.")
                .adres("Kartalkaya Kayak Merkezi, Köroğlu Dağı, Bolu")
                .saat("Kış sezonu (kar durumuna göre)")
                .etiketler("Kayak,Kış Turizmi,Dağ")
                .konum(40.6100, 31.1900, true));

        return l;
    }

    private static List<Mekan> hazirlaYeme() {
        List<Mekan> l = new ArrayList<>();

        l.add(new Mekan("Y-yorem-manti", Mekan.YEME, "Yörem Mantı 1996 Bolu")
                .bolge("Merkez • Tabaklar")
                .ozet("Etli mantı & keşli cevizli erişte")
                .aciklama("Geleneksel Bolu etli mantı ve keşli cevizli erişte gibi hamur işi odaklı yöresel "
                        + "lezzetleri bulabileceğiniz öne çıkan adreslerden biridir.")
                .adres("Tabaklar Mahallesi İzzet Baysal Cad, Albay Sk. 12/C, 14100 Bolu Merkez/Bolu")
                .etiketler("Mantı,Erişte,Yöresel")
                .konum(40.7378, 31.6150, true));

        l.add(new Mekan("Y-kesigin-yeri", Mekan.YEME, "Meşhur Kesiğin Yeri Bolu")
                .bolge("Merkez • Gölyüzü")
                .ozet("Bolu keşi & keşli yöresel tabaklar")
                .aciklama("Coğrafi işaretli olarak vurgulanan Bolu keşi ve keş odaklı yöresel tabaklarla bilinen bir "
                        + "noktadır.")
                .adres("Gölyüzü, D100 Doğanay apt no:296/18, 14300 Bolu Merkez/Bolu")
                .etiketler("Keş,Yöresel,Kahvaltı")
                .konum(40.7452, 31.6330, true));

        l.add(new Mekan("Y-gozlemeci", Mekan.YEME, "Meşhur Bolu Gözlemecisi")
                .bolge("Merkez • Tabaklar")
                .ozet("Tescilli Bolu kabaklı gözlemesi")
                .aciklama("2020 yılında tescillenen Bolu kabaklı gözlemesi ve geleneksel gözleme çeşitleri için "
                        + "İzzet Baysal Caddesi üzerindeki bilinen duraklardan biridir.")
                .adres("Tabaklar, İzzet Baysal Cd. no 76/a, 14100 Bolu Merkez/Bolu")
                .etiketler("Gözleme,Kabaklı,Yöresel")
                .konum(40.7386, 31.6120, true));

        l.add(new Mekan("Y-hanzade", Mekan.YEME, "Bolu Hanzade Restaurant")
                .bolge("Merkez • Karaçayır")
                .ozet("Yöresel çorbalar & et yemekleri")
                .aciklama("Yayla çorbası, ovmaç çorbası veya Bolu usulü patates çorbası gibi geleneksel çorbalar ile "
                        + "klasik et yemeklerini bir arada sunan yerel işletmelerdendir.")
                .adres("Karaçayır, Şht. Selen Paşa Cd. 48/A, 14200 Bolu Merkez/Bolu")
                .etiketler("Çorba,Et Yemeği,Yöresel")
                .konum(40.7335, 31.5940, true));

        l.add(new Mekan("Y-bol-tabak", Mekan.YEME, "Bol Tabak Ev Yemekleri")
                .bolge("Merkez • Borazanlar")
                .ozet("Ev yemekleri & sulu yöresel tarifler")
                .aciklama("Orman kebabı, kaldırık dolması, bakla çorbası ve günlük ev yemekleri sınıfındaki yöresel "
                        + "tarifleri (günlük menüye bağlı olarak) deneyebileceğiniz merkezdeki esnaf/ev yemeği "
                        + "lokantalarındandır.")
                .adres("Borazanlar, Şemsi Ahmet Paşa Cd. No:64 A, 14100 Bolu Merkez/Bolu")
                .etiketler("Ev Yemeği,Orman Kebabı,Yöresel")
                .konum(40.7370, 31.6035, true));

        l.add(new Mekan("Y-nev-bolu", Mekan.YEME, "Nev Bolu")
                .bolge("Merkez • Karaçayır")
                .ozet("Abant kebabı & Mengen kuzu güveç")
                .aciklama("Fırın ve et ağırlıklı spesiyaller genellikle şehir merkezindeki et/kebap restoranlarında "
                        + "ve doğrudan Abant yolu ile Mengen ilçesindeki ustaların işlettiği mekânlarda öne çıkar.")
                .adres("Karaçayır, Ali Rıza Tekemen Cd. No:45, 14100 Bolu Merkez/Bolu")
                .etiketler("Abant Kebabı,Kuzu Güveç,Et")
                .konum(40.7345, 31.5965, true));

        l.add(new Mekan("Y-saray-helvasi", Mekan.YEME, "Mudurnu Saray Helvası")
                .bolge("Merkez • Karaçayır")
                .ozet("Hediyelik paketli saray helvası")
                .aciklama("Bolu merkezde İzzet Baysal Caddesi üzerinde yer alır; Mudurnu’ya gitmeden şehir içinden "
                        + "taze kutulu saray helvası almak için pratik bir noktadır. Not: Google yorumlarında adresin "
                        + "yanlış olduğundan bahsedilmiş, gitmeden önce doğrulayın.")
                .adres("Karaçayır, İzzet Baysal Cd. No:94, 14200 Bolu Merkez/Bolu")
                .etiketler("Helva,Hediyelik,Mudurnu")
                .konum(40.7370, 31.5990, true));

        return l;
    }

    // ------------------------------------------------------------------
    // yardımcılar

    private static String duzMetin(String html) {
        return metneCevir(html).replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }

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

    private static int ilkIndeks(String s, String... aranan) {
        int en = -1;
        for (String a : aranan) {
            int i = s.indexOf(a);
            if (i >= 0 && (en < 0 || i < en)) {
                en = i;
            }
        }
        return en;
    }

    private static String tekrariKaldir(String s) {
        String t = s.trim();
        for (int k = 1; k < t.length(); k++) {
            String sol = t.substring(0, k).trim();
            String sag = t.substring(k).trim();
            if (!sol.isEmpty() && sol.equals(sag)) {
                return sol;
            }
        }
        return t;
    }

    private static String saatDuzelt(String s) {
        return s.length() == 4 ? "0" + s : s;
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

    private static String slug(String s) {
        String k = s.toLowerCase(TR_LOCALE)
                .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
                .replace('ö', 'o').replace('ş', 's').replace('ü', 'u');
        k = k.replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return k.isEmpty() ? "etkinlik" : k;
    }
}