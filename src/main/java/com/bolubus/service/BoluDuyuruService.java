package com.bolubus.service;

import com.bolubus.model.Duyuru;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BoluDuyuruService {

    public record Gun(String tarih, String aciklama, double max, double min) {
    }

    public record HavaDurumu(double sicaklik, int kod, String aciklama, double ruzgar,
            double enYuksek, double enDusuk, String saat, List<Gun> gunler) {
    }

    public record Veri(HavaDurumu hava, List<Duyuru> duyurular, boolean hazir) {
    }

    private static final String HAVA_URL = "https://api.open-meteo.com/v1/forecast?latitude=40.735&longitude=31.606"
            + "&current=temperature_2m,weather_code,wind_speed_10m"
            + "&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=Europe%2FIstanbul";
    // 25 = vefat ilanları, 12 = su analiz raporları (listeden çıkarılır)
    private static final String BELEDIYE_URL = "https://www.bolu.bel.tr/wp-json/wp/v2/posts?per_page=10"
            + "&categories_exclude=25,12&_fields=date,link,title,excerpt";
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Pattern GORSEL = Pattern.compile(
            "https?://(?:www\\.)?boluulasim\\.com/wp-content/uploads/(\\d{4})/(\\d{2})/[^\"'\\s,]*Duyurusu[^\"'\\s,]*\\.(?:png|jpe?g)");

    private final HttpClient istemci = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ObjectMapper json = new ObjectMapper();

    private volatile HavaDurumu hava;
    private volatile List<Duyuru> belediye = List.of();
    private volatile List<Duyuru> ulasim = List.of();
    private volatile boolean hazir = false;

    // Arka planda çalışır; sayfa açılışı dış siteleri beklemez
    @Scheduled(initialDelay = 0, fixedDelay = 600000)
    public void yenile() {
        try {
            hava = havaCek();
        } catch (Exception e) {
            System.err.println("Hava verisi alınamadı: " + e.getMessage());
        }
        try {
            belediye = belediyeCek();
        } catch (Exception e) {
            System.err.println("Belediye duyuruları alınamadı: " + e.getMessage());
        }
        try {
            ulasim = ulasimCek();
        } catch (Exception e) {
            System.err.println("Bolu Ulaşım duyuruları alınamadı: " + e.getMessage());
        }
        hazir = true;
    }

    public Veri getVeri() {
        HavaDurumu h = hava;
        List<Duyuru> liste = new ArrayList<>();
        if (h != null) {
            liste.addAll(havaDuyurulari(h));
        }
        liste.addAll(ulasim);
        liste.addAll(belediye);
        if (belediye.isEmpty() && ulasim.isEmpty()) {
            liste.addAll(yedek());
        }
        return new Veri(h, liste, hazir);
    }

    private String indir(String url) throws Exception {
        HttpRequest istek = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Mozilla/5.0 BoluBus-OgrenciProjesi")
                .build();
        HttpResponse<String> cevap = istemci.send(istek, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (cevap.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + cevap.statusCode());
        }
        return cevap.body();
    }

    private HavaDurumu havaCek() throws Exception {
        JsonNode kok = json.readTree(indir(HAVA_URL));
        JsonNode anlik = kok.required("current");
        JsonNode gunluk = kok.required("daily");
        List<Gun> gunler = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            gunler.add(new Gun(gunluk.get("time").get(i).asText(),
                    aciklama(gunluk.get("weather_code").get(i).asInt()),
                    gunluk.get("temperature_2m_max").get(i).asDouble(),
                    gunluk.get("temperature_2m_min").get(i).asDouble()));
        }
        int kod = anlik.get("weather_code").asInt();
        return new HavaDurumu(anlik.get("temperature_2m").asDouble(), kod, aciklama(kod),
                anlik.get("wind_speed_10m").asDouble(),
                gunluk.get("temperature_2m_max").get(0).asDouble(),
                gunluk.get("temperature_2m_min").get(0).asDouble(),
                simdi(), gunler);
    }

    private List<Duyuru> havaDuyurulari(HavaDurumu h) {
        List<Duyuru> liste = new ArrayList<>();
        boolean karVeyaDon = List.of(48, 56, 57, 66, 67, 71, 73, 75, 77, 85, 86).contains(h.kod());
        if (h.sicaklik() <= 2 || h.enDusuk() <= 0 || karVeyaDon) {
            liste.add(havaDuyurusu("Buzlanma uyarısı", "Sert iklim koşulları ve düşük sıcaklık nedeniyle "
                    + "Yüksek/Kampüs güzergahlarında buzlanma riski bulunmaktadır. Sürücülerimizin ve "
                    + "yolcularımızın dikkatli olması önemle rica olunur.", "acil", h.saat()));
        }
        liste.add(havaDuyurusu("Anlık hava durumu", "Bugün Bolu'da hava " + h.aciklama().toLowerCase(Locale.of("tr"))
                + " (" + Math.round(h.sicaklik()) + "°C)!", "hava", h.saat()));

        double fark = h.gunler().stream().mapToDouble(Gun::max).average().orElse(h.enYuksek()) - h.enYuksek();
        String trend = fark >= 2 ? "Önümüzdeki günlerde havanın ısınması bekleniyor."
                : fark <= -2 ? "Önümüzdeki günlerde soğuk hava dalgası bekleniyor."
                        : "Önümüzdeki günlerde sıcaklıkların benzer seyretmesi bekleniyor.";
        liste.add(havaDuyurusu("3 günlük tahmin", trend, "hava", h.saat()));
        return liste;
    }

    private Duyuru havaDuyurusu(String baslik, String metin, String onem, String saat) {
        return new Duyuru(baslik, metin, "hava", onem, saat, "BoluBüs Hava Sistemi", null);
    }

    private List<Duyuru> belediyeCek() throws Exception {
        List<Duyuru> liste = new ArrayList<>();
        for (JsonNode yazi : json.readTree(indir(BELEDIYE_URL))) {
            String baslik = temizle(yazi.path("title").path("rendered").asText());
            String ozet = temizle(yazi.path("excerpt").path("rendered").asText());
            if (ozet.length() > 220) {
                ozet = ozet.substring(0, 220) + "…";
            }
            String tumu = (baslik + " " + ozet).toLowerCase(Locale.of("tr"));
            String kategori = "belediye";
            if (tumu.matches(".*(yol çalışma|asfalt|kaldırım|altyapı|trafiğe kapat|kazı çalışma).*")) {
                kategori = "yol";
            } else if (tumu.matches(".*(otobüs|sefer(?!ber)|ulaşım|güzerg[aâ]h).*")) {
                kategori = "sefer";
            }
            String onem = tumu.matches(".*(acil |uyarı|su kesintisi|trafiğe kapat).*") ? "acil"
                    : kategori.equals("belediye") ? "belediye" : "sefer";
            String tarih = LocalDateTime.parse(yazi.path("date").asText()).format(TARIH);
            liste.add(new Duyuru(baslik, ozet, kategori, onem, tarih, "Bolu Belediyesi",
                    yazi.path("link").asText()));
        }
        return liste;
    }

    private List<Duyuru> ulasimCek() throws Exception {
        Matcher m = GORSEL.matcher(indir("https://boluulasim.com/"));
        Set<String> gorulen = new LinkedHashSet<>();
        List<Duyuru> liste = new ArrayList<>();
        while (m.find() && liste.size() < 4) {
            String adres = m.group().replaceAll("-\\d+x\\d+(?=\\.)", "");
            if (gorulen.add(adres)) {
                liste.add(new Duyuru("Halk otobüsü duyurusu " + gorulen.size(),
                        "Bolu Ulaşım bu duyuruyu görsel olarak yayımladı. Okumak için detayı açın.",
                        "sefer", "sefer", m.group(2) + "." + m.group(1), "Bolu Ulaşım", adres));
            }
        }
        return liste;
    }

    // Kaynaklara ulaşılamazsa gösterilir; gerçek duyuru sanılmaması için "örnek"
    // etiketlidir
    private List<Duyuru> yedek() {
        return List.of(
                new Duyuru("15 No'lu Hat güzergahı", "15 No'lu Hat sanayiden kalkış yapmaktadır. Atatürk Orman "
                        + "Parkı (Zekai Konrapa Bulvarı)'ndan güzergahına devam etmektedir.",
                        "sefer", "sefer", simdi(), "Örnek duyuru (bağlantı yok)", null),
                new Duyuru("Yol çalışması", "Yol çalışmaları nedeniyle bazı hat seferlerinde 10 - 15 dk gecikme "
                        + "yaşanabilmektedir.", "yol", "sefer", simdi(), "Örnek duyuru (bağlantı yok)", null));
    }

    private String temizle(String html) {
        return HtmlUtils.htmlUnescape(html.replaceAll("<[^>]+>", " "))
                .replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }

    private String simdi() {
        return LocalDateTime.now(ZoneId.of("Europe/Istanbul")).format(TARIH);
    }

    private String aciklama(int kod) {
        return switch (kod) {
            case 0 -> "Açık";
            case 1, 2 -> "Parçalı bulutlu";
            case 3 -> "Bulutlu";
            case 45, 48 -> "Sisli";
            case 51, 53, 55, 56, 57 -> "Çisentili";
            case 61, 63, 65, 66, 67, 80, 81, 82 -> "Yağmurlu";
            case 71, 73, 75, 77, 85, 86 -> "Karlı";
            case 95, 96, 99 -> "Gök gürültülü";
            default -> "Değişken";
        };
    }
}